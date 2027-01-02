package com.sankalp90.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class TimerForegroundService : Service() {

    companion object {
        const val CHANNEL_TIMER = "sankalp90_timer_channel"
        const val CHANNEL_MILESTONE = "sankalp90_milestone_channel"
        const val ACTION_START_STUDY = "START_STUDY"
        const val ACTION_PAUSE = "PAUSE_TIMER"
        const val ACTION_RESUME = "RESUME_TIMER"
        const val ACTION_START_BREAK = "START_BREAK"
        const val ACTION_SKIP_BREAK = "SKIP_BREAK"
        const val ACTION_STOP = "STOP_TIMER"
        const val ACTION_USER_LEFT_UI = "USER_LEFT_UI"

        const val STUDY_DURATION_SEC = 90 * 60L
        const val BREAK_DURATION_SEC = 20 * 60L

        val remainingSeconds = MutableStateFlow(STUDY_DURATION_SEC)
        val totalSeconds = MutableStateFlow(STUDY_DURATION_SEC)
        val stealthRealClock = MutableStateFlow(TelemetryEngine.currentStealthTime())
        val isRunning = MutableStateFlow(false)
        val isPaused = MutableStateFlow(false)
        val isBreakMode = MutableStateFlow(false)

        val currentSubject = MutableStateFlow("Core")
        val currentChapterName = MutableStateFlow("Deep Study")
        val currentStage = MutableStateFlow(ChapterStage.THEORY)
        val currentGoal = MutableStateFlow("")
        val activeChapterId = MutableStateFlow<String?>(null)
        val activeMissionSlotId = MutableStateFlow<String?>(null)
        val awaitingRecallDialog = MutableStateFlow(false)

        fun triggerMilestoneNotification(context: Context, slots: Int) {
            val storage = Storage(context).also { it.bindContext(context) }
            val exam = storage.selectedExam
            val lang = storage.selectedLanguage
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_MILESTONE, "Odd-90 Milestones", NotificationManager.IMPORTANCE_HIGH)
            )

            val isOdd = slots in listOf(1, 3, 5, 7, 9)
            val badgeTitle = exam.milestones[slots]?.first ?: "Slot $slots"
            val title = if (isOdd) "🏆 $badgeTitle Unlocked!" else "✅ Slot $slots/9 Done • Next Rank: 90${slots + 1}"
            val body = if (isOdd) {
                exam.getNotificationText(slots, lang)
            } else {
                when (lang) {
                    AppLanguage.ENGLISH -> "Slot audited! Take a 20m recovery break. Next slot unlocks Milestone 90${slots + 1}!"
                    AppLanguage.HINGLISH -> "Slot audit ready! 20m break lo, agle slot par Milestone 90${slots + 1} khulega!"
                    AppLanguage.HINDI -> "स्लॉट पूर्ण! 20 मिनट ब्रेक लें, अगले स्लॉट पर माइलस्टोन 90${slots + 1} खुलेगा!"
                }
            }

            val notif = NotificationCompat.Builder(context, CHANNEL_MILESTONE)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()

            nm.notify(900 + slots, notif)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickerJob: Job? = null
    private var pauseWatchdogJob: Job? = null
    private var targetEndElapsedMs: Long = 0L
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannels()
        when (intent?.action) {
            ACTION_START_STUDY -> {
                pauseWatchdogJob?.cancel()
                val subj = intent.getStringExtra("subject") ?: "Core"
                val chap = intent.getStringExtra("chapter_name") ?: "Study Block"
                val stageIdx = intent.getIntExtra("stage_index", 0)
                val stage = ChapterStage.entries.firstOrNull { it.index == stageIdx } ?: ChapterStage.THEORY
                val goal = intent.getStringExtra("goal") ?: "[$subj] $chap"

                currentSubject.value = subj
                currentChapterName.value = chap
                currentStage.value = stage
                currentGoal.value = goal
                activeChapterId.value = intent.getStringExtra("chapter_id")
                activeMissionSlotId.value = intent.getStringExtra("mission_slot_id")

                isBreakMode.value = false
                isPaused.value = false
                totalSeconds.value = STUDY_DURATION_SEC

                TelemetryEngine.onSlotStarted()

                val enablePacer = intent.getBooleanExtra("enable_pacer", false)
                if (enablePacer) {
                    QuestionPacerEngine.startSession(
                        sourceEx = intent.getStringExtra("book_ex") ?: "Exercise 1",
                        fromQ = intent.getIntExtra("from_q", 1),
                        toQ = intent.getIntExtra("to_q", 45),
                        benchmarkSec = intent.getIntExtra("benchmark_sec", 60)
                    )
                } else {
                    QuestionPacerEngine.stopAndReset()
                }

                startAccurateCountdown(STUDY_DURATION_SEC, "${stage.shortLabel}: $chap")
            }

            ACTION_PAUSE -> {
                tickerJob?.cancel()
                releaseWakeLock()
                isRunning.value = false
                isPaused.value = true
                if (!isBreakMode.value) {
                    TelemetryEngine.onSlotPaused()
                    QuestionPacerEngine.onTimerPaused()
                    startLongPauseNudgeWatchdog()
                }
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(101, buildOngoingNotification("Paused • ${currentChapterName.value}", remainingSeconds.value))
            }

            ACTION_RESUME -> {
                pauseWatchdogJob?.cancel()
                isPaused.value = false
                if (!isBreakMode.value) {
                    TelemetryEngine.onSlotResumed()
                    QuestionPacerEngine.onTimerResumed()
                }
                val label = if (isBreakMode.value) "20m Recovery Break" else "${currentStage.value.shortLabel}: ${currentChapterName.value}"
                startAccurateCountdown(remainingSeconds.value, label)
            }

            ACTION_START_BREAK -> {
                pauseWatchdogJob?.cancel()
                QuestionPacerEngine.stopAndReset()
                isBreakMode.value = true
                isPaused.value = false
                totalSeconds.value = BREAK_DURATION_SEC
                startAccurateCountdown(BREAK_DURATION_SEC, "20m Ultradian Recovery Break")
            }

                        ACTION_USER_LEFT_UI -> {
                val locked = intent.getBooleanExtra("screen_locked", false)
                serviceScope.launch {
                    delay(1500L)
                    if (isRunning.value && !isBreakMode.value) {
                        val st = Storage(this@TimerForegroundService).also { it.bindContext(this@TimerForegroundService) }
                        val minsLeft = (remainingSeconds.value / 60L).coerceAtLeast(1L)
                        SmartNudgeEngine.fireSmartNudge(
                            context = this@TimerForegroundService,
                            trigger = if (locked) NudgeTrigger.SCREEN_LOCK_MID_SLOT else NudgeTrigger.APP_SWITCH_MID_SLOT,
                            storage = st,
                            activeChapter = currentChapterName.value,
                            activeSubject = currentSubject.value,
                            activeStageLabel = currentStage.value.shortLabel,
                            minsLeftInSlot = minsLeft,
                            forceImmediate = true
                        )
                    }
                }
            }

            ACTION_SKIP_BREAK, ACTION_STOP -> {
                pauseWatchdogJob?.cancel()
                tickerJob?.cancel()
                releaseWakeLock()
                QuestionPacerEngine.stopAndReset()
                isRunning.value = false
                isPaused.value = false
                isBreakMode.value = false
                activeMissionSlotId.value = null
                totalSeconds.value = STUDY_DURATION_SEC
                remainingSeconds.value = STUDY_DURATION_SEC
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    // Fires a crisp Zomato-style Long-Pause Nudge if student leaves timer paused for 12 minutes!
    private fun startLongPauseNudgeWatchdog() {
        pauseWatchdogJob?.cancel()
        pauseWatchdogJob = serviceScope.launch {
            delay(12 * 60 * 1000L)
            if (isPaused.value && !isBreakMode.value) {
                val st = Storage(this@TimerForegroundService).also { it.bindContext(this@TimerForegroundService) }
                SmartNudgeEngine.fireSmartNudge(
                    context = this@TimerForegroundService,
                    trigger = NudgeTrigger.LONG_PAUSE,
                    storage = st,
                    activeChapter = currentChapterName.value,
                    activeSubject = currentSubject.value,
                    minsLeftInSlot = (remainingSeconds.value / 60L).coerceAtLeast(1L),
                    forceImmediate = true
                )
            }
        }
    }

    private fun startAccurateCountdown(durationSec: Long, label: String) {
        tickerJob?.cancel()
        acquireWakeLock(durationSec)
        isRunning.value = true
        remainingSeconds.value = durationSec
        targetEndElapsedMs = SystemClock.elapsedRealtime() + (durationSec * 1000L)

        startForeground(101, buildOngoingNotification(label, durationSec))

        tickerJob = serviceScope.launch {
            var lastNotifiedSec = durationSec
            while (true) {
                stealthRealClock.value = TelemetryEngine.currentStealthTime()
                if (!isBreakMode.value) {
QuestionPacerEngine.onTick()
}
val leftMs = targetEndElapsedMs - SystemClock.elapsedRealtime()
if (leftMs <= 0L) {
remainingSeconds.value = 0L
break
}
val sec = (leftMs + 999L) / 1000L
if (sec != remainingSeconds.value) {
remainingSeconds.value = sec
if (lastNotifiedSec - sec >= 5L) {
lastNotifiedSec = sec
val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
nm.notify(101, buildOngoingNotification(label, sec))
}
}
delay(250L)
}
isRunning.value = false
isPaused.value = false
releaseWakeLock()
if (!isBreakMode.value) {
QuestionPacerEngine.onTimerPaused()
awaitingRecallDialog.value = true
} else {
isBreakMode.value = false
totalSeconds.value = STUDY_DURATION_SEC
remainingSeconds.value = STUDY_DURATION_SEC
// Recovery break ended! Nudge next Daily Target or Theory->PYQ Stage-Gap
val st = Storage(this@TimerForegroundService).also { it.bindContext(this@TimerForegroundService) }
val hasQueued = st.getTodayMissionQueue(st.selectedExam).any { !it.completed }
SmartNudgeEngine.fireSmartNudge(
context = this@TimerForegroundService,
trigger = if (hasQueued) NudgeTrigger.DAILY_TARGET_IDLE else NudgeTrigger.STAGE_GAP_PENDING,
storage = st,
forceImmediate = true
)
}
stopForeground(STOP_FOREGROUND_REMOVE)
stopSelf()
}
}
private fun acquireWakeLock(durationSec: Long) {
releaseWakeLock()
val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Sankalp90::FlagshipWakeLock").apply {
acquire((durationSec + 60L) * 1000L)
}
}
private fun releaseWakeLock() {
try {
if (wakeLock?.isHeld == true) wakeLock?.release()
} catch (_: Exception) {}
wakeLock = null
}
private fun buildOngoingNotification(label: String, sec: Long): Notification {
val mins = sec / 60
val remSec = sec % 60
val openIntent = PendingIntent.getActivity(
this, 0, Intent(this, MainActivity::class.java),
PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
)
val qTag = if (QuestionPacerEngine.isPacerActive.value) {
" • Q.${QuestionPacerEngine.currentQuestionNo.value}"
} else ""
return NotificationCompat.Builder(this, CHANNEL_TIMER)
.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
.setContentTitle("Sankalp90 • %02d:%02d$qTag".format(mins, remSec))
.setContentText(label)
.setOngoing(true)
.setOnlyAlertOnce(true)
.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
.setContentIntent(openIntent)
.build()
}
private fun createChannels() {
val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
nm.createNotificationChannel(
NotificationChannel(CHANNEL_TIMER, "Active Study Timer", NotificationManager.IMPORTANCE_LOW).apply {
lockscreenVisibility = Notification.VISIBILITY_PUBLIC
}
)
}
override fun onDestroy() {
pauseWatchdogJob?.cancel()
tickerJob?.cancel()
releaseWakeLock()
serviceScope.cancel()
super.onDestroy()
}
}

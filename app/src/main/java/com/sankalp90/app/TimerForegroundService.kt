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

        const val STUDY_DURATION_SEC = 90 * 60L
        const val BREAK_DURATION_SEC = 20 * 60L

        val remainingSeconds = MutableStateFlow(STUDY_DURATION_SEC)
        val totalSeconds = MutableStateFlow(STUDY_DURATION_SEC)
        val isRunning = MutableStateFlow(false)
        val isPaused = MutableStateFlow(false)
        val isBreakMode = MutableStateFlow(false)
        val currentGoal = MutableStateFlow("")
        val activeChapterId = MutableStateFlow<String?>(null)
        val awaitingRecallDialog = MutableStateFlow(false)

        fun triggerMilestoneNotification(context: Context, slots: Int) {
            val storage = Storage(context)
            val exam = storage.selectedExam
            val lang = storage.selectedLanguage
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_MILESTONE, "Odd-90 Milestones", NotificationManager.IMPORTANCE_HIGH)
            )

            val isOdd = slots in listOf(1, 3, 5, 7, 9)
            val badgeTitle = exam.milestones[slots]?.first ?: "Slot $slots"
            val title = if (isOdd) "🏆 $badgeTitle Unlocked!" else "✅ Slot $slots/9 Complete • Next Rank: 90${slots + 1}"
            val body = if (isOdd) {
                exam.getNotificationText(slots, lang)
            } else {
                when (lang) {
                    AppLanguage.ENGLISH -> "Great focus! Take a 20-min Ultradian Recovery Break. Next slot unlocks Milestone 90${slots + 1}!"
                    AppLanguage.HINGLISH -> "20-min Recovery Break lo. Agla slot clear hote hi Milestone 90${slots + 1} unlock hoga!"
                    AppLanguage.HINDI -> "20 मिनट का रिकवरी ब्रेक लें। अगले स्लॉट पर माइलस्टोन 90${slots + 1} अनलॉक होगा!"
                }
            }

            val notif = NotificationCompat.Builder(context, CHANNEL_MILESTONE)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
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
    private var targetEndElapsedMs: Long = 0L
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannels()
        when (intent?.action) {
            ACTION_START_STUDY -> {
                val goal = intent.getStringExtra("goal") ?: "Deep Study Slot"
                currentGoal.value = goal
                activeChapterId.value = intent.getStringExtra("chapter_id")
                isBreakMode.value = false
                isPaused.value = false
                totalSeconds.value = STUDY_DURATION_SEC
                startAccurateCountdown(STUDY_DURATION_SEC, "Focusing: $goal")
            }
            ACTION_PAUSE -> {
                tickerJob?.cancel()
                releaseWakeLock()
                isRunning.value = false
                isPaused.value = true
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(101, buildOngoingNotification("Paused • ${currentGoal.value}", remainingSeconds.value))
            }
            ACTION_RESUME -> {
                isPaused.value = false
                val label = if (isBreakMode.value) "20m Recovery Break" else "Focusing: ${currentGoal.value}"
                startAccurateCountdown(remainingSeconds.value, label)
            }
            ACTION_START_BREAK -> {
                isBreakMode.value = true
                isPaused.value = false
                totalSeconds.value = BREAK_DURATION_SEC
                startAccurateCountdown(BREAK_DURATION_SEC, "20m Ultradian Recovery Break")
            }
            ACTION_SKIP_BREAK, ACTION_STOP -> {
                tickerJob?.cancel()
                releaseWakeLock()
                isRunning.value = false
                isPaused.value = false
                isBreakMode.value = false
                totalSeconds.value = STUDY_DURATION_SEC
                remainingSeconds.value = STUDY_DURATION_SEC
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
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
                awaitingRecallDialog.value = true
            } else {
                isBreakMode.value = false
                totalSeconds.value = STUDY_DURATION_SEC
                remainingSeconds.value = STUDY_DURATION_SEC
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun acquireWakeLock(durationSec: Long) {
        releaseWakeLock()
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Sankalp90::DeepTimerWakeLock").apply {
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
        return NotificationCompat.Builder(this, CHANNEL_TIMER)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Sankalp90 • %02d:%02d".format(mins, remSec))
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
        tickerJob?.cancel()
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }
}

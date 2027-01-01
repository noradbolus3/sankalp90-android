package com.sankalp90.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.CountDownTimer
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.flow.MutableStateFlow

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
        val awaitingRecallDialog = MutableStateFlow(false)

        fun triggerMilestoneNotification(context: Context, slots: Int) {
            val storage = Storage(context)
            val exam = storage.selectedExam
            val lang = storage.selectedLanguage
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val channel = NotificationChannel(
                CHANNEL_MILESTONE,
                "Odd-90 Milestones",
                NotificationManager.IMPORTANCE_HIGH
            )
            nm.createNotificationChannel(channel)

            val isOddMilestone = slots in listOf(1, 3, 5, 7, 9)
            val badgeTitle = exam.milestones[slots]?.first ?: "Slot $slots"
            val title = if (isOddMilestone) {
                "🏆 $badgeTitle Unlocked!"
            } else {
                "✅ Slot $slots/9 Complete • Next Rank: 90${slots + 1}"
            }
            val body = if (isOddMilestone) {
                exam.getNotificationText(slots, lang)
            } else {
                when (lang) {
                    AppLanguage.ENGLISH -> "Great focus! Take a 20-min Ultradian Recovery Break. Next slot unlocks Milestone 90${slots + 1}!"
                    AppLanguage.HINGLISH -> "20-min Ultradian Recovery Break le lo. Agle slot par Milestone 90${slots + 1} unlock hoga!"
                    AppLanguage.HINDI -> "20 मिनट का रिकवरी ब्रेक लें। अगले स्लॉट पर माइलस्टोन 90${slots + 1} अनलॉक होगा!"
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

    private var timer: CountDownTimer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannels()
        when (intent?.action) {
            ACTION_START_STUDY -> {
                val goal = intent.getStringExtra("goal") ?: "Deep Study Session"
                currentGoal.value = goal
                isBreakMode.value = false
                isPaused.value = false
                totalSeconds.value = STUDY_DURATION_SEC
                startCountdown(STUDY_DURATION_SEC, "Focusing: $goal")
            }
            ACTION_PAUSE -> {
                timer?.cancel()
                isRunning.value = false
                isPaused.value = true
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(101, buildOngoingNotification("Paused: ${currentGoal.value}", remainingSeconds.value))
            }
            ACTION_RESUME -> {
                isPaused.value = false
                val label = if (isBreakMode.value) "Ultradian Recovery Break" else "Focusing: ${currentGoal.value}"
                startCountdown(remainingSeconds.value, label)
            }
            ACTION_START_BREAK -> {
                isBreakMode.value = true
                isPaused.value = false
                totalSeconds.value = BREAK_DURATION_SEC
                startCountdown(BREAK_DURATION_SEC, "20m Recovery Break • Hydrate & Rest Eyes")
            }
            ACTION_SKIP_BREAK, ACTION_STOP -> {
                timer?.cancel()
                isRunning.value = false
                isPaused.value = false
                isBreakMode.value = false
                totalSeconds.value = STUDY_DURATION_SEC
                remainingSeconds.value = STUDY_DURATION_SEC
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startCountdown(durationSec: Long, label: String) {
        timer?.cancel()
        isRunning.value = true
        remainingSeconds.value = durationSec
        startForeground(101, buildOngoingNotification(label, durationSec))

        timer = object : CountDownTimer(durationSec * 1000L, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val sec = millisUntilFinished / 1000L
                remainingSeconds.value = sec
                if (sec % 10L == 0L) {
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(101, buildOngoingNotification(label, sec))
                }
            }

            override fun onFinish() {
                isRunning.value = false
                isPaused.value = false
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
        }.start()
    }

    private fun buildOngoingNotification(label: String, sec: Long): Notification {
        val mins = sec / 60
        val remSec = sec % 60
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_TIMER)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Sankalp90 • %02d:%02d".format(mins, remSec))
            .setContentText(label)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .build()
    }

    private fun createChannels() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_TIMER, "Active Study Timer", NotificationManager.IMPORTANCE_LOW)
        )
    }

    override fun onDestroy() {
        timer?.cancel()
        super.onDestroy()
    }
}

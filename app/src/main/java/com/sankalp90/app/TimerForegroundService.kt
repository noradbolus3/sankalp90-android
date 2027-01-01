kotlin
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
        const val ACTION_START_BREAK = "START_BREAK"
        const val ACTION_STOP = "STOP_TIMER"
        const val ACTION_DEMO_COMPLETE = "DEMO_COMPLETE"

        val remainingSeconds = MutableStateFlow(90 * 60L)
        val isRunning = MutableStateFlow(false)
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
            val title = if (isOddMilestone) {
                "🏆 ${exam.milestones[slots]} Unlocked!"
            } else {
                "✅ Slot $slots/9 Done • Next Milestone: 90${slots + 1}"
            }
            val body = if (isOddMilestone) {
                exam.getNotificationText(slots, lang)
            } else {
                "15-20 min Ultradian Recovery Break le lo. Next slot par Odd Milestone unlock hoga!"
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
                val goal = intent.getStringExtra("goal") ?: "Deep Study Slot"
                currentGoal.value = goal
                isBreakMode.value = false
                startCountdown(90 * 60L, "Studying: $goal")
            }
            ACTION_START_BREAK -> {
                isBreakMode.value = true
                startCountdown(20 * 60L, "Ultradian Recovery Break (Hydrate & Walk)")
            }
            ACTION_DEMO_COMPLETE -> {
                timer?.cancel()
                isRunning.value = false
                if (!isBreakMode.value) {
                    awaitingRecallDialog.value = true
                }
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            ACTION_STOP -> {
                timer?.cancel()
                isRunning.value = false
                isBreakMode.value = false
                remainingSeconds.value = 90 * 60L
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
                if (sec % 15L == 0L) {
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(101, buildOngoingNotification(label, sec))
                }
            }

            override fun onFinish() {
                isRunning.value = false
                if (!isBreakMode.value) {
                    awaitingRecallDialog.value = true
                } else {
                    isBreakMode.value = false
                    remainingSeconds.value = 90 * 60L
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

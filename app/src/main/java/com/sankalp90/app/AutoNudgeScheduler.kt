package com.sankalp90.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.LocalTime

class AutoNudgeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        AutoNudgeScheduler.scheduleNextAutoCheck(context)
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) return

        // Quiet Night Guard: 11:30 PM to 6:30 AM -> Let the aspirant sleep peacefully
        val now = LocalTime.now()
        val hr = now.hour
        val min = now.minute
        val isQuietHours = (hr == 23 && min >= 30) || hr in 0..5 || (hr == 6 && min < 30)
        if (isQuietHours) return

        // Never disturb during an active running 90m slot or 20m break
        if (TimerForegroundService.isRunning.value || TimerForegroundService.isBreakMode.value) return

        val storage = Storage(context).also { it.bindContext(context) }
        val exam = storage.selectedExam

        // 1. Forgotten Paused Slot -> Witty Pause Nudge
        if (TimerForegroundService.isPaused.value) {
            SmartNudgeEngine.fireSmartNudge(
                context = context,
                trigger = NudgeTrigger.LONG_PAUSE,
                storage = storage,
                activeChapter = TimerForegroundService.currentChapterName.value,
                activeSubject = TimerForegroundService.currentSubject.value,
                minsLeftInSlot = (TimerForegroundService.remainingSeconds.value / 60L).coerceAtLeast(1L),
                forceImmediate = true
            )
            return
        }

        val todaySlots = storage.getTodaySlots()
        val dailyGoal = storage.dailySlotGoal
        val streak = storage.getCurrentStreak()
        val pendingQueue = DailyMissionManager.getTodayQueue(context, exam).filter { !it.completed }
        val chapters = storage.getChapters(exam)
        val lastAudit = storage.getRecentAuditReports().firstOrNull()

        val hasStageGap = chapters.any {
            (it.theoryDone && (!it.practiceDone || !it.pyqDone)) ||
                ((it.practiceDone || it.pyqDone) && (!it.rev1Done || !it.rev2Done))
        }

        // 2. SMART 3-MOOD DECISION ENGINE (Badhai vs Motivation vs Taana!)
        val chosenTrigger = when {
            // BADHAI (Victory Praise): Hit Daily Goal OR finished high-purity (>=85%) slot today OR 3+ slots done!
            todaySlots >= dailyGoal ||
                (todaySlots >= 2 && (lastAudit?.seriousnessScore ?: 0) >= 85) -> {
                NudgeTrigger.VICTORY_PRAISE
            }

            // MOTIVATION (Morning Fuel / Mid-Journey Push): Morning window (6:30-10:30 AM) OR already started 1 slot & building momentum
            hr in 6..10 || (todaySlots == 1 && streak >= 1 && hr < 16) -> {
                NudgeTrigger.PURE_MOTIVATION
            }

            // TAANA 1: Planned Today's Queue themselves, afternoon/evening arrived & still pending!
            pendingQueue.isNotEmpty() -> {
                NudgeTrigger.DAILY_TARGET_IDLE
            }

            // TAANA 2: Theory ticked, but Practice/PYQ/Revision left hanging!
            hasStageGap -> {
                NudgeTrigger.STAGE_GAP_PENDING
            }

            // Fallback balanced alternation between Motivation & Target Nudge
            hr % 2 == 0 -> NudgeTrigger.PURE_MOTIVATION
            else -> NudgeTrigger.DAILY_TARGET_IDLE
        }

        SmartNudgeEngine.fireSmartNudge(
            context = context,
            trigger = chosenTrigger,
            storage = storage,
            forceImmediate = true
        )
    }
}

object AutoNudgeScheduler {

    private const val REQ_AUTO_NUDGE = 9095
    private const val INTERVAL_MS = 120 * 60 * 1000L // Every 2 hours during waking study window

    fun ensureScheduled(context: Context) {
        scheduleNextAutoCheck(context)
    }

    fun scheduleNextAutoCheck(context: Context, customDelayMs: Long = INTERVAL_MS) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            appCtx,
            REQ_AUTO_NUDGE,
            Intent(appCtx, AutoNudgeReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = System.currentTimeMillis() + customDelayMs
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
    }
}

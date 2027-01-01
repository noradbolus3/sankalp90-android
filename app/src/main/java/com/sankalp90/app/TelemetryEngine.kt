package com.sankalp90.app

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

object TelemetryEngine {

    private val clockFormatter = DateTimeFormatter.ofPattern("hh:mm:ss a")
    val stealthClockFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("hh:mm a")

    private var slotActive = false
    private var slotStartEpochMs = 0L
    private var slotStartClockStr = ""

    private var activePauseStartEpochMs = 0L
    private var activePauseStartClockStr = ""
    private var accumulatedPauseSec = 0L
    private var pauseCount = 0

    private var activeBgStartEpochMs = 0L
    private var activeBgStartClockStr = ""
    private var accumulatedOtherAppSec = 0L
    private var focusLostCount = 0

    private val events = mutableListOf<FocusInterruptionEvent>()
    private val distractingAppTotalsSec = mutableMapOf<String, Long>()

    fun currentStealthTime(): String = LocalTime.now().format(stealthClockFormatter)

    fun onSlotStarted() {
        slotActive = true
        slotStartEpochMs = System.currentTimeMillis()
        slotStartClockStr = LocalTime.now().format(clockFormatter)
        activePauseStartEpochMs = 0L
        accumulatedPauseSec = 0L
        pauseCount = 0
        activeBgStartEpochMs = 0L
        accumulatedOtherAppSec = 0L
        focusLostCount = 0
        events.clear()
        distractingAppTotalsSec.clear()
    }

    fun onSlotPaused() {
        if (!slotActive || activePauseStartEpochMs > 0L) return
        pauseCount++
        activePauseStartEpochMs = System.currentTimeMillis()
        activePauseStartClockStr = LocalTime.now().format(clockFormatter)
    }

    fun onSlotResumed() {
        if (!slotActive || activePauseStartEpochMs == 0L) return
        val endClock = LocalTime.now().format(clockFormatter)
        val durSec = ((System.currentTimeMillis() - activePauseStartEpochMs) / 1000L).coerceAtLeast(1L)
        accumulatedPauseSec += durSec
        events.add(
            FocusInterruptionEvent(
                type = "PAUSE",
                startClock = activePauseStartClockStr,
                endClock = endClock,
                durationSec = durSec,
                detail = "Paused timer for ${formatDuration(durSec)}"
            )
        )
        activePauseStartEpochMs = 0L
    }

    fun onUserLeftApp() {
        if (!slotActive || activeBgStartEpochMs > 0L) return
        activeBgStartEpochMs = System.currentTimeMillis()
        activeBgStartClockStr = LocalTime.now().format(clockFormatter)
    }

    fun onUserReturnedToApp(context: Context) {
        if (!slotActive || activeBgStartEpochMs == 0L) return
        val nowMs = System.currentTimeMillis()
        val awaySec = (nowMs - activeBgStartEpochMs) / 1000L

        // Ignore <3 sec accidental notification shade pull
        if (awaySec >= 4L) {
            focusLostCount++
            accumulatedOtherAppSec += awaySec
            val endClock = LocalTime.now().format(clockFormatter)
            val detectedApps = queryForegroundAppsUsed(context, activeBgStartEpochMs, nowMs)
            val detailStr = if (detectedApps.isNotEmpty()) {
                "Used: $detectedApps (${formatDuration(awaySec)})"
            } else {
                "Outside Sankalp90 for ${formatDuration(awaySec)}"
            }
            events.add(
                FocusInterruptionEvent(
                    type = "APP_SWITCH",
                    startClock = activeBgStartClockStr,
                    endClock = endClock,
                    durationSec = awaySec,
                    detail = detailStr
                )
            )
        }
        activeBgStartEpochMs = 0L
    }

    fun finalizeSlotAudit(
        slotNumber: Int,
        subject: String,
        chapterName: String,
        stageLabel: String,
        pureStudySec: Long,
        qAttempted: Int,
        qCorrect: Int,
        avgQSec: Int,
        starredCount: Int,
        doubtCount: Int,
        recallNote: String
    ): SessionAuditReport {
        if (activePauseStartEpochMs > 0L) onSlotResumed()
        val endMs = System.currentTimeMillis()
        val endClockStr = LocalTime.now().format(clockFormatter)
        val totalWallSec = ((endMs - slotStartEpochMs) / 1000L).coerceAtLeast(pureStudySec)

        // Seriousness calculation penalizes pauses & heavily penalizes switching to other apps
        val effectiveDenominator = (totalWallSec + (accumulatedOtherAppSec * 1.5).toLong() + (focusLostCount * 45L))
            .coerceAtLeast(1L)
        val rawPurity = ((pureStudySec * 100L) / effectiveDenominator).toInt().coerceIn(15, 100)

        val verdict = when {
            rawPurity >= 93 && pauseCount == 0 && focusLostCount == 0 ->
                "SNIPER TOPPER FOCUS (Zero Leaks • Exam-Hall Stamina)"
            rawPurity >= 84 ->
                "SERIOUS ASPIRANT (High Discipline • Minor Drift)"
            rawPurity >= 68 ->
                "MODERATE / DISTRACTED (Time Leakage Hurting Rank!)"
            else ->
                "UNFILTERED WARNING: Fake Study Alert! Too many pauses/app switches."
        }

        val topAppsSummary = if (distractingAppTotalsSec.isEmpty()) {
            if (accumulatedOtherAppSec > 0) "External Screen (${formatDuration(accumulatedOtherAppSec)})" else "None (100% Clean)"
        } else {
            distractingAppTotalsSec.entries
                .sortedByDescending { it.value }
                .take(3)
                .joinToString(", ") { "${it.key} (${formatDuration(it.value)})" }
        }

        slotActive = false

        return SessionAuditReport(
            id = UUID.randomUUID().toString(),
            date = LocalDate.now().toString(),
            slotNumber = slotNumber,
            subject = subject,
            chapterName = chapterName,
            stageLabel = stageLabel,
            startWallClock = slotStartClockStr.ifBlank { endClockStr },
            endWallClock = endClockStr,
            pureStudySec = pureStudySec,
            totalElapsedWallSec = totalWallSec,
            pauseCount = pauseCount,
            totalPauseSec = accumulatedPauseSec,
            focusLostCount = focusLostCount,
            otherAppSec = accumulatedOtherAppSec,
            topDistractingApps = topAppsSummary,
            seriousnessScore = rawPurity,
            seriousnessVerdict = verdict,
            questionsAttempted = qAttempted,
            questionsCorrect = qCorrect,
            avgQuestionSec = avgQSec,
            starredCount = starredCount,
            doubtCount = doubtCount,
            recallNote = recallNote,
            events = events.toList()
        )
    }

    fun hasUsageAccessPermission(context: Context): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val mode = appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    private fun queryForegroundAppsUsed(context: Context, startMs: Long, endMs: Long): String {
        if (!hasUsageAccessPermission(context)) return ""
        return try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val usageEvents = usm.queryEvents(startMs - 1000L, endMs + 1000L)
            val event = UsageEvents.Event()
            val pm = context.packageManager
            val names = linkedSetOf<String>()

            while (usageEvents.hasNextEvent()) {
                usageEvents.getNextEvent(event)
                if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED &&
                    event.packageName != context.packageName &&
                    !event.packageName.contains("launcher", ignoreCase = true) &&
                    !event.packageName.contains("systemui", ignoreCase = true)
                ) {
                    val label = try {
                        val appInfo = pm.getApplicationInfo(event.packageName, 0)
                        pm.getApplicationLabel(appInfo).toString()
                    } catch (_: Exception) {
                        event.packageName.substringAfterLast('.')
                    }
                    names.add(label)
                    val estSec = ((endMs - startMs) / 1000L).coerceAtLeast(1L)
                    distractingAppTotalsSec[label] = (distractingAppTotalsSec[label] ?: 0L) + estSec
                }
            }
            names.take(2).joinToString(" + ")
        } catch (_: Exception) {
            ""
        }
    }

    fun formatDuration(sec: Long): String {
        val m = sec / 60
        val s = sec % 60
        return if (m > 0) "${m}m ${s}s" else "${s}s"
    }
}

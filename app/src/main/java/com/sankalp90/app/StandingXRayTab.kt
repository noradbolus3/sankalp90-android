package com.sankalp90.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@Composable
fun StandingAndXRayTab(
    exam: ExamType,
    storage: Storage,
    todaySlots: Int,
    daysLeft: Long,
    chapters: List<ChapterProgress>,
    audits: List<SessionAuditReport>,
    onInspectAudit: (SessionAuditReport) -> Unit
) {
    val last7 = remember(todaySlots) { storage.getSlotsInLastDays(7) }
    val last30 = remember(todaySlots) { storage.getSlotsInLastDays(30) }

    val prediction = remember(exam, daysLeft, chapters, todaySlots, audits) {
        RankPredictorEngine.evaluate(
            exam = exam,
            daysRemaining = daysLeft,
            chapters = chapters,
            todaySlots = todaySlots,
            last7DaysSlots = last7,
            last30DaysSlots = last30,
            recentAudits = audits
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(ProTheme.CardSurface)
                .border(1.dp, exam.accentColor.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SELECTION & AIR PREDICTOR",
                    color = exam.accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ProTheme.CardElevated)
                        .border(1.dp, exam.accentColor.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${prediction.readinessScore} / 1000",
                        color = ProTheme.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Text(
                text = prediction.projectedAirBand,
                color = ProTheme.TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
            Text(
                text = "Target: ${prediction.projectedCollegeOrPost}",
                color = ProTheme.SuccessGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${prediction.currentStandingPosition} • ${prediction.dailyRankDeltaText}",
                color = ProTheme.TextSecondary,
                fontSize = 12.sp
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ProTheme.CardElevated)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StandingBarRow("TODAY'S EXECUTION", prediction.dailyStandingScore, exam.accentColor)
                StandingBarRow("WEEKLY CONSISTENCY (7D)", prediction.weeklyStandingScore, ProTheme.SuccessGreen)
                StandingBarRow("MONTHLY SELECTION INDEX", prediction.monthlyStandingScore, ProTheme.WarningAmber)
            }

            Text(
                text = "ETA: ${prediction.syllabusCompletionEta}",
                color = ProTheme.TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Required Pace: ${prediction.requiredDailySlots}",
                color = exam.accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Clean Big-Tech Coach Insight Card (No "UNFILTERED" title!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ProTheme.CardSurface)
                .border(1.dp, exam.accentColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "PERFORMANCE & COACH INSIGHT",
                color = exam.accentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.8.sp
            )
            Text(text = prediction.unfilteredCoachDiagnosis, color = ProTheme.TextPrimary, fontSize = 13.sp)
            Text(
                text = "Next Step: ${prediction.todayActionMission}",
                color = ProTheme.SuccessGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(ProTheme.CardSurface)
                .border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("28-Day Odd-90 Matrix", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            for (week in 3 downTo 0) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (dayOffset in 6 downTo 0) {
                        val daysAgo = week * 7 + dayOffset
                        val d = LocalDate.now().minusDays(daysAgo.toLong())
                        val s = if (daysAgo == 0) todaySlots else storage.getSlotsForDate(d)
                        val oddCode = if (s % 2 == 0 && s > 0) s - 1 else s
                        val bg = when {
                            s >= 7 -> exam.accentColor
                            s >= 3 -> exam.accentColor.copy(alpha = 0.6f)
                            s >= 1 -> exam.accentColor.copy(alpha = 0.25f)
                            else -> ProTheme.CardElevated
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(bg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (s > 0) "90$oddCode" else "${d.dayOfMonth}",
                                color = if (s >= 3) Color.Black else ProTheme.TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(ProTheme.CardSurface)
                .border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Session Telemetry Receipts (Tap to Open)", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)

            if (audits.isEmpty()) {
                Text(
text = "Complete your first 90-minute slot to view your session performance receipt.",
color = ProTheme.TextMuted,
fontSize = 12.sp
)
} else {
audits.take(15).forEach { rep ->
Column(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(12.dp))
.background(ProTheme.CardElevated)
.clickable { onInspectAudit(rep) }
.padding(12.dp),
verticalArrangement = Arrangement.spacedBy(4.dp)
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = "Slot #${rep.slotNumber} • ${rep.stageLabel} • ${rep.seriousnessScore}% Focus",
color = if (rep.seriousnessScore >= 80) ProTheme.SuccessGreen else ProTheme.WarningAmber,
fontWeight = FontWeight.ExtraBold,
fontSize = 12.sp,
modifier = Modifier.weight(1f).padding(end = 6.dp),
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
Text(
text = "${rep.startWallClock} - ${rep.endWallClock}",
color = ProTheme.TextMuted,
fontSize = 10.sp,
maxLines = 1,
softWrap = false
)
}
Text(
text = "${rep.subject} — ${rep.chapterName.replace(Regex("^\\d+\\.\\s*"), "")}",
color = ProTheme.TextPrimary,
fontWeight = FontWeight.Bold,
fontSize = 13.sp,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
Text(
text = "Wall: ${TelemetryEngine.formatDuration(rep.totalElapsedWallSec)} • Pauses: ${rep.pauseCount} • App Drift: ${rep.focusLostCount}",
color = ProTheme.TextSecondary,
fontSize = 11.sp
)
}
}
}
}
}
}
@Composable
fun StandingBarRow(label: String, score: Int, barColor: Color) {
Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
Text(label, color = ProTheme.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
Text("$score / 1000", color = ProTheme.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, softWrap = false)
}
LinearProgressIndicator(
progress = { (score / 1000f).coerceIn(0.05f, 1f) },
color = barColor,
trackColor = ProTheme.CardSurface,
modifier = Modifier
.fillMaxWidth()
.height(6.dp)
.clip(RoundedCornerShape(3.dp))
)
}
}
// Sanitizes legacy saved verdicts & system noise so even old history cards look clean & Big-Tech!
private fun cleanLegacyVerdict(score: Int, rawVerdict: String): String {
if (rawVerdict.contains("UNFILTERED", ignoreCase = true) || rawVerdict.contains("Fake", ignoreCase = true)) {
return when {
score >= 92 -> "LOCKED-IN SNIPER"
score >= 80 -> "STEADY GRINDER"
score >= 60 -> "DOPAMINE DRIFTER"
else -> "HIGH DRIFT SESSION • Heavy Pause Leak"
}
}
return rawVerdict
}
private fun cleanLegacyAppsText(rawApps: String): String {
val cleaned = rawApps
.split(",")
.map { it.trim() }
.filterNot { it.contains("Permission controller", ignoreCase = true) }
.map { item -> item.replaceFirstChar { ch -> ch.uppercase() } }
return if (cleaned.isEmpty()) "None Detected" else cleaned.joinToString(", ")
}
@Composable
fun UnfilteredXRayReportDialog(
report: SessionAuditReport,
accentColor: Color,
onDismiss: () -> Unit
) {
val isBreakCurrentlyRunning by TimerForegroundService.isBreakMode.collectAsState()
val leakedSec = (report.totalElapsedWallSec - report.pureStudySec).coerceAtLeast(0L)
val oddRankCode = if (report.slotNumber % 2 == 1) "RANK 90${report.slotNumber}" else "SLOT #${report.slotNumber}"
val cleanChap = report.chapterName.replace(Regex("^\\d+\\.\\s*"), "")
val displayVerdict = cleanLegacyVerdict(report.seriousnessScore, report.seriousnessVerdict)
val displayApps = cleanLegacyAppsText(report.topDistractingApps)
val scoreColor = when {
report.seriousnessScore >= 85 -> ProTheme.SuccessGreen
report.seriousnessScore >= 65 -> ProTheme.WarningAmber
else -> ProTheme.DangerRed
}
AlertDialog(
onDismissRequest = onDismiss,
containerColor = ProTheme.CardSurface,
title = {
Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = "${report.subject.uppercase()} • $oddRankCode",
color = accentColor,
fontSize = 10.sp,
fontWeight = FontWeight.Black,
letterSpacing = 0.8.sp,
maxLines = 1,
overflow = TextOverflow.Ellipsis,
modifier = Modifier.weight(1f).padding(end = 6.dp)
)
Box(
modifier = Modifier
.clip(RoundedCornerShape(6.dp))
.background(accentColor.copy(alpha = 0.18f))
.padding(horizontal = 8.dp, vertical = 2.dp)
) {
Text(
text = report.stageLabel.uppercase(),
color = accentColor,
fontSize = 10.sp,
fontWeight = FontWeight.Black,
softWrap = false
)
}
}
Text(
text = cleanChap,
color = ProTheme.TextPrimary,
fontSize = 16.sp,
fontWeight = FontWeight.ExtraBold,
maxLines = 2,
overflow = TextOverflow.Ellipsis
)
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(12.dp))
.background(ProTheme.CardElevated)
.border(1.dp, scoreColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
.padding(horizontal = 12.dp, vertical = 9.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
Text(
text = displayVerdict,
color = ProTheme.TextPrimary,
fontSize = 12.sp,
fontWeight = FontWeight.Black
)
Text(
text = "${report.startWallClock} → ${report.endWallClock} • ${report.date}",
color = ProTheme.TextMuted,
fontSize = 10.sp,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
}
Text(
text = "${report.seriousnessScore}%",
color = scoreColor,
fontSize = 24.sp,
fontWeight = FontWeight.Black,
softWrap = false
)
}
}
},
text = {
Column(
modifier = Modifier
.heightIn(max = 350.dp)
.verticalScroll(rememberScrollState()),
verticalArrangement = Arrangement.spacedBy(10.dp)
) {
Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
BentoStatTile(
label = "REAL WALL TIME",
value = TelemetryEngine.formatDuration(report.totalElapsedWallSec),
sub = "Target: 90m Pure",
valueColor = ProTheme.TextPrimary,
modifier = Modifier.weight(1f)
)
BentoStatTile(
label = "TIME LEAKED",
value = TelemetryEngine.formatDuration(leakedSec),
sub = "${report.pauseCount} Pause(s)",
valueColor = if (leakedSec > 300) ProTheme.DangerRed else ProTheme.SuccessGreen,
modifier = Modifier.weight(1f)
)
}
Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
BentoStatTile(
label = "ACTIVE APP DRIFT",
value = "${report.focusLostCount}x",
sub = TelemetryEngine.formatDuration(report.otherAppSec),
valueColor = if (report.focusLostCount > 0) ProTheme.WarningAmber else ProTheme.SuccessGreen,
modifier = Modifier.weight(1f)
)
val qVal = if (report.questionsAttempted > 0) {
"${report.questionsCorrect}/${report.questionsAttempted}"
} else {
"Completed"
}
val qSub = if (report.questionsAttempted > 0) {
"Avg ${report.avgQuestionSec}s/Q • ${report.starredCount}★"
} else {
"${report.stageLabel} Block"
}
BentoStatTile(
label = "OUTPUT METRIC",
value = qVal,
sub = qSub,
valueColor = accentColor,
modifier = Modifier.weight(1f)
)
}
Box(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(10.dp))
.background(ProTheme.CardElevated)
.padding(horizontal = 12.dp, vertical = 8.dp)
) {
Text(
text = "External Apps: $displayApps",
color = if (report.focusLostCount == 0) ProTheme.SuccessGreen else ProTheme.WarningAmber,
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
if (report.events.isNotEmpty()) {
Text(
text = "CHRONOLOGICAL TELEMETRY LOG",
color = ProTheme.TextMuted,
fontSize = 10.sp,
fontWeight = FontWeight.Black,
letterSpacing = 0.8.sp
)
report.events.forEach { ev ->
val (tagText, tagCol) = when (ev.type) {
"PAUSE" -> "PAUSE" to ProTheme.WarningAmber
"DURING_PAUSE" -> "BREAK APP" to ProTheme.TextSecondary
else -> "APP DRIFT" to ProTheme.DangerRed
}
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(9.dp))
.background(ProTheme.CardElevated)
.padding(horizontal = 10.dp, vertical = 8.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Box(
modifier = Modifier
.clip(RoundedCornerShape(5.dp))
.background(tagCol.copy(alpha = 0.18f))
.padding(horizontal = 6.dp, vertical = 3.dp)
) {
Text(tagText, color = tagCol, fontSize = 9.sp, fontWeight = FontWeight.Black, softWrap = false)
}
Column(modifier = Modifier.weight(1f)) {
Text(
text = ev.detail.replace("Permission controller + ", "").replace("+ Permission controller", ""),
color = ProTheme.TextPrimary,
fontSize = 11.sp,
fontWeight = FontWeight.SemiBold
)
Text(
text = "${ev.startClock} → ${ev.endClock}",
color = ProTheme.TextMuted,
fontSize = 10.sp
)
}
}
}
}
}
},
confirmButton = {
Button(
onClick = onDismiss,
colors = ButtonDefaults.buttonColors(containerColor = accentColor),
shape = RoundedCornerShape(12.dp),
modifier = Modifier.fillMaxWidth().height(46.dp)
) {
Text(
text = if (isBreakCurrentlyRunning) "Continue Break (20m Active)" else "Close Receipt",
color = Color.Black,
fontWeight = FontWeight.ExtraBold,
fontSize = 14.sp,
textAlign = TextAlign.Center,
maxLines = 1,
softWrap = false
)
}
}
)
}
@Composable
fun BentoStatTile(
label: String,
value: String,
sub: String,
valueColor: Color,
modifier: Modifier = Modifier
) {
Column(
modifier = modifier
.clip(RoundedCornerShape(12.dp))
.background(ProTheme.CardElevated)
.padding(10.dp),
verticalArrangement = Arrangement.spacedBy(2.dp)
) {
Text(label, color = ProTheme.TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
Text(value, color = valueColor, fontSize = 16.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false)
Text(sub, color = ProTheme.TextSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
}
}

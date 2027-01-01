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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
            // FIXED: Left label gets weight(1f) & score badge has softWrap=false so 253/1000 NEVER splits!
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

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ProTheme.CardSurface)
                .border(1.dp, ProTheme.WarningAmber.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "UNFILTERED REALITY DIAGNOSIS",
                color = ProTheme.WarningAmber,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black
            )
            Text(text = prediction.unfilteredCoachDiagnosis, color = ProTheme.TextPrimary, fontSize = 13.sp)
            Text(
                text = "Today's Mission: ${prediction.todayActionMission}",
                color = exam.accentColor,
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
            Text("Slot X-Ray Telemetry Reports (Tap to Open)", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)

            if (audits.isEmpty()) {
                Text(
                    text = "Complete your first 90-minute slot to inspect wall-clock leakage, pause timestamps, app switches, and seriousness score.",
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
text = "Slot #${rep.slotNumber} • ${rep.stageLabel} • ${rep.seriousnessScore}% Pure",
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
Text(text = "${rep.subject}: ${rep.chapterName}", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
Text(
text = "Real Wall Time: ${TelemetryEngine.formatDuration(rep.totalElapsedWallSec)} • Pauses: ${rep.pauseCount} • Switches: ${rep.focusLostCount}",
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
@Composable
fun UnfilteredXRayReportDialog(
report: SessionAuditReport,
accentColor: Color,
onDismiss: () -> Unit
) {
val leakedSec = (report.totalElapsedWallSec - report.pureStudySec).coerceAtLeast(0L)
AlertDialog(
onDismissRequest = onDismiss,
containerColor = ProTheme.CardSurface,
title = {
Column {
Text("UNFILTERED FOCUS X-RAY", color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.Black)
Text(
text = "Seriousness: ${report.seriousnessScore}%",
color = if (report.seriousnessScore >= 82) ProTheme.SuccessGreen else ProTheme.WarningAmber,
fontSize = 22.sp,
fontWeight = FontWeight.Black
)
}
},
text = {
Column(
modifier = Modifier.verticalScroll(rememberScrollState()),
verticalArrangement = Arrangement.spacedBy(8.dp)
) {
Text(report.seriousnessVerdict, color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
Column(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(12.dp))
.background(ProTheme.CardElevated)
.padding(12.dp),
verticalArrangement = Arrangement.spacedBy(4.dp)
) {
Text("Clock: ${report.startWallClock} - ${report.endWallClock}", color = ProTheme.TextSecondary, fontSize = 12.sp)
Text("90m Finished In: ${TelemetryEngine.formatDuration(report.totalElapsedWallSec)}", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
Text("Leaked Time: ${TelemetryEngine.formatDuration(leakedSec)}", color = if (leakedSec > 300) ProTheme.DangerRed else ProTheme.SuccessGreen, fontSize = 12.sp)
Text("Pauses: ${report.pauseCount} (${TelemetryEngine.formatDuration(report.totalPauseSec)})", color = ProTheme.TextSecondary, fontSize = 12.sp)
Text("App Switches: ${report.focusLostCount} (${TelemetryEngine.formatDuration(report.otherAppSec)})", color = ProTheme.TextSecondary, fontSize = 12.sp)
Text("External Apps: ${report.topDistractingApps}", color = ProTheme.WarningAmber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
}
if (report.questionsAttempted > 0) {
Column(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(12.dp))
.background(ProTheme.CardElevated)
.padding(12.dp),
verticalArrangement = Arrangement.spacedBy(3.dp)
) {
Text(
text = "Questions: ${report.questionsCorrect}/${report.questionsAttempted} Correct • Avg ${report.avgQuestionSec}s/Q",
color = accentColor,
fontWeight = FontWeight.Bold,
fontSize = 12.sp
)
Text(
text = "Vault: ${report.starredCount} Starred • ${report.doubtCount} Doubts",
color = ProTheme.TextSecondary,
fontSize = 11.sp
)
}
}
if (report.events.isNotEmpty()) {
Text("Pause & App-Switch Timeline:", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
report.events.forEach { ev ->
Text("• ${ev.startClock} - ${ev.endClock}: ${ev.detail}", color = ProTheme.TextSecondary, fontSize = 11.sp)
}
}
}
},
confirmButton = {
Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = accentColor)) {
Text("Got It • Start Recovery", color = Color.Black, fontWeight = FontWeight.ExtraBold)
}
}
)
}

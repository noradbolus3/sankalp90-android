package com.sankalp90.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

// ============================================================================
// TAB 2: BOOK 1-5★ STARRED & DOUBT REVISION VAULT + ODD-90 RANKS
// ============================================================================
@Composable
fun VaultAndRanksTab(
    exam: ExamType,
    todaySlots: Int,
    dailyGoalSlots: Int,
    vaultItems: List<BookQuestionVaultItem>,
    onToggleResolved: (String) -> Unit
) {
    var subView by remember { mutableIntStateOf(0) } // 0 = Star/Doubt Vault, 1 = Odd-90 Ranks
    var vaultFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Doubts/Wrong, 2 = 4-5★ Gold

    val filteredVault = remember(vaultItems, vaultFilter) {
        when (vaultFilter) {
            1 -> vaultItems.filter { (it.isDoubt || it.isWrong) && !it.resolved }
            2 -> vaultItems.filter { it.stars >= 4 }
            else -> vaultItems
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ProTheme.CardSurface)
                    .border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Book ★ & Doubt Vault" to 0, "Odd-90 Daily Ranks" to 1).forEach { (title, idx) ->
                    val active = subView == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (active) exam.accentColor else Color.Transparent)
                            .clickable { subView = idx }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            color = if (active) Color.Black else ProTheme.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (subView == 0) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val doubtsOpen = vaultItems.count { (it.isDoubt || it.isWrong) && !it.resolved }
                    val highStars = vaultItems.count { it.stars >= 4 }
                    listOf(
                        "All (${vaultItems.size})" to 0,
                        "Open Doubts ($doubtsOpen)" to 1,
                        "4★–5★ Gold ($highStars)" to 2
                    ).forEach { (label, idx) ->
                        val active = vaultFilter == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) ProTheme.CardElevated else ProTheme.CardSurface)
                                .border(
                                    1.dp,
                                    if (active) exam.accentColor else ProTheme.SubtleBorder,
                                    RoundedCornerShape(9.dp)
                                )
                                .clickable { vaultFilter = idx }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) exam.accentColor else ProTheme.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (filteredVault.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ProTheme.CardSurface)
                            .border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(16.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No Book Questions Saved Here Yet",
                            color = ProTheme.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Start a Practice or PYQ slot (e.g. Ex-1 Q.13 to Q.56). Any question you mark 1–5★, Doubt, Wrong, or Overtime appears here for exam-week revision!",
                            color = ProTheme.TextMuted,
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                items(filteredVault, key = { it.id }) { q ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ProTheme.CardSurface)
                            .border(
                                1.dp,
                                when {
                                    q.resolved -> ProTheme.SuccessGreen.copy(alpha = 0.4f)
                                    q.isDoubt || q.isWrong -> ProTheme.DangerRed.copy(alpha = 0.5f)
                                    else -> exam.accentColor.copy(alpha = 0.4f)
                                },
                                RoundedCornerShape(14.dp)
                            )
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${q.sourceBookEx}  •  Q.${q.questionNumber}",
                                color = exam.accentColor,
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                textDecoration = if (q.resolved) TextDecoration.LineThrough else TextDecoration.None
                            )

                            val starText = if (q.stars > 0) "★".repeat(q.stars) else ""
                            val statusTag = buildString {
                                if (starText.isNotEmpty()) append("$starText ")
                                if (q.isDoubt) append("DOUBT ")
                                if (q.isWrong) append("WRONG ")
                                if (q.timeTakenSec > q.targetSec) append("SLOW")
                            }.trim()

                            Text(
                                text = statusTag,
                                color = if (q.isDoubt || q.isWrong) ProTheme.WarningAmber else ProTheme.TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Text(
                            text = "${q.subject} • ${q.chapterName}",
                            color = ProTheme.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = "Took ${q.timeTakenSec}s (Target ${q.targetSec}s) • ${q.date}",
color = ProTheme.TextMuted,
fontSize = 11.sp
)
Box(
modifier = Modifier
.clip(RoundedCornerShape(7.dp))
.background(if (q.resolved) ProTheme.SuccessGreen.copy(alpha = 0.2f) else ProTheme.CardElevated)
.clickable { onToggleResolved(q.id) }
.padding(horizontal = 10.dp, vertical = 4.dp)
) {
Text(
text = if (q.resolved) "✓ Mastered" else "Mark Cleared",
color = if (q.resolved) ProTheme.SuccessGreen else ProTheme.TextSecondary,
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
}
}
}
}
} else {
item {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(5.dp)
) {
for (s in 1..9) {
val done = todaySlots >= s
val isOdd = s % 2 == 1
Box(
modifier = Modifier
.weight(1f)
.height(32.dp)
.clip(RoundedCornerShape(8.dp))
.background(
when {
done && isOdd -> exam.accentColor
done -> exam.accentColor.copy(alpha = 0.35f)
else -> ProTheme.CardSurface
}
)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(8.dp)),
contentAlignment = Alignment.Center
) {
Text(
text = if (isOdd) "90$s" else "$s",
color = if (done && isOdd) Color.Black else ProTheme.TextSecondary,
fontSize = 10.sp,
fontWeight = FontWeight.ExtraBold
)
}
}
}
}
items(listOf(1, 3, 5, 7, 9)) { req ->
val unlocked = todaySlots >= req
val info = exam.milestones[req] ?: ("90$req" to "${req * 1.5}h")
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(16.dp))
.background(ProTheme.CardSurface)
.border(
1.dp,
if (unlocked) exam.accentColor else ProTheme.SubtleBorder,
RoundedCornerShape(16.dp)
)
.padding(16.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
Text(
text = if (dailyGoalSlots == req) "${info.first}  •  DAILY GOAL" else info.first,
color = if (unlocked) exam.accentColor else ProTheme.TextPrimary,
fontWeight = FontWeight.ExtraBold,
fontSize = 14.sp
)
Text(
text = "${info.second} ($req × 90m Pure Slots)",
color = ProTheme.TextSecondary,
fontSize = 12.sp
)
}
Text(
text = if (unlocked) "EARNED" else "${req * 1.5}h",
color = if (unlocked) ProTheme.SuccessGreen else ProTheme.TextMuted,
fontWeight = FontWeight.Black,
fontSize = 12.sp
)
}
}
}
}
}
// ============================================================================
// TAB 3: STANDING, AIR & GOVT COLLEGE/POST PREDICTOR + UNFILTERED X-RAY LOGS
// ============================================================================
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
.padding(horizontal = 18.dp, vertical = 12.dp),
verticalArrangement = Arrangement.spacedBy(14.dp)
) {
// Hero Rank & Govt College / Post Predictor Card
Column(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(20.dp))
.background(ProTheme.CardSurface)
.border(1.dp, exam.accentColor.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
.padding(18.dp),
verticalArrangement = Arrangement.spacedBy(10.dp)
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = "LIVE SELECTION & AIR PREDICTOR",
color = exam.accentColor,
fontSize = 11.sp,
fontWeight = FontWeight.Black,
letterSpacing = 1.sp
)
Text(
text = "${prediction.readinessScore}/1000",
color = ProTheme.TextPrimary,
fontSize = 15.sp,
fontWeight = FontWeight.Black
)
}
Text(
text = prediction.projectedAirBand,
color = ProTheme.TextPrimary,
fontSize = 26.sp,
fontWeight = FontWeight.Black
)
Text(
text = "Projected Target: ${prediction.projectedCollegeOrPost}",
color = ProTheme.SuccessGreen,
fontSize = 13.sp,
fontWeight = FontWeight.Bold
)
Text(
text = "Standing: ${prediction.currentStandingPosition}  •  ${prediction.dailyRankDeltaText}",
color = ProTheme.TextSecondary,
fontSize = 12.sp
)
// Daily / Weekly / Monthly Trajectory Bars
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
text = "Required Pace for Govt Seat: ${prediction.requiredDailySlots}",
color = exam.accentColor,
fontSize = 12.sp,
fontWeight = FontWeight.Bold
)
}
// Unfiltered Coach Diagnosis Card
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
fontWeight = FontWeight.Black,
letterSpacing = 0.8.sp
)
Text(text = prediction.unfilteredCoachDiagnosis, color = ProTheme.TextPrimary, fontSize = 13.sp)
Text(
text = "Today's Mission: ${prediction.todayActionMission}",
color = exam.accentColor,
fontSize = 12.sp,
fontWeight = FontWeight.Bold
)
}
// 28-Day Odd-90 Matrix
Column(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(18.dp))
.background(ProTheme.CardSurface)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(18.dp))
.padding(16.dp),
verticalArrangement = Arrangement.spacedBy(10.dp)
) {
Text("28-Day Odd-90 Consistency", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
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
fontWeight = FontWeight.ExtraBold
)
}
}
}
}
}
// Unfiltered Slot X-Ray Audit History
Column(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(18.dp))
.background(ProTheme.CardSurface)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(18.dp))
.padding(16.dp),
verticalArrangement = Arrangement.spacedBy(10.dp)
) {
Text("Slot X-Ray Telemetry Reports (Tap to Inspect)", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
if (audits.isEmpty()) {
Text(
text = "Complete your first 90-minute slot to view exact wall-clock leakage, pause timestamps, app switches, and seriousness score.",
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
horizontalArrangement = Arrangement.SpaceBetween
) {
Text(
text = "Slot #${rep.slotNumber} • ${rep.stageLabel} • ${rep.seriousnessScore}% Pure",
color = if (rep.seriousnessScore >= 80) ProTheme.SuccessGreen else ProTheme.WarningAmber,
fontWeight = FontWeight.ExtraBold,
fontSize = 12.sp
)
Text(text = "${rep.startWallClock} → ${rep.endWallClock}", color = ProTheme.TextMuted, fontSize = 10.sp)
}
Text(text = "${rep.subject}: ${rep.chapterName}", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
Text(
text = "Real Wall Time: ${TelemetryEngine.formatDuration(rep.totalElapsedWallSec)} • Pauses: ${rep.pauseCount} • App Switches: ${rep.focusLostCount}",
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
Text(label, color = ProTheme.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
Text("$score / 1000", color = ProTheme.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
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
// ============================================================================
// POST-SLOT UNFILTERED X-RAY REPORT MODAL (SHOWS IMMEDIATELY AFTER SLOT ENDS!)
// ============================================================================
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
Text(
text = "UNFILTERED FOCUS X-RAY",
color = accentColor,
fontSize = 11.sp,
fontWeight = FontWeight.Black,
letterSpacing = 1.sp
)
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
Text("Window: ${report.startWallClock} → ${report.endWallClock}", color = ProTheme.TextSecondary, fontSize = 12.sp)
Text("90m Slot Finished In: ${TelemetryEngine.formatDuration(report.totalElapsedWallSec)}", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
Text("Leaked Wall Time: ${TelemetryEngine.formatDuration(leakedSec)}", color = if (leakedSec > 300) ProTheme.DangerRed else ProTheme.SuccessGreen, fontSize = 12.sp)
Text("Pauses Taken: ${report.pauseCount} (${TelemetryEngine.formatDuration(report.totalPauseSec)})", color = ProTheme.TextSecondary, fontSize = 12.sp)
Text("Focus Lost / App Switches: ${report.focusLostCount} (${TelemetryEngine.formatDuration(report.otherAppSec)})", color = ProTheme.TextSecondary, fontSize = 12.sp)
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
text = "Question Pacer: ${report.questionsCorrect}/${report.questionsAttempted} Correct • Avg ${report.avgQuestionSec}s/Q",
color = accentColor,
fontWeight = FontWeight.Bold,
fontSize = 12.sp
)
Text(
text = "Saved to Vault: ${report.starredCount} Starred ★ • ${report.doubtCount} Doubts",
color = ProTheme.TextSecondary,
fontSize = 11.sp
)
}
}
if (report.events.isNotEmpty()) {
Text("Exact Pause & Distraction Timeline:", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
report.events.forEach { ev ->
Text(
text = "• ${ev.startClock} → ${ev.endClock}: ${ev.detail}",
color = ProTheme.TextSecondary,
fontSize = 11.sp
)
}
}
}
},
confirmButton = {
Button(
onClick = onDismiss,
colors = ButtonDefaults.buttonColors(containerColor = accentColor)
) {
Text("Got It • Lock Recovery Break", color = Color.Black, fontWeight = FontWeight.ExtraBold)
}
}
)
}

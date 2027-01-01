package com.sankalp90.app

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

@Composable
fun FocusAndPacerTab(
    exam: ExamType,
    todaySlots: Int,
    dailyGoalSlots: Int,
    todayQueue: List<DailyMissionSlot>,
    backlogCount: Int,
    onOpenMissionPlanner: () -> Unit,
    onImportBacklog: () -> Unit,
    onDismissBacklog: () -> Unit,
    onLaunchQueuedSlot: (DailyMissionSlot) -> Unit,
    remainingSec: Long,
    totalSec: Long,
    stealthClock: String,
    isRunning: Boolean,
    isPaused: Boolean,
    isBreak: Boolean,
    subjects: List<String>,
    activeSubject: String,
    onSubjectChange: (String) -> Unit,
    selectedChapter: ChapterProgress?,
    onPickChapterClick: () -> Unit,
    selectedStage: ChapterStage,
    onStageChange: (ChapterStage) -> Unit,
    bookExInput: String,
    onBookExChange: (String) -> Unit,
    fromQInput: String,
    onFromQChange: (String) -> Unit,
    toQInput: String,
    onToQChange: (String) -> Unit,
    soundMode: SoundMode,
    onSoundChange: (SoundMode) -> Unit,
    onOpenFlipClock: () -> Unit,
    onRequestAbort: () -> Unit
) {
    val context = LocalContext.current
    val pacerActive by QuestionPacerEngine.isPacerActive.collectAsState()
    val currQ by QuestionPacerEngine.currentQuestionNo.collectAsState()
    val endQ by QuestionPacerEngine.endQuestionNo.collectAsState()
    val qSec by QuestionPacerEngine.currentQuestionElapsedSec.collectAsState()
    val qStars by QuestionPacerEngine.currentQuestionStars.collectAsState()
    val targetQSec by QuestionPacerEngine.targetSecPerQuestion.collectAsState()
    val doneAttempts by QuestionPacerEngine.completedAttempts.collectAsState()

    val benchmarkSec = exam.targetSecFor(activeSubject)
    val isTimerBusy = isRunning || isPaused || isBreak

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Student-Built Daily Target & Smart Slot Queue Card
        DailyMissionQueueCard(
            exam = exam,
            todayQueue = todayQueue,
            backlogCount = backlogCount,
            dailyGoalSlots = dailyGoalSlots,
            isTimerBusy = isTimerBusy,
            onOpenPlanner = onOpenMissionPlanner,
            onImportBacklog = onImportBacklog,
            onDismissBacklog = onDismissBacklog,
            onLaunchQueuedSlot = onLaunchQueuedSlot
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(ProTheme.CardSurface)
                .border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(22.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val nextSlotNum = (todaySlots + 1).coerceAtMost(9)
                Text(
                    text = if (isBreak) "20M RECOVERY" else "SLOT $nextSlotNum/9 • ${todaySlots * 1.5}h/${dailyGoalSlots * 1.5}h",
                    color = if (isBreak) ProTheme.SuccessGreen else ProTheme.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ProTheme.CardElevated)
                        .border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(8.dp))
                        .clickable { onOpenFlipClock() }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.Fullscreen, contentDescription = null, tint = exam.accentColor, modifier = Modifier.size(15.dp))
                    Text("3D Flip Clock", color = ProTheme.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, softWrap = false)
                }
            }

            Spacer(Modifier.height(12.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(186.dp)
                    .clip(CircleShape)
                    .clickable { onOpenFlipClock() }
                    .padding(6.dp)
            ) {
                val progress = if (totalSec > 0) remainingSec.toFloat() / totalSec.toFloat() else 1f
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = ProTheme.CardElevated,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = if (isBreak) ProTheme.SuccessGreen else exam.accentColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "%02d:%02d".format(remainingSec / 60, remainingSec % 60),
                        color = ProTheme.TextPrimary,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false
                    )
                    val activeRunStage = if (isRunning || isPaused) {
                        TimerForegroundService.currentStage.value.shortLabel.uppercase()
                    } else {
                        selectedStage.shortLabel.uppercase()
                    }
                    val modeStatus = if (isPaused) "PAUSED" else activeRunStage
                    Text(
                        text = "$stealthClock • $modeStatus",
                        color = exam.accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            if (!isTimerBusy) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    subjects.forEach { subj ->
                        val sel = subj == activeSubject
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) exam.accentColor.copy(alpha = 0.18f) else ProTheme.CardElevated)
                                .border(1.dp, if (sel) exam.accentColor else Color.Transparent, RoundedCornerShape(10.dp))
                                .clickable { onSubjectChange(subj) }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(subj, color = if (sel) exam.accentColor else ProTheme.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ProTheme.CardElevated)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(12.dp))
.clickable { onPickChapterClick() }
.padding(horizontal = 14.dp, vertical = 11.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
Text("TARGET CHAPTER", color = ProTheme.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
Text(
text = selectedChapter?.chapter ?: "Tap to choose chapter",
color = ProTheme.TextPrimary,
fontSize = 13.sp,
fontWeight = FontWeight.Bold,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
}
Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = exam.accentColor)
}
Spacer(Modifier.height(10.dp))
Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
ChapterStage.entries.forEach { st ->
val active = st == selectedStage
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(9.dp))
.background(if (active) exam.accentColor else ProTheme.CardElevated)
.clickable { onStageChange(st) }
.padding(vertical = 8.dp),
contentAlignment = Alignment.Center
) {
Text(
text = st.shortLabel,
color = if (active) Color.Black else ProTheme.TextSecondary,
fontSize = 11.sp,
fontWeight = FontWeight.ExtraBold,
maxLines = 1,
softWrap = false
)
}
}
}
if (selectedStage.isQuestionMode) {
Spacer(Modifier.height(10.dp))
Column(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(14.dp))
.background(ProTheme.CardElevated)
.border(1.dp, exam.accentColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
.padding(12.dp),
verticalArrangement = Arrangement.spacedBy(8.dp)
) {
Text(
text = "BOOK QUESTION PACER • Target: ${benchmarkSec}s/Q",
color = exam.accentColor,
fontSize = 11.sp,
fontWeight = FontWeight.ExtraBold
)
OutlinedTextField(
value = bookExInput,
onValueChange = onBookExChange,
placeholder = { Text("Book / Exercise (e.g. MTG Ex-1)") },
singleLine = true,
modifier = Modifier.fillMaxWidth()
)
Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
OutlinedTextField(
value = fromQInput,
onValueChange = onFromQChange,
label = { Text("From Q.No") },
keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
singleLine = true,
modifier = Modifier.weight(1f)
)
OutlinedTextField(
value = toQInput,
onValueChange = onToQChange,
label = { Text("To Q.No") },
keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
singleLine = true,
modifier = Modifier.weight(1f)
)
}
}
}
Spacer(Modifier.height(14.dp))
Button(
onClick = {
val chap = selectedChapter
if (chap == null) {
Toast.makeText(context, "Select a chapter first!", Toast.LENGTH_SHORT).show()
} else {
val fromQ = fromQInput.toIntOrNull() ?: 1
val toQ = toQInput.toIntOrNull() ?: 45
// Match queued slot automatically if student picked same chapter + stage
val matchingQueueSlot = todayQueue.firstOrNull {
!it.completed && it.chapterId == chap.id && it.stage == selectedStage
}
ContextCompat.startForegroundService(
context,
Intent(context, TimerForegroundService::class.java).apply {
action = TimerForegroundService.ACTION_START_STUDY
putExtra("subject", activeSubject)
putExtra("chapter_id", chap.id)
putExtra("chapter_name", chap.chapter)
putExtra("stage_index", selectedStage.index)
putExtra("mission_slot_id", matchingQueueSlot?.id)
putExtra("goal", "[${selectedStage.shortLabel}] ${chap.chapter}")
putExtra("enable_pacer", selectedStage.isQuestionMode)
putExtra("book_ex", bookExInput.trim())
putExtra("from_q", fromQ)
putExtra("to_q", toQ)
putExtra("benchmark_sec", benchmarkSec)
}
)
}
},
colors = ButtonDefaults.buttonColors(containerColor = exam.accentColor),
shape = RoundedCornerShape(14.dp),
modifier = Modifier.fillMaxWidth().height(50.dp)
) {
Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black)
Spacer(Modifier.width(6.dp))
Text(
text = "Start 90m ${selectedStage.shortLabel} Slot",
color = Color.Black,
fontWeight = FontWeight.ExtraBold,
fontSize = 15.sp,
maxLines = 1
)
}
} else {
if (pacerActive && !isBreak) {
val isSlow = qSec > targetQSec
Column(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(16.dp))
.background(ProTheme.CardElevated)
.border(1.5.dp, if (isSlow) ProTheme.DangerRed else exam.accentColor, RoundedCornerShape(16.dp))
.padding(14.dp),
verticalArrangement = Arrangement.spacedBy(10.dp)
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = "Q.$currQ  (Target: Q.$endQ)",
color = ProTheme.TextPrimary,
fontWeight = FontWeight.Black,
fontSize = 15.sp,
maxLines = 1,
overflow = TextOverflow.Ellipsis,
modifier = Modifier.weight(1f).padding(end = 8.dp)
)
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(
if (isSlow) ProTheme.DangerRed.copy(alpha = 0.16f)
else ProTheme.SuccessGreen.copy(alpha = 0.16f)
)
.padding(horizontal = 10.dp, vertical = 4.dp)
) {
Text(
text = "${qSec}s / ${targetQSec}s",
color = if (isSlow) ProTheme.DangerRed else ProTheme.SuccessGreen,
fontWeight = FontWeight.Black,
fontSize = 14.sp,
maxLines = 1,
softWrap = false
)
}
}
if (isSlow) {
Text(
text = "Over Benchmark by +${qSec - targetQSec}s!",
color = ProTheme.DangerRed,
fontSize = 11.sp,
fontWeight = FontWeight.Bold,
maxLines = 1
)
}
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text("Importance:", color = ProTheme.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
for (s in 1..5) {
Icon(
imageVector = Icons.Default.Star,
contentDescription = "$s Star",
tint = if (s <= qStars) ProTheme.WarningAmber else ProTheme.TextMuted.copy(alpha = 0.35f),
modifier = Modifier
.size(26.dp)
.clickable { QuestionPacerEngine.setStars(s) }
)
}
}
}
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(10.dp)
) {
OutlinedButton(
onClick = { QuestionPacerEngine.submitCurrentQuestion(isDoubt = true) },
shape = RoundedCornerShape(12.dp),
contentPadding = PaddingValues(horizontal = 8.dp, vertical = 11.dp),
modifier = Modifier.weight(1f)
) {
Text(
text = "Doubt • Skip",
color = ProTheme.WarningAmber,
fontWeight = FontWeight.ExtraBold,
fontSize = 13.sp,
maxLines = 1,
softWrap = false
)
}
Button(
onClick = { QuestionPacerEngine.submitCurrentQuestion(isDoubt = false) },
colors = ButtonDefaults.buttonColors(containerColor = exam.accentColor),
shape = RoundedCornerShape(12.dp),
contentPadding = PaddingValues(horizontal = 8.dp, vertical = 11.dp),
modifier = Modifier.weight(1.15f)
) {
Text(
text = "Solved →",
color = Color.Black,
fontWeight = FontWeight.ExtraBold,
fontSize = 13.sp,
maxLines = 1,
softWrap = false
)
}
}
val solvedCnt = doneAttempts.count { !it.isDoubt }
val doubtCnt = doneAttempts.count { it.isDoubt }
val starCnt = doneAttempts.count { it.stars > 0 }
Text(
text = "This Slot: $solvedCnt Solved • $doubtCnt Doubts • $starCnt Starred",
color = ProTheme.TextMuted,
fontSize = 11.sp,
maxLines = 1
)
}
Spacer(Modifier.height(12.dp))
} else {
Text(
text = if (isBreak) "Step away from screens! Hydrate & rest eyes." else TimerForegroundService.currentGoal.value,
color = ProTheme.TextPrimary,
fontSize = 13.sp,
fontWeight = FontWeight.SemiBold,
textAlign = TextAlign.Center,
modifier = Modifier.padding(bottom = 12.dp)
)
}
Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
if (!isBreak) {
Button(
onClick = {
val act = if (isPaused) TimerForegroundService.ACTION_RESUME else TimerForegroundService.ACTION_PAUSE
ContextCompat.startForegroundService(
context,
Intent(context, TimerForegroundService::class.java).apply { action = act }
)
},
colors = ButtonDefaults.buttonColors(containerColor = exam.accentColor),
shape = RoundedCornerShape(12.dp),
modifier = Modifier.weight(1f)
) {
Text(if (isPaused) "Resume" else "Pause", color = Color.Black, fontWeight = FontWeight.ExtraBold)
}
}
OutlinedButton(
onClick = {
if (isBreak) {
context.startService(Intent(context, TimerForegroundService::class.java).apply {
action = TimerForegroundService.ACTION_SKIP_BREAK
})
} else {
onRequestAbort()
}
},
shape = RoundedCornerShape(12.dp),
modifier = Modifier.weight(1f)
) {
Text(if (isBreak) "Skip Break" else "End Slot", color = ProTheme.DangerRed, fontWeight = FontWeight.Bold)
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
.padding(14.dp),
verticalArrangement = Arrangement.spacedBy(8.dp)
) {
Text("44.1kHz Pure Focus Audio", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
val modes = SoundMode.entries
Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
modes.take(2).forEach { m ->
AudioChip(m.label.trim(), soundMode == m, exam.accentColor, Modifier.weight(1f)) { onSoundChange(m) }
}
}
Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
modes.drop(2).forEach { m ->
AudioChip(m.label.trim(), soundMode == m, exam.accentColor, Modifier.weight(1f)) { onSoundChange(m) }
}
}
}
}
}
@Composable
fun AudioChip(label: String, active: Boolean, accent: Color, modifier: Modifier, onClick: () -> Unit) {
Box(
modifier = modifier
.clip(RoundedCornerShape(10.dp))
.background(if (active) accent else ProTheme.CardElevated)
.clickable { onClick() }
.padding(vertical = 9.dp),
contentAlignment = Alignment.Center
) {
Text(label, color = if (active) Color.Black else ProTheme.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
}
}
@Composable
fun FiveStageChaptersTab(
exam: ExamType,
chapters: List<ChapterProgress>,
overallMasteryPct: Int,
onOpenAddChapter: () -> Unit,
onToggleStage: (String, Int) -> Unit,
onLaunchStageSlot: (ChapterProgress, ChapterStage) -> Unit
) {
val subjects = remember(exam, chapters) { chapters.map { it.subject }.distinct() }
var selectedSubject by remember(exam) { mutableStateOf(subjects.firstOrNull() ?: "") }
var searchQuery by remember { mutableStateOf("") }
val visible = remember(chapters, selectedSubject, searchQuery) {
chapters
.filter { if (searchQuery.isNotBlank()) true else it.subject == selectedSubject }
.filter { if (searchQuery.isBlank()) true else it.chapter.contains(searchQuery, ignoreCase = true) }
}
LazyColumn(
modifier = Modifier.fillMaxSize(),
contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
verticalArrangement = Arrangement.spacedBy(12.dp)
) {
item {
Column(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(18.dp))
.background(ProTheme.CardSurface)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(18.dp))
.padding(16.dp),
verticalArrangement = Arrangement.spacedBy(10.dp)
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
Text(
text = "${exam.title} 5-Stage Ledger",
color = ProTheme.TextPrimary,
fontWeight = FontWeight.ExtraBold,
fontSize = 15.sp,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
val totalQ = chapters.sumOf { it.questionsSolved }
Text(
text = "${chapters.size} Chapters • $totalQ Questions Logged",
color = ProTheme.TextSecondary,
fontSize = 12.sp,
maxLines = 1
)
}
Text(
text = "$overallMasteryPct%",
color = exam.accentColor,
fontSize = 22.sp,
fontWeight = FontWeight.Black,
maxLines = 1,
softWrap = false
)
}
LinearProgressIndicator(
progress = { overallMasteryPct / 100f },
color = exam.accentColor,
trackColor = ProTheme.CardElevated,
modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
)
}
}
item {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp),
verticalAlignment = Alignment.CenterVertically
) {
OutlinedTextField(
value = searchQuery,
onValueChange = { searchQuery = it },
placeholder = { Text("Search chapter...", color = ProTheme.TextMuted, fontSize = 13.sp) },
leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ProTheme.TextMuted) },
singleLine = true,
shape = RoundedCornerShape(12.dp),
colors = OutlinedTextFieldDefaults.colors(
focusedTextColor = ProTheme.TextPrimary,
unfocusedTextColor = ProTheme.TextPrimary,
focusedBorderColor = exam.accentColor,
unfocusedBorderColor = ProTheme.SubtleBorder
),
modifier = Modifier.weight(1f)
)
IconButton(
onClick = onOpenAddChapter,
modifier = Modifier.size(50.dp).clip(RoundedCornerShape(12.dp)).background(exam.accentColor)
) {
Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.Black)
}
}
}
item {
Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
subjects.forEach { subj ->
val active = subj == selectedSubject && searchQuery.isBlank()
Box(
modifier = Modifier
.clip(RoundedCornerShape(10.dp))
.background(if (active) exam.accentColor else ProTheme.CardSurface)
.border(1.dp, if (active) exam.accentColor else ProTheme.SubtleBorder, RoundedCornerShape(10.dp))
.clickable {
searchQuery = ""
selectedSubject = subj
}
.padding(horizontal = 14.dp, vertical = 8.dp)
) {
Text(subj, color = if (active) Color.Black else ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
}
}
}
}
items(visible, key = { it.id }) { item ->
Column(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(16.dp))
.background(ProTheme.CardSurface)
.border(
1.dp,
if (item.isFullyMastered) ProTheme.SuccessGreen.copy(alpha = 0.5f) else ProTheme.SubtleBorder,
RoundedCornerShape(16.dp)
)
.padding(14.dp),
verticalArrangement = Arrangement.spacedBy(8.dp)
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
Text(item.chapter, color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
val hrsStr = "%.1f".format(item.totalWallHours)
val costLine = if (item.questionsSolved > 0) {
"${item.masteryPercent}% • ${item.totalSlots} Slots (${hrsStr}h) • ${item.questionsSolved} Qs (${item.avgSecPerQuestion}s/Q)"
} else {
"${item.masteryPercent}% • ${item.totalSlots} Slots (${hrsStr}h Real)"
}
Text(costLine, color = ProTheme.TextSecondary, fontSize = 11.sp)
}
val nextStage = when {
!item.theoryDone -> ChapterStage.THEORY
!item.practiceDone -> ChapterStage.PRACTICE
!item.pyqDone -> ChapterStage.PYQ
!item.rev1Done -> ChapterStage.REV1
else -> ChapterStage.REV2
}
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(exam.accentColor.copy(alpha = 0.16f))
.border(1.dp, exam.accentColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
.clickable { onLaunchStageSlot(item, nextStage) }
.padding(horizontal = 10.dp, vertical = 6.dp)
) {
Text(
text = "${nextStage.shortLabel} ▶",
color = exam.accentColor,
fontSize = 11.sp,
fontWeight = FontWeight.ExtraBold,
maxLines = 1,
softWrap = false
)
}
}
val states = listOf(item.theoryDone, item.practiceDone, item.pyqDone, item.rev1Done, item.rev2Done)
Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
ChapterStage.entries.forEach { st ->
val done = states[st.index]
val sCount = item.stageSlots.getOrElse(st.index) { 0 }
val labelText = if (sCount > 0) "${st.shortLabel}($sCount)" else st.shortLabel
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(7.dp))
.background(if (done) exam.accentColor else ProTheme.CardElevated)
.clickable { onToggleStage(item.id, st.index) }
.padding(vertical = 6.dp),
contentAlignment = Alignment.Center
) {
Text(
text = labelText,
color = if (done) Color.Black else ProTheme.TextSecondary,
fontSize = 10.sp,
fontWeight = FontWeight.Bold,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
}
}
}
}
}
}
}

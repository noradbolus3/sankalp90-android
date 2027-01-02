package com.sankalp90.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DailyMissionQueueCard(
    exam: ExamType,
    todayQueue: List<DailyMissionSlot>,
    backlogCount: Int,
    dailyGoalSlots: Int,
    isTimerBusy: Boolean,
    onOpenPlanner: () -> Unit,
    onImportBacklog: () -> Unit,
    onDismissBacklog: () -> Unit,
    onLaunchQueuedSlot: (DailyMissionSlot) -> Unit
) {
    val doneCount = todayQueue.count { it.completed }
    val nextUp = todayQueue.firstOrNull { !it.completed }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ProTheme.CardSurface)
            .border(1.dp, exam.accentColor.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (backlogCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ProTheme.WarningAmber.copy(alpha = 0.14f))
                    .border(1.dp, ProTheme.WarningAmber.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$backlogCount Unfinished Slot(s) from Yesterday",
                    color = ProTheme.WarningAmber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Import",
                        color = exam.accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.clickable { onImportBacklog() }
                    )
                    Text(
                        text = "Clear",
                        color = ProTheme.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onDismissBacklog() }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "TODAY'S SMART QUEUE",
                    color = exam.accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                )
                val subText = if (todayQueue.isEmpty()) {
                    "Goal: 90$dailyGoalSlots (${dailyGoalSlots * 1.5}h) • Tap Plan Day to add slots"
                } else {
                    "$doneCount / ${todayQueue.size} Planned Slots Done (${todayQueue.size * 1.5}h)"
                }
                Text(
                    text = subText,
                    color = ProTheme.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(ProTheme.CardElevated)
                    .border(1.dp, exam.accentColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .clickable { onOpenPlanner() }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = exam.accentColor, modifier = Modifier.size(15.dp))
                Text(
                    text = if (todayQueue.isEmpty()) "Plan Day" else "Edit (${todayQueue.size})",
                    color = ProTheme.TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    softWrap = false
                )
            }
        }

        if (nextUp != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ProTheme.CardElevated)
                    .padding(11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "UP NEXT • ${nextUp.subject.uppercase()}",
                        color = ProTheme.TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = nextUp.cleanChapterTitle,
                        color = ProTheme.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = nextUp.displaySummary,
                        color = exam.accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!isTimerBusy) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(exam.accentColor)
                            .clickable { onLaunchQueuedSlot(nextUp) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Launch",
                            color = Color.Black,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DailyMissionBuilderDialog(
    exam: ExamType,
    chapters: List<ChapterProgress>,
    todayQueue: List<DailyMissionSlot>,
    dailyGoalSlots: Int,
    onAddTarget: (
        subject: String,
        chapterId: String,
        chapterName: String,
        stage: ChapterStage,
        slotsCount: Int,
        bookEx: String,
        fromQ: Int,
        toQ: Int
    ) -> Unit,
    onMoveOrder: (slotId: String, moveUp: Boolean) -> Unit,
    onSmartSort: () -> Unit,
    onRemoveSlot: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val subjects = remember(exam) { exam.chaptersBySubject.keys.toList() }
    var chosenSubj by remember(exam) { mutableStateOf(subjects.firstOrNull() ?: "Core") }

    val subjChapters = remember(chapters, chosenSubj) {
        chapters
            .filter { it.subject == chosenSubj }
            .sortedBy { it.isFullyMastered }
    }
    var chosenChap by remember(chosenSubj, subjChapters) { mutableStateOf(subjChapters.firstOrNull()) }
    var showChapDrop by remember { mutableStateOf(false) }

    var chosenStage by remember { mutableStateOf(ChapterStage.THEORY) }
    var slotCount by remember { mutableIntStateOf(1) }
    var bookEx by remember { mutableStateOf("Exercise 1") }
    var fromQ by remember { mutableStateOf("1") }
    var toQ by remember { mutableStateOf("45") }

    val plannedTotal = todayQueue.size
val pendingTotal = todayQueue.count { !it.completed }
val capacityColor = when {
plannedTotal > 7 -> ProTheme.WarningAmber
plannedTotal >= dailyGoalSlots -> ProTheme.SuccessGreen
else -> exam.accentColor
}
val capacityLabel = when {
plannedTotal > 7 -> "HEAVY LOAD ($plannedTotal Slots = ${plannedTotal * 1.5}h) • Avoid Over-Planning!"
plannedTotal >= dailyGoalSlots -> "SWEET SPOT ($plannedTotal Slots = ${plannedTotal * 1.5}h • Goal 90$dailyGoalSlots Matched)"
else -> "PLANNED: $plannedTotal / $dailyGoalSlots Slots (${plannedTotal * 1.5}h)"
}
AlertDialog(
onDismissRequest = onDismiss,
containerColor = ProTheme.CardSurface,
title = {
Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
Text("Build Today's Mission", color = ProTheme.TextPrimary, fontWeight = FontWeight.Black, fontSize = 18.sp)
Text(capacityLabel, color = capacityColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
}
},
text = {
Column(
modifier = Modifier
.heightIn(max = 470.dp)
.verticalScroll(rememberScrollState()),
verticalArrangement = Arrangement.spacedBy(10.dp)
) {
Row(
modifier = Modifier.horizontalScroll(rememberScrollState()),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
subjects.forEach { s ->
val sel = s == chosenSubj
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(if (sel) exam.accentColor else ProTheme.CardElevated)
.clickable { chosenSubj = s }
.padding(horizontal = 10.dp, vertical = 6.dp)
) {
Text(
text = s,
color = if (sel) Color.Black else ProTheme.TextPrimary,
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
}
}
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(10.dp))
.background(ProTheme.CardElevated)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(10.dp))
.clickable { showChapDrop = !showChapDrop }
.padding(10.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = chosenChap?.let { "${it.chapter} (${it.masteryPercent}%)" } ?: "Select Chapter",
color = ProTheme.TextPrimary,
fontSize = 12.sp,
fontWeight = FontWeight.SemiBold,
maxLines = 1,
overflow = TextOverflow.Ellipsis,
modifier = Modifier.weight(1f)
)
Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = exam.accentColor)
}
if (showChapDrop) {
Column(
modifier = Modifier
.fillMaxWidth()
.heightIn(max = 150.dp)
.clip(RoundedCornerShape(10.dp))
.background(ProTheme.BgCanvas)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(10.dp))
.verticalScroll(rememberScrollState())
.padding(6.dp),
verticalArrangement = Arrangement.spacedBy(4.dp)
) {
subjChapters.forEach { c ->
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(6.dp))
.clickable {
chosenChap = c
showChapDrop = false
}
.padding(8.dp),
horizontalArrangement = Arrangement.SpaceBetween
) {
Text(c.chapter, color = ProTheme.TextPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f))
Text("${c.masteryPercent}%", color = exam.accentColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
}
}
}
}
Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
ChapterStage.entries.forEach { st ->
val active = st == chosenStage
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(8.dp))
.background(if (active) exam.accentColor else ProTheme.CardElevated)
.clickable { chosenStage = st }
.padding(vertical = 7.dp),
contentAlignment = Alignment.Center
) {
Text(
text = st.shortLabel,
color = if (active) Color.Black else ProTheme.TextSecondary,
fontSize = 10.sp,
fontWeight = FontWeight.ExtraBold,
maxLines = 1,
softWrap = false
)
}
}
}
if (chosenStage.isQuestionMode) {
OutlinedTextField(
value = bookEx,
onValueChange = { bookEx = it },
placeholder = { Text("Book / Ex (e.g. MTG Ex-1)") },
singleLine = true,
modifier = Modifier.fillMaxWidth()
)
Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
OutlinedTextField(
value = fromQ,
onValueChange = { fromQ = it },
label = { Text("From Q") },
keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
singleLine = true,
modifier = Modifier.weight(1f)
)
OutlinedTextField(
value = toQ,
onValueChange = { toQ = it },
label = { Text("To Q") },
keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
singleLine = true,
modifier = Modifier.weight(1f)
)
}
}
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
listOf(1 to "1 Slot (1.5h)", 2 to "2 Slots (3h)").forEach { (cnt, lbl) ->
val sel = slotCount == cnt
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(if (sel) ProTheme.CardElevated else Color.Transparent)
.border(1.dp, if (sel) exam.accentColor else ProTheme.SubtleBorder, RoundedCornerShape(8.dp))
.clickable { slotCount = cnt }
.padding(horizontal = 9.dp, vertical = 6.dp)
) {
Text(lbl, color = if (sel) exam.accentColor else ProTheme.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
}
}
}
Button(
onClick = {
val ch = chosenChap ?: return@Button
onAddTarget(
chosenSubj,
ch.id,
ch.chapter,
chosenStage,
slotCount,
bookEx.trim(),
fromQ.toIntOrNull() ?: 1,
toQ.toIntOrNull() ?: 45
)
},
colors = ButtonDefaults.buttonColors(containerColor = exam.accentColor),
contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
) {
Text("+ Queue", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
}
}
if (todayQueue.isNotEmpty()) {
HorizontalDivider(color = ProTheme.SubtleBorder)
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text("Your Slot Sequence", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
Row(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(exam.accentColor.copy(alpha = 0.18f))
.border(1.dp, exam.accentColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
.clickable { onSmartSort() }
.padding(horizontal = 10.dp, vertical = 6.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(4.dp)
) {
Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = exam.accentColor, modifier = Modifier.size(14.dp))
Text("Smart Sort", color = exam.accentColor, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
}
}
todayQueue.forEachIndexed { idx, slot ->
key(slot.id) {
val canMoveUp = !slot.completed && idx > 0
val canMoveDown = !slot.completed && idx < (pendingTotal - 1)
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(10.dp))
.background(ProTheme.CardElevated)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(10.dp))
.padding(horizontal = 10.dp, vertical = 8.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
Text(
text = "#${idx + 1} • ${slot.cleanChapterTitle}",
color = if (slot.completed) ProTheme.SuccessGreen else ProTheme.TextPrimary,
fontSize = 12.sp,
fontWeight = FontWeight.Bold,
maxLines = 1,
overflow = TextOverflow.Ellipsis,
textDecoration = if (slot.completed) TextDecoration.LineThrough else TextDecoration.None
)
Text(
text = "${slot.subject} • ${slot.displaySummary}",
color = ProTheme.TextSecondary,
fontSize = 10.sp,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
}
if (!slot.completed) {
// Crisp 32dp Touch Button Boxes so Up, Down & Delete respond on every single tap!
Row(
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(5.dp)
) {
Box(
modifier = Modifier
.size(32.dp)
.clip(RoundedCornerShape(8.dp))
.background(if (canMoveUp) ProTheme.CardSurface else Color.Transparent)
.clickable(enabled = canMoveUp) { onMoveOrder(slot.id, true) },
contentAlignment = Alignment.Center
) {
Icon(
Icons.Default.KeyboardArrowUp,
contentDescription = "Move Up",
tint = if (canMoveUp) exam.accentColor else ProTheme.TextMuted.copy(alpha = 0.25f),
modifier = Modifier.size(20.dp)
)
}
Box(
modifier = Modifier
.size(32.dp)
.clip(RoundedCornerShape(8.dp))
.background(if (canMoveDown) ProTheme.CardSurface else Color.Transparent)
.clickable(enabled = canMoveDown) { onMoveOrder(slot.id, false) },
contentAlignment = Alignment.Center
) {
Icon(
Icons.Default.KeyboardArrowDown,
contentDescription = "Move Down",
tint = if (canMoveDown) exam.accentColor else ProTheme.TextMuted.copy(alpha = 0.25f),
modifier = Modifier.size(20.dp)
)
}
Box(
modifier = Modifier
.size(32.dp)
.clip(RoundedCornerShape(8.dp))
.background(ProTheme.DangerRed.copy(alpha = 0.12f))
.clickable { onRemoveSlot(slot.id) },
contentAlignment = Alignment.Center
) {
Icon(
Icons.Default.Delete,
contentDescription = "Remove",
tint = ProTheme.DangerRed,
modifier = Modifier.size(17.dp)
)
}
}
} else {
Text("DONE", color = ProTheme.SuccessGreen, fontSize = 10.sp, fontWeight = FontWeight.Black)
}
}
}
}
}
}
},
confirmButton = {
Button(
onClick = onDismiss,
colors = ButtonDefaults.buttonColors(containerColor = exam.accentColor)
) {
Text("Lock Today's Queue", color = Color.Black, fontWeight = FontWeight.ExtraBold)
}
}
)
}

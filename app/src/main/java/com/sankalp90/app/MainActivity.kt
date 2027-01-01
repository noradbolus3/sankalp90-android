package com.sankalp90.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.time.LocalDate

class MainActivity : ComponentActivity() {

    private lateinit var storage: Storage
    private var backgroundTimestamp: Long = 0L

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        storage = Storage(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Sankalp90ProApp(storage = storage)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (TimerForegroundService.isRunning.value && !TimerForegroundService.isBreakMode.value && storage.strictMode) {
            backgroundTimestamp = System.currentTimeMillis()
        }
    }

    override fun onStart() {
        super.onStart()
        if (backgroundTimestamp > 0L && storage.strictMode) {
            val awaySec = (System.currentTimeMillis() - backgroundTimestamp) / 1000L
            backgroundTimestamp = 0L
            if (awaySec > 30 && TimerForegroundService.isRunning.value) {
                startService(Intent(this, TimerForegroundService::class.java).apply {
                    action = TimerForegroundService.ACTION_STOP
                })
                Toast.makeText(
                    this,
                    "Strict Focus Violation: Left app for >30s. 90-Min Slot Reset!",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    override fun onDestroy() {
        AmbientSoundEngine.stop()
        super.onDestroy()
    }
}

@Composable
fun Sankalp90ProApp(storage: Storage) {
    val context = LocalContext.current
    var currentTab by remember { mutableIntStateOf(0) }
    var exam by remember { mutableStateOf(storage.selectedExam) }
    var language by remember { mutableStateOf(storage.selectedLanguage) }
    var strictMode by remember { mutableStateOf(storage.strictMode) }
    var todaySlots by remember { mutableIntStateOf(storage.getTodaySlots()) }
    var lifetimeSlots by remember { mutableIntStateOf(storage.getTotalLifetimeSlots()) }
    var soundMode by remember { mutableStateOf(AmbientSoundEngine.currentMode) }
    var goalInput by remember { mutableStateOf("") }
    var recallInput by remember { mutableStateOf("") }
    var daysLeft by remember { mutableLongStateOf(storage.daysUntilExam()) }
    var showDateDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showAddTopicDialog by remember { mutableStateOf(false) }
    var dateText by remember { mutableStateOf(storage.examTargetDate) }
    var logs by remember { mutableStateOf(storage.getRecentLogs()) }
    var syllabus by remember(exam) { mutableStateOf(storage.getSyllabus(exam)) }

    val remainingSec by TimerForegroundService.remainingSeconds.collectAsState()
    val totalSec by TimerForegroundService.totalSeconds.collectAsState()
    val isRunning by TimerForegroundService.isRunning.collectAsState()
    val isPaused by TimerForegroundService.isPaused.collectAsState()
    val isBreak by TimerForegroundService.isBreakMode.collectAsState()
    val awaitingRecall by TimerForegroundService.awaitingRecallDialog.collectAsState()

    Scaffold(
        containerColor = exam.bgDark,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(exam.surfaceCard)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "SANKALP 90",
                                color = exam.accentColor,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(exam.accentColor.copy(alpha = 0.16f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                val activeCode = when {
                                    todaySlots >= 9 -> "909"
                                    todaySlots >= 7 -> "907"
                                    todaySlots >= 5 -> "905"
                                    todaySlots >= 3 -> "903"
                                    todaySlots >= 1 -> "901"
                                    else -> "DAY START"
                                }
                                Text(
                                    text = activeCode,
                                    color = exam.accentColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        Text(
                            text = exam.subtitle,
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 12.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(exam.primaryColor)
                                .border(1.dp, exam.accentColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { showDateDialog = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "$daysLeft Days Left",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        IconButton(
                            onClick = { showSettingsDialog = true },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.07f))
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = "Preferences", tint = exam.accentColor)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Exam Category Selector Pills
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
ExamType.entries.forEach { item ->
val selected = item == exam
Box(
modifier = Modifier
.clip(RoundedCornerShape(10.dp))
.background(if (selected) item.accentColor else Color.White.copy(alpha = 0.06f))
.clickable {
exam = item
storage.selectedExam = item
syllabus = storage.getSyllabus(item)
}
.padding(horizontal = 12.dp, vertical = 6.dp)
) {
Text(
text = item.title,
color = if (selected) Color(0xFF0A101D) else Color.White.copy(alpha = 0.85f),
fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
fontSize = 12.sp
)
}
}
}
}
},
bottomBar = {
NavigationBar(
containerColor = exam.surfaceCard,
tonalElevation = 8.dp
) {
val tabs = listOf(
Triple("Focus", Icons.Default.Timer, 0),
Triple("Odd Ranks", Icons.Default.EmojiEvents, 1),
Triple("Syllabus", Icons.Default.Checklist, 2),
Triple("Analytics", Icons.Default.Analytics, 3)
)
tabs.forEach { (label, icon, idx) ->
NavigationBarItem(
selected = currentTab == idx,
onClick = { currentTab = idx },
icon = { Icon(icon, contentDescription = label) },
label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
colors = NavigationBarItemDefaults.colors(
selectedIconColor = Color.Black,
selectedTextColor = exam.accentColor,
indicatorColor = exam.accentColor,
unselectedIconColor = Color.White.copy(alpha = 0.55f),
unselectedTextColor = Color.White.copy(alpha = 0.55f)
)
)
}
}
},
floatingActionButton = {
if (currentTab == 2) {
ExtendedFloatingActionButton(
onClick = { showAddTopicDialog = true },
containerColor = exam.accentColor,
contentColor = Color.Black
) {
Icon(Icons.Default.Add, contentDescription = "Add")
Spacer(Modifier.width(6.dp))
Text("Add Topic", fontWeight = FontWeight.Bold)
}
}
}
) { innerPadding ->
Box(
modifier = Modifier
.fillMaxSize()
.padding(innerPadding)
) {
when (currentTab) {
0 -> FocusTimerTab(
exam = exam,
language = language,
todaySlots = todaySlots,
remainingSec = remainingSec,
totalSec = totalSec,
isRunning = isRunning,
isPaused = isPaused,
isBreak = isBreak,
goalInput = goalInput,
onGoalChange = { goalInput = it },
soundMode = soundMode,
onSoundChange = {
soundMode = it
AmbientSoundEngine.setMode(it)
},
strictMode = strictMode,
onOpenSyllabus = { currentTab = 2 }
)
1 -> OddMilestonesTab(
exam = exam,
todaySlots = todaySlots
)
2 -> SyllabusTrackerTab(
exam = exam,
topics = syllabus,
onToggle = { id -> syllabus = storage.toggleSyllabusTopic(exam, id) },
onDelete = { id -> syllabus = storage.deleteSyllabusTopic(exam, id) },
onStudyTopic = { topicTitle ->
goalInput = topicTitle
currentTab = 0
Toast.makeText(context, "Target loaded into 90-Min Focus Timer!", Toast.LENGTH_SHORT).show()
}
)
3 -> AnalyticsAndLogsTab(
exam = exam,
storage = storage,
todaySlots = todaySlots,
lifetimeSlots = lifetimeSlots,
syllabus = syllabus,
logs = logs
)
}
}
}
// Settings Dialog (Clean Full-Width Language Switcher + Strict Anti-Cheat Lock)
if (showSettingsDialog) {
AlertDialog(
onDismissRequest = { showSettingsDialog = false },
containerColor = exam.surfaceCard,
title = {
Text("Focus & Language Settings", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
},
text = {
Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
Text("Alert & Coach Language", color = exam.accentColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
AppLanguage.entries.forEach { lang ->
val selected = lang == language
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(10.dp))
.background(if (selected) exam.accentColor else Color.White.copy(alpha = 0.08f))
.clickable {
language = lang
storage.selectedLanguage = lang
}
.padding(vertical = 10.dp),
contentAlignment = Alignment.Center
) {
Text(
text = lang.label,
color = if (selected) Color.Black else Color.White,
fontSize = 12.sp,
fontWeight = FontWeight.Bold,
maxLines = 1
)
}
}
}
}
HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
Text("Strict Anti-Cheat Focus Lock", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
Text(
"Automatically cancels active 90-minute slot if you switch to other apps for >30 seconds.",
color = Color.White.copy(alpha = 0.65f),
fontSize = 12.sp
)
}
Switch(
checked = strictMode,
onCheckedChange = {
strictMode = it
storage.strictMode = it
}
)
}
}
},
confirmButton = {
Button(
onClick = { showSettingsDialog = false },
colors = ButtonDefaults.buttonColors(containerColor = exam.accentColor)
) {
Text("Done", color = Color.Black, fontWeight = FontWeight.Bold)
}
}
)
}
// Add Syllabus Topic Dialog
if (showAddTopicDialog) {
var subjectText by remember { mutableStateOf("") }
var topicText by remember { mutableStateOf("") }
AlertDialog(
onDismissRequest = { showAddTopicDialog = false },
containerColor = exam.surfaceCard,
title = { Text("Add ${exam.title} Syllabus Topic", color = Color.White, fontWeight = FontWeight.Bold) },
text = {
Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
OutlinedTextField(
value = subjectText,
onValueChange = { subjectText = it },
label = { Text("Subject (e.g. Polity / Quant)") },
singleLine = true
)
OutlinedTextField(
value = topicText,
onValueChange = { topicText = it },
label = { Text("Chapter or Micro-Topic") }
)
}
},
confirmButton = {
Button(
onClick = {
if (topicText.isNotBlank()) {
syllabus = storage.addSyllabusTopic(
exam,
subjectText.ifBlank { "General" },
topicText
)
showAddTopicDialog = false
}
},
colors = ButtonDefaults.buttonColors(containerColor = exam.accentColor)
) {
Text("Add Topic", color = Color.Black, fontWeight = FontWeight.Bold)
}
},
dismissButton = {
TextButton(onClick = { showAddTopicDialog = false }) {
Text("Cancel", color = Color.White.copy(alpha = 0.7f))
}
}
)
}
// Active Recall Dialog Upon Genuine 90-Min Completion
if (awaitingRecall) {
AlertDialog(
onDismissRequest = {},
containerColor = exam.surfaceCard,
title = { Text("🏆 90-Min Deep Work Complete!", color = exam.accentColor, fontWeight = FontWeight.Bold) },
text = {
Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
Text(
"Active Recall Lock: Write 1 key takeaway or concept you mastered in this 90-minute slot.",
color = Color.White.copy(alpha = 0.85f),
fontSize = 13.sp
)
OutlinedTextField(
value = recallInput,
onValueChange = { recallInput = it },
placeholder = { Text("e.g. Mastered Articles 14-32 & solved 35 PYQs") }
)
}
},
confirmButton = {
Button(
onClick = {
val savedSlots = storage.incrementTodaySlot(
goal = TimerForegroundService.currentGoal.value.ifBlank { goalInput.ifBlank { "Deep Study Slot" } },
recall = recallInput.ifBlank { "Completed 90-min deep revision" }
)
todaySlots = savedSlots
lifetimeSlots = storage.getTotalLifetimeSlots()
logs = storage.getRecentLogs()
recallInput = ""
goalInput = ""
TimerForegroundService.awaitingRecallDialog.value = false
TimerForegroundService.triggerMilestoneNotification(context, savedSlots)
ContextCompat.startForegroundService(
context,
Intent(context, TimerForegroundService::class.java).apply {
action = TimerForegroundService.ACTION_START_BREAK
}
)
},
colors = ButtonDefaults.buttonColors(containerColor = exam.accentColor)
) {
Text("Log & Start 20m Recovery", color = Color.Black, fontWeight = FontWeight.Bold)
}
}
)
}
// Target Exam Date Dialog
if (showDateDialog) {
AlertDialog(
onDismissRequest = { showDateDialog = false },
containerColor = exam.surfaceCard,
title = { Text("Set Target Exam Date", color = Color.White, fontWeight = FontWeight.Bold) },
text = {
Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
Text("Format: YYYY-MM-DD", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
OutlinedTextField(
value = dateText,
onValueChange = { dateText = it },
placeholder = { Text("2027-06-15") },
singleLine = true
)
}
},
confirmButton = {
Button(
onClick = {
storage.examTargetDate = dateText
daysLeft = storage.daysUntilExam()
showDateDialog = false
},
colors = ButtonDefaults.buttonColors(containerColor = exam.accentColor)
) {
Text("Update Countdown", color = Color.Black, fontWeight = FontWeight.Bold)
}
}
)
}
}
@Composable
fun FocusTimerTab(
exam: ExamType,
language: AppLanguage,
todaySlots: Int,
remainingSec: Long,
totalSec: Long,
isRunning: Boolean,
isPaused: Boolean,
isBreak: Boolean,
goalInput: String,
onGoalChange: (String) -> Unit,
soundMode: SoundMode,
onSoundChange: (SoundMode) -> Unit,
strictMode: Boolean,
onOpenSyllabus: () -> Unit
) {
val context = LocalContext.current
val nextOdd = listOf(1, 3, 5, 7, 9).firstOrNull { it > todaySlots } ?: 9
val nextMilestoneTitle = exam.milestones[nextOdd]?.first ?: "909 Peak"
Column(
modifier = Modifier
.fillMaxSize()
.verticalScroll(rememberScrollState())
.padding(16.dp),
horizontalAlignment = Alignment.CenterHorizontally,
verticalArrangement = Arrangement.spacedBy(18.dp)
) {
// Next Odd Milestone Strip
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(14.dp))
.background(exam.surfaceCard)
.border(1.dp, exam.accentColor.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
.padding(horizontal = 14.dp, vertical = 12.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column {
Text(
text = if (language == AppLanguage.HINDI) "अगला ऑड माइलस्टोन" else "NEXT ODD MILESTONE",
color = Color.White.copy(alpha = 0.55f),
fontSize = 10.sp,
fontWeight = FontWeight.Bold,
letterSpacing = 1.sp
)
Text(
text = nextMilestoneTitle,
color = exam.accentColor,
fontSize = 14.sp,
fontWeight = FontWeight.ExtraBold
)
}
Text(
text = "$todaySlots / 9 Slots (${todaySlots * 1.5}h)",
color = Color.White,
fontWeight = FontWeight.Bold,
fontSize = 13.sp
)
}
// Circular Ultradian Timer Dial
Box(
contentAlignment = Alignment.Center,
modifier = Modifier
.size(255.dp)
.padding(8.dp)
) {
val progress = if (totalSec > 0) remainingSec.toFloat() / totalSec.toFloat() else 1f
Canvas(modifier = Modifier.fillMaxSize()) {
drawArc(
color = Color.White.copy(alpha = 0.08f),
startAngle = -90f,
sweepAngle = 360f,
useCenter = false,
style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
)
drawArc(
color = if (isBreak) Color(0xFF52B788) else exam.accentColor,
startAngle = -90f,
sweepAngle = 360f * progress,
useCenter = false,
style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
)
}
Column(horizontalAlignment = Alignment.CenterHorizontally) {
Text(
text = when {
isBreak -> "RECOVERY BREAK"
isPaused -> "PAUSED"
isRunning -> "DEEP FOCUS • SLOT ${(todaySlots + 1).coerceAtMost(9)}"
else -> "SLOT ${(todaySlots + 1).coerceAtMost(9)} READY"
},
color = if (isBreak) Color(0xFF52B788) else exam.accentColor,
fontSize = 11.sp,
fontWeight = FontWeight.ExtraBold,
letterSpacing = 1.sp
)
Spacer(Modifier.height(4.dp))
val mins = remainingSec / 60
val secs = remainingSec % 60
Text(
text = "%02d:%02d".format(mins, secs),
color = Color.White,
fontSize = 54.sp,
fontWeight = FontWeight.Black
)
Text(
text = if (strictMode) "🛡️ Strict Lock Active" else "90-Min Ultradian Cycle",
color = Color.White.copy(alpha = 0.6f),
fontSize = 11.sp
)
}
}
// Micro-Goal Card + Pick from Syllabus Shortcut
Card(
colors = CardDefaults.cardColors(containerColor = exam.surfaceCard),
shape = RoundedCornerShape(16.dp),
modifier = Modifier.fillMaxWidth()
) {
Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
if (!isRunning && !isPaused && !isBreak) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = "Session Study Target",
color = Color.White,
fontWeight = FontWeight.Bold,
fontSize = 14.sp
)
Text(
text = "Pick from Syllabus →",
color = exam.accentColor,
fontSize = 12.sp,
fontWeight = FontWeight.Bold,
modifier = Modifier.clickable { onOpenSyllabus() }
)
}
OutlinedTextField(
value = goalInput,
onValueChange = onGoalChange,
placeholder = {
Text(
"e.g. Laxmikanth Ch-12 or 50 Quant PYQs",
color = Color.White.copy(alpha = 0.45f),
fontSize = 13.sp
)
},
singleLine = true,
colors = OutlinedTextFieldDefaults.colors(
focusedTextColor = Color.White,
unfocusedTextColor = Color.White,
focusedBorderColor = exam.accentColor,
unfocusedBorderColor = Color.White.copy(alpha = 0.2f)
),
modifier = Modifier.fillMaxWidth()
)
Button(
onClick = {
if (goalInput.isBlank()) {
Toast.makeText(
context,
"Enter a specific study target or pick one from the Syllabus tab!",
Toast.LENGTH_SHORT
).show()
} else {
ContextCompat.startForegroundService(
context,
Intent(context, TimerForegroundService::class.java).apply {
action = TimerForegroundService.ACTION_START_STUDY
putExtra("goal", goalInput.trim())
}
)
}
},
colors = ButtonDefaults.buttonColors(containerColor = exam.accentColor),
shape = RoundedCornerShape(12.dp),
modifier = Modifier
.fillMaxWidth()
.height(50.dp)
) {
Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black)
Spacer(Modifier.width(6.dp))
Text(
text = "Start 90-Minute Deep Slot",
color = Color.Black,
fontWeight = FontWeight.ExtraBold,
fontSize = 15.sp
)
}
} else {
Text(
text = if (isBreak)
"Hydrate, rest your eyes (20-20-20 rule), and walk around. Avoid social media."
else
"Active Target: ${TimerForegroundService.currentGoal.value}",
color = Color.White,
fontWeight = FontWeight.SemiBold,
fontSize = 14.sp,
textAlign = TextAlign.Center,
modifier = Modifier.fillMaxWidth()
)
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(10.dp)
) {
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
modifier = Modifier.weight(1f)
) {
Text(
text = if (isPaused) "Resume Slot" else "Pause",
color = Color.Black,
fontWeight = FontWeight.Bold
)
}
}
OutlinedButton(
onClick = {
context.startService(Intent(context, TimerForegroundService::class.java).apply {
action = if (isBreak) TimerForegroundService.ACTION_SKIP_BREAK else TimerForegroundService.ACTION_STOP
})
},
modifier = Modifier.weight(1f)
) {
Text(
text = if (isBreak) "Skip Break" else "Abandon Slot",
color = Color(0xFFFF6B6B),
fontWeight = FontWeight.Bold
)
}
}
}
}
}
// Offline Procedural Focus Sound Bar
Card(
colors = CardDefaults.cardColors(containerColor = exam.surfaceCard),
shape = RoundedCornerShape(16.dp),
modifier = Modifier.fillMaxWidth()
) {
Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
Text(
text = "🎧 Offline Focus Soundscape",
color = Color.White.copy(alpha = 0.85f),
fontWeight = FontWeight.Bold,
fontSize = 13.sp
)
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
SoundMode.entries.forEach { mode ->
val active = soundMode == mode
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(10.dp))
.background(if (active) exam.accentColor else Color.White.copy(alpha = 0.06f))
.clickable { onSoundChange(mode) }
.padding(vertical = 9.dp),
contentAlignment = Alignment.Center
) {
Text(
text = mode.label,
color = if (active) Color.Black else Color.White,
fontSize = 12.sp,
fontWeight = FontWeight.Bold
)
}
}
}
}
}
}
}
@Composable
fun OddMilestonesTab(exam: ExamType, todaySlots: Int) {
val oddSlots = listOf(1, 3, 5, 7, 9)
Column(
modifier = Modifier
.fillMaxSize()
.verticalScroll(rememberScrollState())
.padding(16.dp),
verticalArrangement = Arrangement.spacedBy(12.dp)
) {
Text(
text = "${exam.title} • Odd-90 Rank Ladder",
color = Color.White,
fontSize = 18.sp,
fontWeight = FontWeight.ExtraBold
)
Text(
text = "Each slot equals 90 minutes of uninterrupted deep work. Unlock higher aspirant ranks at 1, 3, 5, 7, and 9 slots daily.",
color = Color.White.copy(alpha = 0.65f),
fontSize = 13.sp
)
// 9-Slot Visual Progress Bar
Row(
modifier = Modifier
.fillMaxWidth()
.padding(vertical = 6.dp),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
for (s in 1..9) {
val done = todaySlots >= s
val isOdd = s % 2 == 1
Box(
modifier = Modifier
.weight(1f)
.height(28.dp)
.clip(RoundedCornerShape(6.dp))
.background(
when {
done && isOdd -> exam.accentColor
done -> exam.primaryColor
else -> Color.White.copy(alpha = 0.07f)
}
),
contentAlignment = Alignment.Center
) {
Text(
text = if (isOdd) "90$s" else "$s",
color = if (done && isOdd) Color.Black else Color.White.copy(alpha = 0.75f),
fontSize = 10.sp,
fontWeight = FontWeight.ExtraBold
)
}
}
}
oddSlots.forEach { req ->
val unlocked = todaySlots >= req
val info = exam.milestones[req] ?: ("90$req" to "${req * 1.5} Hours")
Card(
colors = CardDefaults.cardColors(
containerColor = if (unlocked) exam.primaryColor else exam.surfaceCard
),
shape = RoundedCornerShape(16.dp),
modifier = Modifier
.fillMaxWidth()
.border(
width = 1.dp,
color = if (unlocked) exam.accentColor else Color.White.copy(alpha = 0.08f),
shape = RoundedCornerShape(16.dp)
)
) {
Row(
modifier = Modifier
.fillMaxWidth()
.padding(16.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f)) {
Text(
text = info.first,
color = if (unlocked) exam.accentColor else Color.White,
fontWeight = FontWeight.ExtraBold,
fontSize = 16.sp
)
Spacer(Modifier.height(2.dp))
Text(
text = "${info.second} (90m × $req)",
color = Color.White.copy(alpha = 0.65f),
fontSize = 12.sp
)
}
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(
if (unlocked) Color(0xFF52B788).copy(alpha = 0.2f)
else Color.White.copy(alpha = 0.06f)
)
.padding(horizontal = 10.dp, vertical = 6.dp)

) {
Text(
text = if (unlocked) "UNLOCKED" else "LOCKED",
color = if (unlocked) Color(0xFF80ED99) else Color.White.copy(alpha = 0.45f),
fontSize = 11.sp,
fontWeight = FontWeight.ExtraBold
)
}
}
}
}
}
}
@Composable
fun SyllabusTrackerTab(
exam: ExamType,
topics: List<SyllabusTopic>,
onToggle: (String) -> Unit,
onDelete: (String) -> Unit,
onStudyTopic: (String) -> Unit
) {
val completedCount = topics.count { it.completed }
val totalCount = topics.size.coerceAtLeast(1)
val pct = ((completedCount * 100f) / totalCount).toInt()
Column(
modifier = Modifier
.fillMaxSize()
.verticalScroll(rememberScrollState())
.padding(16.dp)
.padding(bottom = 68.dp),
verticalArrangement = Arrangement.spacedBy(12.dp)
) {
// Syllabus Mastery Progress Card
Card(
colors = CardDefaults.cardColors(containerColor = exam.primaryColor),
shape = RoundedCornerShape(18.dp),
modifier = Modifier.fillMaxWidth()
) {
Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column {
Text(
text = "${exam.title} Syllabus Mastery",
color = Color.White,
fontWeight = FontWeight.ExtraBold,
fontSize = 16.sp
)
Text(
text = "$completedCount of ${topics.size} Modules Completed",
color = Color.White.copy(alpha = 0.7f),
fontSize = 12.sp
)
}
Text(
text = "$pct%",
color = exam.accentColor,
fontSize = 26.sp,
fontWeight = FontWeight.Black
)
}
LinearProgressIndicator(
progress = { completedCount.toFloat() / totalCount.toFloat() },
color = exam.accentColor,
trackColor = Color.White.copy(alpha = 0.15f),
modifier = Modifier
.fillMaxWidth()
.height(8.dp)
.clip(RoundedCornerShape(4.dp))
)
}
}
val grouped = topics.groupBy { it.subject }
grouped.forEach { (subject, subjectTopics) ->
Text(
text = subject.uppercase(),
color = exam.accentColor,
fontSize = 12.sp,
fontWeight = FontWeight.ExtraBold,
letterSpacing = 1.sp,
modifier = Modifier.padding(top = 6.dp)
)
subjectTopics.forEach { item ->
Card(
colors = CardDefaults.cardColors(containerColor = exam.surfaceCard),
shape = RoundedCornerShape(14.dp),
modifier = Modifier.fillMaxWidth()
) {
Row(
modifier = Modifier
.fillMaxWidth()
.padding(horizontal = 10.dp, vertical = 8.dp),
verticalAlignment = Alignment.CenterVertically
) {
Checkbox(
checked = item.completed,
onCheckedChange = { onToggle(item.id) },
colors = CheckboxDefaults.colors(
checkedColor = exam.accentColor,
checkmarkColor = Color.Black
)
)
Text(
text = item.topic,
color = if (item.completed) Color.White.copy(alpha = 0.45f) else Color.White,
textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None,
fontSize = 14.sp,
fontWeight = FontWeight.Medium,
maxLines = 2,
overflow = TextOverflow.Ellipsis,
modifier = Modifier
.weight(1f)
.padding(horizontal = 6.dp)
)
if (!item.completed) {
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(exam.accentColor.copy(alpha = 0.18f))
.clickable { onStudyTopic("${item.subject}: ${item.topic}") }
.padding(horizontal = 10.dp, vertical = 6.dp)
) {
Text(
text = "Focus ▶",
color = exam.accentColor,
fontSize = 11.sp,
fontWeight = FontWeight.ExtraBold
)
}
}
IconButton(onClick = { onDelete(item.id) }) {
Icon(
Icons.Default.DeleteOutline,
contentDescription = "Delete",
tint = Color.White.copy(alpha = 0.4f)
)
}
}
}
}
}
}
}
@Composable
fun AnalyticsAndLogsTab(
exam: ExamType,
storage: Storage,
todaySlots: Int,
lifetimeSlots: Int,
syllabus: List<SyllabusTopic>,
logs: List<SlotLog>
) {
val syllabusPct = if (syllabus.isEmpty()) 0 else (syllabus.count { it.completed } * 100) / syllabus.size
Column(
modifier = Modifier
.fillMaxSize()
.verticalScroll(rememberScrollState())
.padding(16.dp),
verticalArrangement = Arrangement.spacedBy(14.dp)
) {
// KPI Summary Cards
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(10.dp)
) {
StatCard(
title = "Today's Hours",
value = "${todaySlots * 1.5}h",
sub = "$todaySlots / 9 Slots",
exam = exam,
modifier = Modifier.weight(1f)
)
StatCard(
title = "Total Deep Hrs",
value = "${lifetimeSlots * 1.5}h",
sub = "$lifetimeSlots Lifetime Slots",
exam = exam,
modifier = Modifier.weight(1f)
)
StatCard(
title = "Syllabus Done",
value = "$syllabusPct%",
sub = "${syllabus.count { it.completed }}/${syllabus.size} Topics",
exam = exam,
modifier = Modifier.weight(1f)
)
}
// 28-Day GitHub-Style 90x Consistency Grid
Card(
colors = CardDefaults.cardColors(containerColor = exam.surfaceCard),
shape = RoundedCornerShape(16.dp),
modifier = Modifier.fillMaxWidth()
) {
Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
Text(
text = "28-Day Odd-90 Consistency Grid",
color = Color.White,
fontWeight = FontWeight.Bold,
fontSize = 15.sp
)
for (week in 3 downTo 0) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
for (dayOffset in 6 downTo 0) {
val totalDaysAgo = week * 7 + dayOffset
val d = LocalDate.now().minusDays(totalDaysAgo.toLong())
val s = if (totalDaysAgo == 0) todaySlots else storage.getSlotsForDate(d)
val cellColor = when {
s >= 7 -> exam.accentColor
s >= 3 -> exam.accentColor.copy(alpha = 0.6f)
s >= 1 -> exam.primaryColor
else -> Color.White.copy(alpha = 0.06f)
}
Box(
modifier = Modifier
.weight(1f)
.height(32.dp)
.clip(RoundedCornerShape(8.dp))
.background(cellColor),
contentAlignment = Alignment.Center
) {
Text(
text = if (s > 0) "90s" else "${d.dayOfMonth}",
color = if (s >= 3) Color.Black else Color.White.copy(alpha = 0.55f),
fontSize = 10.sp,
fontWeight = FontWeight.Bold
)
}
}
}
}
}
}
// Active Recall Study Journal
Card(
colors = CardDefaults.cardColors(containerColor = exam.surfaceCard),
shape = RoundedCornerShape(16.dp),
modifier = Modifier.fillMaxWidth()
) {
Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
Text(
text = "Active Recall Study Journal",
color = Color.White,
fontWeight = FontWeight.Bold,
fontSize = 15.sp
)
if (logs.isEmpty()) {
Text(
text = "Complete your first genuine 90-minute slot to log your active recall notes here.",
color = Color.White.copy(alpha = 0.55f),
fontSize = 13.sp
)
} else {
logs.forEach { item ->
Column(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(12.dp))
.background(Color.White.copy(alpha = 0.04f))
.padding(12.dp),
verticalArrangement = Arrangement.spacedBy(4.dp)
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween
) {
Text(
text = "Slot #${item.slotNumber} • ${item.goal}",
color = exam.accentColor,
fontWeight = FontWeight.Bold,
fontSize = 13.sp
)
Text(
text = item.date,
color = Color.White.copy(alpha = 0.45f),
fontSize = 11.sp
)
}
Text(
text = "Mastered: ${item.recallNote}",
color = Color.White.copy(alpha = 0.85f),
fontSize = 12.sp
)
}
}
}
}
}
}
}
@Composable
fun StatCard(title: String, value: String, sub: String, exam: ExamType, modifier: Modifier = Modifier) {
Card(
colors = CardDefaults.cardColors(containerColor = exam.surfaceCard),
shape = RoundedCornerShape(14.dp),
modifier = modifier
) {
Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
Text(title, color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
Text(value, color = exam.accentColor, fontSize = 20.sp, fontWeight = FontWeight.Black)
Text(sub, color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp)
}
}
}

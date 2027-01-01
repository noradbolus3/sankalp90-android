package com.sankalp90.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = ProTheme.BgCanvas,
                    surface = ProTheme.CardSurface
                )
            ) {
                Sankalp90CleanApp(storage = storage)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (TimerForegroundService.isRunning.value &&
            !TimerForegroundService.isPaused.value &&
            !TimerForegroundService.isBreakMode.value &&
            storage.strictMode
        ) {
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
                    "Strict Focus Violation: Left app >30s. Active 90-min slot reset!",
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
fun Sankalp90CleanApp(storage: Storage) {
    val context = LocalContext.current
    val activity = context as? Activity
    val view = LocalView.current

    var currentTab by remember { mutableIntStateOf(0) }
    var amoledFlipMode by remember { mutableStateOf(false) }

    var exam by remember { mutableStateOf(storage.selectedExam) }
    var language by remember { mutableStateOf(storage.selectedLanguage) }
    var strictMode by remember { mutableStateOf(storage.strictMode) }
    var dailyGoalSlots by remember { mutableIntStateOf(storage.dailySlotGoal) }

    var todaySlots by remember { mutableIntStateOf(storage.getTodaySlots()) }
    var lifetimeSlots by remember { mutableIntStateOf(storage.getTotalLifetimeSlots()) }
    var streakDays by remember { mutableIntStateOf(storage.getCurrentStreak()) }
    var soundMode by remember { mutableStateOf(AmbientSoundEngine.currentMode) }

    val subjects = remember(exam) { exam.chaptersBySubject.keys.toList() }
    var activeSubject by remember(exam) { mutableStateOf(subjects.firstOrNull() ?: "Core") }
    var activeStudyTag by remember { mutableStateOf(StudyModeTag.THEORY) }
    var goalInput by remember { mutableStateOf("") }
    var selectedChapterId by remember { mutableStateOf<String?>(null) }
    var recallInput by remember { mutableStateOf("") }

    var daysLeft by remember { mutableLongStateOf(storage.daysUntilExam()) }
    var dateText by remember { mutableStateOf(storage.examTargetDate) }

    var showExamSheet by remember { mutableStateOf(false) }
    var showDateDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showAddChapterDialog by remember { mutableStateOf(false) }
    var showAbortConfirm by remember { mutableStateOf(false) }

    var logs by remember { mutableStateOf(storage.getRecentLogs()) }
    var chapters by remember(exam) { mutableStateOf(storage.getChapters(exam)) }
    var subjectDist by remember(exam, todaySlots) { mutableStateOf(storage.getSubjectSlotDistribution(exam)) }

    val remainingSec by TimerForegroundService.remainingSeconds.collectAsState()
    val totalSec by TimerForegroundService.totalSeconds.collectAsState()
    val isRunning by TimerForegroundService.isRunning.collectAsState()
    val isPaused by TimerForegroundService.isPaused.collectAsState()
    val isBreak by TimerForegroundService.isBreakMode.collectAsState()
    val awaitingRecall by TimerForegroundService.awaitingRecallDialog.collectAsState()

    LaunchedEffect(amoledFlipMode) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        if (amoledFlipMode) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_USER
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    LaunchedEffect(awaitingRecall) {
        if (awaitingRecall && amoledFlipMode) {
            amoledFlipMode = false
        }
    }

    if (amoledFlipMode) {
        BackHandler { amoledFlipMode = false }
        AmoledFlipClockOverlay(
            exam = exam,
            remainingSec = remainingSec,
            todaySlots = todaySlots,
            isRunning = isRunning,
            isPaused = isPaused,
            isBreak = isBreak,
            goalText = TimerForegroundService.currentGoal.value.ifBlank {
                goalInput.ifBlank { "90-Min Ultradian Focus" }
            },
            onTogglePause = {
                if (isRunning || isPaused) {
                    val act = if (isPaused) TimerForegroundService.ACTION_RESUME else TimerForegroundService.ACTION_PAUSE
                    ContextCompat.startForegroundService(
                        context,
                        Intent(context, TimerForegroundService::class.java).apply { action = act }
                    )
                }
            },
onRotateToggle = {
val isLand = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
activity?.requestedOrientation = if (isLand) {
ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
} else {
ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
}
},
onClose = { amoledFlipMode = false }
)
return
}
val totalPossibleStages = (chapters.size * 4).coerceAtLeast(1)
val completedStages = chapters.sumOf { it.stageCount }
val overallMasteryPct = (completedStages * 100) / totalPossibleStages
Scaffold(
containerColor = ProTheme.BgCanvas,
topBar = {
// Ultra-Clean Single-Row De-cluttered Header (Zero Cramped Chips!)
Row(
modifier = Modifier
.fillMaxWidth()
.background(ProTheme.BgCanvas)
.padding(horizontal = 18.dp, vertical = 14.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
// Left: Brand + Compact Exam Selector Pill
Row(
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(10.dp)
) {
Text(
text = "Sankalp90",
color = ProTheme.TextPrimary,
fontSize = 19.sp,
fontWeight = FontWeight.Black
)
Row(
modifier = Modifier
.clip(RoundedCornerShape(50))
.background(ProTheme.CardElevated)
.border(1.dp, exam.accentColor.copy(alpha = 0.45f), RoundedCornerShape(50))
.clickable {
if (!isRunning && !isPaused) {
showExamSheet = true
} else {
Toast.makeText(context, "Finish active slot before changing exam", Toast.LENGTH_SHORT).show()
}
}
.padding(horizontal = 12.dp, vertical = 5.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(4.dp)
) {
Box(
modifier = Modifier
.size(7.dp)
.clip(CircleShape)
.background(exam.accentColor)
)
Text(
text = exam.title,
color = ProTheme.TextPrimary,
fontSize = 12.sp,
fontWeight = FontWeight.Bold,
maxLines = 1
)
Icon(
Icons.Default.KeyboardArrowDown,
contentDescription = "Switch Exam",
tint = ProTheme.TextSecondary,
modifier = Modifier.size(16.dp)
)
}
}
// Right: Clean D-Day Counter + Preferences Icon
Row(
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Box(
modifier = Modifier
.clip(RoundedCornerShape(10.dp))
.background(ProTheme.CardSurface)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(10.dp))
.clickable { showDateDialog = true }
.padding(horizontal = 10.dp, vertical = 6.dp)
) {
Text(
text = "D-$daysLeft",
color = exam.accentColor,
fontWeight = FontWeight.ExtraBold,
fontSize = 12.sp,
maxLines = 1
)
}
IconButton(
onClick = { showSettingsDialog = true },
modifier = Modifier
.size(36.dp)
.clip(RoundedCornerShape(10.dp))
.background(ProTheme.CardSurface)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(10.dp))
) {
Icon(
Icons.Default.Tune,
contentDescription = "Settings",
tint = ProTheme.TextPrimary,
modifier = Modifier.size(18.dp)
)
}
}
}
},
bottomBar = {
NavigationBar(
containerColor = ProTheme.CardSurface,
tonalElevation = 0.dp,
modifier = Modifier.border(0.5.dp, ProTheme.SubtleBorder, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
) {
val tabs = listOf(
Triple("Focus", Icons.Default.Timer, 0),
Triple("Ranks", Icons.Default.EmojiEvents, 1),
Triple("Syllabus", Icons.Default.Checklist, 2),
Triple("Insights", Icons.Default.Analytics, 3)
)
tabs.forEach { (label, icon, idx) ->
NavigationBarItem(
selected = currentTab == idx,
onClick = { currentTab = idx },
icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(21.dp)) },
label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) },
colors = NavigationBarItemDefaults.colors(
selectedIconColor = Color(0xFF0A0C10),
selectedTextColor = exam.accentColor,
indicatorColor = exam.accentColor,
unselectedIconColor = ProTheme.TextMuted,
unselectedTextColor = ProTheme.TextMuted
)
)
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
0 -> CleanFocusTab(
exam = exam,
language = language,
todaySlots = todaySlots,
dailyGoalSlots = dailyGoalSlots,
streakDays = streakDays,
masteryPct = overallMasteryPct,
remainingSec = remainingSec,
totalSec = totalSec,
isRunning = isRunning,
isPaused = isPaused,
isBreak = isBreak,
subjects = subjects,
activeSubject = activeSubject,
onSubjectChange = { activeSubject = it },
activeStudyTag = activeStudyTag,
onStudyTagChange = { activeStudyTag = it },
goalInput = goalInput,
selectedChapterId = selectedChapterId,
onGoalChange = { goalInput = it },
soundMode = soundMode,
onSoundChange = {
soundMode = it
AmbientSoundEngine.setMode(it)
},
strictMode = strictMode,
onOpenFlipClock = { amoledFlipMode = true },
onOpenChapters = { currentTab = 2 },
onRequestAbort = { showAbortConfirm = true }
)
1 -> CleanOddRanksTab(
exam = exam,
todaySlots = todaySlots,
dailyGoalSlots = dailyGoalSlots
)
2 -> CleanNtaSyllabusTab(
exam = exam,
chapters = chapters,
overallMasteryPct = overallMasteryPct,
onOpenAddChapter = { showAddChapterDialog = true },
onToggleStage = { chapterId, stageIdx ->
chapters = storage.toggleChapterStage(exam, chapterId, stageIdx)
},
onLaunchChapterSlot = { item ->
activeSubject = item.subject
goalInput = item.chapter
selectedChapterId = item.id
currentTab = 0
Toast.makeText(context, "Loaded: ${item.chapter}", Toast.LENGTH_SHORT).show()
}
)
3 -> CleanInsightsTab(
exam = exam,
storage = storage,
todaySlots = todaySlots,
lifetimeSlots = lifetimeSlots,
streakDays = streakDays,
overallMasteryPct = overallMasteryPct,
chapters = chapters,
subjectDist = subjectDist,
logs = logs
)
}
}
}
// Exam Selector Dialog (Clean YPT Style Picker)
if (showExamSheet) {
AlertDialog(
onDismissRequest = { showExamSheet = false },
containerColor = ProTheme.CardSurface,
title = { Text("Select Target Exam", color = ProTheme.TextPrimary, fontWeight = FontWeight.ExtraBold) },
text = {
Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
ExamType.entries.forEach { item ->
val active = item == exam
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(12.dp))
.background(if (active) ProTheme.CardElevated else Color.Transparent)
.border(
1.dp,
if (active) item.accentColor else ProTheme.SubtleBorder,
RoundedCornerShape(12.dp)
)
.clickable {
exam = item
storage.selectedExam = item
chapters = storage.getChapters(item)
subjectDist = storage.getSubjectSlotDistribution(item)
selectedChapterId = null
showExamSheet = false
}
.padding(horizontal = 14.dp, vertical = 12.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column {
Text(item.title, color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
Text(item.badgeTag, color = ProTheme.TextSecondary, fontSize = 11.sp)
}
Box(
modifier = Modifier
.size(12.dp)
.clip(CircleShape)
.background(item.accentColor)
)
}
}
}
},
confirmButton = {
TextButton(onClick = { showExamSheet = false }) {
Text("Close", color = ProTheme.TextSecondary)
}
}
)
}
// Preferences Dialog (Language + Daily Odd Goal + Strict Focus + DND)
if (showSettingsDialog) {
AlertDialog(
onDismissRequest = { showSettingsDialog = false },
containerColor = ProTheme.CardSurface,
title = { Text("Study Engine Settings", color = ProTheme.TextPrimary, fontWeight = FontWeight.ExtraBold) },
text = {
Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
Text("Daily Target Odd Rank", color = ProTheme.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
listOf(3, 5, 7, 9).forEach { target ->
val active = dailyGoalSlots == target
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(10.dp))
.background(if (active) exam.accentColor else ProTheme.CardElevated)
.clickable {
dailyGoalSlots = target
storage.dailySlotGoal = target
}
.padding(vertical = 8.dp),
contentAlignment = Alignment.Center
) {
Text(
text = "90$target",
color = if (active) Color.Black else ProTheme.TextPrimary,
fontWeight = FontWeight.ExtraBold,
fontSize = 12.sp
)
}
}
}
}
Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
Text("Coach & Alert Language", color = ProTheme.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
AppLanguage.entries.forEach { lang ->
val selected = lang == language
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(10.dp))
.background(if (selected) exam.accentColor else ProTheme.CardElevated)
.clickable {
language = lang
storage.selectedLanguage = lang
}
.padding(vertical = 9.dp),
contentAlignment = Alignment.Center
) {
Text(
text = lang.label,
color = if (selected) Color.Black else ProTheme.TextPrimary,
fontSize = 12.sp,
fontWeight = FontWeight.Bold,
maxLines = 1
)
}
}
}
}
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
Text("Strict Anti-Cheat Lock", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
Text("Resets 90-min slot if you leave app for >30s", color = ProTheme.TextSecondary, fontSize = 11.sp)
}
Switch(
checked = strictMode,
onCheckedChange = {
strictMode = it
storage.strictMode = it
}
)
}
OutlinedButton(
onClick = { context.startActivity(Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS)) },
modifier = Modifier.fillMaxWidth(),
shape = RoundedCornerShape(10.dp)
) {
Text("Configure Phone DND", color = exam.accentColor, fontWeight = FontWeight.Bold)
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
// Add Custom Chapter Dialog
if (showAddChapterDialog) {
var chosenSubject by remember { mutableStateOf(subjects.firstOrNull() ?: "Core") }
var chapterTitle by remember { mutableStateOf("") }
AlertDialog(
onDismissRequest = { showAddChapterDialog = false },
containerColor = ProTheme.CardSurface,
title = { Text("Add Custom Chapter", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold) },
text = {
Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
Row(
modifier = Modifier.horizontalScroll(rememberScrollState()),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
subjects.forEach { s ->
val active = s == chosenSubject
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(if (active) exam.accentColor else ProTheme.CardElevated)
.clickable { chosenSubject = s }
.padding(horizontal = 10.dp, vertical = 6.dp)
) {
Text(s, color = if (active) Color.Black else ProTheme.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
}
}
}
OutlinedTextField(
value = chapterTitle,
onValueChange = { chapterTitle = it },
placeholder = { Text("Chapter or Topic Name") },
singleLine = true,
colors = OutlinedTextFieldDefaults.colors(
focusedTextColor = ProTheme.TextPrimary,
unfocusedTextColor = ProTheme.TextPrimary,
focusedBorderColor = exam.accentColor
)
)
}
},
confirmButton = {
Button(
onClick = {
if (chapterTitle.isNotBlank()) {
chapters = storage.addCustomChapter(exam, chosenSubject, chapterTitle)
showAddChapterDialog = false
}
},
colors = ButtonDefaults.buttonColors(containerColor = exam.accentColor)
) {
Text("Add", color = Color.Black, fontWeight = FontWeight.Bold)
}
},
dismissButton = {
TextButton(onClick = { showAddChapterDialog = false }) {
Text("Cancel", color = ProTheme.TextSecondary)
}
}
)
}
// Abandon Confirmation
if (showAbortConfirm) {
AlertDialog(
onDismissRequest = { showAbortConfirm = false },
containerColor = ProTheme.CardSurface,
title = { Text("End Active 90-Min Slot?", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold) },
text = {
Text(
"Ending early discards this session and won't count toward today's Odd-90 milestone.",
color = ProTheme.TextSecondary,
fontSize = 13.sp
)
},
confirmButton = {
Button(
onClick = {
showAbortConfirm = false
context.startService(Intent(context, TimerForegroundService::class.java).apply {
action = TimerForegroundService.ACTION_STOP
})
},
colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
) {
Text("End Slot", color = Color.White, fontWeight = FontWeight.Bold)
}
},
dismissButton = {
TextButton(onClick = { showAbortConfirm = false }) {
Text("Keep Focusing", color = exam.accentColor, fontWeight = FontWeight.Bold)
}
}
)
}
// Post-90-Min Active Recall Dialog
if (awaitingRecall) {
AlertDialog(
onDismissRequest = {},
containerColor = ProTheme.CardSurface,
title = { Text("🏆 90-Min Deep Slot Complete!", color = exam.accentColor, fontWeight = FontWeight.ExtraBold) },
text = {
Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
Text(
"Active Recall: Summarize the core concept, formulas, or PYQ score from this block.",
color = ProTheme.TextSecondary,
fontSize = 13.sp
)
OutlinedTextField(
value = recallInput,
onValueChange = { recallInput = it },
placeholder = { Text("e.g. Revised NCERT tables & solved 45 MCQs") },
colors = OutlinedTextFieldDefaults.colors(
focusedTextColor = ProTheme.TextPrimary,
unfocusedTextColor = ProTheme.TextPrimary,
focusedBorderColor = exam.accentColor
)
)
}
},
confirmButton = {
Button(
onClick = {
val savedSlots = storage.incrementTodaySlot(
subject = activeSubject,
modeTag = activeStudyTag.label,
goal = TimerForegroundService.currentGoal.value.ifBlank {
goalInput.ifBlank { "90-Min Study Block" }
},
recall = recallInput.ifBlank { "Completed focused 90-minute mastery block" },
chapterId = TimerForegroundService.activeChapterId.value
)
todaySlots = savedSlots
lifetimeSlots = storage.getTotalLifetimeSlots()
streakDays = storage.getCurrentStreak()
chapters = storage.getChapters(exam)
subjectDist = storage.getSubjectSlotDistribution(exam)
logs = storage.getRecentLogs()
recallInput = ""
goalInput = ""
selectedChapterId = null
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
Text("Save & Start 20m Break", color = Color.Black, fontWeight = FontWeight.Bold)
}
}
)
}
// Exam Date Dialog
if (showDateDialog) {
AlertDialog(
onDismissRequest = { showDateDialog = false },
containerColor = ProTheme.CardSurface,
title = { Text("Target Exam Date", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold) },
text = {
Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
Text("Enter YYYY-MM-DD", color = ProTheme.TextSecondary, fontSize = 12.sp)
OutlinedTextField(
value = dateText,
onValueChange = { dateText = it },
singleLine = true,
colors = OutlinedTextFieldDefaults.colors(
focusedTextColor = ProTheme.TextPrimary,
unfocusedTextColor = ProTheme.TextPrimary,
focusedBorderColor = exam.accentColor
)
)
}
},
confirmButton = {
Button(
onClick = {
storage.examTargetDate = dateText.trim()
daysLeft = storage.daysUntilExam()
showDateDialog = false
},
colors = ButtonDefaults.buttonColors(containerColor = exam.accentColor)
) {
Text("Save", color = Color.Black, fontWeight = FontWeight.Bold)
}
}
)
}
}
// ============================================================================
// TAB 0: CLEAN SPACIOUS YPT-INSPIRED FOCUS DASHBOARD
// ============================================================================
@Composable
fun CleanFocusTab(
exam: ExamType,
language: AppLanguage,
todaySlots: Int,
dailyGoalSlots: Int,
streakDays: Int,
masteryPct: Int,
remainingSec: Long,
totalSec: Long,
isRunning: Boolean,
isPaused: Boolean,
isBreak: Boolean,
subjects: List<String>,
activeSubject: String,
onSubjectChange: (String) -> Unit,
activeStudyTag: StudyModeTag,
onStudyTagChange: (StudyModeTag) -> Unit,
goalInput: String,
selectedChapterId: String?,
onGoalChange: (String) -> Unit,
soundMode: SoundMode,
onSoundChange: (SoundMode) -> Unit,
strictMode: Boolean,
onOpenFlipClock: () -> Unit,
onOpenChapters: () -> Unit,
onRequestAbort: () -> Unit
) {
val context = LocalContext.current
Column(
modifier = Modifier
.fillMaxSize()
.verticalScroll(rememberScrollState())
.padding(horizontal = 18.dp, vertical = 10.dp),
verticalArrangement = Arrangement.spacedBy(16.dp)
) {
// YPT-Style Clean 3-Stat Today Ribbon
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(16.dp))
.background(ProTheme.CardSurface)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(16.dp))
.padding(vertical = 12.dp, horizontal = 14.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
RibbonStat("TODAY FOCUS", "${todaySlots * 1.5}h / ${dailyGoalSlots * 1.5}h", exam.accentColor)
Box(Modifier.width(1.dp).height(26.dp).background(ProTheme.SubtleBorder))
RibbonStat("ACTIVE RANK", if (todaySlots == 0) "Start 901" else "90${if (todaySlots % 2 == 0) todaySlots - 1 else todaySlots}", ProTheme.TextPrimary)
Box(Modifier.width(1.dp).height(26.dp).background(ProTheme.SubtleBorder))
RibbonStat("STREAK", "$streakDays Days", ProTheme.TextPrimary)
}
// Main Hero Timer Card (Spacious Breathing Room)
Column(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(24.dp))
.background(ProTheme.CardSurface)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(24.dp))
.padding(20.dp),
horizontalAlignment = Alignment.CenterHorizontally
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = if (isBreak) "20M RECOVERY" else "SLOT ${(todaySlots + 1).coerceAtMost(9)} OF 9",
color = if (isBreak) ProTheme.SuccessGreen else ProTheme.TextSecondary,
fontSize = 12.sp,
fontWeight = FontWeight.Bold,
letterSpacing = 1.sp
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
Icon(
Icons.Default.Fullscreen,
contentDescription = "Flip Clock",
tint = exam.accentColor,
modifier = Modifier.size(15.dp)
)
Text(
text = "Flip Clock",
color = ProTheme.TextPrimary,
fontSize = 11.sp,
fontWeight = FontWeight.SemiBold
)
}
}
Spacer(Modifier.height(20.dp))
// Clean Precision Dial
Box(
contentAlignment = Alignment.Center,
modifier = Modifier
.size(220.dp)
.clip(CircleShape)
.clickable { onOpenFlipClock() }
.padding(8.dp)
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
val mins = remainingSec / 60
val secs = remainingSec % 60
Text(
text = "%02d:%02d".format(mins, secs),
color = ProTheme.TextPrimary,
fontSize = 48.sp,
fontWeight = FontWeight.Black
)
Spacer(Modifier.height(2.dp))
Text(
text = when {
isPaused -> "PAUSED"
isBreak -> "ULTRADIAN REST"
isRunning -> activeSubject.uppercase()
else -> if (strictMode) "STRICT FOCUS READY" else "TAP FOR FULLSCREEN"
},
color = exam.accentColor,
fontSize = 10.sp,
fontWeight = FontWeight.Bold,
letterSpacing = 1.sp
)
}
}
Spacer(Modifier.height(20.dp))
if (!isRunning && !isPaused && !isBreak) {
// Subject Quick Selector
Row(
modifier = Modifier
.fillMaxWidth()
.horizontalScroll(rememberScrollState()),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
subjects.forEach { subj ->
val selected = subj == activeSubject
Box(
modifier = Modifier
.clip(RoundedCornerShape(10.dp))
.background(if (selected) exam.accentColor.copy(alpha = 0.16f) else ProTheme.CardElevated)
.border(
1.dp,
if (selected) exam.accentColor else Color.Transparent,
RoundedCornerShape(10.dp)
)
.clickable { onSubjectChange(subj) }
.padding(horizontal = 12.dp, vertical = 7.dp)
) {
Text(
text = subj,
color = if (selected) exam.accentColor else ProTheme.TextSecondary,
fontSize = 12.sp,
fontWeight = FontWeight.Bold
)
}
}
}
Spacer(Modifier.height(10.dp))
// Study Mode Tag (Theory / PYQ / Revision / Mock)
Row(
modifier = Modifier
.fillMaxWidth()
.horizontalScroll(rememberScrollState()),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
StudyModeTag.entries.forEach { tag ->
val selected = tag == activeStudyTag
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(if (selected) ProTheme.CardElevated else Color.Transparent)
.border(
1.dp,
if (selected) ProTheme.TextSecondary else ProTheme.SubtleBorder,
RoundedCornerShape(8.dp)
)
.clickable { onStudyTagChange(tag) }
.padding(horizontal = 10.dp, vertical = 5.dp)
) {
Text(
text = tag.label,
color = if (selected) ProTheme.TextPrimary else ProTheme.TextMuted,
fontSize = 11.sp,
fontWeight = FontWeight.SemiBold
)
}
}
}
Spacer(Modifier.height(12.dp))
OutlinedTextField(
value = goalInput,
onValueChange = onGoalChange,
placeholder = {
Text("Enter chapter target or pick from Syllabus...", color = ProTheme.TextMuted, fontSize = 13.sp)
},
trailingIcon = {
Text(
text = "Syllabus →",
color = exam.accentColor,
fontSize = 12.sp,
fontWeight = FontWeight.Bold,
modifier = Modifier
.clickable { onOpenChapters() }
.padding(end = 12.dp)
)
},
singleLine = true,
shape = RoundedCornerShape(14.dp),
colors = OutlinedTextFieldDefaults.colors(
focusedTextColor = ProTheme.TextPrimary,
unfocusedTextColor = ProTheme.TextPrimary,
focusedBorderColor = exam.accentColor,
unfocusedBorderColor = ProTheme.SubtleBorder
),
modifier = Modifier.fillMaxWidth()
)
Spacer(Modifier.height(14.dp))
Button(
onClick = {
if (goalInput.isBlank()) {
Toast.makeText(context, "Select a chapter from Syllabus or enter your topic!", Toast.LENGTH_SHORT).show()
} else {
ContextCompat.startForegroundService(
context,
Intent(context, TimerForegroundService::class.java).apply {
action = TimerForegroundService.ACTION_START_STUDY
putExtra("goal", "[$activeSubject] ${goalInput.trim()}")
putExtra("chapter_id", selectedChapterId)
}
)
}
},
colors = ButtonDefaults.buttonColors(containerColor = exam.accentColor),
shape = RoundedCornerShape(14.dp),
modifier = Modifier
.fillMaxWidth()
.height(52.dp)
) {
Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black)
Spacer(Modifier.width(6.dp))
Text(
text = "Start 90-Minute Focus",
color = Color.Black,
fontWeight = FontWeight.ExtraBold,
fontSize = 15.sp
)
}
} else {
Text(
text = if (isBreak) {
"Step away from screens. Drink water, rest eyes, and walk for 5 mins."
} else {
TimerForegroundService.currentGoal.value
},
color = ProTheme.TextPrimary,
fontSize = 13.sp,
fontWeight = FontWeight.SemiBold,
textAlign = TextAlign.Center,
modifier = Modifier.padding(bottom = 14.dp)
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
shape = RoundedCornerShape(12.dp),
modifier = Modifier.weight(1f).height(46.dp)
) {
Text(
text = if (isPaused) "Resume" else "Pause",
color = Color.Black,
fontWeight = FontWeight.ExtraBold
)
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
modifier = Modifier.weight(1f).height(46.dp)
) {
Text(
text = if (isBreak) "Skip Break" else "End Slot",
color = Color(0xFFF87171),
fontWeight = FontWeight.Bold
)
}
}
}
}
// Clean 2x2 Grid Focus Audio Card (Zero Text Truncation!)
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
Text(
text = "Ambient Focus Audio",
color = ProTheme.TextPrimary,
fontWeight = FontWeight.Bold,
fontSize = 13.sp
)
Text(
text = "44.1kHz Offline DSP",
color = ProTheme.TextMuted,
fontSize = 11.sp
)
}
val modes = SoundMode.entries
Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
modes.take(2).forEach { mode ->
AudioModePill(mode, soundMode == mode, exam.accentColor, Modifier.weight(1f)) {
onSoundChange(mode)
}
}
}
Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
modes.drop(2).forEach { mode ->
AudioModePill(mode, soundMode == mode, exam.accentColor, Modifier.weight(1f)) {
onSoundChange(mode)
}
}
}
}
// Subtle Coach Footer Card
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(14.dp))
.background(ProTheme.CardSurface)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(14.dp))
.padding(14.dp),
horizontalArrangement = Arrangement.spacedBy(10.dp),
verticalAlignment = Alignment.CenterVertically
) {
Box(
modifier = Modifier
.size(8.dp)
.clip(CircleShape)
.background(exam.accentColor)
)
Text(
text = exam.getMotivationalCoachMessage(masteryPct, todaySlots, language),
color = ProTheme.TextSecondary,
fontSize = 12.sp
)
}
}
}
@Composable
fun RibbonStat(label: String, value: String, valueColor: Color) {
Column(horizontalAlignment = Alignment.CenterHorizontally) {
Text(label, color = ProTheme.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
Spacer(Modifier.height(2.dp))
Text(value, color = valueColor, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
}
}
@Composable
fun AudioModePill(
mode: SoundMode,
active: Boolean,
accent: Color,
modifier: Modifier = Modifier,
onClick: () -> Unit
) {
Box(
modifier = modifier
.clip(RoundedCornerShape(10.dp))
.background(if (active) accent else ProTheme.CardElevated)
.clickable { onClick() }
.padding(vertical = 10.dp, horizontal = 8.dp),
contentAlignment = Alignment.Center
) {
Text(
text = mode.label.trim(),
color = if (active) Color.Black else ProTheme.TextPrimary,
fontSize = 12.sp,
fontWeight = FontWeight.Bold,
maxLines = 1
)
}
}
// ============================================================================
// TAB 1: DE-CLUTTERED ODD-90 RANKS LADDER (NO BROKEN LINES!)
// ============================================================================
@Composable
fun CleanOddRanksTab(exam: ExamType, todaySlots: Int, dailyGoalSlots: Int) {
val oddSlots = listOf(1, 3, 5, 7, 9)
Column(
modifier = Modifier
.fillMaxSize()
.verticalScroll(rememberScrollState())
.padding(horizontal = 18.dp, vertical = 12.dp),
verticalArrangement = Arrangement.spacedBy(12.dp)
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column {
Text("Odd-90 Daily Ranks", color = ProTheme.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
Text("Daily Target: Milestone 90$dailyGoalSlots (${dailyGoalSlots * 1.5}h)", color = ProTheme.TextSecondary, fontSize = 12.sp)
}
Text(
text = "$todaySlots / 9 Slots",
color = exam.accentColor,
fontWeight = FontWeight.Black,
fontSize = 15.sp
)
}
// Clean 9-Step Progress Strip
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
.height(30.dp)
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
oddSlots.forEach { req ->
val unlocked = todaySlots >= req
val isGoal = dailyGoalSlots == req
val info = exam.milestones[req] ?: ("90$req" to "${req * 1.5}h")
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(16.dp))
.background(ProTheme.CardSurface)
.border(
width = 1.dp,
color = if (unlocked) exam.accentColor else ProTheme.SubtleBorder,
shape = RoundedCornerShape(16.dp)
)
.padding(16.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
Text(
text = info.first,
color = if (unlocked) exam.accentColor else ProTheme.TextPrimary,
fontWeight = FontWeight.ExtraBold,
fontSize = 15.sp,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
if (isGoal) {
Box(
modifier = Modifier
.clip(RoundedCornerShape(4.dp))
.background(exam.accentColor.copy(alpha = 0.16f))
.padding(horizontal = 6.dp, vertical = 2.dp)
) {
Text("GOAL", color = exam.accentColor, fontSize = 9.sp, fontWeight = FontWeight.Black)
}
}
}
Spacer(Modifier.height(4.dp))
Text(
text = "${info.second} • $req × 90m Slots",
color = ProTheme.TextSecondary,
fontSize = 12.sp,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
}
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(if (unlocked) ProTheme.SuccessGreen.copy(alpha = 0.16f) else ProTheme.CardElevated)
.padding(horizontal = 10.dp, vertical = 6.dp)
) {
Text(
text = if (unlocked) "EARNED" else "${req * 1.5}h",
color = if (unlocked) ProTheme.SuccessGreen else ProTheme.TextMuted,
fontSize = 11.sp,
fontWeight = FontWeight.ExtraBold
)
}
}
}
}
}
// ============================================================================
// TAB 2: COMPLETE NTA CHAPTER TRACKER (LAZYCOLUMN + SEARCH + ZERO FAB OVERLAP!)
// ============================================================================
@Composable
fun CleanNtaSyllabusTab(
exam: ExamType,
chapters: List<ChapterProgress>,
overallMasteryPct: Int,
onOpenAddChapter: () -> Unit,
onToggleStage: (String, Int) -> Unit,
onLaunchChapterSlot: (ChapterProgress) -> Unit
) {
val subjects = remember(exam, chapters) { chapters.map { it.subject }.distinct() }
var selectedSubject by remember(exam) { mutableStateOf(subjects.firstOrNull() ?: "") }
var filterMode by remember { mutableIntStateOf(0) }
var searchQuery by remember { mutableStateOf("") }
val visibleChapters = remember(chapters, selectedSubject, filterMode, searchQuery) {
chapters
.filter { if (searchQuery.isNotBlank()) true else it.subject == selectedSubject }
.filter {
if (searchQuery.isBlank()) true
else it.chapter.contains(searchQuery, ignoreCase = true)
}
.filter {
when (filterMode) {
1 -> !it.isFullyMastered
2 -> it.isFullyMastered
else -> true
}
}
}
val masteredChapters = chapters.count { it.isFullyMastered }
val pyqCount = chapters.count { it.pyqDone }
LazyColumn(
modifier = Modifier.fillMaxSize(),
contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
verticalArrangement = Arrangement.spacedBy(12.dp)
) {
// Clean Summary Card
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
Column {
Text(
text = "${exam.title} Complete Syllabus",
color = ProTheme.TextPrimary,
fontWeight = FontWeight.ExtraBold,
fontSize = 16.sp
)
Text(
text = "${chapters.size} Chapters • $masteredChapters Mastered • $pyqCount PYQ Done",
color = ProTheme.TextSecondary,
fontSize = 12.sp
)
}
Text(
text = "$overallMasteryPct%",
color = exam.accentColor,
fontSize = 24.sp,
fontWeight = FontWeight.Black
)
}
LinearProgressIndicator(
progress = { overallMasteryPct / 100f },
color = exam.accentColor,
trackColor = ProTheme.CardElevated,
modifier = Modifier
.fillMaxWidth()
.height(7.dp)
.clip(RoundedCornerShape(4.dp))
)
}
}
// Search Bar + Non-Overlapping Inline "+" Button
item {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp),
verticalAlignment = Alignment.CenterVertically
) {
OutlinedTextField(
value = searchQuery,
onValueChange = { searchQuery = it },
placeholder = { Text("Search any NTA chapter...", color = ProTheme.TextMuted, fontSize = 13.sp) },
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
modifier = Modifier
.size(52.dp)
.clip(RoundedCornerShape(12.dp))
.background(exam.accentColor)
) {
Icon(Icons.Default.Add, contentDescription = "Add Chapter", tint = Color.Black)
}
}
}
// Subject Pills + Status Filter
item {
Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
Row(
modifier = Modifier.horizontalScroll(rememberScrollState()),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
subjects.forEach { subj ->
val sList = chapters.filter { it.subject == subj }
val sPct = if (sList.isEmpty()) 0 else (sList.sumOf { it.stageCount } * 100) / (sList.size * 4)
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
Text(
text = "$subj • ${sList.size} ($sPct%)",
color = if (active) Color.Black else ProTheme.TextPrimary,
fontWeight = FontWeight.Bold,
fontSize = 12.sp
)
}
}
}
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
listOf("All" to 0, "Pending" to 1, "Mastered" to 2).forEach { (label, idx) ->
val active = filterMode == idx
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(9.dp))
.background(if (active) ProTheme.CardElevated else ProTheme.CardSurface)
.border(1.dp, if (active) exam.accentColor.copy(0.5f) else ProTheme.SubtleBorder, RoundedCornerShape(9.dp))
.clickable { filterMode = idx }
.padding(vertical = 7.dp),
contentAlignment = Alignment.Center
) {
Text(
text = label,
color = if (active) exam.accentColor else ProTheme.TextSecondary,
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
}
}
}
}
// Individual Unmerged Chapter Cards
items(visibleChapters, key = { it.id }) { item ->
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
verticalArrangement = Arrangement.spacedBy(10.dp)
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
Text(
text = item.chapter,
color = ProTheme.TextPrimary,
fontWeight = FontWeight.Bold,
fontSize = 14.sp
)
Spacer(Modifier.height(2.dp))
val meta = if (item.slotsInvested > 0) {
"${item.subject} • ${item.masteryPercent}% • ${item.slotsInvested * 1.5}h Focused"
} else {
"${item.subject} • ${item.masteryPercent}% Mastered"
}
Text(
text = meta,
color = if (item.isFullyMastered) ProTheme.SuccessGreen else ProTheme.TextMuted,
fontSize = 11.sp
)
}
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(exam.accentColor.copy(alpha = 0.14f))
.border(1.dp, exam.accentColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
.clickable { onLaunchChapterSlot(item) }
.padding(horizontal = 10.dp, vertical = 6.dp)
) {
Text(
text = "90m ▶",
color = exam.accentColor,
fontSize = 11.sp,
fontWeight = FontWeight.ExtraBold
)
}
}
// 4 Clean Equal-Width Mastery Pills
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
CleanStagePill("Theory", item.theoryDone, exam.accentColor, Modifier.weight(1f)) {
onToggleStage(item.id, 0)
}
CleanStagePill("PYQs", item.pyqDone, exam.accentColor, Modifier.weight(1f)) {
onToggleStage(item.id, 1)
}
CleanStagePill("Rev 1", item.rev1Done, exam.accentColor, Modifier.weight(1f)) {
onToggleStage(item.id, 2)
}
CleanStagePill("Rev 2", item.rev2Done, ProTheme.SuccessGreen, Modifier.weight(1f)) {
onToggleStage(item.id, 3)
}
}
}
}
}
}
@Composable
fun CleanStagePill(
label: String,
done: Boolean,
accent: Color,
modifier: Modifier = Modifier,
onClick: () -> Unit
) {
Box(
modifier = modifier
.clip(RoundedCornerShape(8.dp))
.background(if (done) accent else ProTheme.CardElevated)
.clickable { onClick() }
.padding(vertical = 7.dp),
contentAlignment = Alignment.Center
) {
Text(
text = if (done) "✓ $label" else label,
color = if (done) Color.Black else ProTheme.TextSecondary,
fontSize = 11.sp,
fontWeight = FontWeight.Bold,
maxLines = 1
)
}
}
// ============================================================================
// TAB 3: YPT-STYLE SUBJECT SPLIT + 28-DAY HEATMAP + RECALL JOURNAL
// ============================================================================
@Composable
fun CleanInsightsTab(
exam: ExamType,
storage: Storage,
todaySlots: Int,
lifetimeSlots: Int,
streakDays: Int,
overallMasteryPct: Int,
chapters: List<ChapterProgress>,
subjectDist: Map<String, Int>,
logs: List<SlotLog>
) {
val masteredCount = chapters.count { it.isFullyMastered }
val totalSubjSlots = subjectDist.values.sum().coerceAtLeast(1)
Column(
modifier = Modifier
.fillMaxSize()
.verticalScroll(rememberScrollState())
.padding(horizontal = 18.dp, vertical = 12.dp),
verticalArrangement = Arrangement.spacedBy(14.dp)
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(10.dp)
) {
CleanMetricCard("Streak", "${streakDays}d", "Today: ${todaySlots * 1.5}h", exam.accentColor, Modifier.weight(1f))
CleanMetricCard("Total Focus", "${lifetimeSlots * 1.5}h", "$lifetimeSlots Slots", exam.accentColor, Modifier.weight(1f))
CleanMetricCard("Syllabus", "$overallMasteryPct%", "$masteredCount/${chapters.size} Full", exam.accentColor, Modifier.weight(1f))
}
// YPT-Inspired Subject Focus Time Breakdown
Column(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(18.dp))
.background(ProTheme.CardSurface)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(18.dp))
.padding(16.dp),
verticalArrangement = Arrangement.spacedBy(10.dp)
) {
Text("Subject Focus Distribution", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
subjectDist.forEach { (subj, count) ->
val ratio = count.toFloat() / totalSubjSlots.toFloat()
Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween
) {
Text(subj, color = ProTheme.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
Text("${count * 1.5}h ($count slots)", color = ProTheme.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
}
LinearProgressIndicator(
progress = { if (subjectDist.values.sum() == 0) 0f else ratio },
color = exam.accentColor,
trackColor = ProTheme.CardElevated,
modifier = Modifier
.fillMaxWidth()
.height(6.dp)
.clip(RoundedCornerShape(3.dp))
)
}
}
}
// 28-Day Odd-90 Matrix (Clean Fixed Strings!)
Column(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(18.dp))
.background(ProTheme.CardSurface)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(18.dp))
.padding(16.dp),
verticalArrangement = Arrangement.spacedBy(10.dp)
) {
Text("28-Day Odd-90 Consistency", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
for (week in 3 downTo 0) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
for (dayOffset in 6 downTo 0) {
val daysAgo = week * 7 + dayOffset
val d = LocalDate.now().minusDays(daysAgo.toLong())
val s = if (daysAgo == 0) todaySlots else storage.getSlotsForDate(d)
val oddRank = if (s % 2 == 0 && s > 0) s - 1 else s
val cellColor = when {
s >= 7 -> exam.accentColor
s >= 3 -> exam.accentColor.copy(alpha = 0.6f)
s >= 1 -> exam.accentColor.copy(alpha = 0.25f)
else -> ProTheme.CardElevated
}
Box(
modifier = Modifier
.weight(1f)
.height(34.dp)
.clip(RoundedCornerShape(8.dp))
.background(cellColor),
contentAlignment = Alignment.Center
) {
Text(
text = if (s > 0) "90$oddRank" else "${d.dayOfMonth}",
color = if (s >= 3) Color.Black else ProTheme.TextSecondary,
fontSize = 10.sp,
fontWeight = FontWeight.ExtraBold
)
}
}
}
}
}
// Active Recall Log
Column(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(18.dp))
.background(ProTheme.CardSurface)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(18.dp))
.padding(16.dp),
verticalArrangement = Arrangement.spacedBy(10.dp)
) {
Text("Active Recall Journal", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
if (logs.isEmpty()) {
Text(
text = "Complete your first 90-minute deep work slot to see your revision notes here.",
color = ProTheme.TextMuted,
fontSize = 12.sp
)
} else {
logs.forEach { item ->
Column(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(12.dp))
.background(ProTheme.CardElevated)
.padding(12.dp),
verticalArrangement = Arrangement.spacedBy(4.dp)
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = "Slot #${item.slotNumber} • ${item.modeTag}",
color = exam.accentColor,
fontWeight = FontWeight.Bold,
fontSize = 12.sp
)
Text(text = item.date, color = ProTheme.TextMuted, fontSize = 11.sp)
}
Text(text = item.goal, color = ProTheme.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
Text(text = "Recall: ${item.recallNote}", color = ProTheme.TextSecondary, fontSize = 12.sp)
}
}
}
}
}
}
@Composable
fun CleanMetricCard(title: String, value: String, sub: String, accent: Color, modifier: Modifier = Modifier) {
Column(
modifier = modifier
.clip(RoundedCornerShape(16.dp))
.background(ProTheme.CardSurface)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(16.dp))
.padding(12.dp),
verticalArrangement = Arrangement.spacedBy(2.dp)
) {
Text(title, color = ProTheme.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
Text(value, color = accent, fontSize = 20.sp, fontWeight = FontWeight.Black)
Text(sub, color = ProTheme.TextSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
}
}
// ============================================================================
// AMOLED PITCH-BLACK 3D CALENDAR FLIP CLOCK (PORTRAIT & LANDSCAPE)
// ============================================================================
@Composable
fun AmoledFlipClockOverlay(
exam: ExamType,
remainingSec: Long,
todaySlots: Int,
isRunning: Boolean,
isPaused: Boolean,
isBreak: Boolean,
goalText: String,
onTogglePause: () -> Unit,
onRotateToggle: () -> Unit,
onClose: () -> Unit
) {
val config = LocalConfiguration.current
val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE
val minsStr = "%02d".format(remainingSec / 60)
val secsStr = "%02d".format(remainingSec % 60)
Box(
modifier = Modifier
.fillMaxSize()
.background(Color.Black)
.padding(20.dp)
) {
Row(
modifier = Modifier
.fillMaxWidth()
.align(Alignment.TopCenter),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f)) {
Text(
text = if (isBreak) "20-MIN ULTRADIAN RECOVERY" else "${exam.title} • SLOT ${(todaySlots + 1).coerceAtMost(9)}/9",
color = exam.accentColor.copy(alpha = 0.85f),
fontSize = 12.sp,
fontWeight = FontWeight.ExtraBold,
letterSpacing = 1.5.sp
)
Text(
text = goalText,
color = Color.White.copy(alpha = 0.45f),
fontSize = 12.sp,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
}
Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
IconButton(
onClick = onRotateToggle,
modifier = Modifier
.size(40.dp)
.clip(CircleShape)
.background(Color(0xFF141414))
) {
Icon(Icons.Default.ScreenRotation, contentDescription = "Rotate", tint = Color.White.copy(alpha = 0.8f))
}
IconButton(
onClick = onClose,
modifier = Modifier
.size(40.dp)
.clip(CircleShape)
.background(Color(0xFF141414))
) {
Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White.copy(alpha = 0.8f))
}
}
}
if (isLandscape) {
Row(
modifier = Modifier.align(Alignment.Center),
horizontalArrangement = Arrangement.spacedBy(24.dp),
verticalAlignment = Alignment.CenterVertically
) {
CalendarFlipCard(minsStr, "MINUTES", exam.accentColor, 220.dp, 195.dp, 102.sp)
Text(":", color = exam.accentColor.copy(alpha = 0.6f), fontSize = 72.sp, fontWeight = FontWeight.Black)
CalendarFlipCard(secsStr, "SECONDS", Color.White, 220.dp, 195.dp, 102.sp)
}
} else {
Column(
modifier = Modifier.align(Alignment.Center),
verticalArrangement = Arrangement.spacedBy(22.dp),
horizontalAlignment = Alignment.CenterHorizontally
) {
CalendarFlipCard(minsStr, "MINUTES", exam.accentColor, 255.dp, 210.dp, 110.sp)
CalendarFlipCard(secsStr, "SECONDS", Color.White, 255.dp, 210.dp, 110.sp)
}
}
if (isRunning || isPaused) {
Row(
modifier = Modifier
.align(Alignment.BottomCenter)
.clip(RoundedCornerShape(50))
.background(Color(0xFF121212))
.border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
.clickable { onTogglePause() }
.padding(horizontal = 24.dp, vertical = 10.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Icon(
imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
contentDescription = null,
tint = exam.accentColor,
modifier = Modifier.size(18.dp)
)
Text(
text = if (isPaused) "RESUME FOCUS" else "PAUSE",
color = Color.White.copy(alpha = 0.85f),
fontSize = 12.sp,
fontWeight = FontWeight.ExtraBold,
letterSpacing = 1.5.sp
)
}
} else {
Text(
text = "TAP ROTATE ICON FOR LANDSCAPE DESK CLOCK",
color = Color.White.copy(alpha = 0.35f),
fontSize = 10.sp,
fontWeight = FontWeight.Bold,
letterSpacing = 1.sp,
modifier = Modifier.align(Alignment.BottomCenter)
)
}
}
}
@Composable
fun CalendarFlipCard(
value: String,
unitLabel: String,
accentColor: Color,
cardWidth: Dp,
cardHeight: Dp,
digitSize: TextUnit
) {
val flipRotation = remember { Animatable(0f) }
LaunchedEffect(value) {
flipRotation.snapTo(-85f)
flipRotation.animateTo(
targetValue = 0f,
animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
)
}
Box(
modifier = Modifier
.width(cardWidth)
.height(cardHeight)
.graphicsLayer {
rotationX = flipRotation.value
cameraDistance = 16f * density
}
.clip(RoundedCornerShape(24.dp))
.background(Color(0xFF0E0F12))
.border(1.5.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(24.dp)),
contentAlignment = Alignment.Center
) {
Box(
modifier = Modifier
.fillMaxWidth()
.fillMaxHeight(0.5f)
.align(Alignment.TopCenter)
.background(Color.White.copy(alpha = 0.025f))
)
Box(
modifier = Modifier
.fillMaxWidth()
.height(2.dp)
.background(Color.Black.copy(alpha = 0.88f))
.align(Alignment.Center)
)
Box(
modifier = Modifier
.size(width = 6.dp, height = 16.dp)
.clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
.background(Color.Black)
.align(Alignment.CenterStart)
)
Box(
modifier = Modifier
.size(width = 6.dp, height = 16.dp)
.clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
.background(Color.Black)
.align(Alignment.CenterEnd)
)
Text(
text = value,
color = accentColor,
fontSize = digitSize,
fontWeight = FontWeight.Black,
letterSpacing = 2.sp
)
Text(
text = unitLabel,
color = Color.White.copy(alpha = 0.35f),
fontSize = 10.sp,
fontWeight = FontWeight.ExtraBold,
letterSpacing = 2.sp,
modifier = Modifier
.align(Alignment.BottomCenter)
.padding(bottom = 12.dp)
)
}
}

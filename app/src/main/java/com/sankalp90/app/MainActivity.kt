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
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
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
            MaterialTheme(colorScheme = darkColorScheme()) {
                Sankalp90FlagshipApp(storage = storage)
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
                    "Strict Focus Penalty: Away for >30s. Active 90-min slot reset!",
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
fun Sankalp90FlagshipApp(storage: Storage) {
    val context = LocalContext.current
    val activity = context as? Activity
    val view = LocalView.current

    var currentTab by remember { mutableIntStateOf(0) }
    var amoledFlipMode by remember { mutableStateOf(false) }
    var exam by remember { mutableStateOf(storage.selectedExam) }
    var language by remember { mutableStateOf(storage.selectedLanguage) }
    var strictMode by remember { mutableStateOf(storage.strictMode) }

    var todaySlots by remember { mutableIntStateOf(storage.getTodaySlots()) }
    var lifetimeSlots by remember { mutableIntStateOf(storage.getTotalLifetimeSlots()) }
    var streakDays by remember { mutableIntStateOf(storage.getCurrentStreak()) }
    var soundMode by remember { mutableStateOf(AmbientSoundEngine.currentMode) }

    var goalInput by remember { mutableStateOf("") }
    var selectedChapterId by remember { mutableStateOf<String?>(null) }
    var recallInput by remember { mutableStateOf("") }

    var daysLeft by remember { mutableLongStateOf(storage.daysUntilExam()) }
    var showDateDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showAddChapterDialog by remember { mutableStateOf(false) }
    var showAbortConfirm by remember { mutableStateOf(false) }
    var dateText by remember { mutableStateOf(storage.examTargetDate) }

    var logs by remember { mutableStateOf(storage.getRecentLogs()) }
    var chapters by remember(exam) { mutableStateOf(storage.getChapters(exam)) }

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
                goalInput.ifBlank { "90-Min Deep Work" }
            },
            onTogglePause = {
                if (isRunning || isPaused) {
                    val act = if (isPaused) {
                        TimerForegroundService.ACTION_RESUME
                    } else {
                        TimerForegroundService.ACTION_PAUSE
                    }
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
        containerColor = exam.bgDark,
        topBar = {
            Column(
modifier = Modifier
.fillMaxWidth()
.background(exam.surfaceCard)
.padding(horizontal = 16.dp, vertical = 12.dp)
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f)) {
Row(verticalAlignment = Alignment.CenterVertically) {
Text(
text = "SANKALP 90",
color = exam.accentColor,
fontSize = 19.sp,
fontWeight = FontWeight.Black,
letterSpacing = 1.sp
)
Spacer(Modifier.width(8.dp))
val rankBadge = when {
todaySlots >= 9 -> "909 PEAK"
todaySlots >= 7 -> "907"
todaySlots >= 5 -> "905"
todaySlots >= 3 -> "903"
todaySlots >= 1 -> "901"
else -> "READY"
}
Box(
modifier = Modifier
.clip(RoundedCornerShape(6.dp))
.background(exam.accentColor.copy(alpha = 0.18f))
.padding(horizontal = 7.dp, vertical = 2.dp)
) {
Text(
text = rankBadge,
color = exam.accentColor,
fontSize = 10.sp,
fontWeight = FontWeight.ExtraBold
)
}
}
Text(
text = exam.subtitle,
color = Color.White.copy(alpha = 0.65f),
fontSize = 11.sp,
maxLines = 1,
overflow = TextOverflow.Ellipsis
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
fontSize = 11.sp
)
}
IconButton(
onClick = { showSettingsDialog = true },
modifier = Modifier
.size(36.dp)
.clip(CircleShape)
.background(Color.White.copy(alpha = 0.08f))
) {
Icon(Icons.Default.Tune, contentDescription = "Settings", tint = exam.accentColor)
}
}
}
Spacer(Modifier.height(10.dp))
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
if (!isRunning && !isPaused) {
exam = item
storage.selectedExam = item
chapters = storage.getChapters(item)
selectedChapterId = null
} else {
Toast.makeText(
context,
"Finish or abandon active slot before switching exam!",
Toast.LENGTH_SHORT
).show()
}
}
.padding(horizontal = 12.dp, vertical = 6.dp)
) {
Text(
text = item.title,
color = if (selected) Color(0xFF070D18) else Color.White.copy(alpha = 0.85f),
fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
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
Triple("Chapters", Icons.Default.Checklist, 2),
Triple("Analytics", Icons.Default.Analytics, 3)
)
tabs.forEach { (label, icon, idx) ->
NavigationBarItem(
selected = currentTab == idx,
onClick = { currentTab = idx },
icon = { Icon(icon, contentDescription = label) },
label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) },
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
onClick = { showAddChapterDialog = true },
containerColor = exam.accentColor,
contentColor = Color.Black
) {
Icon(Icons.Default.Add, contentDescription = "Add Chapter")
Spacer(Modifier.width(6.dp))
Text("Add Chapter", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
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
0 -> FocusEngineTab(
exam = exam,
language = language,
todaySlots = todaySlots,
masteryPct = overallMasteryPct,
remainingSec = remainingSec,
totalSec = totalSec,
isRunning = isRunning,
isPaused = isPaused,
isBreak = isBreak,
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
1 -> OddRanksLadderTab(
exam = exam,
todaySlots = todaySlots
)
2 -> SmartChapterTrackerTab(
exam = exam,
language = language,
todaySlots = todaySlots,
chapters = chapters,
overallMasteryPct = overallMasteryPct,
onToggleStage = { chapterId, stageIdx ->
chapters = storage.toggleChapterStage(exam, chapterId, stageIdx)
},
onLaunchChapterSlot = { item ->
goalInput = "${item.subject}: ${item.chapter}"
selectedChapterId = item.id
currentTab = 0
Toast.makeText(context, "Chapter locked into 90-Min Focus Slot!", Toast.LENGTH_SHORT).show()
}
)
3 -> AnalyticsTab(
exam = exam,
storage = storage,
todaySlots = todaySlots,
lifetimeSlots = lifetimeSlots,
streakDays = streakDays,
overallMasteryPct = overallMasteryPct,
chapters = chapters,
logs = logs
)
}
}
}
if (showSettingsDialog) {
AlertDialog(
onDismissRequest = { showSettingsDialog = false },
containerColor = exam.surfaceCard,
title = {
Text("Engine Preferences", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
},
text = {
Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
Text("Coach & Notification Language", color = exam.accentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
Text("Strict Anti-Cheat Lock", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
Text(
"Resets active 90-min slot if you leave the app for more than 30 seconds.",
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
OutlinedButton(
onClick = {
context.startActivity(Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS))
},
modifier = Modifier.fillMaxWidth()
) {
Text("Open Phone DND Settings", color = exam.accentColor, fontWeight = FontWeight.Bold)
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
if (showAddChapterDialog) {
val subjects = exam.chaptersBySubject.keys.toList()
var chosenSubject by remember { mutableStateOf(subjects.firstOrNull() ?: "Core") }
var chapterTitle by remember { mutableStateOf("") }
AlertDialog(
onDismissRequest = { showAddChapterDialog = false },
containerColor = exam.surfaceCard,
title = { Text("Add Custom Chapter", color = Color.White, fontWeight = FontWeight.Bold) },
text = {
Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
Text("Select Subject:", color = exam.accentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
Row(
modifier = Modifier.horizontalScroll(rememberScrollState()),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
subjects.forEach { s ->
val active = s == chosenSubject
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(if (active) exam.accentColor else Color.White.copy(alpha = 0.08f))
.clickable { chosenSubject = s }
.padding(horizontal = 10.dp, vertical = 6.dp)
) {
Text(
text = s,
color = if (active) Color.Black else Color.White,
fontSize = 12.sp,
fontWeight = FontWeight.Bold
)
}
}
}
OutlinedTextField(
value = chapterTitle,
onValueChange = { chapterTitle = it },
placeholder = { Text("Enter exact chapter name") },
singleLine = true,
colors = OutlinedTextFieldDefaults.colors(
focusedTextColor = Color.White,
unfocusedTextColor = Color.White,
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
Text("Save Chapter", color = Color.Black, fontWeight = FontWeight.Bold)
}
},
dismissButton = {
TextButton(onClick = { showAddChapterDialog = false }) {
Text("Cancel", color = Color.White.copy(alpha = 0.7f))
}
}
)
}
if (showAbortConfirm) {
AlertDialog(
onDismissRequest = { showAbortConfirm = false },
containerColor = exam.surfaceCard,
title = { Text("Abandon Active 90-Min Slot?", color = Color.White, fontWeight = FontWeight.Bold) },
text = {
Text(
"Stopping midway will discard this 90-minute slot and it won't count toward your Odd-90 rank.",
color = Color.White.copy(alpha = 0.75f),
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
Text("Abandon Slot", color = Color.White, fontWeight = FontWeight.Bold)
}
},
dismissButton = {
TextButton(onClick = { showAbortConfirm = false }) {
Text("Continue Studying", color = exam.accentColor, fontWeight = FontWeight.Bold)
}
}
)
}
if (awaitingRecall) {
AlertDialog(
onDismissRequest = {},
containerColor = exam.surfaceCard,
title = { Text("🏆 90-Minute Slot Complete!", color = exam.accentColor, fontWeight = FontWeight.ExtraBold) },
text = {
Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
Text(
"Active Recall Lock: Write 1 key concept, formula, or takeaway mastered in this 90-minute block.",
color = Color.White.copy(alpha = 0.85f),
fontSize = 13.sp
)
OutlinedTextField(
value = recallInput,
onValueChange = { recallInput = it },
placeholder = { Text("e.g. Solved 45 PYQs & revised core formulas") },
colors = OutlinedTextFieldDefaults.colors(
focusedTextColor = Color.White,
unfocusedTextColor = Color.White,
focusedBorderColor = exam.accentColor
)
)
}
},
confirmButton = {
Button(
onClick = {
val savedSlots = storage.incrementTodaySlot(
goal = TimerForegroundService.currentGoal.value.ifBlank {
goalInput.ifBlank { "Deep Study Slot" }
},
recall = recallInput.ifBlank { "Completed 90-minute deep study block" },
chapterId = TimerForegroundService.activeChapterId.value
)
todaySlots = savedSlots
lifetimeSlots = storage.getTotalLifetimeSlots()
streakDays = storage.getCurrentStreak()
chapters = storage.getChapters(exam)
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
Text("Save & Start 20m Recovery", color = Color.Black, fontWeight = FontWeight.Bold)
}
}
)
}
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
placeholder = { Text("2027-06-20") },
singleLine = true,
colors = OutlinedTextFieldDefaults.colors(
focusedTextColor = Color.White,
unfocusedTextColor = Color.White,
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
Text("Save Date", color = Color.Black, fontWeight = FontWeight.Bold)
}
}
)
}
}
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
text = if (isBreak) {
"20-MIN ULTRADIAN RECOVERY"
} else {
"${exam.title} • SLOT ${(todaySlots + 1).coerceAtMost(9)}/9"
},
color = exam.accentColor.copy(alpha = 0.85f),
fontSize = 12.sp,
fontWeight = FontWeight.ExtraBold,
letterSpacing = 1.5.sp
)
Text(
text = goalText,
color = Color.White.copy(alpha = 0.5f),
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
Icon(
Icons.Default.ScreenRotation,
contentDescription = "Rotate Portrait/Landscape",
tint = Color.White.copy(alpha = 0.8f)
)
}
IconButton(
onClick = onClose,
modifier = Modifier
.size(40.dp)
.clip(CircleShape)
.background(Color(0xFF141414))
) {
Icon(
Icons.Default.Close,
contentDescription = "Exit Flip Clock",
tint = Color.White.copy(alpha = 0.8f)
)
}
}
}
if (isLandscape) {
Row(
modifier = Modifier.align(Alignment.Center),
horizontalArrangement = Arrangement.spacedBy(24.dp),
verticalAlignment = Alignment.CenterVertically
) {
CalendarFlipCard(
value = minsStr,
unitLabel = "MINUTES",
accentColor = exam.accentColor,
cardWidth = 220.dp,
cardHeight = 200.dp,
digitSize = 104.sp
)
Text(
text = ":",
color = exam.accentColor.copy(alpha = 0.7f),
fontSize = 74.sp,
fontWeight = FontWeight.Black
)
CalendarFlipCard(
value = secsStr,
unitLabel = "SECONDS",
accentColor = Color.White,
cardWidth = 220.dp,
cardHeight = 200.dp,
digitSize = 104.sp
)
}
} else {
Column(
modifier = Modifier.align(Alignment.Center),
verticalArrangement = Arrangement.spacedBy(22.dp),
horizontalAlignment = Alignment.CenterHorizontally
) {
CalendarFlipCard(
value = minsStr,
unitLabel = "MINUTES",
accentColor = exam.accentColor,
cardWidth = 260.dp,
cardHeight = 215.dp,
digitSize = 112.sp
)
CalendarFlipCard(
value = secsStr,
unitLabel = "SECONDS",
accentColor = Color.White,
cardWidth = 260.dp,
cardHeight = 215.dp,
digitSize = 112.sp
)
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
text = "TAP ROTATE FOR DESK CLOCK • START SLOT FROM MAIN SCREEN",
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
.background(Color(0xFF0D0D0F))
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
.background(Color.Black.copy(alpha = 0.85f))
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
@Composable
fun FocusEngineTab(
exam: ExamType,
language: AppLanguage,
todaySlots: Int,
masteryPct: Int,
remainingSec: Long,
totalSec: Long,
isRunning: Boolean,
isPaused: Boolean,
isBreak: Boolean,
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
val nextOdd = listOf(1, 3, 5, 7, 9).firstOrNull { it > todaySlots } ?: 9
val nextMilestoneTitle = exam.milestones[nextOdd]?.first ?: "909 Peak"
Column(
modifier = Modifier
.fillMaxSize()
.verticalScroll(rememberScrollState())
.padding(16.dp),
horizontalAlignment = Alignment.CenterHorizontally,
verticalArrangement = Arrangement.spacedBy(14.dp)
) {
Card(
colors = CardDefaults.cardColors(containerColor = exam.primaryColor.copy(alpha = 0.55f)),
shape = RoundedCornerShape(14.dp),
modifier = Modifier
.fillMaxWidth()
.border(1.dp, exam.accentColor.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
) {
Row(
modifier = Modifier.padding(12.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(10.dp)
) {
Text("🔥", fontSize = 20.sp)
Column(modifier = Modifier.weight(1f)) {
Text(
text = "NEXT TARGET: $nextMilestoneTitle • ${todaySlots * 1.5}h Done Today",
color = exam.accentColor,
fontSize = 11.sp,
fontWeight = FontWeight.ExtraBold
)
Text(
text = exam.getMotivationalCoachMessage(masteryPct, todaySlots, language),
color = Color.White.copy(alpha = 0.9f),
fontSize = 12.sp
)
}
}
}
Card(
colors = CardDefaults.cardColors(containerColor = exam.surfaceCard),
shape = RoundedCornerShape(22.dp),
modifier = Modifier
.fillMaxWidth()
.border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(22.dp))
) {
Column(
modifier = Modifier
.fillMaxWidth()
.padding(18.dp),
horizontalAlignment = Alignment.CenterHorizontally
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = if (isBreak) "20M RECOVERY" else "SLOT ${(todaySlots + 1).coerceAtMost(9)} OF 9",
color = if (isBreak) Color(0xFF4ADE80) else exam.accentColor,
fontSize = 12.sp,
fontWeight = FontWeight.ExtraBold,
letterSpacing = 1.sp
)
Row(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(Color.Black.copy(alpha = 0.45f))
.border(1.dp, exam.accentColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
.clickable { onOpenFlipClock() }
.padding(horizontal = 10.dp, vertical = 5.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(4.dp)
) {
Icon(
Icons.Default.Fullscreen,
contentDescription = "AMOLED Flip Clock",
tint = exam.accentColor,
modifier = Modifier.size(15.dp)
)
Text(
text = "AMOLED Flip Clock",
color = exam.accentColor,
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
}
Spacer(Modifier.height(14.dp))
Box(
contentAlignment = Alignment.Center,
modifier = Modifier
.size(230.dp)
.clip(CircleShape)
.clickable { onOpenFlipClock() }
.padding(10.dp)
) {
val progress = if (totalSec > 0) remainingSec.toFloat() / totalSec.toFloat() else 1f
Canvas(modifier = Modifier.fillMaxSize()) {
drawArc(
color = Color.White.copy(alpha = 0.08f),
startAngle = -90f,
sweepAngle = 360f,
useCenter = false,
style = Stroke(width = 13.dp.toPx(), cap = StrokeCap.Round)
)
drawArc(
color = if (isBreak) Color(0xFF4ADE80) else exam.accentColor,
startAngle = -90f,
sweepAngle = 360f * progress,
useCenter = false,
style = Stroke(width = 13.dp.toPx(), cap = StrokeCap.Round)
)
}
Column(horizontalAlignment = Alignment.CenterHorizontally) {
val mins = remainingSec / 60
val secs = remainingSec % 60
Text(
text = "%02d:%02d".format(mins, secs),
color = Color.White,
fontSize = 50.sp,
fontWeight = FontWeight.Black
)
Text(
text = when {
isPaused -> "PAUSED • TAP FOR FLIP"
isRunning -> "TAP FOR BLACK FLIP CLOCK"
else -> if (strictMode) "🛡️ STRICT LOCK ON" else "TAP FOR 3D FLIP CLOCK"
},
color = exam.accentColor.copy(alpha = 0.8f),
fontSize = 10.sp,
fontWeight = FontWeight.Bold
)
}
}
Spacer(Modifier.height(14.dp))
if (!isRunning && !isPaused && !isBreak) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = "Chapter / Micro-Target",
color = Color.White,
fontWeight = FontWeight.Bold,
fontSize = 13.sp
)
Text(
text = "Pick Chapter →",
color = exam.accentColor,
fontSize = 12.sp,
fontWeight = FontWeight.ExtraBold,
modifier = Modifier.clickable { onOpenChapters() }
)
}
Spacer(Modifier.height(8.dp))
OutlinedTextField(
value = goalInput,
onValueChange = onGoalChange,
placeholder = {
Text(
"Select from Chapters tab or type target...",
color = Color.White.copy(alpha = 0.45f),
fontSize = 13.sp
)
},
singleLine = true,
shape = RoundedCornerShape(12.dp),
colors = OutlinedTextFieldDefaults.colors(
focusedTextColor = Color.White,
unfocusedTextColor = Color.White,
focusedBorderColor = exam.accentColor,
unfocusedBorderColor = Color.White.copy(alpha = 0.2f)
),
modifier = Modifier.fillMaxWidth()
)
Spacer(Modifier.height(12.dp))
Button(
onClick = {
if (goalInput.isBlank()) {
Toast.makeText(
context,
"Pick a chapter or enter your 90-minute study target first!",
Toast.LENGTH_SHORT
).show()
} else {
ContextCompat.startForegroundService(
context,
Intent(context, TimerForegroundService::class.java).apply {
action = TimerForegroundService.ACTION_START_STUDY
putExtra("goal", goalInput.trim())
putExtra("chapter_id", selectedChapterId)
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
text = if (isBreak) {
"No Reels/Shorts! Hydrate, rest your eyes (20-20-20), and walk for 5 mins."
} else {
"Target: ${TimerForegroundService.currentGoal.value}"
},
color = Color.White.copy(alpha = 0.9f),
fontSize = 13.sp,
fontWeight = FontWeight.SemiBold,
textAlign = TextAlign.Center,
modifier = Modifier.padding(bottom = 12.dp)
)
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(10.dp)
) {
if (!isBreak) {
Button(
onClick = {
val act = if (isPaused) {
TimerForegroundService.ACTION_RESUME
} else {
TimerForegroundService.ACTION_PAUSE
}
ContextCompat.startForegroundService(
context,
Intent(context, TimerForegroundService::class.java).apply { action = act }
)
},
colors = ButtonDefaults.buttonColors(containerColor = exam.accentColor),
shape = RoundedCornerShape(12.dp),
modifier = Modifier.weight(1f)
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
modifier = Modifier.weight(1f)
) {
Text(
text = if (isBreak) "Skip Break" else "Abandon",
color = Color(0xFFF87171),
fontWeight = FontWeight.Bold
)
}
}
}
}
}
Card(
colors = CardDefaults.cardColors(containerColor = exam.surfaceCard),
shape = RoundedCornerShape(16.dp),
modifier = Modifier.fillMaxWidth()
) {
Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
Text(
text = "🎧 44.1kHz Pure Focus Soundscape (Offline)",
color = Color.White,
fontWeight = FontWeight.Bold,
fontSize = 13.sp
)
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(6.dp)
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
text = mode.label.trim(),
color = if (active) Color.Black else Color.White,
fontSize = 11.sp,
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
@Composable
fun OddRanksLadderTab(exam: ExamType, todaySlots: Int) {
val oddSlots = listOf(1, 3, 5, 7, 9)
Column(
modifier = Modifier
.fillMaxSize()
.verticalScroll(rememberScrollState())
.padding(16.dp),
verticalArrangement = Arrangement.spacedBy(12.dp)
) {
Text(
text = "${exam.title} • Odd-90 Rank System",
color = Color.White,
fontSize = 18.sp,
fontWeight = FontWeight.ExtraBold
)
Text(
text = "Complete 90-minute deep study slots to climb from 901 (1.5h) to 909 (13.5h) daily.",
color = Color.White.copy(alpha = 0.65f),
fontSize = 12.sp
)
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
.clip(RoundedCornerShape(7.dp))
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
color = if (done && isOdd) Color.Black else Color.White.copy(alpha = 0.8f),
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
1.dp,
if (unlocked) exam.accentColor else Color.White.copy(alpha = 0.08f),
RoundedCornerShape(16.dp)
)
) {
Row(
modifier = Modifier
.fillMaxWidth()
.padding(16.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
Text(
text = info.first,
color = if (unlocked) exam.accentColor else Color.White,
fontWeight = FontWeight.ExtraBold,
fontSize = 15.sp
)
Spacer(Modifier.height(3.dp))
Text(
text = "${info.second} • (90m × $req)",
color = Color.White.copy(alpha = 0.65f),
fontSize = 12.sp
)
}
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(
if (unlocked) Color(0xFF4ADE80).copy(alpha = 0.2f)
else Color.White.copy(alpha = 0.06f)
)
.padding(horizontal = 10.dp, vertical = 6.dp)
) {
Text(
text = if (unlocked) "UNLOCKED" else "LOCKED",
color = if (unlocked) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.45f),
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
fun SmartChapterTrackerTab(
exam: ExamType,
language: AppLanguage,
todaySlots: Int,
chapters: List<ChapterProgress>,
overallMasteryPct: Int,
onToggleStage: (String, Int) -> Unit,
onLaunchChapterSlot: (ChapterProgress) -> Unit
) {
val subjects = remember(exam, chapters) {
chapters.map { it.subject }.distinct()
}
var selectedSubject by remember(exam) { mutableStateOf(subjects.firstOrNull() ?: "") }
var filterMode by remember { mutableIntStateOf(0) }
val fullyMasteredChapters = chapters.count { it.isFullyMastered }
val pyqDoneChapters = chapters.count { it.pyqDone }
Column(
modifier = Modifier
.fillMaxSize()
.verticalScroll(rememberScrollState())
.padding(16.dp)
.padding(bottom = 72.dp),
verticalArrangement = Arrangement.spacedBy(12.dp)
) {
Card(
colors = CardDefaults.cardColors(containerColor = exam.primaryColor),
shape = RoundedCornerShape(18.dp),
modifier = Modifier
.fillMaxWidth()
.border(1.dp, exam.accentColor.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
) {
Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f)) {
Text(
text = "${exam.title} 4-Stage Chapter Mastery",
color = Color.White,
fontWeight = FontWeight.ExtraBold,
fontSize = 16.sp
)
Text(
text = "$fullyMasteredChapters/${chapters.size} Fully Mastered • $pyqDoneChapters PYQ Practiced",
color = Color.White.copy(alpha = 0.78f),
fontSize = 12.sp
)
}
Text(
text = "$overallMasteryPct%",
color = exam.accentColor,
fontSize = 26.sp,
fontWeight = FontWeight.Black
)
}
LinearProgressIndicator(
progress = { overallMasteryPct / 100f },
color = exam.accentColor,
trackColor = Color.White.copy(alpha = 0.15f),
modifier = Modifier
.fillMaxWidth()
.height(8.dp)
.clip(RoundedCornerShape(4.dp))
)
Text(
text = exam.getMotivationalCoachMessage(overallMasteryPct, todaySlots, language),
color = exam.accentColor,
fontSize = 11.sp,
fontWeight = FontWeight.SemiBold
)
}
}
Row(
modifier = Modifier.horizontalScroll(rememberScrollState()),
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
subjects.forEach { subj ->
val subjectChapters = chapters.filter { it.subject == subj }
val subjPct = if (subjectChapters.isEmpty()) 0 else {
(subjectChapters.sumOf { it.stageCount } * 100) / (subjectChapters.size * 4)
}
val active = subj == selectedSubject
Box(
modifier = Modifier
.clip(RoundedCornerShape(10.dp))
.background(if (active) exam.accentColor else exam.surfaceCard)
.border(1.dp, exam.accentColor.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
.clickable { selectedSubject = subj }
.padding(horizontal = 12.dp, vertical = 8.dp)
) {
Text(
text = "$subj ($subjPct%)",
color = if (active) Color.Black else Color.White,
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
val filters = listOf("All Chapters" to 0, "Needs Work" to 1, "100% Mastered" to 2)
filters.forEach { (label, idx) ->
val active = filterMode == idx
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(9.dp))
.background(if (active) Color.White.copy(alpha = 0.16f) else exam.surfaceCard)
.clickable { filterMode = idx }
.padding(vertical = 7.dp),
contentAlignment = Alignment.Center
) {
Text(
text = label,
color = if (active) exam.accentColor else Color.White.copy(alpha = 0.65f),
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
}
}
val visibleChapters = chapters
.filter { it.subject == selectedSubject }
.filter {
when (filterMode) {
1 -> !it.isFullyMastered
2 -> it.isFullyMastered
else -> true
}
}
visibleChapters.forEach { item ->
Card(
colors = CardDefaults.cardColors(containerColor = exam.surfaceCard),
shape = RoundedCornerShape(16.dp),
modifier = Modifier
.fillMaxWidth()
.border(
width = 1.dp,
color = if (item.isFullyMastered) Color(0xFF4ADE80).copy(alpha = 0.5f)
else Color.White.copy(alpha = 0.07f),
shape = RoundedCornerShape(16.dp)
)
) {
Column(
modifier = Modifier
.fillMaxWidth()
.padding(14.dp),
verticalArrangement = Arrangement.spacedBy(10.dp)
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
Text(
text = item.chapter,
color = Color.White,
fontWeight = FontWeight.Bold,
fontSize = 14.sp
)
val slotTag = if (item.slotsInvested > 0) {
"${item.masteryPercent}% Mastered • ${item.slotsInvested} × 90m Slots (${item.slotsInvested * 1.5}h)"
} else {
"${item.masteryPercent}% Mastered • Tap pills below as you progress"
}
Text(
text = slotTag,
color = if (item.isFullyMastered) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.55f),
fontSize = 11.sp
)
}
Box(
modifier = Modifier
.clip(RoundedCornerShape(9.dp))
.background(exam.accentColor.copy(alpha = 0.18f))
.border(1.dp, exam.accentColor.copy(alpha = 0.6f), RoundedCornerShape(9.dp))
.clickable { onLaunchChapterSlot(item) }
.padding(horizontal = 10.dp, vertical = 6.dp)
) {
Text(
text = "Focus 90m ▶",
color = exam.accentColor,
fontSize = 11.sp,
fontWeight = FontWeight.ExtraBold
)
}
}
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
StagePill(
label = "Theory",
done = item.theoryDone,
accent = exam.accentColor,
modifier = Modifier.weight(1f),
onClick = { onToggleStage(item.id, 0) }
)
StagePill(
label = "PYQ Set",
done = item.pyqDone,
accent = exam.accentColor,
modifier = Modifier.weight(1f),
onClick = { onToggleStage(item.id, 1) }
)
StagePill(
label = "Rev 1",
done = item.rev1Done,
accent = exam.accentColor,
modifier = Modifier.weight(1f),
onClick = { onToggleStage(item.id, 2) }
)
StagePill(
label = "Rev 2",
done = item.rev2Done,
accent = Color(0xFF4ADE80),
modifier = Modifier.weight(1f),
onClick = { onToggleStage(item.id, 3) }
)
}
}
}
}
}
}
@Composable
fun StagePill(
label: String,
done: Boolean,
accent: Color,
modifier: Modifier = Modifier,
onClick: () -> Unit
) {
Box(
modifier = modifier
.clip(RoundedCornerShape(8.dp))
.background(if (done) accent else Color.White.copy(alpha = 0.06f))
.border(
1.dp,
if (done) accent else Color.White.copy(alpha = 0.12f),
RoundedCornerShape(8.dp)
)
.clickable { onClick() }
.padding(vertical = 7.dp),
contentAlignment = Alignment.Center
) {
Text(
text = if (done) "✓ $label" else label,
color = if (done) Color.Black else Color.White.copy(alpha = 0.72f),
fontSize = 11.sp,
fontWeight = FontWeight.Bold,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
}
}
@Composable
fun AnalyticsTab(
exam: ExamType,
storage: Storage,
todaySlots: Int,
lifetimeSlots: Int,
streakDays: Int,
overallMasteryPct: Int,
chapters: List<ChapterProgress>,
logs: List<SlotLog>
) {
val masteredCount = chapters.count { it.isFullyMastered }
Column(
modifier = Modifier
.fillMaxSize()
.verticalScroll(rememberScrollState())
.padding(16.dp),
verticalArrangement = Arrangement.spacedBy(14.dp)
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(10.dp)
) {
MetricCard(
title = "Streak",
value = "${streakDays}d",
sub = "Today: ${todaySlots * 1.5}h",
exam = exam,
modifier = Modifier.weight(1f)
)
MetricCard(
title = "Deep Hours",
value = "${lifetimeSlots * 1.5}h",
sub = "$lifetimeSlots Slots Done",
exam = exam,
modifier = Modifier.weight(1f)
)
MetricCard(
title = "Mastery",
value = "$overallMasteryPct%",
sub = "$masteredCount/${chapters.size} Full",
exam = exam,
modifier = Modifier.weight(1f)
)
}
Card(
colors = CardDefaults.cardColors(containerColor = exam.surfaceCard),
shape = RoundedCornerShape(16.dp),
modifier = Modifier.fillMaxWidth()
) {
Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
Text(
text = "28-Day Odd-90 Consistency Matrix",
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
val daysAgo = week * 7 + dayOffset
val d = LocalDate.now().minusDays(daysAgo.toLong())
val s = if (daysAgo == 0) todaySlots else storage.getSlotsForDate(d)
val oddDisplay = if (s % 2 == 0 && s > 0) s - 1 else s
val cellColor = when {
s >= 7 -> exam.accentColor
s >= 3 -> exam.accentColor.copy(alpha = 0.65f)
s >= 1 -> exam.primaryColor
else -> Color.White.copy(alpha = 0.06f)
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
text = if (s > 0) "90$oddDisplay" else "${d.dayOfMonth}",
color = if (s >= 3) Color.Black else Color.White.copy(alpha = 0.65f),
fontSize = 10.sp,
fontWeight = FontWeight.ExtraBold
)
}
}
}
}
}
}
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
text = "Complete your first genuine 90-minute slot to build your personal revision journal.",
color = Color.White.copy(alpha = 0.55f),
fontSize = 13.sp
)
} else {
logs.forEach { item ->
Column(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(12.dp))
.background(Color.White.copy(alpha = 0.05f))
.padding(12.dp),
verticalArrangement = Arrangement.spacedBy(4.dp)
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = "Slot #${item.slotNumber} • ${item.goal}",
color = exam.accentColor,
fontWeight = FontWeight.Bold,
fontSize = 13.sp,
modifier = Modifier.weight(1f).padding(end = 8.dp),
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
Text(
text = item.date,
color = Color.White.copy(alpha = 0.45f),
fontSize = 11.sp
)
}
Text(
text = "Recall: ${item.recallNote}",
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
fun MetricCard(title: String, value: String, sub: String, exam: ExamType, modifier: Modifier = Modifier) {
Card(
colors = CardDefaults.cardColors(containerColor = exam.surfaceCard),
shape = RoundedCornerShape(14.dp),
modifier = modifier.border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(14.dp))
) {
Column(
modifier = Modifier
.fillMaxWidth()
.padding(12.dp),
verticalArrangement = Arrangement.spacedBy(2.dp)
) {
Text(title, color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, maxLines = 1)
Text(value, color = exam.accentColor, fontSize = 20.sp, fontWeight = FontWeight.Black, maxLines = 1)
Text(sub, color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
}
}
}

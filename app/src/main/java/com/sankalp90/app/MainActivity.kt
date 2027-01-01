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
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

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
                Sankalp90V5App(storage = storage)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        val studying = (TimerForegroundService.isRunning.value || TimerForegroundService.isPaused.value) &&
            !TimerForegroundService.isBreakMode.value
        if (studying) {
            TelemetryEngine.onUserLeftApp()
            if (TimerForegroundService.isRunning.value && storage.strictMode) {
                backgroundTimestamp = System.currentTimeMillis()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        TelemetryEngine.onUserReturnedToApp(this)
        if (backgroundTimestamp > 0L && storage.strictMode) {
            val awaySec = (System.currentTimeMillis() - backgroundTimestamp) / 1000L
            backgroundTimestamp = 0L
            if (awaySec > 30 && TimerForegroundService.isRunning.value) {
                startService(Intent(this, TimerForegroundService::class.java).apply {
                    action = TimerForegroundService.ACTION_STOP
                })
                Toast.makeText(
                    this,
                    "Strict Mode Penalty: Left app >30s. Active 90-min slot reset!",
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
fun Sankalp90V5App(storage: Storage) {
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
    var soundMode by remember { mutableStateOf(AmbientSoundEngine.currentMode) }

    var chapters by remember(exam) { mutableStateOf(storage.getChapters(exam)) }
    val subjects = remember(exam) { exam.chaptersBySubject.keys.toList() }
    var activeSubject by remember(exam) { mutableStateOf(subjects.firstOrNull() ?: "Core") }

    val subjectChapters = remember(chapters, activeSubject) { chapters.filter { it.subject == activeSubject } }
    var selectedChapter by remember(exam, activeSubject, chapters) {
        mutableStateOf(subjectChapters.firstOrNull())
    }
    var selectedStage by remember { mutableStateOf(ChapterStage.THEORY) }

    // Book Question Pacer Inputs (e.g., Exercise 1 • Q.13 to Q.56)
    var bookExInput by remember { mutableStateOf("Exercise 1") }
    var fromQInput by remember { mutableStateOf("1") }
    var toQInput by remember { mutableStateOf("45") }

    var recallInput by remember { mutableStateOf("") }
    var markStageCompleteCheck by remember { mutableStateOf(true) }
    var activeXRayModal by remember { mutableStateOf<SessionAuditReport?>(null) }

    var daysLeft by remember { mutableLongStateOf(storage.daysUntilExam()) }
    var dateText by remember { mutableStateOf(storage.examTargetDate) }

    var showExamSheet by remember { mutableStateOf(false) }
    var showChapterPicker by remember { mutableStateOf(false) }
    var showDateDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showAddChapterDialog by remember { mutableStateOf(false) }
    var showAbortConfirm by remember { mutableStateOf(false) }

    var vaultItems by remember(exam) { mutableStateOf(storage.getQuestionVault(exam)) }
    var auditReports by remember { mutableStateOf(storage.getRecentAuditReports()) }

    val remainingSec by TimerForegroundService.remainingSeconds.collectAsState()
    val totalSec by TimerForegroundService.totalSeconds.collectAsState()
    val stealthClock by TimerForegroundService.stealthRealClock.collectAsState()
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
        if (awaitingRecall && amoledFlipMode) amoledFlipMode = false
    }

    if (amoledFlipMode) {
        BackHandler { amoledFlipMode = false }
        AmoledFlipClockOverlay(
            exam = exam,
            remainingSec = remainingSec,
            stealthClockText = stealthClock,
            todaySlots = todaySlots,
            isRunning = isRunning,
            isPaused = isPaused,
            isBreak = isBreak,
            goalText = TimerForegroundService.currentGoal.value.ifBlank {
                selectedChapter?.chapter ?: "90-Min Deep Work"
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
val totalStages = (chapters.size * 5).coerceAtLeast(1)
val doneStages = chapters.sumOf { it.completedStagesCount }
val overallMasteryPct = (doneStages * 100) / totalStages
Scaffold(
containerColor = ProTheme.BgCanvas,
topBar = {
Row(
modifier = Modifier
.fillMaxWidth()
.background(ProTheme.BgCanvas)
.padding(horizontal = 18.dp, vertical = 14.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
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
if (!isRunning && !isPaused) showExamSheet = true
else Toast.makeText(context, "Finish slot before switching exam", Toast.LENGTH_SHORT).show()
}
.padding(horizontal = 12.dp, vertical = 5.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(4.dp)
) {
Box(Modifier.size(7.dp).clip(CircleShape).background(exam.accentColor))
Text(exam.title, color = ProTheme.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = ProTheme.TextSecondary, modifier = Modifier.size(15.dp))
}
}
// Subtle Stealth Real-Time Clock + D-Day + Settings
Row(
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Text(
text = stealthClock,
color = ProTheme.TextMuted,
fontSize = 12.sp,
fontWeight = FontWeight.SemiBold
)
Box(
modifier = Modifier
.clip(RoundedCornerShape(10.dp))
.background(ProTheme.CardSurface)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(10.dp))
.clickable { showDateDialog = true }
.padding(horizontal = 9.dp, vertical = 6.dp)
) {
Text("D-$daysLeft", color = exam.accentColor, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
}
IconButton(
onClick = { showSettingsDialog = true },
modifier = Modifier
.size(34.dp)
.clip(RoundedCornerShape(10.dp))
.background(ProTheme.CardSurface)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(10.dp))
) {
Icon(Icons.Default.Tune, contentDescription = "Settings", tint = ProTheme.TextPrimary, modifier = Modifier.size(17.dp))
}
}
}
},
bottomBar = {
NavigationBar(
containerColor = ProTheme.CardSurface,
tonalElevation = 0.dp
) {
val tabs = listOf(
Triple("Focus", Icons.Default.Timer, 0),
Triple("Chapters", Icons.Default.Checklist, 1),
Triple("Vault & 90x", Icons.Default.Bookmarks, 2),
Triple("AIR & X-Ray", Icons.Default.Analytics, 3)
)
tabs.forEach { (label, icon, idx) ->
NavigationBarItem(
selected = currentTab == idx,
onClick = { currentTab = idx },
icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp)) },
label = { Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1) },
colors = NavigationBarItemDefaults.colors(
selectedIconColor = Color.Black,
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
0 -> FocusAndPacerTab(
exam = exam,
todaySlots = todaySlots,
dailyGoalSlots = dailyGoalSlots,
remainingSec = remainingSec,
totalSec = totalSec,
stealthClock = stealthClock,
isRunning = isRunning,
isPaused = isPaused,
isBreak = isBreak,
subjects = subjects,
activeSubject = activeSubject,
onSubjectChange = { subj ->
activeSubject = subj
selectedChapter = chapters.firstOrNull { it.subject == subj }
},
selectedChapter = selectedChapter,
onPickChapterClick = { showChapterPicker = true },
selectedStage = selectedStage,
onStageChange = { selectedStage = it },
bookExInput = bookExInput,
onBookExChange = { bookExInput = it },
fromQInput = fromQInput,
onFromQChange = { fromQInput = it },
toQInput = toQInput,
onToQChange = { toQInput = it },
soundMode = soundMode,
onSoundChange = {
soundMode = it
AmbientSoundEngine.setMode(it)
},
onOpenFlipClock = { amoledFlipMode = true },
onRequestAbort = { showAbortConfirm = true }
)
1 -> FiveStageChaptersTab(
exam = exam,
chapters = chapters,
overallMasteryPct = overallMasteryPct,
onOpenAddChapter = { showAddChapterDialog = true },
onToggleStage = { chapId, stIdx ->
chapters = storage.toggleChapterStage(exam, chapId, stIdx)
},
onLaunchStageSlot = { item, stage ->
activeSubject = item.subject
selectedChapter = item
selectedStage = stage
currentTab = 0
Toast.makeText(context, "${stage.shortLabel} locked: ${item.chapter}", Toast.LENGTH_SHORT).show()
}
)
2 -> VaultAndRanksTab(
exam = exam,
todaySlots = todaySlots,
dailyGoalSlots = dailyGoalSlots,
vaultItems = vaultItems,
onToggleResolved = { id ->
vaultItems = storage.toggleVaultItemResolved(exam, id)
}
)
3 -> StandingAndXRayTab(
exam = exam,
storage = storage,
todaySlots = todaySlots,
daysLeft = daysLeft,
chapters = chapters,
audits = auditReports,
onInspectAudit = { activeXRayModal = it }
)
}
}
}
// Chapter Quick Picker Modal
if (showChapterPicker) {
AlertDialog(
onDismissRequest = { showChapterPicker = false },
containerColor = ProTheme.CardSurface,
title = { Text("Select $activeSubject Chapter", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold) },
text = {
Column(
modifier = Modifier
.heightIn(max = 360.dp)
.verticalScroll(rememberScrollState()),
verticalArrangement = Arrangement.spacedBy(6.dp)
) {
subjectChapters.forEach { ch ->
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(10.dp))
.background(if (selectedChapter?.id == ch.id) ProTheme.CardElevated else Color.Transparent)
.clickable {
selectedChapter = ch
showChapterPicker = false
}
.padding(10.dp),
horizontalArrangement = Arrangement.SpaceBetween
) {
Text(ch.chapter, color = ProTheme.TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
Text("${ch.masteryPercent}%", color = exam.accentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
}
}
}
},
confirmButton = {
TextButton(onClick = { showChapterPicker = false }) { Text("Close", color = ProTheme.TextSecondary) }
}
)
}
// Exam Switcher Sheet
if (showExamSheet) {
AlertDialog(
onDismissRequest = { showExamSheet = false },
containerColor = ProTheme.CardSurface,
title = { Text("Select Target Exam", color = ProTheme.TextPrimary, fontWeight = FontWeight.ExtraBold) },
text = {
Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
ExamType.entries.forEach { item ->
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(12.dp))
.background(if (item == exam) ProTheme.CardElevated else Color.Transparent)
.border(1.dp, if (item == exam) item.accentColor else ProTheme.SubtleBorder, RoundedCornerShape(12.dp))
.clickable {
exam = item
storage.selectedExam = item
chapters = storage.getChapters(item)
vaultItems = storage.getQuestionVault(item)
showExamSheet = false
}
.padding(12.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column {
Text(item.title, color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
Text(item.badgeTag, color = ProTheme.TextSecondary, fontSize = 11.sp)
}
Box(Modifier.size(10.dp).clip(CircleShape).background(item.accentColor))
}
}
}
},
confirmButton = {
TextButton(onClick = { showExamSheet = false }) { Text("Close", color = ProTheme.TextSecondary) }
}
)
}
// Settings Dialog (Includes Usage Access Permission Shortcut for Real App Names in X-Ray!)
if (showSettingsDialog) {
val hasUsagePerm = remember { TelemetryEngine.hasUsageAccessPermission(context) }
AlertDialog(
onDismissRequest = { showSettingsDialog = false },
containerColor = ProTheme.CardSurface,
title = { Text("Engine & Telemetry Settings", color = ProTheme.TextPrimary, fontWeight = FontWeight.ExtraBold) },
text = {
Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
Text("Daily Target Odd Rank", color = ProTheme.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
listOf(3, 5, 7, 9).forEach { t ->
val active = dailyGoalSlots == t
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(10.dp))
.background(if (active) exam.accentColor else ProTheme.CardElevated)
.clickable {
dailyGoalSlots = t
storage.dailySlotGoal = t
}
.padding(vertical = 8.dp),
contentAlignment = Alignment.Center
) {
Text("90$t", color = if (active) Color.Black else ProTheme.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
}
}
}
Text("Alert Language", color = ProTheme.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
AppLanguage.entries.forEach { lang ->
val sel = lang == language
Box(
modifier = Modifier
.weight(1f)
.clip(RoundedCornerShape(10.dp))
.background(if (sel) exam.accentColor else ProTheme.CardElevated)
.clickable {
language = lang
storage.selectedLanguage = lang
}
.padding(vertical = 8.dp),
contentAlignment = Alignment.Center
) {
Text(lang.label, color = if (sel) Color.Black else ProTheme.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
}
}
}
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
Text("Strict 30s Anti-Cheat Lock", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
Text("Resets slot if outside app >30s", color = ProTheme.TextSecondary, fontSize = 11.sp)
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
onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
modifier = Modifier.fillMaxWidth()
) {
Text(
text = if (hasUsagePerm) "✓ External App X-Ray Enabled" else "Enable App-Usage X-Ray Tracking",
color = if (hasUsagePerm) ProTheme.SuccessGreen else exam.accentColor,
fontWeight = FontWeight.Bold,
fontSize = 12.sp
)
}
}
},
confirmButton = {
Button(onClick = { showSettingsDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = exam.accentColor)) {
Text("Done", color = Color.Black, fontWeight = FontWeight.Bold)
}
}
)
}
// Add Custom Chapter
if (showAddChapterDialog) {
var chosenSubject by remember { mutableStateOf(subjects.firstOrNull() ?: "Core") }
var chapterTitle by remember { mutableStateOf("") }
AlertDialog(
onDismissRequest = { showAddChapterDialog = false },
containerColor = ProTheme.CardSurface,
title = { Text("Add Custom Chapter", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold) },
text = {
Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
subjects.forEach { s ->
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(if (s == chosenSubject) exam.accentColor else ProTheme.CardElevated)
.clickable { chosenSubject = s }
.padding(horizontal = 10.dp, vertical = 6.dp)
) {
Text(s, color = if (s == chosenSubject) Color.Black else ProTheme.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
}
}
}
OutlinedTextField(
value = chapterTitle,
onValueChange = { chapterTitle = it },
placeholder = { Text("Chapter Name") },
singleLine = true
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
}
)
}
// Abandon Confirmation
if (showAbortConfirm) {
AlertDialog(
onDismissRequest = { showAbortConfirm = false },
containerColor = ProTheme.CardSurface,
title = { Text("End Active 90-Min Slot?", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold) },
text = { Text("Ending midway discards this session.", color = ProTheme.TextSecondary) },
confirmButton = {
Button(
onClick = {
showAbortConfirm = false
context.startService(Intent(context, TimerForegroundService::class.java).apply {
action = TimerForegroundService.ACTION_STOP
})
},
colors = ButtonDefaults.buttonColors(containerColor = ProTheme.DangerRed)
) {
Text("End Slot", color = Color.White, fontWeight = FontWeight.Bold)
}
},
dismissButton = {
TextButton(onClick = { showAbortConfirm = false }) {
Text("Keep Studying", color = exam.accentColor)
}
}
)
}
// Post-Slot Completion: Answer-Key Quick Tap Checker + Active Recall -> Launches X-Ray Report!
if (awaitingRecall) {
val attempts by QuestionPacerEngine.completedAttempts.collectAsState()
val activeStage = TimerForegroundService.currentStage.value
AlertDialog(
onDismissRequest = {},
containerColor = ProTheme.CardSurface,
title = { Text("🏆 90m ${activeStage.shortLabel} Complete!", color = exam.accentColor, fontWeight = FontWeight.ExtraBold) },
text = {
Column(
modifier = Modifier.verticalScroll(rememberScrollState()),
verticalArrangement = Arrangement.spacedBy(10.dp)
) {
if (attempts.isNotEmpty()) {
Text(
text = "Answer-Key Check: Tap question numbers that were WRONG in your book key:",
color = ProTheme.TextPrimary,
fontSize = 12.sp,
fontWeight = FontWeight.Bold
)
Row(
modifier = Modifier.horizontalScroll(rememberScrollState()),
horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
attempts.filter { !it.isDoubt }.forEach { att ->
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(if (att.isWrong) ProTheme.DangerRed else ProTheme.CardElevated)
.clickable { QuestionPacerEngine.toggleWrongInAnswerKeyCheck(att.questionNumber) }
.padding(horizontal = 10.dp, vertical = 6.dp)
) {
Text(
text = "Q.${att.questionNumber}",
color = Color.White,
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
}
}
}
Row(verticalAlignment = Alignment.CenterVertically) {
Checkbox(
checked = markStageCompleteCheck,
onCheckedChange = { markStageCompleteCheck = it }
)
Text(
text = "Mark ${activeStage.shortLabel} stage completed for this chapter",
color = ProTheme.TextPrimary,
fontSize = 12.sp
)
}
OutlinedTextField(
value = recallInput,
onValueChange = { recallInput = it },
placeholder = { Text("1-Line Active Recall Takeaway...") }
)
}
},
confirmButton = {
Button(
onClick = {
val subj = TimerForegroundService.currentSubject.value
val chapName = TimerForegroundService.currentChapterName.value
val chapId = TimerForegroundService.activeChapterId.value ?: ""
val pacerSummary = QuestionPacerEngine.buildSummary(
examName = exam.name,
subject = subj,
chapterId = chapId,
chapterName = chapName
)
val audit = TelemetryEngine.finalizeSlotAudit(
slotNumber = todaySlots + 1,
subject = subj,
chapterName = chapName,
stageLabel = activeStage.shortLabel,
pureStudySec = TimerForegroundService.STUDY_DURATION_SEC,
qAttempted = pacerSummary.totalAttempted,
qCorrect = pacerSummary.correctCount,
avgQSec = pacerSummary.avgSecPerQ,
starredCount = pacerSummary.starredCount,
doubtCount = pacerSummary.doubtCount,
recallNote = recallInput.ifBlank { "Completed 90m ${activeStage.shortLabel} block" }
)
val savedSlots = storage.recordCompletedSlot(
exam = exam,
subject = subj,
chapterId = chapId.ifBlank { null },
stage = activeStage,
auditReport = audit,
qSolved = pacerSummary.solvedCount,
qCorrect = pacerSummary.correctCount,
qTotalSec = pacerSummary.totalQuestionSec,
vaultItems = pacerSummary.vaultItemsToSave,
markStageCompleted = markStageCompleteCheck
)
todaySlots = savedSlots
chapters = storage.getChapters(exam)
vaultItems = storage.getQuestionVault(exam)
auditReports = storage.getRecentAuditReports()
recallInput = ""
QuestionPacerEngine.stopAndReset()
TimerForegroundService.awaitingRecallDialog.value = false
TimerForegroundService.triggerMilestoneNotification(context, savedSlots)
activeXRayModal = audit.copy(slotNumber = savedSlots)
ContextCompat.startForegroundService(
context,
Intent(context, TimerForegroundService::class.java).apply {
action = TimerForegroundService.ACTION_START_BREAK
}
)
},
colors = ButtonDefaults.buttonColors(containerColor = exam.accentColor)
) {
Text("View Unfiltered X-Ray Report", color = Color.Black, fontWeight = FontWeight.ExtraBold)
}
}
)
}
// Immediate Post-Slot Unfiltered X-Ray Report Modal
activeXRayModal?.let { report ->
UnfilteredXRayReportDialog(
report = report,
accentColor = exam.accentColor,
onDismiss = { activeXRayModal = null }
)
}
if (showDateDialog) {
AlertDialog(
onDismissRequest = { showDateDialog = false },
containerColor = ProTheme.CardSurface,
title = { Text("Target Exam Date (YYYY-MM-DD)", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold) },
text = {
OutlinedTextField(value = dateText, onValueChange = { dateText = it }, singleLine = true)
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
// TAB 0: FOCUS + BOOK QUESTION PACER (Ex-1 Q.13 to Q.56 + 1-5★ + DOUBT)
// ============================================================================
@Composable
fun FocusAndPacerTab(
exam: ExamType,
todaySlots: Int,
dailyGoalSlots: Int,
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
Column(
modifier = Modifier
.fillMaxSize()
.verticalScroll(rememberScrollState())
.padding(horizontal = 18.dp, vertical = 10.dp),
verticalArrangement = Arrangement.spacedBy(14.dp)
) {
// Hero Timer Card
Column(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(24.dp))
.background(ProTheme.CardSurface)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(24.dp))
.padding(18.dp),
horizontalAlignment = Alignment.CenterHorizontally
) {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(
text = if (isBreak) "20M RECOVERY" else "SLOT ${(todaySlots + 1).coerceAtMost(9)}/9  •  ${todaySlots * 1.5}h/${dailyGoalSlots * 1.5}h",
color = if (isBreak) ProTheme.SuccessGreen else ProTheme.TextSecondary,
fontSize = 11.sp,
fontWeight = FontWeight.ExtraBold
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
Text("3D Flip Clock", color = ProTheme.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
}
}
Spacer(Modifier.height(14.dp))
Box(
contentAlignment = Alignment.Center,
modifier = Modifier
.size(200.dp)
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
fontSize = 44.sp,
fontWeight = FontWeight.Black
)
Text(
text = "$stealthClock  •  ${if (isPaused) "PAUSED" else selectedStage.shortLabel.uppercase()}",
color = exam.accentColor,
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
}
Spacer(Modifier.height(16.dp))
if (!isRunning && !isPaused && !isBreak) {
// 1. Subject Selector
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
.padding(horizontal = 12.dp, vertical = 7.dp)
) {
Text(subj, color = if (sel) exam.accentColor else ProTheme.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
}
}
}
Spacer(Modifier.height(10.dp))
// 2. Chapter Selector Box
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(12.dp))
.background(ProTheme.CardElevated)
.border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(12.dp))
.clickable { onPickChapterClick() }
.padding(horizontal = 14.dp, vertical = 12.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f)) {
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
// 3. Mandatory 5-Stage Mode Selector (Theory | Practice | PYQs | Rev 1 | Rev 2)
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(5.dp)
) {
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
maxLines = 1
)
}
}
}
// 4. Book Exercise & Question Range Setup (Appears when Practice or PYQs selected!)
if (selectedStage.isQuestionMode) {
Spacer(Modifier.height(12.dp))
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
text = "BOOK QUESTION PACER  •  Benchmark: ${benchmarkSec}s/Q",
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
ContextCompat.startForegroundService(
context,
Intent(context, TimerForegroundService::class.java).apply {
action = TimerForegroundService.ACTION_START_STUDY
putExtra("subject", activeSubject)
putExtra("chapter_id", chap.id)
putExtra("chapter_name", chap.chapter)
putExtra("stage_index", selectedStage.index)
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
modifier = Modifier
.fillMaxWidth()
.height(52.dp)
) {
Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black)
Spacer(Modifier.width(6.dp))
Text(
text = "Start 90m ${selectedStage.shortLabel} Slot",
color = Color.Black,
fontWeight = FontWeight.ExtraBold,
fontSize = 15.sp
)
}
} else {
// ACTIVE RUNNING SESSION CONTROLS + LIVE PER-QUESTION STOPWATCH CARD
if (pacerActive && !isBreak) {
val isSlow = qSec > targetQSec
Column(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(16.dp))
.background(ProTheme.CardElevated)
.border(
1.5.dp,
if (isSlow) ProTheme.DangerRed else exam.accentColor,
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
Text(
text = "QUESTION #$currQ (Target End: Q.$endQ)",
color = ProTheme.TextPrimary,
fontWeight = FontWeight.Black,
fontSize = 14.sp
)
Text(
text = "${qSec}s / ${targetQSec}s",
color = if (isSlow) ProTheme.DangerRed else ProTheme.SuccessGreen,
fontWeight = FontWeight.Black,
fontSize = 16.sp
)
}
if (isSlow) {
Text(
text = "Over Exam Speed Benchmark by +${qSec - targetQSec}s!",
color = ProTheme.DangerRed,
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
// 1 to 5 Star Importance Selector
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text("Importance:", color = ProTheme.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
for (s in 1..5) {
val lit = s <= qStars
Icon(
imageVector = Icons.Default.Star,
contentDescription = "$s Star",
tint = if (lit) ProTheme.WarningAmber else ProTheme.TextMuted.copy(alpha = 0.35f),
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
shape = RoundedCornerShape(10.dp),
modifier = Modifier.weight(1f)
) {
Text("Doubt / Skip", color = ProTheme.WarningAmber, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
}
Button(
onClick = { QuestionPacerEngine.submitCurrentQuestion(isDoubt = false) },
colors = ButtonDefaults.buttonColors(containerColor = exam.accentColor),
shape = RoundedCornerShape(10.dp),
modifier = Modifier.weight(1.2f)
) {
Text("Solved → Next", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
}
}
Text(
text = "Done in this slot: ${doneAttempts.count { !it.isDoubt }} Solved • ${doneAttempts.count { it.isDoubt }} Doubts • ${doneAttempts.count { it.stars > 0 }} Starred",
color = ProTheme.TextMuted,
fontSize = 11.sp
)
}
Spacer(Modifier.height(12.dp))
} else {
Text(
text = if (isBreak) "Step away from screens! Hydrate & rest your eyes." else TimerForegroundService.currentGoal.value,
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
// 2x2 Offline 44.1kHz Focus Audio Grid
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
// ============================================================================
// TAB 1: 5-STAGE CHAPTER COST LEDGER (SLOTS + REAL WALL HOURS + Q SPEED)
// ============================================================================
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
contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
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
verticalArrangement = Arrangement.spacedBy(8.dp)
) {
Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
Column {
Text("${exam.title} 5-Stage Chapter Ledger", color = ProTheme.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
val totalQ = chapters.sumOf { it.questionsSolved }
Text("${chapters.size} Chapters • $totalQ Questions Logged", color = ProTheme.TextSecondary, fontSize = 12.sp)
}
Text("$overallMasteryPct%", color = exam.accentColor, fontSize = 22.sp, fontWeight = FontWeight.Black)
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
Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
Text(item.chapter, color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
val costLine = buildString {
append("${item.masteryPercent}% • ${item.totalSlots} Slots (${"%.1f".format(item.totalWallHours)}h Real)")
if (item.questionsSolved > 0) {
append(" • ${item.questionsSolved} Qs (${item.avgSecPerQuestion}s/Q, ${item.accuracyPercent}% Acc)")
}
}
Text(costLine, color = ProTheme.TextSecondary, fontSize = 11.sp)
}
val nextSuggestedStage = when {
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
.clickable { onLaunchStageSlot(item, nextSuggestedStage) }
.padding(horizontal = 9.dp, vertical = 5.dp)
) {
Text("${nextSuggestedStage.shortLabel} ▶", color = exam.accentColor, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
}
}
// 5 Stage Pills showing Slots Spent per stage!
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

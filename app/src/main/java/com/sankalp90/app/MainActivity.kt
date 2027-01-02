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
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private lateinit var storage: Storage
    private var backgroundTimestamp: Long = 0L

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AutoNudgeScheduler.ensureScheduled(this)
        storage = Storage(this).also { it.bindContext(this) }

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
                Sankalp90V6Shell(storage = storage)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        val isActiveRunning = TimerForegroundService.isRunning.value && !TimerForegroundService.isBreakMode.value
        val isStudying = (TimerForegroundService.isRunning.value || TimerForegroundService.isPaused.value) &&
            !TimerForegroundService.isBreakMode.value

        if (isStudying) {
            TelemetryEngine.onUserLeftApp()
            val wasScreenLocked = !(getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager).isInteractive
            if (isActiveRunning) {
                // Delegate nudge to running ForegroundService so OEM never blocks it!
                startService(Intent(this, TimerForegroundService::class.java).apply {
                    action = TimerForegroundService.ACTION_USER_LEFT_UI
                    putExtra("screen_locked", wasScreenLocked)
                })
                if (!wasScreenLocked && storage.strictMode) {
                    backgroundTimestamp = System.currentTimeMillis()
                }
            }
        } else if (!TimerForegroundService.isBreakMode.value) {
            // Even if NO timer is running: pending Daily Queue or Theory->PYQ gap left half-done!
            val hasPendingQueue = DailyMissionManager.getTodayQueue(this, storage.selectedExam).any { !it.completed }
            val chaptersNow = storage.getChapters(storage.selectedExam)
            val hasStageGap = chaptersNow.any { it.theoryDone && (!it.practiceDone || !it.pyqDone) }
            if (hasPendingQueue || hasStageGap) {
                SmartNudgeEngine.fireSmartNudge(
                    context = this,
                    trigger = if (hasPendingQueue) NudgeTrigger.DAILY_TARGET_IDLE else NudgeTrigger.STAGE_GAP_PENDING,
                    storage = storage
                )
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
                    "Strict Mode Penalty: Switched apps >30s. 90-min slot reset!",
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
fun Sankalp90V6Shell(storage: Storage) {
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
    var todayQueue by remember(exam) { mutableStateOf(DailyMissionManager.getTodayQueue(context, exam)) }
    var backlogList by remember(exam) { mutableStateOf(DailyMissionManager.getUnfinishedBacklog(context, exam)) }

    val subjects = remember(exam) { exam.chaptersBySubject.keys.toList() }
    var activeSubject by remember(exam) { mutableStateOf(subjects.firstOrNull() ?: "Core") }

    val subjectChapters = remember(chapters, activeSubject) {
        chapters.filter { it.subject == activeSubject }
    }
    var selectedChapter by remember(exam, activeSubject, chapters) {
        mutableStateOf(subjectChapters.firstOrNull())
    }
    var selectedStage by remember { mutableStateOf(ChapterStage.THEORY) }

    var bookExInput by remember { mutableStateOf("Exercise 1") }
    var fromQInput by remember { mutableStateOf("1") }
    var toQInput by remember { mutableStateOf("45") }

    var recallInput by remember { mutableStateOf("") }
    var markStageCompleteCheck by remember { mutableStateOf(true) }
    var carryLeftoverQsCheck by remember { mutableStateOf(true) }
    var activeXRayModal by remember { mutableStateOf<SessionAuditReport?>(null) }

    var daysLeft by remember { mutableLongStateOf(storage.daysUntilExam()) }
    var dateText by remember { mutableStateOf(storage.examTargetDate) }

    var showMissionBuilder by remember { mutableStateOf(false) }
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

    // Keeps Stealth Real-Time Clock synced live even while timer is idle!
    LaunchedEffect(isRunning) {
        while (!isRunning) {
            TimerForegroundService.stealthRealClock.value = TelemetryEngine.currentStealthTime()
            delay(15_000L)
        }
    }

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
.statusBarsPadding()
.padding(horizontal = 16.dp, vertical = 10.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Row(
modifier = Modifier.weight(1f).padding(end = 8.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
Text(
text = "Sankalp90",
color = ProTheme.TextPrimary,
fontSize = 18.sp,
fontWeight = FontWeight.Black,
maxLines = 1,
softWrap = false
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
.padding(horizontal = 10.dp, vertical = 5.dp),
verticalAlignment = Alignment.CenterVertically,
horizontalArrangement = Arrangement.spacedBy(4.dp)
) {
Box(Modifier.size(7.dp).clip(CircleShape).background(exam.accentColor))
Text(
text = exam.title,
color = ProTheme.TextPrimary,
fontSize = 12.sp,
fontWeight = FontWeight.Bold,
maxLines = 1,
overflow = TextOverflow.Ellipsis
)
Icon(
Icons.Default.KeyboardArrowDown,
contentDescription = null,
tint = ProTheme.TextSecondary,
modifier = Modifier.size(15.dp)
)
}
}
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
.padding(horizontal = 10.dp, vertical = 6.dp),
contentAlignment = Alignment.Center
) {
Text(
text = "D-$daysLeft",
color = exam.accentColor,
fontWeight = FontWeight.ExtraBold,
fontSize = 12.sp,
maxLines = 1,
softWrap = false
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
NavigationBar(containerColor = ProTheme.CardSurface, tonalElevation = 0.dp) {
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
label = { Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) },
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
Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
when (currentTab) {
0 -> FocusAndPacerTab(
exam = exam,
todaySlots = todaySlots,
dailyGoalSlots = dailyGoalSlots,
todayQueue = todayQueue,
backlogCount = backlogList.size,
onOpenMissionPlanner = { showMissionBuilder = true },
onImportBacklog = {
todayQueue = DailyMissionManager.importBacklogToToday(context, exam)
backlogList = DailyMissionManager.getUnfinishedBacklog(context, exam)
},
onDismissBacklog = {
DailyMissionManager.dismissBacklog(context, exam)
backlogList = emptyList()
},
onLaunchQueuedSlot = { slot ->
activeSubject = slot.subject
selectedChapter = chapters.firstOrNull { it.id == slot.chapterId } ?: selectedChapter
selectedStage = slot.stage
bookExInput = slot.bookEx
fromQInput = slot.fromQ.toString()
toQInput = slot.toQ.toString()
ContextCompat.startForegroundService(
context,
Intent(context, TimerForegroundService::class.java).apply {
action = TimerForegroundService.ACTION_START_STUDY
putExtra("subject", slot.subject)
putExtra("chapter_id", slot.chapterId)
putExtra("chapter_name", slot.chapterName)
putExtra("stage_index", slot.stage.index)
putExtra("mission_slot_id", slot.id)
putExtra("goal", "[${slot.stage.shortLabel}] ${slot.chapterName}")
putExtra("enable_pacer", slot.stage.isQuestionMode)
putExtra("book_ex", slot.bookEx)
putExtra("from_q", slot.fromQ)
putExtra("to_q", slot.toQ)
putExtra("benchmark_sec", exam.targetSecFor(slot.subject))
}
)
},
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
// Student-Built Daily Target & Smart Slot Queue Builder Sheet
if (showMissionBuilder) {
DailyMissionBuilderDialog(
exam = exam,
chapters = chapters,
todayQueue = todayQueue,
dailyGoalSlots = dailyGoalSlots,
onAddTarget = { subj, chapId, chapName, stage, count, exName, fq, tq ->
todayQueue = DailyMissionManager.addTargetSlots(
context = context,
exam = exam,
subject = subj,
chapterId = chapId,
chapterName = chapName,
stage = stage,
slotsCount = count,
bookEx = exName,
fromQ = fq,
toQ = tq
)
},
onMoveOrder = { slotId, up ->
todayQueue = DailyMissionManager.moveSlotOrder(context, exam, slotId, up)
},
onSmartSort = {
val (sortedList, didChange) = DailyMissionManager.applySmartCognitiveSort(context, exam)
todayQueue = sortedList
val msg = if (didChange) {
"Smart Order Applied: Theory to Practice/PYQ to Revisions (Alternating Subjects)!"
} else if (sortedList.count { !it.completed } <= 1) {
"Add at least 2 slots to sort!"
} else {
"Already in optimal cognitive order!"
}
Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
},
onRemoveSlot = { slotId ->
todayQueue = DailyMissionManager.removeSlot(context, exam, slotId)
},
onDismiss = { showMissionBuilder = false }
)
}
if (showChapterPicker) {
AlertDialog(
onDismissRequest = { showChapterPicker = false },
containerColor = ProTheme.CardSurface,
title = { Text("Select $activeSubject Chapter", color = ProTheme.TextPrimary, fontWeight = FontWeight.Bold) },
text = {
Column(
modifier = Modifier.heightIn(max = 350.dp).verticalScroll(rememberScrollState()),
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
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Text(ch.chapter, color = ProTheme.TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f).padding(end = 8.dp))
Text("${ch.masteryPercent}%", color = exam.accentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold, softWrap = false)
}
}
}
},
confirmButton = {
TextButton(onClick = { showChapterPicker = false }) { Text("Close", color = ProTheme.TextSecondary) }
}
)
}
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
todayQueue = DailyMissionManager.getTodayQueue(context, item)
backlogList = DailyMissionManager.getUnfinishedBacklog(context, item)
showExamSheet = false
}
.padding(12.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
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
if (showSettingsDialog) {
val hasUsagePerm = remember { TelemetryEngine.hasUsageAccessPermission(context) }
AlertDialog(
onDismissRequest = { showSettingsDialog = false },
containerColor = ProTheme.CardSurface,
title = { Text("Engine & Telemetry Settings", color = ProTheme.TextPrimary, fontWeight = FontWeight.ExtraBold) },
text = {
Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
Text("Nudge & Coach Language", color = ProTheme.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
Text(lang.label, color = if (sel) Color.Black else ProTheme.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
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
Text("Resets slot if switched to other app >30s", color = ProTheme.TextSecondary, fontSize = 11.sp)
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

OutlinedButton(
onClick = {
SmartNudgeEngine.fireSmartNudge(
context = context,
trigger = NudgeTrigger.STAGE_GAP_PENDING,
storage = storage,
forceImmediate = true
)
},
modifier = Modifier.fillMaxWidth()
) {
Text(
text = "🔔 Test Live Smart Nudge Banner",
color = exam.accentColor,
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
OutlinedTextField(value = chapterTitle, onValueChange = { chapterTitle = it }, placeholder = { Text("Chapter Name") }, singleLine = true)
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
TextButton(onClick = { showAbortConfirm = false }) { Text("Keep Studying", color = exam.accentColor) }
}
)
}
if (awaitingRecall) {
val attempts by QuestionPacerEngine.completedAttempts.collectAsState()
val plannedEndQ by QuestionPacerEngine.endQuestionNo.collectAsState()
val lastAttemptedQ = attempts.maxOfOrNull { it.questionNumber } ?: 0
val hasLeftoverQs = attempts.isNotEmpty() && lastAttemptedQ in 1 until plannedEndQ
val activeStage = TimerForegroundService.currentStage.value
AlertDialog(
onDismissRequest = {},
containerColor = ProTheme.CardSurface,
title = { Text("🏆 90m ${activeStage.shortLabel} Complete!", color = exam.accentColor, fontWeight = FontWeight.ExtraBold) },
text = {
Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
if (attempts.isNotEmpty()) {
Text("Answer-Key Check: Tap WRONG question numbers:", color = ProTheme.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
attempts.filter { !it.isDoubt }.forEach { att ->
Box(
modifier = Modifier
.clip(RoundedCornerShape(8.dp))
.background(if (att.isWrong) ProTheme.DangerRed else ProTheme.CardElevated)
.clickable { QuestionPacerEngine.toggleWrongInAnswerKeyCheck(att.questionNumber) }
.padding(horizontal = 10.dp, vertical = 6.dp)
) {
Text("Q.${att.questionNumber}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
}
}
}
}
if (hasLeftoverQs) {
Row(verticalAlignment = Alignment.CenterVertically) {
Checkbox(checked = carryLeftoverQsCheck, onCheckedChange = { carryLeftoverQsCheck = it })
Text(
text = "Queue leftover Q.${lastAttemptedQ + 1}–$plannedEndQ into Next Slot",
color = ProTheme.WarningAmber,
fontSize = 12.sp,
fontWeight = FontWeight.Bold
)
}
}
Row(verticalAlignment = Alignment.CenterVertically) {
Checkbox(checked = markStageCompleteCheck, onCheckedChange = { markStageCompleteCheck = it })
Text("Mark ${activeStage.shortLabel} stage completed", color = ProTheme.TextPrimary, fontSize = 12.sp)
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
val missionSlotId = TimerForegroundService.activeMissionSlotId.value
val pacerSummary = QuestionPacerEngine.buildSummary(exam.name, subj, chapId, chapName)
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
// Complete queued slot & auto-push leftover Q.43-60 if checked!
if (!missionSlotId.isNullOrBlank()) {
val (updatedQueue, spilloverSlot) = DailyMissionManager.completeQueuedSlotAndHandleSpillover(
context = context,
exam = exam,
missionSlotId = missionSlotId,
lastSolvedQuestionNo = lastAttemptedQ,
autoCarryLeftoverQuestions = hasLeftoverQs && carryLeftoverQsCheck
)
todayQueue = updatedQueue
if (spilloverSlot != null) {
Toast.makeText(
context,
"Queued leftover Q.${spilloverSlot.fromQ}–${spilloverSlot.toQ} into next slot!",
Toast.LENGTH_SHORT
).show()
}
}
todaySlots = savedSlots
chapters = storage.getChapters(exam)
vaultItems = storage.getQuestionVault(exam)
auditReports = storage.getRecentAuditReports()
recallInput = ""
TimerForegroundService.activeMissionSlotId.value = null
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
Text("Open Performance X-Ray Receipt", color = Color.Black, fontWeight = FontWeight.ExtraBold)
}
}
)
}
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
text = { OutlinedTextField(value = dateText, onValueChange = { dateText = it }, singleLine = true) },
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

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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
            Sankalp90Screen(storage = storage)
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
                    "⚠️ Strict Mode Penalty! 30s se zyada bahar rehne par 90-min slot cancel ho gaya!",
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
fun Sankalp90Screen(storage: Storage) {
    val context = LocalContext.current
    var exam by remember { mutableStateOf(storage.selectedExam) }
    var language by remember { mutableStateOf(storage.selectedLanguage) }
    var strictMode by remember { mutableStateOf(storage.strictMode) }
    var todaySlots by remember { mutableIntStateOf(storage.getTodaySlots()) }
    var soundMode by remember { mutableStateOf(AmbientSoundEngine.currentMode) }
    var goalInput by remember { mutableStateOf("") }
    var recallInput by remember { mutableStateOf("") }
    var daysLeft by remember { mutableLongStateOf(storage.daysUntilExam()) }
    var showDateDialog by remember { mutableStateOf(false) }
    var dateText by remember { mutableStateOf(storage.examTargetDate) }
    var logs by remember { mutableStateOf(storage.getRecentLogs()) }

    val remainingSec by TimerForegroundService.remainingSeconds.collectAsState()
    val isRunning by TimerForegroundService.isRunning.collectAsState()
    val isBreak by TimerForegroundService.isBreakMode.collectAsState()
    val awaitingRecall by TimerForegroundService.awaitingRecallDialog.collectAsState()

    val oddTargets = listOf(1, 3, 5, 7, 9)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = exam.bgDark
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Header + Exam Countdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SANKALP 90",
                        color = exam.accentColor,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${exam.title} • Odd-90 Engine",
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 13.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(exam.primaryColor)
                        .clickable { showDateDialog = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "⏳ $daysLeft Days Left",
                        color = exam.accentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            // Exam Switcher Chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExamType.entries.forEach { item ->
                    val selected = item == exam
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (selected) item.accentColor else Color.White.copy(alpha = 0.08f))
                            .clickable {
                                exam = item
                                storage.selectedExam = item
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = item.title,
                            color = if (selected) Color.Black else Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // Language Selector (Hinglish / Hindi / English)
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.06f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🔔 Alert Language:", color = Color.White, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            val active = lang == language
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) exam.accentColor else Color.Transparent)
                                    .border(1.dp, exam.accentColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                    .clickable {
                                        language = lang
                                        storage.selectedLanguage = lang
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = lang.label,
                                    color = if (active) Color.Black else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Main 90-Minute Timer Card
            Card(
                colors = CardDefaults.cardColors(containerColor = exam.primaryColor),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
Text(
text = if (isBreak) "🌿 ULTRADIAN RECOVERY BREAK" else "🔥 SLOT ${ (todaySlots + 1).coerceAtMost(9) } OF 9 (90 MIN)",
color = exam.accentColor,
fontWeight = FontWeight.Bold,
fontSize = 13.sp
)
Spacer(modifier = Modifier.height(8.dp))
val mins = remainingSec / 60
val secs = remainingSec % 60
Text(
text = "%02d:%02d".format(mins, secs),
color = Color.White,
fontSize = 62.sp,
fontWeight = FontWeight.ExtraBold
)
if (!isRunning && !isBreak) {
OutlinedTextField(
value = goalInput,
onValueChange = { goalInput = it },
placeholder = { Text("Is 90-min slot ka target likho (e.g. Polity Ch-4)", color = Color.White.copy(0.6f), fontSize = 13.sp) },
singleLine = true,
colors = OutlinedTextFieldDefaults.colors(
focusedTextColor = Color.White,
unfocusedTextColor = Color.White,
focusedBorderColor = exam.accentColor,
unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
),
modifier = Modifier
.fillMaxWidth()
.padding(vertical = 8.dp)
)
} else {
Text(
text = if (isBreak) "No Reels! Pani piyo, aankhein band rakho aur walk karo." else "Target: ${TimerForegroundService.currentGoal.value}",
color = Color.White.copy(alpha = 0.85f),
fontSize = 13.sp,
textAlign = TextAlign.Center,
modifier = Modifier.padding(vertical = 8.dp)
)
}
Spacer(modifier = Modifier.height(8.dp))
Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
if (!isRunning) {
Button(
onClick = {
if (goalInput.isBlank()) {
Toast.makeText(context, "Pehle is 90-min slot ka micro-target likho!", Toast.LENGTH_SHORT).show()
} else {
val intent = Intent(context, TimerForegroundService::class.java).apply {
action = TimerForegroundService.ACTION_START_STUDY
putExtra("goal", goalInput)
}
ContextCompat.startForegroundService(context, intent)
}
},
colors = ButtonDefaults.buttonColors(containerColor = exam.accentColor)
) {
Text("▶ Start 90-Min Slot", color = Color.Black, fontWeight = FontWeight.Bold)
}
} else {
Button(
onClick = {
context.startService(Intent(context, TimerForegroundService::class.java).apply {
action = TimerForegroundService.ACTION_STOP
})
},
colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE63946))
) {
Text("⏹ Abort Slot", color = Color.White, fontWeight = FontWeight.Bold)
}
OutlinedButton(
onClick = {
context.startService(Intent(context, TimerForegroundService::class.java).apply {
action = TimerForegroundService.ACTION_DEMO_COMPLETE
})
}
) {
Text("⚡ Complete Now (Test)", color = exam.accentColor, fontSize = 12.sp)
}
}
}
}
}
// Odd-90 Milestone Ladder (901, 903, 905, 907, 909)
Card(
colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.06f)),
shape = RoundedCornerShape(18.dp)
) {
Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
Text(
text = "🏆 Today's Odd-90 Milestones ($todaySlots/9 Slots • ${todaySlots * 1.5} hrs)",
color = exam.accentColor,
fontWeight = FontWeight.Bold,
fontSize = 15.sp
)
oddTargets.forEach { slotReq ->
val unlocked = todaySlots >= slotReq
val title = exam.milestones[slotReq] ?: "90$slotReq"
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(12.dp))
.background(if (unlocked) exam.primaryColor else Color.White.copy(alpha = 0.04f))
.border(
1.dp,
if (unlocked) exam.accentColor else Color.White.copy(alpha = 0.1f),
RoundedCornerShape(12.dp)
)
.padding(12.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column {
Text(
text = title,
color = if (unlocked) exam.accentColor else Color.White.copy(alpha = 0.65f),
fontWeight = FontWeight.Bold,
fontSize = 14.sp
)
Text(
text = "90 min × $slotReq = ${slotReq * 1.5} Hours",
color = Color.White.copy(alpha = 0.5f),
fontSize = 12.sp
)
}
Text(
text = if (unlocked) "UNLOCKED ✅" else "LOCKED 🔒",
color = if (unlocked) Color(0xFF80ED99) else Color.White.copy(alpha = 0.4f),
fontSize = 12.sp,
fontWeight = FontWeight.Bold
)
}
}
}
}
// Focus Controls: Strict Mode + Offline Ambient Sound
Card(
colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.06f)),
shape = RoundedCornerShape(18.dp)
) {
Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
Text("🛡️ Study Power Tools", color = exam.accentColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f)) {
Text("Strict Anti-Cheat Lock", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
Text("App 30 sec se zyada chhodne par slot cancel ho jayega", color = Color.White.copy(0.6f), fontSize = 12.sp)
}
Switch(
checked = strictMode,
onCheckedChange = {
strictMode = it
storage.strictMode = it
}
)
}
Text("🎧 Offline Focus Sound:", color = Color.White, fontSize = 13.sp)
Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
SoundMode.entries.forEach { mode ->
val selected = soundMode == mode
Box(
modifier = Modifier
.clip(RoundedCornerShape(10.dp))
.background(if (selected) exam.accentColor else Color.White.copy(0.08f))
.clickable {
soundMode = mode
AmbientSoundEngine.setMode(mode)
}
.padding(horizontal = 10.dp, vertical = 7.dp)
) {
Text(
text = mode.label,
color = if (selected) Color.Black else Color.White,
fontSize = 12.sp,
fontWeight = FontWeight.SemiBold
)
}
}
}
}
}
// 14-Day Odd-90 Consistency Heatmap
Card(
colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.06f)),
shape = RoundedCornerShape(18.dp)
) {
Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
Text("📊 Last 14 Days 90x Heatmap", color = exam.accentColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.SpaceBetween
) {
for (i in 13 downTo 0) {
val d = LocalDate.now().minusDays(i.toLong())
val s = if (i == 0) todaySlots else storage.getSlotsForDate(d)
val boxColor = when {
s >= 9 -> exam.accentColor
s >= 5 -> exam.accentColor.copy(alpha = 0.7f)
s >= 1 -> exam.primaryColor
else -> Color.White.copy(alpha = 0.1f)
}
Column(horizontalAlignment = Alignment.CenterHorizontally) {
Box(
modifier = Modifier
.size(18.dp)
.clip(CircleShape)
.background(boxColor),
contentAlignment = Alignment.Center
) {
Text(if (s > 0) "$s" else "", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
}
}
}
}
}
}
// Active Recall Study Log
if (logs.isNotEmpty()) {
Card(
colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.06f)),
shape = RoundedCornerShape(18.dp)
) {
Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
Text("📝 Recent Slot Recall Notes", color = exam.accentColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
logs.take(5).forEach { item ->
Column(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(10.dp))
.background(Color.White.copy(0.04f))
.padding(10.dp)
) {
Text("Slot #${item.slotNumber} • ${item.goal}", color = exam.accentColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
Text("Recall: ${item.recallNote}", color = Color.White.copy(0.8f), fontSize = 12.sp)
}
}
}
}
}
}
}
// Post-Slot Active Recall Dialog + Auto 20-Min Break Trigger
if (awaitingRecall) {
AlertDialog(
onDismissRequest = {},
title = { Text("🎉 90-Min Slot Complete!") },
text = {
Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
Text("Active Recall: Is slot mein kya sabse important seekha? (1 line likho)")
OutlinedTextField(
value = recallInput,
onValueChange = { recallInput = it },
placeholder = { Text("e.g. Fundamental Rights Art 14-32 clear") }
)
}
},
confirmButton = {
Button(onClick = {
val savedSlots = storage.incrementTodaySlot(
goal = TimerForegroundService.currentGoal.value.ifBlank { goalInput },
recall = recallInput.ifBlank { "Completed focused revision" }
)
todaySlots = savedSlots
logs = storage.getRecentLogs()
recallInput = ""
goalInput = ""
TimerForegroundService.awaitingRecallDialog.value = false
// Fire Exam & Language Specific Milestone Notification!
TimerForegroundService.triggerMilestoneNotification(context, savedSlots)
// Automatically start 20-min Ultradian Recovery Break
ContextCompat.startForegroundService(
context,
Intent(context, TimerForegroundService::class.java).apply {
action = TimerForegroundService.ACTION_START_BREAK
}
)
}) {
Text("Save & Start 20m Break")
}
}
)
}
// Exam Date Setter Dialog
if (showDateDialog) {
AlertDialog(
onDismissRequest = { showDateDialog = false },
title = { Text("Target Exam Date (YYYY-MM-DD)") },
text = {
OutlinedTextField(
value = dateText,
onValueChange = { dateText = it },
placeholder = { Text("2027-06-15") }
)
},
confirmButton = {
Button(onClick = {
storage.examTargetDate = dateText
daysLeft = storage.daysUntilExam()
showDateDialog = false
}) {
Text("Save Date")
}
}
)
}
}

package com.sankalp90.app

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AmoledFlipClockOverlay(
    exam: ExamType,
    remainingSec: Long,
    stealthClockText: String,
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

    val pacerActive by QuestionPacerEngine.isPacerActive.collectAsState()
    val currQ by QuestionPacerEngine.currentQuestionNo.collectAsState()
    val qSec by QuestionPacerEngine.currentQuestionElapsedSec.collectAsState()
    val targetSec by QuestionPacerEngine.targetSecPerQuestion.collectAsState()

    val minsStr = "%02d".format(remainingSec / 60)
    val secsStr = "%02d".format(remainingSec % 60)

    // 3-Zone Flex Column prevents ANY overlap between Flip Cards, Pacer Bar & Pause Pill!
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(horizontal = 20.dp, vertical = if (isLandscape) 12.dp else 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // ZONE 1: Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val slotNum = (todaySlots + 1).coerceAtMost(9)
                    Text(
                        text = if (isBreak) "20M RECOVERY" else "${exam.title} • SLOT $slotNum/9",
                        color = exam.accentColor.copy(alpha = 0.9f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.2.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "• $stealthClockText",
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Text(
                    text = goalText,
                    color = Color.White.copy(alpha = 0.42f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconButton(
                    onClick = onRotateToggle,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF141414))
                ) {
                    Icon(Icons.Default.ScreenRotation, contentDescription = "Rotate", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(19.dp))
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF141414))
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(19.dp))
                }
            }
        }

        // ZONE 2: Center 3D Calendar Flip Cards (Auto-scales in Landscape when Pacer is visible)
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            if (isLandscape) {
                val landCardW = if (pacerActive) 195.dp else 215.dp
                val landCardH = if (pacerActive) 146.dp else 172.dp
                val landFont = if (pacerActive) 80.sp else 94.sp

                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CalendarFlipCard(minsStr, "MINUTES", exam.accentColor, landCardW, landCardH, landFont)
                    Text(":", color = exam.accentColor.copy(alpha = 0.6f), fontSize = 60.sp, fontWeight = FontWeight.Black)
                    CalendarFlipCard(secsStr, "SECONDS", Color.White, landCardW, landCardH, landFont)
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CalendarFlipCard(minsStr, "MINUTES", exam.accentColor, 245.dp, 190.dp, 102.sp)
                    CalendarFlipCard(secsStr, "SECONDS", Color.White, 245.dp, 190.dp, 102.sp)
                }
            }
        }

        // ZONE 3: Unified Bottom Dock (Single clean row in Landscape so nothing overlaps!)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (pacerActive && !isBreak) {
                val overTime = qSec > targetSec
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF111318))
                        .border(
                            1.dp,
                            if (overTime) ProTheme.DangerRed.copy(alpha = 0.65f) else exam.accentColor.copy(alpha = 0.4f),
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Q.$currQ • ${qSec}s/${targetSec}s",
                        color = if (overTime) ProTheme.DangerRed else Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ProTheme.WarningAmber.copy(alpha = 0.2f))
                            .clickable { QuestionPacerEngine.submitCurrentQuestion(isDoubt = true) }
                            .padding(horizontal = 11.dp, vertical = 5.dp)
                    ) {
                        Text("Doubt", color = ProTheme.WarningAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold, softWrap = false)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(exam.accentColor)
                            .clickable { QuestionPacerEngine.submitCurrentQuestion(isDoubt = false) }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text("Solved →", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, softWrap = false)
                    }
                }
            }

            if (isRunning || isPaused) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF141416))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                        .clickable { onTogglePause() }
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
contentDescription = null,
tint = exam.accentColor,
modifier = Modifier.size(16.dp)
)
Text(
text = if (isPaused) "RESUME" else "PAUSE",
color = Color.White.copy(alpha = 0.9f),
fontSize = 11.sp,
fontWeight = FontWeight.ExtraBold,
letterSpacing = 1.2.sp,
maxLines = 1,
softWrap = false
)
}
}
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
// Crisp, subtle 3D calendar flap without ugly trapezoid distortion on screenshots
LaunchedEffect(value) {
flipRotation.snapTo(-28f)
flipRotation.animateTo(
targetValue = 0f,
animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing)
)
}
Box(
modifier = Modifier
.width(cardWidth)
.height(cardHeight)
.graphicsLayer {
rotationX = flipRotation.value
cameraDistance = 22f * density
}
.clip(RoundedCornerShape(22.dp))
.background(Color(0xFF0E0F12))
.border(1.5.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(22.dp)),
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
.size(width = 5.dp, height = 14.dp)
.clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
.background(Color.Black)
.align(Alignment.CenterStart)
)
Box(
modifier = Modifier
.size(width = 5.dp, height = 14.dp)
.clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
.background(Color.Black)
.align(Alignment.CenterEnd)
)
Text(
text = value,
color = accentColor,
fontSize = digitSize,
fontWeight = FontWeight.Black,
letterSpacing = 2.sp,
maxLines = 1,
softWrap = false,
modifier = Modifier.padding(bottom = 8.dp)
)
Text(
text = unitLabel,
color = Color.White.copy(alpha = 0.38f),
fontSize = 9.sp,
fontWeight = FontWeight.ExtraBold,
letterSpacing = 2.sp,
maxLines = 1,
softWrap = false,
modifier = Modifier
.align(Alignment.BottomCenter)
.padding(bottom = 9.dp)
)
}
}

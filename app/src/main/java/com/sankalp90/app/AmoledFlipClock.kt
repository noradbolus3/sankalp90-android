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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(20.dp)
    ) {
        // Top Header with Subtle Stealth Real-Time Clock (Student sees normal clock, unaware of audit)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isBreak) "20M RECOVERY" else "${exam.title} • SLOT ${(todaySlots + 1).coerceAtMost(9)}/9",
                        color = exam.accentColor.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.5.sp
                    )
                    Text(
                        text = "•  $stealthClockText",
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = goalText,
                    color = Color.White.copy(alpha = 0.42f),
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

        // Center 3D Calendar Flip Cards
        if (isLandscape) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CalendarFlipCard(minsStr, "MINUTES", exam.accentColor, 215.dp, 185.dp, 98.sp)
                Text(":", color = exam.accentColor.copy(alpha = 0.6f), fontSize = 70.sp, fontWeight = FontWeight.Black)
                CalendarFlipCard(secsStr, "SECONDS", Color.White, 215.dp, 185.dp, 98.sp)
            }
        } else {
            Column(
                modifier = Modifier.align(Alignment.Center),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CalendarFlipCard(minsStr, "MINUTES", exam.accentColor, 250.dp, 200.dp, 106.sp)
                CalendarFlipCard(secsStr, "SECONDS", Color.White, 250.dp, 200.dp, 106.sp)
            }
        }

        // Bottom Controls + Quick Fullscreen Question Pacer Bar (if practicing book questions!)
        Column(
            modifier = Modifier.align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (pacerActive && !isBreak) {
                val overTime = qSec > targetSec
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF111318))
                        .border(
                            1.dp,
                            if (overTime) ProTheme.DangerRed.copy(alpha = 0.6f) else exam.accentColor.copy(alpha = 0.4f),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Q.$currQ  •  ${qSec}s / ${targetSec}s",
                        color = if (overTime) ProTheme.DangerRed else Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ProTheme.WarningAmber.copy(alpha = 0.2f))
                            .clickable { QuestionPacerEngine.submitCurrentQuestion(isDoubt = true) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text("Doubt", color = ProTheme.WarningAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(exam.accentColor)
                            .clickable { QuestionPacerEngine.submitCurrentQuestion(isDoubt = false) }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text("Solved →", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            if (isRunning || isPaused) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF121212))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
                        .clickable { onTogglePause() }
                        .padding(horizontal = 22.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = null,
                        tint = exam.accentColor,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = if (isPaused) "RESUME FOCUS" else "PAUSE",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.5.sp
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

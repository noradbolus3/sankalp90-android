package com.sankalp90.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@Composable
fun VaultAndRanksTab(
    exam: ExamType,
    todaySlots: Int,
    dailyGoalSlots: Int,
    vaultItems: List<BookQuestionVaultItem>,
    onToggleResolved: (String) -> Unit
) {
    var subView by remember { mutableIntStateOf(0) }
    var vaultFilter by remember { mutableIntStateOf(0) }

    val filteredVault = remember(vaultItems, vaultFilter) {
        when (vaultFilter) {
            1 -> vaultItems.filter { (it.isDoubt || it.isWrong) && !it.resolved }
            2 -> vaultItems.filter { it.stars >= 4 }
            else -> vaultItems
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ProTheme.CardSurface)
                    .border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Book ★ & Doubt Vault" to 0, "Odd-90 Daily Ranks" to 1).forEach { (title, idx) ->
                    val active = subView == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (active) exam.accentColor else Color.Transparent)
                            .clickable { subView = idx }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            color = if (active) Color.Black else ProTheme.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (subView == 0) {
            item {
                val openDoubts = vaultItems.count { (it.isDoubt || it.isWrong) && !it.resolved }
                val highStars = vaultItems.count { it.stars >= 4 }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "All (${vaultItems.size})" to 0,
                        "Doubts ($openDoubts)" to 1,
                        "4★–5★ ($highStars)" to 2
                    ).forEach { (label, idx) ->
                        val active = vaultFilter == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) ProTheme.CardElevated else ProTheme.CardSurface)
                                .border(
                                    1.dp,
                                    if (active) exam.accentColor else ProTheme.SubtleBorder,
                                    RoundedCornerShape(9.dp)
                                )
                                .clickable { vaultFilter = idx }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) exam.accentColor else ProTheme.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (filteredVault.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ProTheme.CardSurface)
                            .border(1.dp, ProTheme.SubtleBorder, RoundedCornerShape(16.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No Book Questions Saved Yet",
                            color = ProTheme.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Start a Practice or PYQ slot (e.g. Ex-1 Q.13 to Q.56). Questions marked 1–5★, Doubt, Wrong, or Overtime save here automatically.",
                            color = ProTheme.TextMuted,
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                items(filteredVault, key = { it.id }) { q ->
                    val borderCol = when {
                        q.resolved -> ProTheme.SuccessGreen.copy(alpha = 0.4f)
                        q.isDoubt || q.isWrong -> ProTheme.DangerRed.copy(alpha = 0.5f)
                        else -> exam.accentColor.copy(alpha = 0.4f)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ProTheme.CardSurface)
                            .border(1.dp, borderCol, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${q.sourceBookEx} • Q.${q.questionNumber}",
                                color = exam.accentColor,
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                textDecoration = if (q.resolved) TextDecoration.LineThrough else TextDecoration.None
                            )
                            val tag = buildString {
                                if (q.stars > 0) append("${"★".repeat(q.stars)} ")
                                if (q.isDoubt) append("DOUBT ")
                                if (q.isWrong) append("WRONG ")
                                if (q.timeTakenSec > q.targetSec) append("SLOW")
                            }.trim()
                            Text(
                                text = tag,
                                color = if (q.isDoubt || q.isWrong) ProTheme.WarningAmber else ProTheme.TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Text(
                            text = "${q.subject} • ${q.chapterName}",
                            color = ProTheme.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Took ${q.timeTakenSec}s (Target ${q.targetSec}s) • ${q.date}",
                                color = ProTheme.TextMuted,
                                fontSize = 11.sp
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
.background(if (q.resolved) ProTheme.SuccessGreen.copy(alpha = 0.2f) else ProTheme.CardElevated)
.clickable { onToggleResolved(q.id) }
.padding(horizontal = 10.dp, vertical = 4.dp)
) {
Text(
text = if (q.resolved) "✓ Mastered" else "Mark Cleared",
color = if (q.resolved) ProTheme.SuccessGreen else ProTheme.TextSecondary,
fontSize = 11.sp,
fontWeight = FontWeight.Bold
)
}
}
}
}
}
} else {
item {
Row(
modifier = Modifier.fillMaxWidth(),
horizontalArrangement = Arrangement.spacedBy(5.dp)
) {
for (s in 1..9) {
val done = todaySlots >= s
val isOdd = s % 2 == 1
val bg = when {
done && isOdd -> exam.accentColor
done -> exam.accentColor.copy(alpha = 0.35f)
else -> ProTheme.CardSurface
}
Box(
modifier = Modifier
.weight(1f)
.height(32.dp)
.clip(RoundedCornerShape(8.dp))
.background(bg)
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
}
items(listOf(1, 3, 5, 7, 9)) { req ->
val unlocked = todaySlots >= req
val info = exam.milestones[req] ?: ("90$req" to "${req * 1.5}h")
Row(
modifier = Modifier
.fillMaxWidth()
.clip(RoundedCornerShape(16.dp))
.background(ProTheme.CardSurface)
.border(
1.dp,
if (unlocked) exam.accentColor else ProTheme.SubtleBorder,
RoundedCornerShape(16.dp)
)
.padding(16.dp),
horizontalArrangement = Arrangement.SpaceBetween,
verticalAlignment = Alignment.CenterVertically
) {
Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
Text(
text = if (dailyGoalSlots == req) "${info.first} • DAILY GOAL" else info.first,
color = if (unlocked) exam.accentColor else ProTheme.TextPrimary,
fontWeight = FontWeight.ExtraBold,
fontSize = 14.sp
)
Text(
text = "${info.second} ($req × 90m Pure Slots)",
color = ProTheme.TextSecondary,
fontSize = 12.sp
)
}
Text(
text = if (unlocked) "EARNED" else "${req * 1.5}h",
color = if (unlocked) ProTheme.SuccessGreen else ProTheme.TextMuted,
fontWeight = FontWeight.Black,
fontSize = 12.sp
)
}
}
}
}
}

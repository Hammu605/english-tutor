package com.hammu605.englishtutor.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hammu605.englishtutor.data.AppState
import com.hammu605.englishtutor.data.ContentRepository
import com.hammu605.englishtutor.data.SpeakingScenario
import com.hammu605.englishtutor.ui.theme.AmberAccent
import com.hammu605.englishtutor.ui.theme.BgDark
import com.hammu605.englishtutor.ui.theme.CardDark
import com.hammu605.englishtutor.ui.theme.CardElevated
import com.hammu605.englishtutor.ui.theme.MintAccent
import com.hammu605.englishtutor.ui.theme.MintDim
import com.hammu605.englishtutor.ui.theme.PurpleDim
import com.hammu605.englishtutor.ui.theme.PurplePrimary
import com.hammu605.englishtutor.ui.theme.TextPrimary
import com.hammu605.englishtutor.ui.theme.TextSecondary

private enum class NodeAction { CALL, CHAT, SPELLING }

private data class JourneyNode(
    val step: Int,
    val title: String,
    val subtitle: String,
    val emoji: String,
    val action: NodeAction,
    val scenarioId: String? = null,
    val done: Boolean = false
)

/**
 * Guided Learning Journey Home screen with winding curved path,
 * active pulsing node, live XP/streak header, and quick Call / Chat / Spelling access.
 */
@Composable
fun HomeScreen(
    appState: AppState,
    onStartCall: (SpeakingScenario) -> Unit,
    onOpenScenario: (SpeakingScenario) -> Unit,
    onOpenSpelling: () -> Unit
) {
    val level = (appState.xp / 200) + 1
    val levelProgress = ((appState.xp % 200) / 200f).coerceIn(0.06f, 1f)
    val rightCount = appState.spellingRecords.count { it.isCorrect }
    val wrongCount = appState.spellingRecords.count { !it.isCorrect }
    val wordsSpoken = appState.wordsSpoken

    val scenarios = ContentRepository.scenarios
    val nodes = listOf(
        JourneyNode(1, "Daily Small Talk", "Warm up with a 1-min call", "💬", NodeAction.CALL, scenarios.getOrNull(0)?.id, done = wordsSpoken >= 10),
        JourneyNode(2, "Spelling Drill", "${appState.allSpellingWords().size} words • $rightCount right", "✍️", NodeAction.SPELLING, done = rightCount >= 3),
        JourneyNode(3, "Cafe & Orders", "Chat naturally & get tips", "🍽️", NodeAction.CHAT, scenarios.getOrNull(2)?.id, done = appState.completedLessons.isNotEmpty()),
        JourneyNode(4, "Job Interview", "Introduce yourself confidently", "💼", NodeAction.CALL, scenarios.getOrNull(1)?.id, done = wordsSpoken >= 60),
        JourneyNode(5, "Revise Weak Words", "$wrongCount wrong words waiting", "🧠", NodeAction.SPELLING, done = rightCount >= 10),
        JourneyNode(6, "Airport & Travel", "Real-world travel voice call", "✈️", NodeAction.CALL, scenarios.getOrNull(3)?.id, done = wordsSpoken >= 120)
    )
    val activeIdx = nodes.indexOfFirst { !it.done }.let { if (it < 0) nodes.lastIndex else it }

    fun launchNode(node: JourneyNode) {
        when (node.action) {
            NodeAction.CALL -> {
                val sc = scenarios.firstOrNull { it.id == node.scenarioId } ?: scenarios.first()
                onStartCall(sc)
            }
            NodeAction.CHAT -> {
                val sc = scenarios.firstOrNull { it.id == node.scenarioId } ?: scenarios.first()
                onOpenScenario(sc)
            }
            NodeAction.SPELLING -> onOpenSpelling()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Journey Header + Real XP & Streak
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Your Learning Journey",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Level $level • ${appState.wordsSpoken} words spoken",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeaderPill(Icons.Default.LocalFireDepartment, "${appState.streakDays}", AmberAccent)
                        HeaderPill(Icons.Default.Bolt, "${appState.xp}", PurplePrimary)
                    }
                }
                LinearProgressIndicator(
                    progress = { levelProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = PurplePrimary,
                    trackColor = CardElevated
                )
            }
        }

        // Quick 1-Tap Action Strip (Call | Chat | Spelling)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickChip(
                    icon = Icons.Default.Call,
                    label = "Call",
                    tint = MintAccent,
                    bg = MintDim,
                    modifier = Modifier.weight(1f),
                    onClick = { onStartCall(scenarios.first()) }
                )
                QuickChip(
                    icon = Icons.Default.Chat,
                    label = "Chat",
                    tint = PurplePrimary,
                    bg = PurpleDim,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenScenario(scenarios.first()) }
                )
                QuickChip(
                    icon = Icons.Default.Spellcheck,
                    label = "Spelling",
                    tint = AmberAccent,
                    bg = Color(0xFF3A2D12),
                    modifier = Modifier.weight(1f),
                    onClick = onOpenSpelling
                )
            }
        }

        // Chapter Banner Card (like Screenshot 3)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF2B2342), CardDark)
                            )
                        )
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "CHAPTER 1",
                            style = MaterialTheme.typography.labelMedium,
                            color = PurplePrimary,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = "Daily Fluency & Spelling",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // Winding Dashed Path with Alternating Lesson Nodes
        nodes.forEachIndexed { index, node ->
            item(key = node.step) {
                val isLeft = index % 2 == 0
                val isActive = index == activeIdx
                val isLocked = !node.done && index > activeIdx + 1

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isLocked) { launchNode(node) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (isLeft) Arrangement.Start else Arrangement.End
                    ) {
                        if (!isLeft) {
                            NodeLabelBlock(
                                node = node,
                                isActive = isActive,
                                isLocked = isLocked,
                                alignEnd = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 16.dp),
                                onStart = { launchNode(node) }
                            )
                        }

                        // Circular Node
                        Box(
                            modifier = Modifier
                                .size(if (isActive) 84.dp else 68.dp)
                                .background(
                                    when {
                                        node.done -> MintDim
                                        isActive -> PurpleDim
                                        else -> CardDark
                                    },
                                    CircleShape
                                )
                                .border(
                                    width = if (isActive) 3.dp else 2.dp,
                                    color = when {
                                        node.done -> MintAccent
                                        isActive -> PurplePrimary
                                        else -> Color(0xFF3A3A4A)
                                    },
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                node.done -> Icon(Icons.Default.Check, null, tint = MintAccent, modifier = Modifier.size(30.dp))
                                isLocked -> Icon(Icons.Default.Lock, null, tint = TextSecondary, modifier = Modifier.size(22.dp))
                                else -> Text(node.emoji, fontSize = if (isActive) 30.sp else 24.sp)
                            }
                        }

                        if (isLeft) {
                            NodeLabelBlock(
                                node = node,
                                isActive = isActive,
                                isLocked = isLocked,
                                alignEnd = false,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 16.dp),
                                onStart = { launchNode(node) }
                            )
                        }
                    }

                    // Curved dashed connector to next node
                    if (index < nodes.lastIndex) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                        ) {
                            val startX = if (isLeft) 34.dp.toPx() else size.width - 34.dp.toPx()
                            val endX = if (isLeft) size.width - 34.dp.toPx() else 34.dp.toPx()
                            val path = Path().apply {
                                moveTo(startX, 0f)
                                cubicTo(
                                    startX, size.height * 0.65f,
                                    endX, size.height * 0.35f,
                                    endX, size.height
                                )
                            }
                            drawPath(
                                path = path,
                                color = if (node.done) MintAccent.copy(alpha = 0.55f) else PurplePrimary.copy(alpha = 0.32f),
                                style = Stroke(
                                    width = 2.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                                )
                            )
                            drawCircle(
                                color = if (node.done) MintAccent else PurplePrimary.copy(alpha = 0.5f),
                                radius = 4.dp.toPx(),
                                center = Offset(startX, 2f)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun NodeLabelBlock(
    node: JourneyNode,
    isActive: Boolean,
    isLocked: Boolean,
    alignEnd: Boolean,
    modifier: Modifier = Modifier,
    onStart: () -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = "STEP ${node.step}",
            style = MaterialTheme.typography.labelMedium,
            color = when {
                node.done -> MintAccent
                isActive -> PurplePrimary
                else -> TextSecondary
            }
        )
        Text(
            text = node.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (isLocked) TextSecondary else TextPrimary
        )
        Text(
            text = node.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        if (isActive) {
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onStart,
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(16.dp), tint = Color(0xFF1A1033))
                Spacer(Modifier.width(4.dp))
                Text("Start", color = Color(0xFF1A1033), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun HeaderPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    tint: Color
) {
    Surface(
        color = CardDark,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
            Text(value, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

@Composable
private fun QuickChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    bg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .height(42.dp)
            .clickable { onClick() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, color = tint, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

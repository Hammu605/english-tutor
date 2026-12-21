package com.hammu605.englishtutor.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.style.TextOverflow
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
    val chapter: Int,
    val title: String,
    val subtitle: String,
    val emoji: String,
    val action: NodeAction,
    val scenarioId: String? = null,
    val done: Boolean = false
)

private val chapterTitles = mapOf(
    1 to ("CHAPTER 1" to "Daily Foundations"),
    2 to ("CHAPTER 2" to "Real-World Talk"),
    3 to ("CHAPTER 3" to "Work & Confidence"),
    4 to ("CHAPTER 4" to "Fluency Mastery")
)

/**
 * Guided Learning Journey Home screen with 24 steps across 4 chapters,
 * clean responsive XP/streak header, and quick Call / Chat / Spelling access.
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
    val totalWords = appState.allSpellingWords().size

    val sc = ContentRepository.scenarios
    fun scId(i: Int) = sc.getOrNull(i % sc.size)?.id

    val nodes = listOf(
        // Chapter 1: Daily Foundations (real practice & 30m milestone pacing)
        JourneyNode(1, 1, "Daily Small Talk", "Speak 100+ words naturally", "💬", NodeAction.CALL, scId(0), wordsSpoken >= 100 && appState.minutesToday >= 10),
        JourneyNode(2, 1, "Spelling Kickoff", "$totalWords words • $rightCount right", "✍️", NodeAction.SPELLING, done = rightCount >= 10),
        JourneyNode(3, 1, "About Yourself", "Introduce your name & goals", "🙋", NodeAction.CALL, scId(0), wordsSpoken >= 200 && appState.minutesToday >= 20),
        JourneyNode(4, 1, "Cafe & Orders", "Complete 1 lesson & chat", "🍽️", NodeAction.CHAT, scId(2), appState.completedLessons.isNotEmpty() && wordsSpoken >= 260),
        JourneyNode(5, 1, "Fix Weak Words", "$wrongCount wrong words to revise", "🧠", NodeAction.SPELLING, done = rightCount >= 20),
        JourneyNode(6, 1, "30-Min Talk Goal", "Sustained real conversation", "🌅", NodeAction.CALL, scId(0), appState.minutesToday >= 30 && wordsSpoken >= 350),
        // Chapter 2: Real-World Talk
        JourneyNode(7, 2, "Meeting New People", "Start friendly conversations", "🤝", NodeAction.CHAT, scId(0), wordsSpoken >= 450),
        JourneyNode(8, 2, "Shopping & Prices", "Ask rates & negotiate politely", "🛍️", NodeAction.CALL, scId(2), wordsSpoken >= 550),
        JourneyNode(9, 2, "Daily Spelling Set", "Generate +10 fresh AI words", "🔤", NodeAction.SPELLING, done = rightCount >= 30),
        JourneyNode(10, 2, "Asking Directions", "Navigate streets in English", "🗺️", NodeAction.CHAT, scId(3), wordsSpoken >= 650),
        JourneyNode(11, 2, "Phone Etiquette", "Sound natural on phone calls", "📞", NodeAction.CALL, scId(0), wordsSpoken >= 750),
        JourneyNode(12, 2, "Weather & Plans", "Talk about weekend plans", "⛅", NodeAction.CHAT, scId(0), wordsSpoken >= 850),
        // Chapter 3: Work & Confidence
        JourneyNode(13, 3, "Job Interview Prep", "Answer HR questions smoothly", "💼", NodeAction.CALL, scId(1), wordsSpoken >= 950),
        JourneyNode(14, 3, "Office Spelling", "Master workplace vocabulary", "🏢", NodeAction.SPELLING, done = rightCount >= 40),
        JourneyNode(15, 3, "Airport & Travel", "Check-in & immigration talk", "✈️", NodeAction.CALL, scId(3), wordsSpoken >= 1100),
        JourneyNode(16, 3, "Team Meetings", "Share ideas with confidence", "🗣️", NodeAction.CHAT, scId(1), wordsSpoken >= 1250),
        JourneyNode(17, 3, "Handling Complaints", "Stay calm & polite in English", "🎧", NodeAction.CALL, scId(2), wordsSpoken >= 1400),
        JourneyNode(18, 3, "Email Phrasing", "Chat & review formal sentences", "📧", NodeAction.CHAT, scId(1), wordsSpoken >= 1550),
        // Chapter 4: Fluency Mastery
        JourneyNode(19, 4, "Storytelling Call", "Describe your best memory", "📖", NodeAction.CALL, scId(0), wordsSpoken >= 1700),
        JourneyNode(20, 4, "Hard Words Drill", "Conquer tricky spellings", "🏆", NodeAction.SPELLING, done = rightCount >= 50),
        JourneyNode(21, 4, "Express Opinions", "Agree & disagree naturally", "💡", NodeAction.CHAT, scId(1), wordsSpoken >= 1900),
        JourneyNode(22, 4, "Rapid Q&A Call", "Think fast in Indian English", "⚡", NodeAction.CALL, scId(0), wordsSpoken >= 2100),
        JourneyNode(23, 4, "AI Word Challenge", "Zero-mistake spelling streak", "🔥", NodeAction.SPELLING, done = rightCount >= 60),
        JourneyNode(24, 4, "Fluency Finale", "Full free-talk voice session", "🎯", NodeAction.CALL, scId(3), wordsSpoken >= 2400)
    )
    val activeIdx = nodes.indexOfFirst { !it.done }.let { if (it < 0) nodes.lastIndex else it }

    fun launchNode(node: JourneyNode) {
        when (node.action) {
            NodeAction.CALL -> {
                val target = sc.firstOrNull { it.id == node.scenarioId } ?: sc.first()
                onStartCall(target)
            }
            NodeAction.CHAT -> {
                val target = sc.firstOrNull { it.id == node.scenarioId } ?: sc.first()
                onOpenScenario(target)
            }
            NodeAction.SPELLING -> onOpenSpelling()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Fixed Top Header: weighted title so Streak/XP pills never break layout
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    ) {
                        Text(
                            text = "Learning Journey",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Lvl $level • ${appState.settings.englishLevel} • ${appState.wordsSpoken} words",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
                // Daily Mission card matching reference mockup
                val dailyPct = ((appState.minutesToday / 15f).coerceIn(0f, 1f) * 100).toInt()
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, com.hammu605.englishtutor.ui.theme.BorderSubtle),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Your Daily Mission", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(CardElevated)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((dailyPct / 100f).coerceAtLeast(0.08f))
                                        .height(7.dp)
                                        .background(Brush.horizontalGradient(listOf(PurplePrimary, MintAccent)))
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .border(2.5.dp, MintAccent, CircleShape)
                                .background(MintDim.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("$dailyPct%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MintAccent)
                        }
                    }
                }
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
                    onClick = { onStartCall(sc.first()) }
                )
                QuickChip(
                    icon = Icons.Default.Chat,
                    label = "Chat",
                    tint = PurplePrimary,
                    bg = PurpleDim,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenScenario(sc.first()) }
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

        // 24 Steps across 4 Chapters with curved dashed connectors
        nodes.forEachIndexed { index, node ->
            val showChapterBanner = index == 0 || nodes[index - 1].chapter != node.chapter
            if (showChapterBanner) {
                val (tag, title) = chapterTitles[node.chapter] ?: ("CHAPTER ${node.chapter}" to "Practice")
                item(key = "chapter_${node.chapter}") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (index == 0) 2.dp else 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF2B2342), CardDark)
                                    )
                                )
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PurplePrimary,
                                    letterSpacing = 1.2.sp
                                )
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            item(key = "step_${node.step}") {
                val isLeft = index % 2 == 0
                val isActive = index == activeIdx
                val isLocked = !node.done && index > activeIdx + 2
                val nextSameChapter = index < nodes.lastIndex && nodes[index + 1].chapter == node.chapter

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isLocked) { launchNode(node) }
                            .padding(horizontal = 24.dp, vertical = 2.dp),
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
                                    .padding(end = 14.dp),
                                onStart = { launchNode(node) }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(if (isActive) 80.dp else 64.dp)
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
                                node.done -> Icon(Icons.Default.Check, null, tint = MintAccent, modifier = Modifier.size(28.dp))
                                isLocked -> Icon(Icons.Default.Lock, null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                                else -> Text(node.emoji, fontSize = if (isActive) 28.sp else 22.sp)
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
                                    .padding(start = 14.dp),
                                onStart = { launchNode(node) }
                            )
                        }
                    }

                    if (nextSameChapter) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                        ) {
                            // Centered gentle snake curve (never slams into screen edges)
                            val cx = size.width / 2f
                            val swing = size.width * 0.24f
                            val startX = if (isLeft) cx - swing else cx + swing
                            val endX = if (isLeft) cx + swing else cx - swing
                            val path = Path().apply {
                                moveTo(startX, 0f)
                                cubicTo(
                                    startX, size.height * 0.6f,
                                    endX, size.height * 0.4f,
                                    endX, size.height
                                )
                            }
                            drawPath(
                                path = path,
                                color = if (node.done) MintAccent.copy(alpha = 0.55f) else PurplePrimary.copy(alpha = 0.32f),
                                style = Stroke(
                                    width = 2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 9f), 0f)
                                )
                            )
                            drawCircle(
                                color = if (node.done) MintAccent else PurplePrimary.copy(alpha = 0.5f),
                                radius = 3.5.dp.toPx(),
                                center = Offset(startX, 2f)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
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
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "STEP ${node.step}",
            style = MaterialTheme.typography.labelSmall,
            color = when {
                node.done -> MintAccent
                isActive -> PurplePrimary
                else -> TextSecondary
            },
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = node.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (isLocked) TextSecondary else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = node.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (isActive) {
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onStart,
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(16.dp), tint = Color(0xFF1A1033))
                Spacer(Modifier.width(4.dp))
                Text("Start", color = Color(0xFF1A1033), fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(14.dp))
            Text(value, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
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
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, color = tint, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
        }
    }
}

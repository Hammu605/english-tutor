package com.hammu605.englishtutor.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.hammu605.englishtutor.data.AppState
import com.hammu605.englishtutor.data.ContentRepository
import com.hammu605.englishtutor.data.SpeakingScenario
import com.hammu605.englishtutor.ui.theme.AmberAccent
import com.hammu605.englishtutor.ui.theme.AmberDim
import com.hammu605.englishtutor.ui.theme.BgDark
import com.hammu605.englishtutor.ui.theme.CardDark
import com.hammu605.englishtutor.ui.theme.CardElevated
import com.hammu605.englishtutor.ui.theme.MintAccent
import com.hammu605.englishtutor.ui.theme.MintDim
import com.hammu605.englishtutor.ui.theme.PurpleDim
import com.hammu605.englishtutor.ui.theme.PurplePrimary
import com.hammu605.englishtutor.ui.theme.SkyAccent
import com.hammu605.englishtutor.ui.theme.TextPrimary
import com.hammu605.englishtutor.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    appState: AppState,
    onStartCall: (SpeakingScenario) -> Unit,
    onOpenScenario: (SpeakingScenario) -> Unit,
    onOpenCourses: () -> Unit,
    onOpenDictate: () -> Unit
) {
    var showLevelTest by remember { mutableStateOf(false) }

    val dailyGoalMin = 15
    val goalProgress = (appState.minutesToday.toFloat() / dailyGoalMin).coerceIn(0f, 1f)
    val nextLesson = ContentRepository.courses
        .flatMap { it.lessons }
        .firstOrNull { !appState.completedLessons.contains(it.id) }
        ?: ContentRepository.courses.first().lessons.first()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header with Streak & Gems
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "English Tutor",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Level: ${appState.settings.userLevel} • ${appState.xp} XP",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBadge(
                        icon = Icons.Default.LocalFireDepartment,
                        value = "${appState.streakDays}",
                        tint = AmberAccent,
                        bg = AmberDim
                    )
                    StatBadge(
                        icon = Icons.Default.Diamond,
                        value = "${appState.gems}",
                        tint = SkyAccent,
                        bg = Color(0xFF1A2F4A)
                    )
                }
            }
        }

        // Hero Quick AI Voice Call Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF3E2D73), Color(0xFF231D3B), Color(0xFF1C2B33))
                        )
                    )
                    .clickable { onStartCall(ContentRepository.scenarios.first()) }
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(MintAccent.copy(alpha = 0.2f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AutoAwesome, null, tint = MintAccent, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "LIVE AI VOICE TUTOR",
                            style = MaterialTheme.typography.labelLarge,
                            color = MintAccent
                        )
                    }
                    Text(
                        text = "Start a speaking call & get instant grammar feedback",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Speak naturally using your mic. Works offline & with optional Gemini/OpenAI.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onStartCall(ContentRepository.scenarios.first()) },
                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Call, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Start Call", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onOpenDictate,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CardElevated,
                                contentColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Mic, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Dictate")
                        }
                    }
                }
            }
        }

        // Daily Goal Progress
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Daily Speaking Goal", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${appState.minutesToday} / $dailyGoalMin min",
                            style = MaterialTheme.typography.labelLarge,
                            color = MintAccent
                        )
                    }
                    LinearProgressIndicator(
                        progress = { goalProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        color = MintAccent,
                        trackColor = CardElevated
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${appState.wordsSpoken} words spoken", style = MaterialTheme.typography.bodyMedium)
                        Text("${appState.completedLessons.size} lessons done", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Level Test Banner
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = PurpleDim.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showLevelTest = true }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Check your CEFR Level", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Quick 5-question test • Earn +25 XP & +10 Gems",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Surface(
                        color = PurplePrimary,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (appState.settings.userLevel == "Not tested") "Start" else "Retake",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            color = Color(0xFF1A1033),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // Continue Learning
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenCourses() }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(MintDim, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.PlayArrow, null, tint = MintAccent, modifier = Modifier.size(28.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("CONTINUE LEARNING", style = MaterialTheme.typography.labelMedium, color = MintAccent)
                        Text(nextLesson.title, style = MaterialTheme.typography.titleMedium)
                        Text("${nextLesson.durationMin} min • +${nextLesson.xpReward} XP", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Scenarios Carousel
        item {
            Text("Speaking Scenarios", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(ContentRepository.scenarios) { scenario ->
                    val unlocked = appState.isScenarioUnlocked(scenario)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .width(172.dp)
                            .clickable { onOpenScenario(scenario) }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(scenario.emoji, fontSize = 28.sp)
                                if (!unlocked) {
                                    Icon(Icons.Default.Lock, null, tint = AmberAccent, modifier = Modifier.size(16.dp))
                                } else {
                                    Text(
                                        scenario.difficulty.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PurplePrimary
                                    )
                                }
                            }
                            Text(scenario.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                            Text(scenario.subtitle, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showLevelTest) {
        LevelTestDialog(
            onDismiss = { showLevelTest = false },
            onComplete = { level ->
                appState.saveUserLevel(level)
                showLevelTest = false
            }
        )
    }
}

@Composable
private fun StatBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    tint: Color,
    bg: Color
) {
    Row(
        modifier = Modifier
            .background(bg, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
        Text(value, color = tint, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
private fun LevelTestDialog(
    onDismiss: () -> Unit,
    onComplete: (String) -> Unit
) {
    val questions = ContentRepository.levelTestQuestions
    var idx by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = CardDark,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!finished) {
                    val q = questions[idx]
                    Text("CEFR Level Test (${idx + 1}/${questions.size})", style = MaterialTheme.typography.labelLarge, color = PurplePrimary)
                    Text(q.question, style = MaterialTheme.typography.titleMedium)
                    q.options.forEachIndexed { optIdx, opt ->
                        Button(
                            onClick = {
                                if (optIdx == q.correctIndex) score++
                                if (idx < questions.lastIndex) idx++ else finished = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CardElevated,
                                contentColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(opt)
                        }
                    }
                    TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                        Text("Close")
                    }
                } else {
                    val level = when (score) {
                        5 -> "C1 (Advanced)"
                        4 -> "B2 (Upper-Intermediate)"
                        3 -> "B1 (Intermediate)"
                        2 -> "A2 (Elementary)"
                        else -> "A1 (Beginner)"
                    }
                    Text("Your Estimated Level", style = MaterialTheme.typography.labelLarge, color = MintAccent)
                    Text(level, style = MaterialTheme.typography.headlineMedium)
                    Text("You scored $score / ${questions.size}. We've tailored your daily goal and awarded +25 XP & +10 Gems!", style = MaterialTheme.typography.bodyMedium)
                    Button(
                        onClick = { onComplete(level) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                    ) {
                        Text("Save Level")
                    }
                }
            }
        }
    }
}

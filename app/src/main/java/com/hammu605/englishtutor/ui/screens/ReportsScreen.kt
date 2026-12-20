package com.hammu605.englishtutor.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hammu605.englishtutor.data.AppState
import com.hammu605.englishtutor.data.ContentRepository
import com.hammu605.englishtutor.ui.theme.AmberAccent
import com.hammu605.englishtutor.ui.theme.BgDark
import com.hammu605.englishtutor.ui.theme.CardDark
import com.hammu605.englishtutor.ui.theme.CardElevated
import com.hammu605.englishtutor.ui.theme.MintAccent
import com.hammu605.englishtutor.ui.theme.PurpleDim
import com.hammu605.englishtutor.ui.theme.PurplePrimary
import com.hammu605.englishtutor.ui.theme.SkyAccent
import com.hammu605.englishtutor.ui.theme.TextPrimary

@Composable
fun ReportsScreen(
    appState: AppState,
    onOpenSettings: () -> Unit,
    onNotify: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Reports & Gem Store", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "AI: ${appState.settings.aiProvider.label} • Voice: ${appState.settings.voiceProvider.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.background(CardDark, RoundedCornerShape(12.dp))
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = PurplePrimary)
                }
            }
        }

        // Summary Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryStatCard("Streak", "${appState.streakDays}d", AmberAccent, Icons.Default.LocalFireDepartment, Modifier.weight(1f))
                SummaryStatCard("Gems", "${appState.gems}", SkyAccent, Icons.Default.Diamond, Modifier.weight(1f))
                SummaryStatCard("XP", "${appState.xp}", MintAccent, Icons.Default.CheckCircle, Modifier.weight(1f))
            }
        }

        // Skill Scores
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Skill Breakdown", style = MaterialTheme.typography.titleLarge)
                    SkillBar("Fluency", appState.fluencyScore, MintAccent)
                    SkillBar("Grammar", appState.grammarScore, PurplePrimary)
                    SkillBar("Vocabulary", appState.vocabScore, SkyAccent)
                    SkillBar("Pronunciation", appState.pronunciationScore, AmberAccent)
                }
            }
        }

        // 7-Day Activity Chart
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Last 7 Days (minutes)", style = MaterialTheme.typography.titleMedium)
                    val values = appState.weeklyMinutes.toList()
                    val maxVal = (values.maxOrNull() ?: 15).coerceAtLeast(10)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        val barWidth = size.width / (values.size * 2f)
                        values.forEachIndexed { i, v ->
                            val ratio = v.toFloat() / maxVal
                            val h = (size.height * ratio).coerceAtLeast(8f)
                            val x = i * barWidth * 2f + barWidth * 0.5f
                            drawRoundRect(
                                color = if (i == values.lastIndex) MintAccent else PurplePrimary,
                                topLeft = Offset(x, size.height - h),
                                size = Size(barWidth, h),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        listOf("M", "T", "W", "T", "F", "S", "Today").forEach { d ->
                            Text(d, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Gem Store
        item {
            Text("Gem Store", style = MaterialTheme.typography.titleLarge)
            Text("Spend earned Gems to unlock advanced packs & badges", style = MaterialTheme.typography.bodyMedium)
        }

        items(ContentRepository.gemStoreItems) { item ->
            val owned = appState.unlockedItems.contains(item.id)
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(item.emoji, fontSize = 28.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        Text(item.description, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (owned) {
                        Surface(color = PurpleDim, shape = RoundedCornerShape(10.dp)) {
                            Text(
                                "Owned",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                color = PurplePrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                if (appState.purchaseGemItem(item)) onNotify("Unlocked ${item.title}!")
                                else onNotify("Need ${item.cost} Gems. Complete lessons & worksheets to earn more.")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SkyAccent),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("${item.cost} 💎", color = Color(0xFF082036), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatCard(
    label: String,
    value: String,
    tint: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SkillBar(label: String, score: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text("$score%", style = MaterialTheme.typography.labelLarge, color = color)
        }
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(8.dp)),
            color = color,
            trackColor = CardElevated
        )
    }
}

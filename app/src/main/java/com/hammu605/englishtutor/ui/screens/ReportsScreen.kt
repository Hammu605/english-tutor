package com.hammu605.englishtutor.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.runtime.rememberCoroutineScope
import com.hammu605.englishtutor.data.FishVoicePreset
import com.hammu605.englishtutor.util.SpeechHelper
import kotlinx.coroutines.launch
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.hammu605.englishtutor.data.AiProvider
import com.hammu605.englishtutor.data.AppState
import com.hammu605.englishtutor.data.ContentRepository
import com.hammu605.englishtutor.data.VoiceProvider
import com.hammu605.englishtutor.ui.theme.AmberAccent
import com.hammu605.englishtutor.ui.theme.BgDark
import com.hammu605.englishtutor.ui.theme.CardDark
import com.hammu605.englishtutor.ui.theme.CardElevated
import com.hammu605.englishtutor.ui.theme.CoralAccent
import com.hammu605.englishtutor.ui.theme.MintAccent
import com.hammu605.englishtutor.ui.theme.PurpleDim
import com.hammu605.englishtutor.ui.theme.PurplePrimary
import com.hammu605.englishtutor.ui.theme.SkyAccent
import com.hammu605.englishtutor.ui.theme.TextPrimary
import com.hammu605.englishtutor.ui.theme.TextSecondary

@Composable
fun ReportsScreen(
    appState: AppState,
    speechHelper: SpeechHelper,
    onNotify: (String) -> Unit
) {
    var showSettings by remember { mutableStateOf(false) }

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
                Column {
                    Text("Reports & Gem Store", style = MaterialTheme.typography.headlineMedium)
                    Text("AI: ${appState.settings.aiProvider.label} • Voice: ${appState.settings.voiceProvider.label}", style = MaterialTheme.typography.bodyMedium)
                }
                IconButton(
                    onClick = { showSettings = true },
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

    if (showSettings) {
        SettingsDialog(
            appState = appState,
            speechHelper = speechHelper,
            onDismiss = { showSettings = false },
            onSaved = {
                onNotify("Settings saved!")
                showSettings = false
            }
        )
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

@Composable
private fun SettingsDialog(
    appState: AppState,
    speechHelper: SpeechHelper,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var provider by remember { mutableStateOf(appState.settings.aiProvider) }
    var apiKey by remember { mutableStateOf(appState.settings.apiKey) }
    var customAiUrl by remember { mutableStateOf(appState.settings.customAiUrl) }
    var customAiModel by remember { mutableStateOf(appState.settings.customAiModel) }
    var voiceProvider by remember { mutableStateOf(appState.settings.voiceProvider) }
    var voiceApiKey by remember { mutableStateOf(appState.settings.voiceApiKey) }
    var voiceModel by remember { mutableStateOf(appState.settings.voiceModel.ifBlank { "s3-pro-free" }) }
    var voiceId by remember { mutableStateOf(appState.settings.voiceId) }
    var voiceName by remember { mutableStateOf(appState.settings.voiceName) }
    var customVoiceUrl by remember { mutableStateOf(appState.settings.customVoiceUrl) }
    var hinglish by remember { mutableStateOf(appState.settings.showHinglishHints) }
    var speed by remember { mutableFloatStateOf(appState.settings.voiceSpeed) }
    var testStatus by remember { mutableStateOf("") }
    var isLoadingVoices by remember { mutableStateOf(false) }
    var fishVoices by remember { mutableStateOf<List<FishVoicePreset>>(emptyList()) }

    val fishFreeModels = listOf("s3-pro-free", "s2.1-pro-free", "s3-pro", "s2-pro", "s1")

    Dialog(onDismissRequest = onDismiss) {
        Surface(color = CardDark, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
            LazyColumn(
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text("Tutor & API Settings", style = MaterialTheme.typography.titleLarge)
                }
                item {
                    Text("1. AI Chat Provider (Text & Grammar)", style = MaterialTheme.typography.labelLarge, color = PurplePrimary)
                    AiProvider.entries.forEach { p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { provider = p }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = provider == p, onClick = { provider = p })
                            Text(p.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                if (provider != AiProvider.OFFLINE) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = apiKey,
                                onValueChange = { apiKey = it },
                                label = { Text("${provider.label} API Key") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (provider == AiProvider.CUSTOM) {
                                OutlinedTextField(
                                    value = customAiUrl,
                                    onValueChange = { customAiUrl = it },
                                    label = { Text("Custom Chat Endpoint URL") },
                                    placeholder = { Text("https://api.example.com/v1/chat/completions") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            OutlinedTextField(
                                value = customAiModel,
                                onValueChange = { customAiModel = it },
                                label = { Text("Model (optional)") },
                                placeholder = { Text("e.g., gemini-1.5-flash / gpt-4o-mini") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(6.dp))
                    Text("2. Voice / Audio AI Provider (TTS)", style = MaterialTheme.typography.labelLarge, color = MintAccent)
                    VoiceProvider.entries.forEach { vp ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { voiceProvider = vp }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = voiceProvider == vp, onClick = { voiceProvider = vp })
                            Column {
                                Text(vp.label, style = MaterialTheme.typography.bodyLarge)
                                Text(vp.hint, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            }
                        }
                    }
                }
                if (voiceProvider != VoiceProvider.ANDROID_TTS) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = voiceApiKey,
                                onValueChange = { voiceApiKey = it },
                                label = { Text("${voiceProvider.label} API Key") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (voiceProvider == VoiceProvider.FISH_AUDIO) {
                                Text("Fish Audio Model (Free tier default: s3-pro-free)", style = MaterialTheme.typography.labelMedium, color = MintAccent)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(fishFreeModels) { m ->
                                        FilterChip(
                                            selected = voiceModel == m,
                                            onClick = { voiceModel = m },
                                            label = { Text(m, fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = PurpleDim,
                                                selectedLabelColor = PurplePrimary
                                            )
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = voiceModel,
                                    onValueChange = { voiceModel = it },
                                    label = { Text("Model Header (e.g. s3-pro-free / s2.1-pro-free)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = {
                                            isLoadingVoices = true
                                            testStatus = "Loading voices from Fish Audio..."
                                            scope.launch {
                                                val res = speechHelper.fetchFishAudioVoices(voiceApiKey)
                                                isLoadingVoices = false
                                                res.onSuccess { list ->
                                                    fishVoices = list
                                                    testStatus = "Loaded ${list.size} voices! Tap one below."
                                                }.onFailure { err ->
                                                    testStatus = "Voice load error: ${err.message}"
                                                }
                                            }
                                        },
                                        enabled = !isLoadingVoices,
                                        colors = ButtonDefaults.buttonColors(containerColor = CardElevated, contentColor = TextPrimary),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(if (isLoadingVoices) "Loading..." else "Load Voices", fontSize = 12.sp)
                                    }
                                    Text("Selected: $voiceName", style = MaterialTheme.typography.labelMedium, color = PurplePrimary, maxLines = 1)
                                }

                                if (fishVoices.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(fishVoices) { preset ->
                                            FilterChip(
                                                selected = voiceId == preset.id,
                                                onClick = {
                                                    voiceId = preset.id
                                                    voiceName = preset.title
                                                },
                                                label = { Text(preset.title.take(18), fontSize = 11.sp) }
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = voiceId,
                                onValueChange = {
                                    voiceId = it
                                    if (it.isBlank()) voiceName = "Default Voice"
                                },
                                label = { Text("Voice / Reference ID (optional)") },
                                placeholder = {
                                    Text(
                                        when (voiceProvider) {
                                            VoiceProvider.FISH_AUDIO -> "Optional — leave blank for default"
                                            VoiceProvider.ELEVENLABS -> "ElevenLabs voice_id"
                                            VoiceProvider.OPENAI_TTS -> "alloy / nova / shimmer / echo"
                                            else -> "Voice ID"
                                        }
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (voiceProvider == VoiceProvider.CUSTOM_TTS) {
                                OutlinedTextField(
                                    value = customVoiceUrl,
                                    onValueChange = { customVoiceUrl = it },
                                    label = { Text("Custom TTS Endpoint URL") },
                                    placeholder = { Text("https://api.example.com/v1/tts") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Button(
                                onClick = {
                                    testStatus = "Testing voice API..."
                                    val tempSettings = appState.settings.copy(
                                        voiceProvider = voiceProvider,
                                        voiceApiKey = voiceApiKey,
                                        voiceModel = voiceModel,
                                        voiceId = voiceId,
                                        voiceName = voiceName,
                                        customVoiceUrl = customVoiceUrl,
                                        voiceSpeed = speed
                                    )
                                    speechHelper.testVoice(tempSettings) { _, msg ->
                                        testStatus = msg
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MintAccent),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Test Voice API", color = Color(0xFF0A1F18), fontWeight = FontWeight.Bold)
                            }
                            if (testStatus.isNotBlank()) {
                                Text(
                                    testStatus,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (testStatus.startsWith("Success") || testStatus.startsWith("Loaded")) MintAccent else AmberAccent
                                )
                            }
                            Text(
                                "Stored only on your device. Automatically falls back to Android TTS if blank or offline.",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show Hinglish tips", style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = hinglish, onCheckedChange = { hinglish = it })
                    }
                }
                item {
                    Text("Tutor Voice Speed: ${"%.1f".format(speed)}x", style = MaterialTheme.typography.bodyLarge)
                    Slider(
                        value = speed,
                        onValueChange = { speed = it },
                        valueRange = 0.7f..1.3f
                    )
                }
                item {
                    TextButton(onClick = { appState.resetProgress() }) {
                        Text("Reset Local Progress", color = CoralAccent)
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDismiss) { Text("Cancel") }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                appState.updateSettings(
                                    appState.settings.copy(
                                        aiProvider = provider,
                                        apiKey = apiKey,
                                        customAiUrl = customAiUrl,
                                        customAiModel = customAiModel,
                                        voiceProvider = voiceProvider,
                                        voiceApiKey = voiceApiKey,
                                        voiceModel = voiceModel,
                                        voiceId = voiceId,
                                        voiceName = voiceName,
                                        customVoiceUrl = customVoiceUrl,
                                        showHinglishHints = hinglish,
                                        voiceSpeed = speed
                                    )
                                )
                                onSaved()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}

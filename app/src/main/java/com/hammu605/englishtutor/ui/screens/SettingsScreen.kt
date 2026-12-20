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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hammu605.englishtutor.data.AiProvider
import com.hammu605.englishtutor.data.AppState
import com.hammu605.englishtutor.data.FishVoicePreset
import com.hammu605.englishtutor.data.SmartTutorEngine
import com.hammu605.englishtutor.data.VoiceProfile
import com.hammu605.englishtutor.data.VoiceProvider
import com.hammu605.englishtutor.ui.theme.AmberAccent
import com.hammu605.englishtutor.ui.theme.BgDark
import com.hammu605.englishtutor.ui.theme.CardDark
import com.hammu605.englishtutor.ui.theme.CardElevated
import com.hammu605.englishtutor.ui.theme.CoralAccent
import com.hammu605.englishtutor.ui.theme.MintAccent
import com.hammu605.englishtutor.ui.theme.MintDim
import com.hammu605.englishtutor.ui.theme.PurpleDim
import com.hammu605.englishtutor.ui.theme.PurplePrimary
import com.hammu605.englishtutor.ui.theme.SurfaceDark
import com.hammu605.englishtutor.ui.theme.TextPrimary
import com.hammu605.englishtutor.ui.theme.TextSecondary
import com.hammu605.englishtutor.util.SpeechHelper
import com.hammu605.englishtutor.util.VoicePrintManager
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    appState: AppState,
    speechHelper: SpeechHelper,
    onRequestMicPermission: () -> Boolean,
    onBack: () -> Unit,
    onNotify: (String) -> Unit
) {
    val scope = rememberCoroutineScope()

    var provider by remember { mutableStateOf(appState.settings.aiProvider) }
    var apiKey by remember { mutableStateOf(appState.settings.apiKey) }
    var customAiUrl by remember { mutableStateOf(appState.settings.customAiUrl) }
    var customAiModel by remember { mutableStateOf(appState.settings.customAiModel) }
    var loadedAiModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoadingAiModels by remember { mutableStateOf(false) }
    var aiTestStatus by remember { mutableStateOf(appState.lastAiStatus) }
    var aiTestOk by remember { mutableStateOf(appState.lastAiConnected) }

    var voiceProvider by remember { mutableStateOf(appState.settings.voiceProvider) }
    var voiceApiKey by remember { mutableStateOf(appState.settings.voiceApiKey) }
    var voiceModel by remember { mutableStateOf(appState.settings.voiceModel.ifBlank { "s3-pro-free" }) }
    var voiceId by remember { mutableStateOf(appState.settings.voiceId) }
    var voiceName by remember { mutableStateOf(appState.settings.voiceName) }
    var customVoiceUrl by remember { mutableStateOf(appState.settings.customVoiceUrl) }
    var isLoadingVoices by remember { mutableStateOf(false) }
    var fishVoices by remember { mutableStateOf<List<FishVoicePreset>>(emptyList()) }
    var voiceTestStatus by remember { mutableStateOf(appState.lastVoiceStatus) }
    var voiceTestOk by remember { mutableStateOf(appState.lastVoiceConnected) }

    var alwaysOnMic by remember { mutableStateOf(appState.settings.alwaysOnMicInCall) }
    var bargeInEnabled by remember { mutableStateOf(appState.settings.bargeInEnabled) }
    var fastCallReplies by remember { mutableStateOf(appState.settings.fastCallReplies) }
    var micLanguage by remember { mutableStateOf(appState.settings.micLanguage.ifBlank { "en-IN" }) }
    var ignoreNoise by remember { mutableStateOf(appState.settings.ignoreNoiseInCall) }
    var askOtherSpeaker by remember { mutableStateOf(appState.settings.askBeforeOtherSpeaker) }
    var hinglish by remember { mutableStateOf(appState.settings.showHinglishHints) }
    var speed by remember { mutableFloatStateOf(appState.settings.voiceSpeed) }

    // Voice profile enrollment state (5-6 samples)
    var profileName by remember { mutableStateOf("") }
    var isRecordingSample by remember { mutableStateOf(false) }
    var enrollStatus by remember { mutableStateOf("") }
    val recordedSamples = remember { mutableStateListOf<List<Float>>() }

    val fishFreeModels = listOf("s3-pro-free", "s2.1-pro-free", "s3-pro", "s2-pro", "s1")

    fun buildCurrentSettings() = appState.settings.copy(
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
        alwaysOnMicInCall = alwaysOnMic,
        bargeInEnabled = bargeInEnabled,
        fastCallReplies = fastCallReplies,
        micLanguage = micLanguage,
        ignoreNoiseInCall = ignoreNoise,
        askBeforeOtherSpeaker = askOtherSpeaker,
        showHinglishHints = hinglish,
        voiceSpeed = speed
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        // Full-page Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceDark)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Text("Settings & APIs", style = MaterialTheme.typography.titleLarge)
                    Text("Full-page control for AI, Voice & Profiles", style = MaterialTheme.typography.labelMedium)
                }
            }
            Button(
                onClick = {
                    appState.updateSettings(buildCurrentSettings())
                    onNotify("All settings saved!")
                },
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Connection Status Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Connection Status", style = MaterialTheme.typography.titleMedium)
                        StatusRow(
                            label = "AI Chat (${provider.label})",
                            ok = if (provider == AiProvider.OFFLINE) true else aiTestOk,
                            detail = if (provider == AiProvider.OFFLINE) "Offline Smart Tutor Active" else aiTestStatus
                        )
                        StatusRow(
                            label = "Voice (${voiceProvider.label})",
                            ok = if (voiceProvider == VoiceProvider.ANDROID_TTS) true else voiceTestOk,
                            detail = if (voiceProvider == VoiceProvider.ANDROID_TTS) "Android built-in TTS ready" else voiceTestStatus
                        )
                    }
                }
            }

            // 1. AI Chat Provider Section (with Model Chips + Load Models + Test AI)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("1. AI Chat Provider (Gemini / OpenAI / Groq)", style = MaterialTheme.typography.titleMedium, color = PurplePrimary)
                        AiProvider.entries.forEach { p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        provider = p
                                        loadedAiModels = emptyList()
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = provider == p, onClick = {
                                    provider = p
                                    loadedAiModels = emptyList()
                                })
                                Text(p.label, style = MaterialTheme.typography.bodyLarge)
                            }
                        }

                        if (provider != AiProvider.OFFLINE) {
                            OutlinedTextField(
                                value = apiKey,
                                onValueChange = { apiKey = it },
                                label = { Text("${provider.label} API Key") },
                                placeholder = { Text(if (provider == AiProvider.GEMINI) "Paste Google AI Studio key..." else "Paste API key...") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (provider == AiProvider.CUSTOM) {
                                OutlinedTextField(
                                    value = customAiUrl,
                                    onValueChange = { customAiUrl = it },
                                    label = { Text("Custom Endpoint URL") },
                                    placeholder = { Text("https://api.example.com/v1/chat/completions") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            val chipModels = (loadedAiModels + SmartTutorEngine.defaultModelsFor(provider)).distinct()
                            if (chipModels.isNotEmpty()) {
                                Text("Choose Model (tap chip):", style = MaterialTheme.typography.labelMedium, color = MintAccent)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(chipModels) { m ->
                                        FilterChip(
                                            selected = customAiModel.ifBlank { chipModels.first() } == m,
                                            onClick = { customAiModel = m },
                                            label = { Text(m, fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = PurpleDim,
                                                selectedLabelColor = PurplePrimary
                                            )
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = customAiModel,
                                onValueChange = { customAiModel = it },
                                label = { Text("Model Name") },
                                placeholder = { Text(SmartTutorEngine.defaultModelsFor(provider).firstOrNull() ?: "model-name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        isLoadingAiModels = true
                                        aiTestStatus = "Loading models..."
                                        scope.launch {
                                            val res = SmartTutorEngine.fetchAvailableModels(provider, apiKey, customAiUrl)
                                            isLoadingAiModels = false
                                            res.onSuccess { list ->
                                                loadedAiModels = list
                                                if (customAiModel.isBlank() && list.isNotEmpty()) customAiModel = list.first()
                                                aiTestStatus = "Loaded ${list.size} live models! Tap one above."
                                            }.onFailure { err ->
                                                aiTestStatus = "Load models failed: ${err.message}"
                                                aiTestOk = false
                                            }
                                        }
                                    },
                                    enabled = !isLoadingAiModels,
                                    colors = ButtonDefaults.buttonColors(containerColor = CardElevated, contentColor = TextPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (isLoadingAiModels) "Loading..." else "Load Models", fontSize = 12.sp)
                                }

                                Button(
                                    onClick = {
                                        aiTestStatus = "Testing connection..."
                                        val s = buildCurrentSettings()
                                        appState.updateSettings(s)
                                        scope.launch {
                                            val (ok, msg) = SmartTutorEngine.testAiConnection(s)
                                            aiTestOk = ok
                                            aiTestStatus = msg
                                            appState.updateAiStatus(ok, msg)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Test AI API", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }

                            Text(
                                aiTestStatus,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (aiTestOk) MintAccent else AmberAccent
                            )
                        }
                    }
                }
            }

            // 2. Voice / Audio AI Provider Section
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("2. Voice / Audio AI (Fish Audio & more)", style = MaterialTheme.typography.titleMedium, color = MintAccent)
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

                        if (voiceProvider != VoiceProvider.ANDROID_TTS) {
                            OutlinedTextField(
                                value = voiceApiKey,
                                onValueChange = { voiceApiKey = it },
                                label = { Text("${voiceProvider.label} API Key") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (voiceProvider == VoiceProvider.FISH_AUDIO) {
                                Text("Fish Audio Free & Pro Models:", style = MaterialTheme.typography.labelMedium, color = MintAccent)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(fishFreeModels) { m ->
                                        FilterChip(
                                            selected = voiceModel == m,
                                            onClick = { voiceModel = m },
                                            label = { Text(m, fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MintDim,
                                                selectedLabelColor = MintAccent
                                            )
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = voiceModel,
                                    onValueChange = { voiceModel = it },
                                    label = { Text("Fish Model Header") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = {
                                            isLoadingVoices = true
                                            voiceTestStatus = "Loading voices..."
                                            scope.launch {
                                                val res = speechHelper.fetchFishAudioVoices(voiceApiKey)
                                                isLoadingVoices = false
                                                res.onSuccess { list ->
                                                    fishVoices = list
                                                    voiceTestStatus = "Loaded ${list.size} voices! Tap one below."
                                                }.onFailure { err ->
                                                    voiceTestStatus = "Load error: ${err.message}"
                                                    voiceTestOk = false
                                                }
                                            }
                                        },
                                        enabled = !isLoadingVoices,
                                        colors = ButtonDefaults.buttonColors(containerColor = CardElevated, contentColor = TextPrimary),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(if (isLoadingVoices) "Loading..." else "Load Voices", fontSize = 12.sp)
                                    }
                                    Text("Voice: $voiceName", style = MaterialTheme.typography.labelMedium, color = PurplePrimary, maxLines = 1)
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

                            if (voiceProvider == VoiceProvider.CUSTOM_TTS) {
                                OutlinedTextField(
                                    value = customVoiceUrl,
                                    onValueChange = { customVoiceUrl = it },
                                    label = { Text("Custom TTS Endpoint URL") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            OutlinedTextField(
                                value = voiceId,
                                onValueChange = {
                                    voiceId = it
                                    if (it.isBlank()) voiceName = "Default Voice"
                                },
                                label = { Text("Voice / Reference ID (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = {
                                    voiceTestStatus = "Testing voice API..."
                                    val s = buildCurrentSettings()
                                    appState.updateSettings(s)
                                    speechHelper.testVoice(s) { ok, msg ->
                                        voiceTestOk = ok
                                        voiceTestStatus = msg
                                        appState.updateVoiceStatus(ok, msg)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MintAccent),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Test Voice API", color = Color(0xFF0A1F18), fontWeight = FontWeight.Bold)
                            }
                            Text(
                                voiceTestStatus,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (voiceTestOk) MintAccent else AmberAccent
                            )
                        }
                    }
                }
            }

            // 3. Voice Profiles (5-6 samples for Speaker Recognition)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("3. Voice Profiles (Speaker Recognition)", style = MaterialTheme.typography.titleMedium, color = AmberAccent)
                        Text(
                            "Record 5–6 short voice samples (2 sec each) so the tutor recognizes you by name and detects if someone else is speaking nearby.",
                            style = MaterialTheme.typography.bodyMedium
                        )

                        OutlinedTextField(
                            value = profileName,
                            onValueChange = { profileName = it },
                            label = { Text("Person's Name (e.g. Harman)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    if (profileName.isBlank()) {
                                        enrollStatus = "Enter a name first."
                                        return@Button
                                    }
                                    if (!onRequestMicPermission()) return@Button
                                    isRecordingSample = true
                                    enrollStatus = "Speak naturally for 2 seconds..."
                                    scope.launch {
                                        val res = VoicePrintManager.recordVoiceSample()
                                        isRecordingSample = false
                                        res.onSuccess { sample ->
                                            recordedSamples.add(sample)
                                            enrollStatus = "Captured sample ${recordedSamples.size}/6!"
                                        }.onFailure { err ->
                                            enrollStatus = "Error: ${err.message}"
                                        }
                                    }
                                },
                                enabled = !isRecordingSample && recordedSamples.size < 6,
                                colors = ButtonDefaults.buttonColors(containerColor = MintDim, contentColor = MintAccent),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Mic, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isRecordingSample) "Recording..." else "Sample (${recordedSamples.size}/6)", fontSize = 12.sp)
                            }

                            Button(
                                onClick = {
                                    if (profileName.isBlank() || recordedSamples.size < 2) {
                                        enrollStatus = "Record at least 2 samples (5–6 recommended)."
                                        return@Button
                                    }
                                    val avg = VoicePrintManager.averageFeatures(recordedSamples)
                                    val profile = VoiceProfile(
                                        id = "vp_${System.currentTimeMillis()}",
                                        name = profileName.trim(),
                                        sampleCount = recordedSamples.size,
                                        features = avg,
                                        isPrimary = appState.voiceProfiles.isEmpty()
                                    )
                                    appState.saveVoiceProfile(profile)
                                    enrollStatus = "Saved '${profile.name}' with ${profile.sampleCount} samples!"
                                    recordedSamples.clear()
                                    profileName = ""
                                },
                                enabled = recordedSamples.size >= 2 && profileName.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Save Profile", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (enrollStatus.isNotBlank()) {
                            Text(enrollStatus, style = MaterialTheme.typography.labelMedium, color = MintAccent)
                        }

                        appState.voiceProfiles.forEach { vp ->
                            Surface(
                                color = CardElevated,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Person, null, tint = if (vp.isPrimary) AmberAccent else PurplePrimary)
                                        Column {
                                            Text(
                                                if (vp.isPrimary) "${vp.name} (Primary Caller)" else vp.name,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text("${vp.sampleCount} voice samples saved", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                    Row {
                                        if (!vp.isPrimary) {
                                            IconButton(onClick = { appState.setPrimaryProfile(vp.id) }) {
                                                Icon(Icons.Default.Star, contentDescription = "Set Primary", tint = AmberAccent)
                                            }
                                        }
                                        IconButton(onClick = { appState.deleteVoiceProfile(vp.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CoralAccent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Call & Smart Listening Preferences
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("4. Call & Smart Listening", style = MaterialTheme.typography.titleMedium)
                        ToggleRow("Fast short replies (low thinking)", fastCallReplies) { fastCallReplies = it }
                        ToggleRow("Interrupt AI while speaking (Barge-in)", bargeInEnabled) { bargeInEnabled = it }
                        ToggleRow("Always-on mic during calls", alwaysOnMic) { alwaysOnMic = it }
                        ToggleRow("Ignore background noise (rare check-in)", ignoreNoise) { ignoreNoise = it }
                        ToggleRow("Ask before answering another speaker", askOtherSpeaker) { askOtherSpeaker = it }
                        ToggleRow("Show Hinglish tips", hinglish) { hinglish = it }
                        Spacer(Modifier.height(4.dp))
                        Text("Mic Recognition Language:", style = MaterialTheme.typography.labelLarge, color = MintAccent)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("en-IN" to "Indian English", "en-US" to "US English", "hi-IN" to "Hindi / Hinglish")) { (code, label) ->
                                FilterChip(
                                    selected = micLanguage == code,
                                    onClick = { micLanguage = code },
                                    label = { Text(label, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MintDim,
                                        selectedLabelColor = MintAccent
                                    )
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Tutor Voice Speed: ${"%.1f".format(speed)}x", style = MaterialTheme.typography.bodyLarge)
                        Slider(value = speed, onValueChange = { speed = it }, valueRange = 0.7f..1.3f)
                        TextButton(onClick = {
                            appState.resetProgress()
                            onNotify("Progress reset.")
                        }) {
                            Text("Reset Local Progress", color = CoralAccent)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(18.dp)) }
        }
    }
}

@Composable
private fun StatusRow(label: String, ok: Boolean, detail: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .background(if (ok) MintDim else Color(0xFF432028), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (ok) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                null,
                tint = if (ok) MintAccent else CoralAccent,
                modifier = Modifier.size(16.dp)
            )
        }
        Column {
            Text(label, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            Text(detail, style = MaterialTheme.typography.labelMedium, color = if (ok) MintAccent else AmberAccent, maxLines = 2)
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

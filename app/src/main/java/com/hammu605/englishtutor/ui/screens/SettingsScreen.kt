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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.ui.platform.LocalContext
import java.io.File
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hammu605.englishtutor.data.AiProvider
import com.hammu605.englishtutor.data.AppState
import com.hammu605.englishtutor.data.FishVoicePreset
import com.hammu605.englishtutor.data.SmartTutorEngine
import com.hammu605.englishtutor.data.VoiceAutoLearner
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

private enum class SettingsPage(val title: String) {
    HUB("Settings"),
    AI_API("AI Chat API"),
    VOICE_API("Voice & Audio"),
    CALL_MIC("Call & Mic"),
    PROFILES("Voice Profiles"),
    GENERAL("General")
}

@Composable
fun SettingsScreen(
    appState: AppState,
    speechHelper: SpeechHelper,
    onRequestMicPermission: () -> Boolean,
    onBack: () -> Unit,
    onNotify: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var page by remember { mutableStateOf(SettingsPage.HUB) }
    var playingClipPath by remember { mutableStateOf<String?>(null) }
    val clipPlayer = remember { mutableStateOf<android.media.MediaPlayer?>(null) }
    val recordedClipPaths = remember { mutableStateListOf<String>() }

    fun togglePlayClip(path: String) {
        if (playingClipPath == path) {
            try { clipPlayer.value?.stop(); clipPlayer.value?.release() } catch (_: Exception) {}
            clipPlayer.value = null
            playingClipPath = null
            return
        }
        val f = File(path)
        if (!f.exists() || f.length() < 100L) {
            onNotify("Audio clip not found.")
            return
        }
        try {
            clipPlayer.value?.release()
            clipPlayer.value = android.media.MediaPlayer().apply {
                setDataSource(path)
                setOnCompletionListener {
                    playingClipPath = null
                    it.release()
                    clipPlayer.value = null
                }
                prepare()
                start()
            }
            playingClipPath = path
        } catch (e: Exception) {
            playingClipPath = null
            onNotify("Cannot play clip: ${e.message}")
        }
    }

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
    var fishBitrate by remember { mutableStateOf(appState.settings.fishBitrateKbps) }
    var fishVoiceLang by remember { mutableStateOf(appState.settings.fishVoiceLang.ifBlank { "en" }) }
    var tutorGender by remember { mutableStateOf(appState.settings.tutorGender.ifBlank { "male" }) }
    var autoLearnVoices by remember { mutableStateOf(appState.settings.autoLearnVoices) }
    var editingProfile by remember { mutableStateOf<VoiceProfile?>(null) }
    var renameText by remember { mutableStateOf("") }
    var renameGender by remember { mutableStateOf("male") }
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
    var humanizerEnabled by remember { mutableStateOf(appState.settings.humanizerEnabled) }
    var micLanguage by remember { mutableStateOf(appState.settings.micLanguage.ifBlank { "en-IN" }) }
    var ignoreNoise by remember { mutableStateOf(appState.settings.ignoreNoiseInCall) }
    var askOtherSpeaker by remember { mutableStateOf(appState.settings.askBeforeOtherSpeaker) }
    var hinglish by remember { mutableStateOf(appState.settings.showHinglishHints) }
    var speed by remember { mutableFloatStateOf(appState.settings.voiceSpeed) }
    var englishLevel by remember { mutableStateOf(appState.settings.englishLevel.ifBlank { "Intermediate" }) }
    var nativeLanguage by remember { mutableStateOf(appState.settings.nativeLanguage.ifBlank { "Hindi" }) }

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
        fishBitrateKbps = fishBitrate,
        fishVoiceLang = fishVoiceLang,
        tutorGender = tutorGender,
        autoLearnVoices = autoLearnVoices,
        voiceId = voiceId,
        voiceName = voiceName,
        customVoiceUrl = customVoiceUrl,
        alwaysOnMicInCall = alwaysOnMic,
        bargeInEnabled = bargeInEnabled,
        fastCallReplies = fastCallReplies,
        humanizerEnabled = humanizerEnabled,
        micLanguage = micLanguage,
        ignoreNoiseInCall = ignoreNoise,
        askBeforeOtherSpeaker = askOtherSpeaker,
        showHinglishHints = hinglish,
        voiceSpeed = speed,
        englishLevel = englishLevel,
        nativeLanguage = nativeLanguage
    )

    fun saveAll() {
        appState.updateSettings(buildCurrentSettings())
        onNotify("Saved")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        // Minimal Native Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceDark)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (page == SettingsPage.HUB) onBack() else page = SettingsPage.HUB }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Text(page.title, style = MaterialTheme.typography.titleLarge)
            }
            if (page != SettingsPage.HUB) {
                Button(
                    onClick = { saveAll() },
                    colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
        }

        when (page) {
            SettingsPage.HUB -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusRow(
                                    label = if (provider == AiProvider.OFFLINE) "AI • Offline" else "AI • ${provider.label}",
                                    ok = if (provider == AiProvider.OFFLINE) true else aiTestOk,
                                    detail = if (provider == AiProvider.OFFLINE) "Smart varied offline mode" else aiTestStatus
                                )
                                StatusRow(
                                    label = "Voice • ${voiceProvider.label}",
                                    ok = if (voiceProvider == VoiceProvider.ANDROID_TTS) true else voiceTestOk,
                                    detail = if (voiceProvider == VoiceProvider.ANDROID_TTS) "Built-in TTS" else voiceTestStatus
                                )
                            }
                        }
                    }

                    item {
                        SettingsHubRow(
                            icon = Icons.Default.Key,
                            tint = PurplePrimary,
                            title = "AI Chat API",
                            subtitle = if (provider == AiProvider.OFFLINE) "Offline mode" else "${provider.label} • ${customAiModel.ifBlank { "default" }}"
                        ) { page = SettingsPage.AI_API }
                    }
                    item {
                        SettingsHubRow(
                            icon = Icons.Default.GraphicEq,
                            tint = MintAccent,
                            title = "Voice & Audio",
                            subtitle = if (voiceProvider == VoiceProvider.FISH_AUDIO) "Fish Audio • $voiceModel" else voiceProvider.label
                        ) { page = SettingsPage.VOICE_API }
                    }
                    item {
                        SettingsHubRow(
                            icon = Icons.Default.Call,
                            tint = AmberAccent,
                            title = "Call & Mic",
                            subtitle = "$micLanguage • Barge-in ${if (bargeInEnabled) "ON" else "OFF"}"
                        ) { page = SettingsPage.CALL_MIC }
                    }
                    item {
                        SettingsHubRow(
                            icon = Icons.Default.Person,
                            tint = Color(0xFF60A5FA),
                            title = "Voice Profiles",
                            subtitle = "${appState.voiceProfiles.size} saved"
                        ) { page = SettingsPage.PROFILES }
                    }
                    item {
                        SettingsHubRow(
                            icon = Icons.Default.Tune,
                            tint = TextSecondary,
                            title = "General",
                            subtitle = "${if (nativeLanguage == "Punjabi") "ਪੰਜਾਬੀ" else "हिंदी"} → EN • $englishLevel • v2.2.0-test.14"
                        ) { page = SettingsPage.GENERAL }
                    }
                }
            }

            SettingsPage.AI_API -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                            }
                        }
                    }

                    if (provider != AiProvider.OFFLINE) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CardDark),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = apiKey,
                                        onValueChange = { apiKey = it },
                                        label = { Text("API Key") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (provider == AiProvider.CUSTOM) {
                                        OutlinedTextField(
                                            value = customAiUrl,
                                            onValueChange = { customAiUrl = it },
                                            label = { Text("Endpoint URL") },
                                            placeholder = { Text("https://api.example.com/v1/chat/completions") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    val chipModels = (loadedAiModels + SmartTutorEngine.defaultModelsFor(provider)).distinct()
                                    if (chipModels.isNotEmpty()) {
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
                                                        aiTestStatus = "${list.size} models loaded"
                                                    }.onFailure { err ->
                                                        aiTestStatus = "${err.message}"
                                                        aiTestOk = false
                                                    }
                                                }
                                            },
                                            enabled = !isLoadingAiModels,
                                            colors = ButtonDefaults.buttonColors(containerColor = CardElevated, contentColor = TextPrimary),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(if (isLoadingAiModels) "Loading…" else "Load Models", fontSize = 12.sp)
                                        }
                                        Button(
                                            onClick = {
                                                aiTestStatus = "Testing…"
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
                                            Text("Test API", fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
                }
            }

            SettingsPage.VOICE_API -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                VoiceProvider.entries.forEach { vp ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { voiceProvider = vp }
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(selected = voiceProvider == vp, onClick = { voiceProvider = vp })
                                        Text(vp.label, style = MaterialTheme.typography.bodyLarge)
                                    }
                                }
                            }
                        }
                    }

                    if (voiceProvider != VoiceProvider.ANDROID_TTS) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CardDark),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = voiceApiKey,
                                        onValueChange = { voiceApiKey = it },
                                        label = { Text("API Key") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (voiceProvider == VoiceProvider.FISH_AUDIO) {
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
                                            label = { Text("Model") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text("Voice Language:", style = MaterialTheme.typography.labelMedium, color = MintAccent)
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(listOf("en" to "English", "hi" to "Hindi", "" to "All")) { (code, label) ->
                                                FilterChip(
                                                    selected = fishVoiceLang == code,
                                                    onClick = { fishVoiceLang = code },
                                                    label = { Text(label, fontSize = 11.sp) },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = PurpleDim,
                                                        selectedLabelColor = PurplePrimary
                                                    )
                                                )
                                            }
                                        }
                                        Text("MP3 Bitrate (Fish supported):", style = MaterialTheme.typography.labelMedium, color = MintAccent)
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(listOf(64 to "64 kbps (Fast)", 128 to "128 kbps", 192 to "192 kbps")) { (br, label) ->
                                                FilterChip(
                                                    selected = fishBitrate == br,
                                                    onClick = { fishBitrate = br },
                                                    label = { Text(label, fontSize = 11.sp) },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = MintDim,
                                                        selectedLabelColor = MintAccent
                                                    )
                                                )
                                            }
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Button(
                                                onClick = {
                                                    isLoadingVoices = true
                                                    voiceTestStatus = "Loading voices…"
                                                    scope.launch {
                                                        val res = speechHelper.fetchFishAudioVoices(voiceApiKey, fishVoiceLang)
                                                        isLoadingVoices = false
                                                        res.onSuccess { list ->
                                                            fishVoices = list
                                                            voiceTestStatus = "${list.size} voices loaded"
                                                        }.onFailure { err ->
                                                            voiceTestStatus = "${err.message}"
                                                            voiceTestOk = false
                                                        }
                                                    }
                                                },
                                                enabled = !isLoadingVoices,
                                                colors = ButtonDefaults.buttonColors(containerColor = CardElevated, contentColor = TextPrimary),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Text(if (isLoadingVoices) "Loading…" else "Load Voices", fontSize = 12.sp)
                                            }
                                            Text(voiceName, style = MaterialTheme.typography.labelMedium, color = MintAccent, maxLines = 1)
                                        }
                                        if (fishVoices.isNotEmpty()) {
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                items(fishVoices) { preset ->
                                                    FilterChip(
                                                        selected = voiceId == preset.id,
                                                        onClick = {
                                                            voiceId = preset.id
                                                            voiceName = preset.title
                                                            VoiceAutoLearner.inferGenderFromVoiceTitle(preset.title)?.let {
                                                                tutorGender = it
                                                            }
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
                                            label = { Text("TTS Endpoint URL") },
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
                                        label = { Text("Voice ID (optional)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            voiceTestStatus = "Testing…"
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
                                        Text("Test Voice", color = Color(0xFF0A1F18), fontWeight = FontWeight.Bold)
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

                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Tutor Voice Gender", style = MaterialTheme.typography.titleMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf("male" to "Male", "female" to "Female")) { (g, label) ->
                                        FilterChip(
                                            selected = tutorGender == g,
                                            onClick = { tutorGender = g },
                                            label = { Text(label, fontSize = 12.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = PurpleDim,
                                                selectedLabelColor = PurplePrimary
                                            )
                                        )
                                    }
                                }
                                Text("Speech Speed: ${"%.1f".format(speed)}x", style = MaterialTheme.typography.bodyLarge)
                                Slider(value = speed, onValueChange = { speed = it }, valueRange = 0.7f..1.3f)
                            }
                        }
                    }
                }
            }

            SettingsPage.CALL_MIC -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ToggleRow("Fast short replies", fastCallReplies) { fastCallReplies = it }
                                ToggleRow("Interrupt while speaking", bargeInEnabled) { bargeInEnabled = it }
                                ToggleRow("Always-on mic", alwaysOnMic) { alwaysOnMic = it }
                                ToggleRow("Ignore background noise", ignoreNoise) { ignoreNoise = it }
                                ToggleRow("Ask before other speaker", askOtherSpeaker) { askOtherSpeaker = it }
                            }
                        }
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Mic Language", style = MaterialTheme.typography.titleMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf("en-IN" to "Indian English", "en-US" to "US English", "hi-IN" to "Hindi / Hinglish")) { (code, label) ->
                                        FilterChip(
                                            selected = micLanguage == code,
                                            onClick = { micLanguage = code },
                                            label = { Text(label, fontSize = 12.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MintDim,
                                                selectedLabelColor = MintAccent
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SettingsPage.PROFILES -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ToggleRow("Auto-learn voices during calls", autoLearnVoices) { autoLearnVoices = it }
                                Text(
                                    "Collects up to 7 samples automatically while you talk. Tap a speaker below to rename or set Male/Female.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    if (appState.voiceProfiles.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CardDark),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "No voices learned yet. Start a call and speak naturally—profiles appear here automatically.",
                                    modifier = Modifier.padding(16.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    items(appState.voiceProfiles, key = { it.id }) { vp ->
                        Surface(
                            color = CardDark,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Person, null, tint = if (vp.isPrimary) AmberAccent else PurplePrimary)
                                        Column {
                                            Text(
                                                if (vp.isPrimary) "${vp.name} (Primary)" else vp.name,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                "${vp.sampleCount}/${VoiceAutoLearner.MAX_AUTO_SAMPLES} samples • ${vp.clipPaths.size} audio clips • ${vp.gender.replaceFirstChar { it.uppercaseChar() }}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (vp.isAutoNamed) AmberAccent else MintAccent
                                            )
                                        }
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            editingProfile = vp
                                            renameText = vp.name
                                            renameGender = vp.gender
                                        }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Rename", tint = PurplePrimary)
                                        }
                                        if (!vp.isPrimary) {
                                            IconButton(onClick = { appState.setPrimaryProfile(vp.id) }) {
                                                Icon(Icons.Default.Star, contentDescription = "Primary", tint = AmberAccent)
                                            }
                                        }
                                        IconButton(onClick = { appState.deleteVoiceProfile(vp.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CoralAccent)
                                        }
                                    }
                                }

                                // Detailed sample log: shows duration in seconds + what was spoken!
                                if (vp.sampleMeta.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Saved Samples (Duration & Speech):", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        vp.sampleMeta.forEachIndexed { idx, sm ->
                                            Surface(
                                                color = CardElevated.copy(alpha = 0.7f),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    if (sm.clipPath.isNotBlank()) {
                                                        val isPlay = playingClipPath == sm.clipPath
                                                        IconButton(
                                                            onClick = { togglePlayClip(sm.clipPath) },
                                                            modifier = Modifier.size(26.dp)
                                                        ) {
                                                            Icon(
                                                                if (isPlay) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                                contentDescription = "Play",
                                                                tint = if (isPlay) MintAccent else PurplePrimary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        "${idx + 1}. ${"%.1f".format(sm.durationSec)}s • ${sm.transcript.ifBlank { "Voice clip" }}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextPrimary,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else if (vp.clipPaths.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(vp.clipPaths.withIndex().toList(), key = { it.value }) { (idx, path) ->
                                            val isPlaying = playingClipPath == path
                                            Surface(
                                                color = if (isPlaying) MintDim else CardElevated,
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(start = 4.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    IconButton(
                                                        onClick = { togglePlayClip(path) },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(
                                                            if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                            contentDescription = "Play clip",
                                                            tint = if (isPlaying) MintAccent else PurplePrimary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    Text("Clip ${idx + 1}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                                    IconButton(
                                                        onClick = { appState.deleteClipFromProfile(vp.id, path) },
                                                        modifier = Modifier.size(22.dp)
                                                    ) {
                                                        Icon(Icons.Default.Delete, contentDescription = "Remove clip", tint = TextSecondary, modifier = Modifier.size(13.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        if (!onRequestMicPermission()) return@TextButton
                                        val outFile = File(context.filesDir, "voice_clips/${vp.id}/clip_${System.currentTimeMillis()}.wav")
                                        onNotify("Recording 2s clip for ${vp.name}…")
                                        scope.launch {
                                            val res = VoicePrintManager.recordVoiceSample(outFile)
                                            res.onSuccess {
                                                appState.attachClipToProfile(vp.id, outFile.absolutePath)
                                                onNotify("Saved playable clip for ${vp.name}!")
                                            }.onFailure { err ->
                                                onNotify(err.message ?: "Recording failed")
                                            }
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Default.Mic, null, modifier = Modifier.size(15.dp), tint = MintAccent)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Record audio clip for ${vp.name}", style = MaterialTheme.typography.labelSmall, color = MintAccent)
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Optional: Manual Sample", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                                OutlinedTextField(
                                    value = profileName,
                                    onValueChange = { profileName = it },
                                    label = { Text("Name") },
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
                                            enrollStatus = "Speak for 2 seconds…"
                                            scope.launch {
                                                val clipFile = File(context.filesDir, "voice_clips/manual_${System.currentTimeMillis()}.wav")
                                                val res = VoicePrintManager.recordVoiceSample(clipFile)
                                                isRecordingSample = false
                                                res.onSuccess { sample ->
                                                    recordedSamples.add(sample)
                                                    if (clipFile.exists()) recordedClipPaths.add(clipFile.absolutePath)
                                                    enrollStatus = "Sample ${recordedSamples.size}/6 saved (playable)"
                                                }.onFailure { err ->
                                                    enrollStatus = "${err.message}"
                                                }
                                            }
                                        },
                                        enabled = !isRecordingSample && recordedSamples.size < 6,
                                        colors = ButtonDefaults.buttonColors(containerColor = CardElevated, contentColor = TextPrimary),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Mic, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isRecordingSample) "Recording…" else "Add (${recordedSamples.size}/6)", fontSize = 12.sp)
                                    }
                                    Button(
                                        onClick = {
                                            val avg = VoicePrintManager.averageFeatures(recordedSamples)
                                            val profile = VoiceProfile(
                                                id = "vp_${System.currentTimeMillis()}",
                                                name = profileName.trim(),
                                                sampleCount = recordedSamples.size,
                                                features = avg,
                                                gender = renameGender,
                                                isPrimary = appState.voiceProfiles.isEmpty(),
                                                isAutoNamed = false,
                                                clipPaths = recordedClipPaths.toList()
                                            )
                                            appState.saveVoiceProfile(profile)
                                            enrollStatus = "Saved ${profile.name}"
                                            recordedSamples.clear()
                                            recordedClipPaths.clear()
                                            profileName = ""
                                        },
                                        enabled = recordedSamples.size >= 2 && profileName.isNotBlank(),
                                        colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Save", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                                if (enrollStatus.isNotBlank()) {
                                    Text(enrollStatus, style = MaterialTheme.typography.labelMedium, color = MintAccent)
                                }
                            }
                        }
                    }
                }
            }

            SettingsPage.GENERAL -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("English Level (Indian English)", style = MaterialTheme.typography.titleMedium)
                                Text("AI adapts vocabulary & sentence difficulty to this level.", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf("Beginner", "Elementary", "Intermediate", "Upper", "Advanced")) { lvl ->
                                        FilterChip(
                                            selected = englishLevel == lvl,
                                            onClick = { englishLevel = lvl },
                                            label = { Text(lvl) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = PurpleDim,
                                                selectedLabelColor = PurplePrimary
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ToggleRow("Humanizer (natural replies)", humanizerEnabled) { humanizerEnabled = it }
                                ToggleRow("Hindi tips (Devanagari)", hinglish) { hinglish = it }
                            }
                        }
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Learning Language Pair", style = MaterialTheme.typography.titleMedium)
                                Text("Choose which language to translate meanings & hints into.", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf("Hindi" to "हिंदी → English", "Punjabi" to "ਪੰਜਾਬੀ → English")) { (code, label) ->
                                        FilterChip(
                                            selected = nativeLanguage == code,
                                            onClick = { nativeLanguage = code },
                                            label = { Text(label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MintDim,
                                                selectedLabelColor = MintAccent
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("English Tutor v2.2.0-test.14", style = MaterialTheme.typography.titleMedium)
                                Text("Same-key signing active — future updates install directly over this app.", style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(4.dp))
                                TextButton(onClick = {
                                    appState.resetProgress()
                                    onNotify("Progress reset")
                                }) {
                                    Text("Reset progress", color = CoralAccent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingProfile?.let { target ->
        AlertDialog(
            onDismissRequest = { editingProfile = null },
            containerColor = CardDark,
            title = { Text("Edit Voice Profile", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        label = { Text("Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("male" to "Male", "female" to "Female")) { (g, label) ->
                            FilterChip(
                                selected = renameGender == g,
                                onClick = { renameGender = g },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PurpleDim,
                                    selectedLabelColor = PurplePrimary
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        appState.renameVoiceProfile(target.id, renameText, renameGender)
                        onNotify("Updated ${renameText.trim().ifBlank { target.name }}")
                        editingProfile = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingProfile = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsHubRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(tint.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = TextSecondary)
        }
    }
}

@Composable
private fun StatusRow(label: String, ok: Boolean, detail: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(
            if (ok) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
            null,
            tint = if (ok) MintAccent else CoralAccent,
            modifier = Modifier.size(18.dp)
        )
        Column {
            Text(label, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            Text(detail, style = MaterialTheme.typography.labelMedium, color = if (ok) MintAccent else AmberAccent, maxLines = 1)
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

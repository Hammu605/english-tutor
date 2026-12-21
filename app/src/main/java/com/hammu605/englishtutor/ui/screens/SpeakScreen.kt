package com.hammu605.englishtutor.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.ui.platform.LocalContext
import java.io.ByteArrayOutputStream
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hammu605.englishtutor.data.AppState
import com.hammu605.englishtutor.data.ChatMessage
import com.hammu605.englishtutor.data.ContentRepository
import com.hammu605.englishtutor.data.SmartTutorEngine
import com.hammu605.englishtutor.data.SpeakingScenario
import com.hammu605.englishtutor.data.VoiceAutoLearner
import com.hammu605.englishtutor.ui.components.AudioWaveformBars
import com.hammu605.englishtutor.ui.components.LivingVoiceOrb
import com.hammu605.englishtutor.ui.theme.AmberAccent
import com.hammu605.englishtutor.ui.theme.BgDark
import com.hammu605.englishtutor.ui.theme.CardDark
import com.hammu605.englishtutor.ui.theme.CardElevated
import com.hammu605.englishtutor.ui.theme.CoralAccent
import com.hammu605.englishtutor.ui.theme.MintAccent
import com.hammu605.englishtutor.ui.theme.MintDim
import com.hammu605.englishtutor.ui.theme.PurpleDim
import com.hammu605.englishtutor.ui.theme.PurplePrimary
import com.hammu605.englishtutor.ui.theme.TextPrimary
import com.hammu605.englishtutor.ui.theme.TextSecondary
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.hammu605.englishtutor.util.CallAudioManager
import com.hammu605.englishtutor.util.SpeechHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpeakScreen(
    appState: AppState,
    speechHelper: SpeechHelper,
    callAudioManager: CallAudioManager,
    selectedScenario: SpeakingScenario,
    initialCallMode: Boolean,
    onScenarioChange: (SpeakingScenario) -> Unit,
    onRequestMicPermission: () -> Boolean,
    onNotify: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var isCallMode by remember(initialCallMode) { mutableStateOf(initialCallMode) }
    var autoHandsFree by remember { mutableStateOf(appState.settings.alwaysOnMicInCall) }
    var isMuted by remember { mutableStateOf(false) }
    var showCaptions by remember { mutableStateOf(true) }
    var callSeconds by remember { mutableIntStateOf(0) }
    var inputText by remember { mutableStateOf("") }
    var turnIndex by remember(selectedScenario.id) { mutableIntStateOf(0) }
    var isThinking by remember { mutableStateOf(false) }
    var lastLatencyMs by remember { mutableStateOf<Long?>(null) }
    var wasInterrupted by remember { mutableStateOf(false) }
    var interruptedRemainder by remember { mutableStateOf<String?>(null) }
    var currentSpokenText by remember { mutableStateOf<String?>(null) }
    var consecutiveNoiseCount by remember { mutableIntStateOf(0) }
    var lastNoisePromptAt by remember { mutableStateOf(0L) }
    var lastTurnRms by remember { mutableStateOf<List<Float>>(emptyList()) }
    var lastTurnDurationMs by remember { mutableStateOf(0L) }
    var pendingUnknownProfileId by remember { mutableStateOf<String?>(null) }
    var tappedWord by remember { mutableStateOf<String?>(null) }
    var tappedWordMeaning by remember { mutableStateOf("") }
    var isTranslatingWord by remember { mutableStateOf(false) }
    var showSummaryDialog by remember { mutableStateOf(false) }
    var summaryText by remember { mutableStateOf("") }
    var isLoadingSummary by remember { mutableStateOf(false) }
    var dynamicSuggestions by remember(selectedScenario.id) {
        mutableStateOf(selectedScenario.sampleReplies.take(3))
    }
    var translationsByMsgId by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }
    var translatingMsgId by remember { mutableStateOf<Long?>(null) }
    val nativeLangLabel = if (appState.settings.nativeLanguage.equals("Punjabi", ignoreCase = true)) "ਪੰਜਾਬੀ" else "हिंदी"
    var activeSpeakerName by remember {
        mutableStateOf(
            appState.voiceProfiles.firstOrNull { it.isPrimary }?.name
                ?: appState.voiceProfiles.firstOrNull()?.name
        )
    }
    var activeCallerGender by remember {
        mutableStateOf(
            appState.voiceProfiles.firstOrNull { it.isPrimary }?.gender ?: "male"
        )
    }
    val primarySpeakerName = activeSpeakerName

    val isListening by speechHelper.isListening.collectAsState()
    val isSpeaking by speechHelper.isSpeaking.collectAsState()
    val isBargeInArmed by speechHelper.isBargeInArmed.collectAsState()
    val rmsLevel by speechHelper.rmsLevel.collectAsState()
    val partialText by speechHelper.partialText.collectAsState()
    val isEarpieceMode by callAudioManager.isEarpieceMode.collectAsState()

    val messages = remember(selectedScenario.id) {
        appState.getChatMessages(selectedScenario)
    }
    val listState = rememberLazyListState()
    val context = LocalContext.current

    fun sendPhotoBytes(bytes: ByteArray, label: String) {
        val q = inputText.trim().ifBlank { "Please read and explain this page/screenshot simply." }
        inputText = ""
        messages.add(ChatMessage(id = System.currentTimeMillis(), isUser = true, text = "$label $q"))
        isThinking = true
        scope.launch {
            val explanation = SmartTutorEngine.explainBookPhoto(bytes, q, appState.settings)
            messages.add(ChatMessage(id = System.currentTimeMillis() + 1, isUser = false, text = explanation))
            appState.persistChatMessages(selectedScenario.id, messages)
            isThinking = false
            speechHelper.speak(explanation, appState.settings)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, stream)
            sendPhotoBytes(stream.toByteArray(), "📷")
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null && bytes.isNotEmpty()) {
                    sendPhotoBytes(bytes, "🖼️")
                } else {
                    onNotify("Could not read selected image.")
                }
            } catch (e: Exception) {
                onNotify("Image error: ${e.message}")
            }
        }
    }

    // Live call timer & default earpiece routing on call start
    LaunchedEffect(isCallMode) {
        if (isCallMode) {
            callAudioManager.setEarpieceMode(true)
            callSeconds = 0
            while (true) {
                delay(1000L)
                callSeconds++
            }
        }
    }

    // Ensure call audio, barge-in & proximity lock are cleaned up when leaving Call Mode or screen
    DisposableEffect(isCallMode) {
        if (!isCallMode) {
            speechHelper.stopBargeInMonitor()
            callAudioManager.stopCallAudio()
        }
        onDispose {
            speechHelper.stopBargeInMonitor()
            if (isCallMode) {
                callAudioManager.stopCallAudio()
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
            val lastAi = messages.lastOrNull { !it.isUser }?.text
            if (!lastAi.isNullOrBlank()) {
                val fresh = SmartTutorEngine.generateSuggestions(lastAi, selectedScenario, appState.settings)
                if (fresh.isNotEmpty()) dynamicSuggestions = fresh
            }
        }
    }

    lateinit var sendMessage: (String) -> Unit

    fun isMeaningfulSpeech(text: String): Boolean {
        val cleaned = text.trim().lowercase().replace(Regex("[^a-z0-9\\s]"), "")
        if (cleaned.isBlank()) return false
        val junkWords = setOf("um", "uh", "hmm", "hm", "ah", "er", "oh")
        val words = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return false
        if (words.size == 1 && words.first() in junkWords) return false
        return cleaned.length >= 2
    }

    fun startMicListen() {
        if (isMuted) return
        if (onRequestMicPermission()) {
            wasInterrupted = false
            speechHelper.startListening(
                languageCode = appState.settings.micLanguage,
                onTurnEnvelope = { rms, durMs ->
                    lastTurnRms = rms
                    lastTurnDurationMs = durMs
                },
                onResult = { spoken ->
                    if (isCallMode && appState.settings.ignoreNoiseInCall && !isMeaningfulSpeech(spoken)) {
                        consecutiveNoiseCount++
                        val now = System.currentTimeMillis()
                        // Ask at most once per 45 seconds so we never irritate the user
                        if (consecutiveNoiseCount >= 3 && now - lastNoisePromptAt > 45_000L) {
                            lastNoisePromptAt = now
                            consecutiveNoiseCount = 0
                            speechHelper.speak(
                                text = "I heard a quick sound nearby. Are you still there?",
                                settings = appState.settings,
                                earpieceMode = isCallMode && isEarpieceMode,
                                onDone = {
                                    if (isCallMode && autoHandsFree) {
                                        scope.launch {
                                            delay(350L)
                                            if (isCallMode && !isListening && !isSpeaking) startMicListen()
                                        }
                                    }
                                }
                            )
                        } else if (autoHandsFree) {
                            scope.launch {
                                delay(300L)
                                if (isCallMode && !isListening && !isSpeaking) startMicListen()
                            }
                        }
                    } else {
                        consecutiveNoiseCount = 0
                        sendMessage(spoken)
                    }
                },
                onError = { err ->
                    val isSilenceOrNoise = err.contains("No speech", ignoreCase = true) ||
                        err.contains("hear speech clearly", ignoreCase = true) ||
                        err.contains("busy", ignoreCase = true)
                    // If user triggered barge-in by accident and didn't say anything new, resume the interrupted AI sentence!
                    val resumeText = interruptedRemainder
                    if (isCallMode && wasInterrupted && !resumeText.isNullOrBlank() && isSilenceOrNoise) {
                        interruptedRemainder = null
                        wasInterrupted = false
                        speechHelper.speak(
                            text = resumeText,
                            settings = appState.settings,
                            earpieceMode = isEarpieceMode,
                            onDone = {
                                if (autoHandsFree && !isMuted) {
                                    scope.launch {
                                        delay(80L)
                                        if (isCallMode && !isListening && !isSpeaking) startMicListen()
                                    }
                                }
                            }
                        )
                    } else if (isCallMode && autoHandsFree && isSilenceOrNoise) {
                        // Silently re-arm continuous mic during call
                        scope.launch {
                            delay(if (err.contains("busy", ignoreCase = true)) 700L else 180L)
                            if (isCallMode && !isListening && !isSpeaking && !isThinking) {
                                startMicListen()
                            }
                        }
                    } else {
                        onNotify(err)
                    }
                }
            )
        }
    }

    // Gemini Live style barge-in: monitor mic while AI speaks & interrupt instantly when user speaks
    LaunchedEffect(isSpeaking, isCallMode, appState.settings.bargeInEnabled, isEarpieceMode) {
        if (isCallMode && isSpeaking && appState.settings.bargeInEnabled) {
            speechHelper.startBargeInMonitor(earpieceMode = isEarpieceMode) {
                wasInterrupted = true
                interruptedRemainder = currentSpokenText
                scope.launch {
                    delay(100L)
                    if (isCallMode && !isListening && !isThinking) {
                        startMicListen()
                    }
                }
            }
        } else if (!isSpeaking) {
            speechHelper.stopBargeInMonitor()
        }
    }

    sendMessage = { raw ->
        val text = raw.trim()
        if (text.isNotBlank()) {
            inputText = ""
            val userMsgId = System.currentTimeMillis()
            messages.add(ChatMessage(id = userMsgId, isUser = true, text = text))
            isThinking = true
            val wordCount = text.split(Regex("\\s+")).filter { it.isNotBlank() }.size
            var askUnknownNow = false
            val lastTutorText = messages.lastOrNull { !it.isUser }?.text.orEmpty()
            val tutorAskedName = VoiceAutoLearner.tutorAskedForName(lastTutorText)

            // 1. Auto-learn acoustic sample silently during calls (up to 7 samples per person)
            var activeProfileId = pendingUnknownProfileId
                ?: appState.voiceProfiles.firstOrNull { it.isPrimary }?.id
                ?: appState.voiceProfiles.firstOrNull()?.id
            var activeProfileAutoNamed = appState.voiceProfiles.firstOrNull { it.id == activeProfileId }?.isAutoNamed ?: false

            if (appState.settings.autoLearnVoices && lastTurnRms.isNotEmpty()) {
                val sig = VoiceAutoLearner.extractTurnSignature(lastTurnRms, lastTurnDurationMs, wordCount)
                val speechGender = VoiceAutoLearner.inferGenderFromSpeech(text)
                val durSnapshot = lastTurnDurationMs
                lastTurnRms = emptyList()
                if (sig != null) {
                    when (val match = appState.recordAutoVoiceSample(sig, speechGender, transcript = text, durationMs = durSnapshot)) {
                        is VoiceAutoLearner.TurnMatch.Known -> {
                            activeProfileId = match.profile.id
                            activeProfileAutoNamed = match.profile.isAutoNamed
                            activeSpeakerName = match.profile.name
                            activeCallerGender = match.profile.gender
                        }
                        is VoiceAutoLearner.TurnMatch.NewSpeaker -> {
                            activeProfileId = match.profile.id
                            activeProfileAutoNamed = true
                            activeSpeakerName = match.profile.name
                            activeCallerGender = match.profile.gender
                            if (appState.settings.askBeforeOtherSpeaker) {
                                pendingUnknownProfileId = match.profile.id
                                askUnknownNow = true
                            }
                        }
                        VoiceAutoLearner.TurnMatch.Skipped -> {}
                    }
                }
            }

            // 2. Rename profile whenever user states their name and/or gender (AI-verified for zero errors!)
            val allowBareName = (pendingUnknownProfileId != null) || tutorAskedName
            val detectedName = VoiceAutoLearner.extractNameFromSpeech(text, allowBareReply = allowBareName)
            val speechGender = VoiceAutoLearner.inferGenderFromSpeech(text)
            val targetId = pendingUnknownProfileId ?: if (activeProfileAutoNamed) activeProfileId else null
            val looksLikeIntro = targetId != null && (detectedName != null || speechGender != null || allowBareName ||
                text.lowercase().contains("my name") || text.lowercase().contains("i am") || text.lowercase().contains("i'm"))
            if (targetId != null && detectedName != null) {
                appState.renameVoiceProfile(targetId, detectedName, speechGender)
                activeSpeakerName = detectedName
                if (speechGender != null) activeCallerGender = speechGender
                pendingUnknownProfileId = null
                askUnknownNow = false
                onNotify("Saved voice: $detectedName (${speechGender ?: activeCallerGender})")
            } else if (targetId != null && speechGender != null) {
                val curProfile = appState.voiceProfiles.firstOrNull { it.id == targetId }
                if (curProfile != null && curProfile.gender != speechGender) {
                    appState.renameVoiceProfile(targetId, curProfile.name, speechGender)
                    activeCallerGender = speechGender
                }
            }
            if (looksLikeIntro && targetId != null) {
                val refineId = targetId
                scope.launch {
                    val (aiName, aiGender) = SmartTutorEngine.extractIdentityWithAI(text, appState.settings)
                    if (!aiName.isNullOrBlank()) {
                        appState.renameVoiceProfile(refineId, aiName, aiGender ?: speechGender)
                        activeSpeakerName = aiName
                        if (aiGender != null) activeCallerGender = aiGender
                        pendingUnknownProfileId = null
                        onNotify("AI verified: $aiName (${aiGender ?: activeCallerGender})")
                    }
                }
            }

            val historySnapshot = messages.dropLast(1).takeLast(10)
            val summarySnapshot = appState.getChatSummary(selectedScenario.id)

            interruptedRemainder = null
            wasInterrupted = false

            scope.launch {
                val startAt = System.currentTimeMillis()
                // Single fast full reply (no chunking or split filler reaction)
                val (reply, feedback) = SmartTutorEngine.generateReply(
                    userText = text,
                    scenario = selectedScenario,
                    turnIndex = turnIndex,
                    settings = appState.settings,
                    speakerName = activeSpeakerName,
                    callerGender = activeCallerGender,
                    askForUnknownName = askUnknownNow,
                    fastCallMode = isCallMode && appState.settings.fastCallReplies,
                    recentHistory = historySnapshot,
                    rollingSummary = summarySnapshot
                )
                lastLatencyMs = System.currentTimeMillis() - startAt
                turnIndex++
                val idx = messages.indexOfFirst { it.id == userMsgId }
                if (idx >= 0) {
                    messages[idx] = messages[idx].copy(feedback = feedback)
                }
                val tutorMsgId = System.currentTimeMillis() + 1
                messages.add(ChatMessage(id = tutorMsgId, isUser = false, text = reply))
                appState.persistChatMessages(selectedScenario.id, messages)
                appState.recordSpeakingTurn(wordCount = wordCount, grammarQuality = feedback.score)
                isThinking = false
                currentSpokenText = reply

                speechHelper.speak(
                    text = reply,
                    settings = appState.settings,
                    earpieceMode = isCallMode && isEarpieceMode,
                    onError = { err -> onNotify(err) },
                    onDone = {
                        if (isCallMode && autoHandsFree && !wasInterrupted) {
                            scope.launch {
                                delay(90L)
                                if (isCallMode && !isListening && !isSpeaking) {
                                    startMicListen()
                                }
                            }
                        }
                    }
                )
            }
        }
    }

    fun toggleMic() {
        if (isListening) speechHelper.stopListening() else startMicListen()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        // Crisp single-line header (never wraps or overlaps)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    "${selectedScenario.emoji} ${selectedScenario.title}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${selectedScenario.role} • ${appState.settings.englishLevel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        showSummaryDialog = true
                        isLoadingSummary = true
                        summaryText = ""
                        scope.launch {
                            summaryText = SmartTutorEngine.generateSessionSummary(messages, selectedScenario, appState.settings)
                            isLoadingSummary = false
                        }
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Default.Assessment, contentDescription = "Summary", tint = MintAccent, modifier = Modifier.size(19.dp))
                }
                IconButton(
                    onClick = {
                        appState.clearScenarioChat(selectedScenario)
                        onNotify("Started fresh chat")
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "New Chat", tint = TextSecondary, modifier = Modifier.size(18.dp))
                }
                FilterChip(
                    selected = !isCallMode,
                    onClick = {
                        isCallMode = false
                        callAudioManager.stopCallAudio()
                    },
                    label = { Icon(Icons.Default.Chat, null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PurpleDim, selectedLabelColor = PurplePrimary)
                )
                FilterChip(
                    selected = isCallMode,
                    onClick = {
                        isCallMode = true
                        callAudioManager.setEarpieceMode(true)
                        onNotify("Earpiece mode ON — hold phone to your ear like a normal call!")
                    },
                    label = { Icon(Icons.Default.Call, null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MintDim, selectedLabelColor = MintAccent)
                )
            }
        }

        // Scenario Picker Strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ContentRepository.scenarios) { sc ->
                val unlocked = appState.isScenarioUnlocked(sc)
                val selected = sc.id == selectedScenario.id
                Surface(
                    color = if (selected) PurpleDim else CardDark,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.clickable {
                        if (unlocked) onScenarioChange(sc)
                        else onNotify("Unlock '${sc.title}' in Reports → Gem Store (${sc.gemCost} Gems)")
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(sc.emoji, fontSize = 14.sp)
                        Text(
                            sc.title,
                            fontSize = 12.sp,
                            color = if (selected) PurplePrimary else TextPrimary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                        if (!unlocked) Icon(Icons.Default.Lock, null, tint = AmberAccent, modifier = Modifier.size(13.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (isCallMode) {
            val lastTutor = messages.lastOrNull { !it.isUser }?.text ?: selectedScenario.opener
            val mm = callSeconds / 60
            val ss = callSeconds % 60
            val timerText = "%02d:%02d".format(mm, ss)

            LaunchedEffect(isCallMode, selectedScenario.id) {
                if (isCallMode && !isMuted && !isListening && !isSpeaking && !isThinking && autoHandsFree) {
                    delay(350L)
                    if (isCallMode && !isMuted && !isListening && !isSpeaking && !isThinking) startMicListen()
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.height(74.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (!primarySpeakerName.isNullOrBlank()) "${selectedScenario.title} • $primarySpeakerName" else selectedScenario.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(timerText, style = MaterialTheme.typography.labelLarge, color = MintAccent)
                        Text("•", color = TextSecondary)
                        Text(if (isEarpieceMode) "Earpiece" else "Speaker", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        if (lastLatencyMs != null) {
                            Text("•", color = TextSecondary)
                            Text("${lastLatencyMs}ms", style = MaterialTheme.typography.labelMedium, color = PurplePrimary)
                        }
                    }
                    Text(
                        text = when {
                            isMuted -> "Muted"
                            wasInterrupted && isListening -> "Listening"
                            isListening -> "Listening"
                            isThinking -> "Thinking…"
                            isSpeaking && isBargeInArmed -> "Speaking"
                            isSpeaking -> "Speaking"
                            else -> "Ready"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isListening) MintAccent else if (isMuted) AmberAccent else PurplePrimary
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.clickable {
                            if (isSpeaking) {
                                speechHelper.stopSpeaking()
                                wasInterrupted = true
                                startMicListen()
                            } else if (!isListening && !isThinking) {
                                startMicListen()
                            }
                        }
                    ) {
                        LivingVoiceOrb(
                            isListening = isListening && !isMuted,
                            isSpeaking = isSpeaking,
                            isThinking = isThinking,
                            rmsLevel = rmsLevel,
                            size = 240.dp
                        )
                    }
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(88.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (showCaptions) {
                            Text(
                                text = if (partialText.isNotBlank()) partialText else lastTutor,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (partialText.isNotBlank()) MintAccent else TextPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = {
                                    val next = !isEarpieceMode
                                    callAudioManager.setEarpieceMode(next)
                                },
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(if (isEarpieceMode) MintDim else CardElevated, CircleShape)
                            ) {
                                Icon(
                                    if (isEarpieceMode) Icons.Default.Hearing else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Audio",
                                    tint = if (isEarpieceMode) MintAccent else TextPrimary
                                )
                            }
                            Text(if (isEarpieceMode) "Ear" else "Speaker", style = MaterialTheme.typography.labelMedium)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = {
                                    isMuted = !isMuted
                                    if (isMuted) {
                                        speechHelper.stopListening()
                                        speechHelper.stopBargeInMonitor()
                                    } else {
                                        startMicListen()
                                    }
                                },
                                modifier = Modifier
                                    .size(64.dp)
                                    .background(if (isMuted) AmberAccent else if (isListening) MintAccent else CardElevated, CircleShape)
                            ) {
                                Icon(
                                    if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                    contentDescription = "Mic",
                                    tint = if (isMuted || isListening) Color(0xFF121216) else TextPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(if (isMuted) "Muted" else "Mic", style = MaterialTheme.typography.labelMedium)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = { showCaptions = !showCaptions },
                                modifier = Modifier
                                    .size(50.dp)
                                    .background(if (showCaptions) Color.White else CardElevated, CircleShape)
                            ) {
                                Icon(
                                    Icons.Default.ClosedCaption,
                                    contentDescription = "Captions",
                                    tint = if (showCaptions) Color(0xFF101014) else TextPrimary
                                )
                            }
                            Text("CC", style = MaterialTheme.typography.labelMedium)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = {
                                    speechHelper.speak(
                                        text = lastTutor,
                                        settings = appState.settings,
                                        earpieceMode = isEarpieceMode,
                                        onError = { err -> onNotify(err) }
                                    )
                                },
                                modifier = Modifier
                                    .size(50.dp)
                                    .background(CardElevated, CircleShape)
                            ) {
                                Icon(Icons.Default.Replay, contentDescription = "Replay", tint = TextPrimary)
                            }
                            Text("Replay", style = MaterialTheme.typography.labelMedium)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = {
                                    speechHelper.stopBargeInMonitor()
                                    speechHelper.stopListening()
                                    speechHelper.stopSpeaking()
                                    callAudioManager.stopCallAudio()
                                    isCallMode = false
                                },
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(CoralAccent, CircleShape)
                            ) {
                                Icon(Icons.Default.CallEnd, contentDescription = "End", tint = Color.White)
                            }
                            Text("End", style = MaterialTheme.typography.labelMedium, color = CoralAccent)
                        }
                    }
                }
            }
        } else {
            // Chat Mode
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        showHinglish = appState.settings.showHinglishHints,
                        nativeLangLabel = nativeLangLabel,
                        translatedText = translationsByMsgId[msg.id],
                        isTranslating = translatingMsgId == msg.id,
                        onTranslate = {
                            if (translationsByMsgId.containsKey(msg.id)) {
                                translationsByMsgId = translationsByMsgId - msg.id
                            } else {
                                translatingMsgId = msg.id
                                scope.launch {
                                    val tr = SmartTutorEngine.translateFullMessage(msg.text, appState.settings)
                                    translationsByMsgId = translationsByMsgId + (msg.id to tr)
                                    if (translatingMsgId == msg.id) translatingMsgId = null
                                }
                            }
                        },
                        onSpeak = {
                            speechHelper.speak(
                                text = msg.text,
                                settings = appState.settings,
                                onError = { err -> onNotify(err) }
                            )
                        },
                        onWordTap = { word, ctx ->
                            tappedWord = word
                            tappedWordMeaning = ""
                            isTranslatingWord = true
                            scope.launch {
                                tappedWordMeaning = SmartTutorEngine.translateWord(word, ctx, appState.settings)
                                isTranslatingWord = false
                            }
                        }
                    )
                }
                if (isThinking) {
                    item {
                        Text("Tutor is typing...", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Dynamic Context-Aware Reply Suggestion Chips (fixed height so zero jitter!)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(dynamicSuggestions) { reply ->
                    Surface(
                        color = CardDark,
                        border = BorderStroke(1.dp, PurplePrimary.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .clickable { sendMessage(reply) }
                    ) {
                        androidx.compose.foundation.layout.Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = reply,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (isListening) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AudioWaveformBars(isActive = true, rmsLevel = rmsLevel, barColor = MintAccent, barCount = 7, maxHeight = 24.dp)
                    Text(
                        if (partialText.isBlank()) "Listening..." else partialText,
                        color = MintAccent,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // Input Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardDark)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Type or tap mic to speak...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PurplePrimary,
                        unfocusedBorderColor = CardElevated,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
                IconButton(
                    onClick = { galleryLauncher.launch("image/*") },
                    modifier = Modifier
                        .size(38.dp)
                        .background(CardElevated, CircleShape)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = "Pick screenshot or photo", tint = PurplePrimary, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = { cameraLauncher.launch(null) },
                    modifier = Modifier
                        .size(38.dp)
                        .background(CardElevated, CircleShape)
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = "Scan book photo", tint = AmberAccent, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = { toggleMic() },
                    modifier = Modifier
                        .size(44.dp)
                        .background(if (isListening) CoralAccent else MintAccent, CircleShape)
                ) {
                    Icon(
                        if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                        null,
                        tint = Color(0xFF0A1F18)
                    )
                }
                IconButton(
                    onClick = { sendMessage(inputText) },
                    modifier = Modifier
                        .size(46.dp)
                        .background(PurplePrimary, CircleShape)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, null, tint = Color(0xFF1A1033))
                }
            }
        }
    }

    // Tap-any-word instant translation dialog
    tappedWord?.let { word ->
        AlertDialog(
            onDismissRequest = { tappedWord = null },
            containerColor = CardDark,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(word, color = PurplePrimary, fontWeight = FontWeight.Bold)
                    IconButton(onClick = {
                        speechHelper.speak(text = word, speed = 0.88f, languageTag = "en-IN")
                    }) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Pronounce", tint = MintAccent)
                    }
                }
            },
            text = {
                if (isTranslatingWord) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = PurplePrimary, strokeWidth = 2.dp)
                        Text("Translating...", color = TextSecondary)
                    }
                } else {
                    Text(tappedWordMeaning, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { tappedWord = null }) { Text("Close", color = PurplePrimary) }
            }
        )
    }

    // Session Summary & Result dialog (every word inside summary is tappable!)
    if (showSummaryDialog) {
        AlertDialog(
            onDismissRequest = { showSummaryDialog = false },
            containerColor = CardDark,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Assessment, null, tint = MintAccent)
                    Text("Practice Result & Summary", color = TextPrimary)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isLoadingSummary) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MintAccent, strokeWidth = 2.dp)
                            Text("Preparing your summary...", color = TextSecondary)
                        }
                    } else {
                        Text(
                            "Tap any word below to hear it & see its Hindi meaning:",
                            style = MaterialTheme.typography.labelSmall,
                            color = PurplePrimary
                        )
                        TappableWordsText(
                            text = summaryText,
                            onWordTap = { w ->
                                tappedWord = w
                                tappedWordMeaning = ""
                                isTranslatingWord = true
                                scope.launch {
                                    tappedWordMeaning = SmartTutorEngine.translateWord(w, summaryText, appState.settings)
                                    isTranslatingWord = false
                                }
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSummaryDialog = false }) { Text("Done", color = PurplePrimary) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TappableWordsText(
    text: String,
    textColor: Color = TextPrimary,
    onWordTap: (String) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        text.split(Regex("\\s+")).filter { it.isNotBlank() }.forEach { token ->
            val clean = token.trim { !it.isLetterOrDigit() && it != '\'' && it != '-' }
            Text(
                text = token,
                style = MaterialTheme.typography.bodyLarge,
                color = textColor,
                modifier = if (clean.length >= 2) {
                    Modifier.clickable { onWordTap(clean) }
                } else Modifier
            )
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    showHinglish: Boolean,
    nativeLangLabel: String,
    translatedText: String?,
    isTranslating: Boolean,
    onTranslate: () -> Unit,
    onSpeak: () -> Unit,
    onWordTap: (String, String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = if (message.isUser) PurpleDim else CardDark,
            border = if (!message.isUser) BorderStroke(1.dp, com.hammu605.englishtutor.ui.theme.BorderSubtle) else null,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp
            ),
            modifier = Modifier.widthIn(max = 315.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (message.isUser) {
                        Text(message.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f, fill = false))
                    } else {
                        Column(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            TappableWordsText(
                                text = message.text,
                                onWordTap = { w -> onWordTap(w, message.text) }
                            )
                            Text(
                                "Tap any word for meaning",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary.copy(alpha = 0.7f),
                                fontSize = 10.sp
                            )
                        }
                    }
                    if (!message.isUser) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Listen",
                                tint = MintAccent,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { onSpeak() }
                            )
                            Icon(
                                Icons.Default.Translate,
                                contentDescription = "Translate",
                                tint = if (translatedText != null) AmberAccent else PurplePrimary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { onTranslate() }
                            )
                        }
                    }
                }
                if (isTranslating) {
                    Text("Translating to $nativeLangLabel…", style = MaterialTheme.typography.labelSmall, color = AmberAccent)
                } else if (!translatedText.isNullOrBlank()) {
                    Surface(
                        color = CardElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "$nativeLangLabel: $translatedText",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MintAccent
                        )
                    }
                }
            }
        }

        message.feedback?.let { fb ->
            Spacer(Modifier.height(4.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MintDim.copy(alpha = 0.55f)),
                border = BorderStroke(1.dp, MintAccent.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.widthIn(max = 315.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Lightbulb, null, tint = MintAccent, modifier = Modifier.size(14.dp))
                        Text("Score ${fb.score}% • Tip", style = MaterialTheme.typography.labelMedium, color = MintAccent)
                    }
                    if (!fb.correctedText.equals(message.text.trim(), ignoreCase = true)) {
                        Text("Better: ${fb.correctedText}", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    }
                    Text(fb.tip, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    if (showHinglish && fb.hinglishHint.isNotBlank()) {
                        Text(fb.hinglishHint, style = MaterialTheme.typography.labelMedium, color = AmberAccent)
                    }
                }
            }
        }
    }
}

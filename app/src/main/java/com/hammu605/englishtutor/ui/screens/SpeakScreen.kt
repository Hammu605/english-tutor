package com.hammu605.englishtutor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.hammu605.englishtutor.ui.components.AudioWaveformBars
import com.hammu605.englishtutor.ui.components.GlowingTutorOrb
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
import com.hammu605.englishtutor.util.CallAudioManager
import com.hammu605.englishtutor.util.SpeechHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    var inputText by remember { mutableStateOf("") }
    var turnIndex by remember(selectedScenario.id) { mutableIntStateOf(0) }
    var isThinking by remember { mutableStateOf(false) }
    var lastLatencyMs by remember { mutableStateOf<Long?>(null) }
    var wasInterrupted by remember { mutableStateOf(false) }
    var consecutiveNoiseCount by remember { mutableIntStateOf(0) }
    var lastNoisePromptAt by remember { mutableStateOf(0L) }
    val primarySpeakerName = appState.voiceProfiles.firstOrNull { it.isPrimary }?.name
        ?: appState.voiceProfiles.firstOrNull()?.name

    val isListening by speechHelper.isListening.collectAsState()
    val isSpeaking by speechHelper.isSpeaking.collectAsState()
    val isBargeInArmed by speechHelper.isBargeInArmed.collectAsState()
    val rmsLevel by speechHelper.rmsLevel.collectAsState()
    val partialText by speechHelper.partialText.collectAsState()
    val isEarpieceMode by callAudioManager.isEarpieceMode.collectAsState()

    val messages = remember(selectedScenario.id) {
        mutableStateListOf(
            ChatMessage(
                id = 1L,
                isUser = false,
                text = selectedScenario.opener
            )
        )
    }
    val listState = rememberLazyListState()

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
        if (onRequestMicPermission()) {
            wasInterrupted = false
            speechHelper.startListening(
                languageCode = appState.settings.micLanguage,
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
                    if (isCallMode && autoHandsFree && isSilenceOrNoise) {
                        // Silently re-arm continuous mic during call
                        scope.launch {
                            delay(if (err.contains("busy", ignoreCase = true)) 700L else 350L)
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
                scope.launch {
                    delay(120L)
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
            val historySnapshot = messages.dropLast(1).takeLast(4)
            scope.launch {
                val startAt = System.currentTimeMillis()
                val (reply, feedback) = SmartTutorEngine.generateReply(
                    userText = text,
                    scenario = selectedScenario,
                    turnIndex = turnIndex,
                    settings = appState.settings,
                    speakerName = primarySpeakerName,
                    fastCallMode = isCallMode && appState.settings.fastCallReplies,
                    recentHistory = historySnapshot
                )
                lastLatencyMs = System.currentTimeMillis() - startAt
                turnIndex++
                val idx = messages.indexOfFirst { it.id == userMsgId }
                if (idx >= 0) {
                    messages[idx] = messages[idx].copy(feedback = feedback)
                }
                messages.add(ChatMessage(id = System.currentTimeMillis() + 1, isUser = false, text = reply))
                appState.recordSpeakingTurn(
                    wordCount = text.split(Regex("\\s+")).filter { it.isNotBlank() }.size,
                    grammarQuality = feedback.score
                )
                isThinking = false
                speechHelper.speak(
                    text = reply,
                    settings = appState.settings,
                    earpieceMode = isCallMode && isEarpieceMode,
                    onError = { err -> onNotify(err) },
                    onDone = {
                        if (isCallMode && autoHandsFree && !wasInterrupted) {
                            scope.launch {
                                delay(350L)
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
        // Header + Mode toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${selectedScenario.emoji} ${selectedScenario.title}", style = MaterialTheme.typography.titleLarge)
                Text("Role: ${selectedScenario.role} • ${selectedScenario.goal}", style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
            // Real Phone-Call Style Voice Call View (Earpiece + Proximity + Hands-free)
            val lastTutor = messages.lastOrNull { !it.isUser }?.text ?: selectedScenario.opener
            val lastFeedback = messages.lastOrNull { it.isUser }?.feedback
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = buildString {
                            append(if (isEarpieceMode) "EARPIECE CALL • Hold to ear" else "SPEAKER CALL")
                            if (!primarySpeakerName.isNullOrBlank()) append(" • $primarySpeakerName")
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isEarpieceMode) MintAccent else AmberAccent
                    )
                    Text(
                        text = when {
                            wasInterrupted && isListening -> "Interrupted! Listening..."
                            isListening -> "Listening to you..."
                            isThinking -> "Replying fast..."
                            isSpeaking && isBargeInArmed -> "Speaking (speak anytime to interrupt)"
                            isSpeaking -> "Tutor is speaking..."
                            else -> "Tap mic to start talking"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isListening) MintAccent else PurplePrimary
                    )
                    if (lastLatencyMs != null) {
                        Text(
                            text = "Last reply: ${lastLatencyMs}ms" + if (appState.settings.fastCallReplies) " • Fast Mode" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    GlowingTutorOrb(isListening = isListening, isSpeaking = isSpeaking) {
                        Text(selectedScenario.emoji, fontSize = 42.sp)
                    }
                    AudioWaveformBars(
                        isActive = isListening || isSpeaking,
                        rmsLevel = if (isListening) rmsLevel else 0.6f,
                        barColor = if (isListening) MintAccent else PurplePrimary,
                        barCount = 13,
                        maxHeight = 38.dp
                    )
                    if (partialText.isNotBlank()) {
                        Text("“$partialText”", color = MintAccent, style = MaterialTheme.typography.bodyLarge)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("Tutor:", style = MaterialTheme.typography.labelMedium, color = PurplePrimary)
                            Text(lastTutor, style = MaterialTheme.typography.bodyLarge, maxLines = 3)
                            if (lastFeedback != null) {
                                Text(
                                    "Feedback (${lastFeedback.score}%): ${lastFeedback.tip}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MintAccent,
                                    maxLines = 2
                                )
                            }
                        }
                    }

                    // Phone Call Control Row: Ear/Speaker | Mic | Replay | End Call
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = {
                                    val next = !isEarpieceMode
                                    callAudioManager.setEarpieceMode(next)
                                    onNotify(if (next) "Earpiece ON (screen auto-dims near ear)" else "Speaker ON")
                                },
                                modifier = Modifier
                                    .size(52.dp)
                                    .background(if (isEarpieceMode) MintDim else CardElevated, CircleShape)
                            ) {
                                Icon(
                                    if (isEarpieceMode) Icons.Default.Hearing else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Audio Route",
                                    tint = if (isEarpieceMode) MintAccent else TextPrimary
                                )
                            }
                            Text(if (isEarpieceMode) "Ear" else "Speaker", style = MaterialTheme.typography.labelMedium)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = { toggleMic() },
                                modifier = Modifier
                                    .size(68.dp)
                                    .background(if (isListening) CoralAccent else MintAccent, CircleShape)
                            ) {
                                Icon(
                                    if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = "Talk",
                                    tint = Color(0xFF0A1F18),
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Text(if (isListening) "Stop" else "Talk", style = MaterialTheme.typography.labelMedium)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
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
                                    .size(52.dp)
                                    .background(CardElevated, CircleShape)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Replay", tint = TextPrimary)
                            }
                            Text("Replay", style = MaterialTheme.typography.labelMedium)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = {
                                    speechHelper.stopBargeInMonitor()
                                    speechHelper.stopListening()
                                    speechHelper.stopSpeaking()
                                    callAudioManager.stopCallAudio()
                                    isCallMode = false
                                },
                                modifier = Modifier
                                    .size(52.dp)
                                    .background(CoralAccent, CircleShape)
                            ) {
                                Icon(Icons.Default.CallEnd, contentDescription = "End Call", tint = Color.White)
                            }
                            Text("End", style = MaterialTheme.typography.labelMedium, color = CoralAccent)
                        }
                    }

                    // Hands-free toggle chip
                    FilterChip(
                        selected = autoHandsFree,
                        onClick = { autoHandsFree = !autoHandsFree },
                        label = {
                            Text(
                                if (autoHandsFree) "Hands-free auto-listen: ON" else "Hands-free auto-listen: OFF",
                                fontSize = 12.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PurpleDim,
                            selectedLabelColor = PurplePrimary
                        )
                    )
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
                        onSpeak = {
                            speechHelper.speak(
                                text = msg.text,
                                settings = appState.settings,
                                onError = { err -> onNotify(err) }
                            )
                        }
                    )
                }
                if (isThinking) {
                    item {
                        Text("Tutor is typing...", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Quick Sample Reply Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(selectedScenario.sampleReplies) { reply ->
                    Surface(
                        color = CardElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.clickable { sendMessage(reply) }
                    ) {
                        Text(
                            text = reply,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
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
                    onClick = { toggleMic() },
                    modifier = Modifier
                        .size(46.dp)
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
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    showHinglish: Boolean,
    onSpeak: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = if (message.isUser) PurpleDim else CardDark,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp
            ),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(message.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f, fill = false))
                if (!message.isUser) {
                    Icon(
                        Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Listen",
                        tint = PurplePrimary,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { onSpeak() }
                    )
                }
            }
        }

        message.feedback?.let { fb ->
            Spacer(Modifier.height(4.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MintDim.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.widthIn(max = 310.dp)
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

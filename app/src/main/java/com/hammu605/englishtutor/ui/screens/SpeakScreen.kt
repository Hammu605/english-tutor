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
import androidx.compose.material.icons.filled.Chat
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
import com.hammu605.englishtutor.util.SpeechHelper
import kotlinx.coroutines.launch

@Composable
fun SpeakScreen(
    appState: AppState,
    speechHelper: SpeechHelper,
    selectedScenario: SpeakingScenario,
    initialCallMode: Boolean,
    onScenarioChange: (SpeakingScenario) -> Unit,
    onRequestMicPermission: () -> Boolean,
    onNotify: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var isCallMode by remember(initialCallMode) { mutableStateOf(initialCallMode) }
    var inputText by remember { mutableStateOf("") }
    var turnIndex by remember(selectedScenario.id) { mutableIntStateOf(0) }
    var isThinking by remember { mutableStateOf(false) }

    val isListening by speechHelper.isListening.collectAsState()
    val isSpeaking by speechHelper.isSpeaking.collectAsState()
    val rmsLevel by speechHelper.rmsLevel.collectAsState()
    val partialText by speechHelper.partialText.collectAsState()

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

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun sendMessage(raw: String) {
        val text = raw.trim()
        if (text.isBlank()) return
        inputText = ""
        val userMsgId = System.currentTimeMillis()
        messages.add(ChatMessage(id = userMsgId, isUser = true, text = text))
        isThinking = true
        scope.launch {
            val (reply, feedback) = SmartTutorEngine.generateReply(
                userText = text,
                scenario = selectedScenario,
                turnIndex = turnIndex,
                settings = appState.settings
            )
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
            speechHelper.speak(reply, appState.settings.voiceSpeed)
        }
    }

    fun toggleMic() {
        if (isListening) {
            speechHelper.stopListening()
        } else if (onRequestMicPermission()) {
            speechHelper.startListening(
                onResult = { spoken -> sendMessage(spoken) },
                onError = { err -> onNotify(err) }
            )
        }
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
                    onClick = { isCallMode = false },
                    label = { Icon(Icons.Default.Chat, null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PurpleDim, selectedLabelColor = PurplePrimary)
                )
                FilterChip(
                    selected = isCallMode,
                    onClick = { isCallMode = true },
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
            // Live AI Voice Call View
            val lastTutor = messages.lastOrNull { !it.isUser }?.text ?: selectedScenario.opener
            val lastFeedback = messages.lastOrNull { it.isUser }?.feedback
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when {
                        isListening -> "Listening to you..."
                        isThinking -> "Tutor is thinking..."
                        isSpeaking -> "Tutor is speaking..."
                        else -> "Tap the mic and reply naturally"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isListening) MintAccent else PurplePrimary
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    GlowingTutorOrb(isListening = isListening, isSpeaking = isSpeaking) {
                        Text(selectedScenario.emoji, fontSize = 42.sp)
                    }
                    AudioWaveformBars(
                        isActive = isListening || isSpeaking,
                        rmsLevel = if (isListening) rmsLevel else 0.6f,
                        barColor = if (isListening) MintAccent else PurplePrimary,
                        barCount = 13,
                        maxHeight = 40.dp
                    )
                    if (partialText.isNotBlank()) {
                        Text("“$partialText”", color = MintAccent, style = MaterialTheme.typography.bodyLarge)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Tutor:", style = MaterialTheme.typography.labelMedium, color = PurplePrimary)
                            Text(lastTutor, style = MaterialTheme.typography.bodyLarge)
                            if (lastFeedback != null) {
                                Text(
                                    "Feedback (${lastFeedback.score}%): ${lastFeedback.tip}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MintAccent
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { speechHelper.speak(lastTutor, appState.settings.voiceSpeed) },
                            modifier = Modifier
                                .size(52.dp)
                                .background(CardElevated, CircleShape)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = TextPrimary)
                        }
                        IconButton(
                            onClick = { toggleMic() },
                            modifier = Modifier
                                .size(72.dp)
                                .background(if (isListening) CoralAccent else MintAccent, CircleShape)
                        ) {
                            Icon(
                                if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                                null,
                                tint = Color(0xFF0A1F18),
                                modifier = Modifier.size(34.dp)
                            )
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
                        onSpeak = { speechHelper.speak(msg.text, appState.settings.voiceSpeed) }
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

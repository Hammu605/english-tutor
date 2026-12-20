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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hammu605.englishtutor.data.AppState
import com.hammu605.englishtutor.data.SmartTutorEngine
import com.hammu605.englishtutor.data.ToneMode
import com.hammu605.englishtutor.ui.components.AudioWaveformBars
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
fun DictateScreen(
    appState: AppState,
    speechHelper: SpeechHelper,
    onRequestMicPermission: () -> Boolean,
    onNotify: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var text by remember { mutableStateOf("") }
    var previousText by remember { mutableStateOf<String?>(null) }
    var outputText by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf(ToneMode.FORMAL) }
    var isProcessing by remember { mutableStateOf(false) }

    val isListening by speechHelper.isListening.collectAsState()
    val rmsLevel by speechHelper.rmsLevel.collectAsState()

    fun applyTone(mode: ToneMode) {
        if (text.isBlank()) {
            onNotify("Speak or type a sentence first.")
            return
        }
        selectedMode = mode
        isProcessing = true
        scope.launch {
            val result = SmartTutorEngine.rewriteTone(text, mode, appState.settings)
            outputText = result
            appState.addDictationHistory(text, result, mode)
            isProcessing = false
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Voice Dictate & Tone", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Speak in English or Hinglish, then polish into Casual, Formal, Semi-Formal, or Translate.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // Mic Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (isListening) {
                                speechHelper.stopListening()
                            } else if (onRequestMicPermission()) {
                                speechHelper.startListening(
                                    languageCode = appState.settings.micLanguage,
                                    onResult = { spoken ->
                                        previousText = text
                                        text = if (text.isBlank()) spoken else "$text $spoken"
                                    },
                                    onError = { err -> onNotify(err) }
                                )
                            }
                        },
                        modifier = Modifier
                            .size(74.dp)
                            .background(if (isListening) CoralAccent else PurplePrimary, CircleShape)
                    ) {
                        Icon(
                            if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = "Dictate",
                            tint = Color(0xFF1A1033),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    AudioWaveformBars(
                        isActive = isListening,
                        rmsLevel = rmsLevel,
                        barColor = MintAccent,
                        barCount = 11,
                        maxHeight = 28.dp
                    )
                    Text(
                        if (isListening) "Listening... keep talking" else "Tap mic to dictate or type below",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isListening) MintAccent else TextSecondary
                    )
                }
            }
        }

        // Editable Text Input
        item {
            OutlinedTextField(
                value = text,
                onValueChange = {
                    previousText = text
                    text = it
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                label = { Text("Your text") },
                placeholder = { Text("e.g., mujhe kal office se chutti chahiye pls...") },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PurplePrimary,
                    unfocusedBorderColor = CardElevated,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )
            if (previousText != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        color = CardElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .clickable {
                                text = previousText ?: ""
                                previousText = null
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, null, modifier = Modifier.size(14.dp), tint = TextPrimary)
                            Text("Undo", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        }
                    }
                }
            }
        }

        // 4 Tone Buttons Grid
        item {
            Text("Choose Tone", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            val rows = ToneMode.entries.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { mode ->
                            val isSelected = selectedMode == mode && outputText.isNotBlank()
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) PurpleDim else CardDark
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { applyTone(mode) }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        mode.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isSelected) PurplePrimary else TextPrimary
                                    )
                                    Text(mode.subtitle, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Rewritten Output Card
        if (outputText.isNotBlank() || isProcessing) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MintDim.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.AutoAwesome, null, tint = MintAccent, modifier = Modifier.size(18.dp))
                            Text(
                                if (isProcessing) "Polishing..." else "${selectedMode.label} Result",
                                style = MaterialTheme.typography.labelLarge,
                                color = MintAccent
                            )
                        }
                        Text(
                            if (isProcessing) "Please wait..." else outputText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary
                        )
                        if (!isProcessing) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(outputText))
                                        onNotify("Copied to clipboard!")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MintAccent),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, null, tint = Color(0xFF0A1F18), modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy", color = Color(0xFF0A1F18), fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { speechHelper.speak(outputText, appState.settings) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CardElevated, contentColor = TextPrimary),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Listen")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent History
        if (appState.dictationHistory.isNotEmpty()) {
            item {
                Text("Recent History", style = MaterialTheme.typography.titleMedium)
            }
            items(appState.dictationHistory) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(item.mode.label, style = MaterialTheme.typography.labelMedium, color = PurplePrimary)
                        Text(item.rewritten, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                }
            }
        }
    }
}

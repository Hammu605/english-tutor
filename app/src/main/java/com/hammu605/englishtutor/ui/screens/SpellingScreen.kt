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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.SkipNext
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.hammu605.englishtutor.data.ai.SpellingWordGenerator
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hammu605.englishtutor.data.AppState
import com.hammu605.englishtutor.data.SpellingStore
import com.hammu605.englishtutor.data.SpellingWord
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

@Composable
fun SpellingScreen(
    appState: AppState,
    speechHelper: SpeechHelper,
    onRequestMicPermission: () -> Boolean,
    onNotify: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var userInput by remember { mutableStateOf("") }
    var showHint by remember { mutableStateOf(false) }
    var lastResult by remember { mutableStateOf<Pair<Boolean, SpellingWord>?>(null) }
    var reviseWrongOnly by remember { mutableStateOf(false) }
    var isGenerating by remember { mutableStateOf(false) }
    var selectedTopic by remember { mutableStateOf("Daily English") }
    val topics = listOf("Daily English", "Office", "Travel", "College", "Hard Words")

    val allWords = appState.allSpellingWords()
    val wrongRecords = appState.spellingRecords.filter { !it.isCorrect }
    val rightRecords = appState.spellingRecords.filter { it.isCorrect }

    val activePool: List<SpellingWord> = remember(reviseWrongOnly, wrongRecords.size, allWords.size) {
        if (reviseWrongOnly && wrongRecords.isNotEmpty()) {
            wrongRecords.map { rec ->
                allWords.firstOrNull { it.word.equals(rec.word, ignoreCase = true) }
                    ?: SpellingWord(rec.word, "", "Previously missed word", "")
            }
        } else {
            allWords
        }
    }

    val currentWord = activePool.getOrElse(currentIndex % activePool.size.coerceAtLeast(1)) {
        SpellingStore.wordBank.first()
    }

    fun generateMoreWords() {
        if (isGenerating) return
        isGenerating = true
        scope.launch {
            val res = SpellingWordGenerator.generateBatch(
                settings = appState.settings,
                existingWords = allWords.map { it.word }.toSet(),
                topic = selectedTopic,
                count = 10
            )
            isGenerating = false
            res.onSuccess { batch ->
                val added = appState.addGeneratedSpellingWords(batch)
                currentIndex = 0
                lastResult = null
                onNotify("Added $added new AI words! Total: ${appState.allSpellingWords().size}")
            }.onFailure { err ->
                onNotify(err.message ?: "Could not generate words.")
            }
        }
    }

    fun checkSpelling() {
        val attempt = userInput.trim()
        if (attempt.isBlank()) {
            onNotify("Type or speak the spelling first.")
            return
        }
        val normalizedAttempt = attempt.replace(" ", "").lowercase()
        val isCorrect = normalizedAttempt == currentWord.word.lowercase()
        appState.recordSpellingResult(currentWord.word, attempt, isCorrect)
        lastResult = isCorrect to currentWord
        speechHelper.speak(
            if (isCorrect) "Correct! ${currentWord.word}" else "Not quite. The spelling is ${currentWord.word}",
            appState.settings
        )
    }

    fun nextWord() {
        currentIndex = (currentIndex + 1) % activePool.size.coerceAtLeast(1)
        userInput = ""
        showHint = false
        lastResult = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text("Spelling Practice", style = MaterialTheme.typography.headlineMedium)
            Text(
                "${allWords.size} words (${appState.customSpellingWords.size} AI) • ${rightRecords.size} right • ${wrongRecords.size} wrong",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = SurfaceDark,
            contentColor = PurplePrimary
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Practice") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Wrong (${wrongRecords.size})") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Right (${rightRecords.size})") })
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(topics) { t ->
                                        FilterChip(
                                            selected = selectedTopic == t,
                                            onClick = { selectedTopic = t },
                                            label = { Text(t, fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = PurpleDim,
                                                selectedLabelColor = PurplePrimary
                                            )
                                        )
                                    }
                                }
                                Button(
                                    onClick = { generateMoreWords() },
                                    enabled = !isGenerating,
                                    colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (isGenerating) "Generating 10 new words…" else "Generate +10 AI Words ($selectedTopic)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }

                    if (wrongRecords.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (reviseWrongOnly) "Mode: Revising Wrong Words" else "Mode: All Words (${allWords.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (reviseWrongOnly) AmberAccent else TextSecondary
                                )
                                TextButton(onClick = {
                                    reviseWrongOnly = !reviseWrongOnly
                                    currentIndex = 0
                                    lastResult = null
                                    userInput = ""
                                }) {
                                    Text(if (reviseWrongOnly) "All Words" else "Revise Wrong")
                                }
                            }
                        }
                    }

                    // Listen Card
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                IconButton(
                                    onClick = { speechHelper.speak(currentWord.word, appState.settings) },
                                    modifier = Modifier
                                        .size(72.dp)
                                        .background(PurplePrimary, CircleShape)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Listen",
                                        tint = Color(0xFF1A1033),
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                                Text("Tap to hear the word", style = MaterialTheme.typography.titleMedium)
                                if (currentWord.hindi.isNotBlank()) {
                                    Text(
                                        "Meaning: ${currentWord.hindi}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MintAccent
                                    )
                                }
                                if (showHint) {
                                    Surface(
                                        color = CardElevated,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("Hint: ${currentWord.hint}", style = MaterialTheme.typography.labelLarge, color = AmberAccent)
                                            if (currentWord.example.isNotBlank()) {
                                                Text(
                                                    currentWord.example.replace(currentWord.word, "_____", ignoreCase = true),
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    TextButton(onClick = { showHint = true }) {
                                        Icon(Icons.Default.Lightbulb, null, modifier = Modifier.size(16.dp), tint = AmberAccent)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Show Hint", color = AmberAccent)
                                    }
                                }
                            }
                        }
                    }

                    // Input + Voice Dictate Spelling
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = userInput,
                                onValueChange = { userInput = it },
                                modifier = Modifier.weight(1f),
                                label = { Text("Write spelling here") },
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
                                onClick = {
                                    if (onRequestMicPermission()) {
                                        speechHelper.startListening(
                                            languageCode = "en-IN",
                                            onResult = { spoken -> userInput = spoken.replace(" ", "") },
                                            onError = { err -> onNotify(err) }
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .size(50.dp)
                                    .background(MintDim, CircleShape)
                            ) {
                                Icon(Icons.Default.Mic, contentDescription = "Speak spelling", tint = MintAccent)
                            }
                        }
                    }

                    // Action Buttons
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { checkSpelling() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MintAccent),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Check", color = Color(0xFF0A1F18), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                            Button(
                                onClick = { nextWord() },
                                modifier = Modifier.height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CardElevated, contentColor = TextPrimary),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.SkipNext, null)
                                Spacer(Modifier.width(4.dp))
                                Text("Next")
                            }
                        }
                    }

                    // Result Card
                    lastResult?.let { (isCorrect, target) ->
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isCorrect) MintDim else Color(0xFF432028)
                                ),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        if (isCorrect) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                        null,
                                        tint = if (isCorrect) MintAccent else CoralAccent,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            if (isCorrect) "Correct! Saved to Right list" else "Wrong! Saved to Wrong list",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (isCorrect) MintAccent else CoralAccent
                                        )
                                        Text(
                                            "Correct spelling: ${target.word}",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (target.hint.isNotBlank()) {
                                            Text(target.hint, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (wrongRecords.isEmpty()) {
                    EmptySpellingState("No wrong spellings saved yet.")
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(wrongRecords, key = { it.word }) { rec ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CardDark),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val idx = allWords.indexOfFirst { it.word.equals(rec.word, ignoreCase = true) }
                                        if (idx >= 0) {
                                            reviseWrongOnly = false
                                            currentIndex = idx
                                            userInput = ""
                                            lastResult = null
                                            selectedTab = 0
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rec.word, style = MaterialTheme.typography.titleMedium, color = CoralAccent)
                                        Text(
                                            "You wrote: ${rec.userAttempt.ifBlank { "-" }} • ${rec.attempts} try",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { speechHelper.speak(rec.word, appState.settings) }) {
                                            Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = PurplePrimary)
                                        }
                                        IconButton(onClick = { appState.deleteSpellingRecord(rec.word) }) {
                                            Icon(Icons.Default.Delete, null, tint = TextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                if (rightRecords.isEmpty()) {
                    EmptySpellingState("No right spellings saved yet. Practice to add words here!")
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(rightRecords, key = { it.word }) { rec ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CardDark),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rec.word, style = MaterialTheme.typography.titleMedium, color = MintAccent)
                                        Text("Practiced ${rec.attempts}×", style = MaterialTheme.typography.labelMedium)
                                    }
                                    Row {
                                        IconButton(onClick = { speechHelper.speak(rec.word, appState.settings) }) {
                                            Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = MintAccent)
                                        }
                                        IconButton(onClick = { appState.deleteSpellingRecord(rec.word) }) {
                                            Icon(Icons.Default.Delete, null, tint = TextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptySpellingState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(message, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
    }
}

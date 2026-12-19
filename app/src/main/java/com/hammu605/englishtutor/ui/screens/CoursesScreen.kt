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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.hammu605.englishtutor.data.AppState
import com.hammu605.englishtutor.data.ContentRepository
import com.hammu605.englishtutor.data.Lesson
import com.hammu605.englishtutor.data.WorksheetItem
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
fun CoursesScreen(
    appState: AppState,
    speechHelper: SpeechHelper,
    onRequestMicPermission: () -> Boolean,
    onNotify: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var activeLesson by remember { mutableStateOf<Lesson?>(null) }
    var activeWorksheet by remember { mutableStateOf<WorksheetItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("Courses & Worksheets", style = MaterialTheme.typography.headlineMedium)
            Text(
                "${appState.completedLessons.size} lessons • ${appState.completedWorksheets.size} worksheets completed",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = SurfaceDark,
            contentColor = PurplePrimary
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Courses") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Quiz") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Vocab") })
            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Idioms") })
        }

        if (selectedTab == 0) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(ContentRepository.courses) { track ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(track.emoji, fontSize = 22.sp)
                            Column {
                                Text(track.title, style = MaterialTheme.typography.titleLarge)
                                Text(track.subtitle, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        track.lessons.forEach { lesson ->
                            val done = appState.completedLessons.contains(lesson.id)
                            Card(
                                colors = CardDefaults.cardColors(containerColor = if (done) MintDim.copy(alpha = 0.4f) else CardDark),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activeLesson = lesson }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(lesson.title, style = MaterialTheme.typography.titleMedium)
                                        Text("${lesson.durationMin} min • +${lesson.xpReward} XP • +15 Gems", style = MaterialTheme.typography.labelMedium)
                                    }
                                    if (done) {
                                        Icon(Icons.Default.CheckCircle, null, tint = MintAccent)
                                    } else {
                                        Text("Start", color = PurplePrimary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (selectedTab == 1) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(ContentRepository.worksheets) { ws ->
                    val done = appState.completedWorksheets.contains(ws.id)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = if (done) MintDim.copy(alpha = 0.4f) else CardDark),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { activeWorksheet = ws }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ws.category.uppercase(), style = MaterialTheme.typography.labelMedium, color = PurplePrimary)
                                Text(ws.title, style = MaterialTheme.typography.titleMedium)
                                Text("+${ws.xpReward} XP • +${ws.gemReward} Gems", style = MaterialTheme.typography.labelMedium, color = AmberAccent)
                            }
                            if (done) Icon(Icons.Default.CheckCircle, null, tint = MintAccent)
                            else Text("Solve", color = PurplePrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else if (selectedTab == 2) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(ContentRepository.vocabularyBank) { v ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { speechHelper.speak("${v.word}. ${v.example}", appState.settings) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("${v.word}  •  ${v.category}", style = MaterialTheme.typography.titleMedium, color = PurplePrimary)
                                Text("${v.meaning} (${v.hindi})", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text("“${v.example}”", style = MaterialTheme.typography.labelMedium, color = MintAccent)
                            }
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = PurplePrimary)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(ContentRepository.idiomsBank) { idiom ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { speechHelper.speak("${idiom.phrase}. ${idiom.example}", appState.settings) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(idiom.phrase, style = MaterialTheme.typography.titleMedium, color = AmberAccent)
                                Text("${idiom.meaning} (${idiom.hindi})", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text("“${idiom.example}”", style = MaterialTheme.typography.labelMedium, color = MintAccent)
                            }
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = AmberAccent)
                        }
                    }
                }
            }
        }
    }

    activeLesson?.let { lesson ->
        LessonDialog(
            lesson = lesson,
            speechHelper = speechHelper,
            voiceSpeed = appState.settings.voiceSpeed,
            onRequestMicPermission = onRequestMicPermission,
            onNotify = onNotify,
            onComplete = {
                appState.completeLesson(lesson)
                onNotify("Lesson completed! +${lesson.xpReward} XP & +15 Gems")
                activeLesson = null
            },
            onDismiss = { activeLesson = null }
        )
    }

    activeWorksheet?.let { ws ->
        WorksheetDialog(
            item = ws,
            onAnswered = { isCorrect ->
                appState.completeWorksheet(ws, isCorrect)
                if (isCorrect) onNotify("Correct! +${ws.xpReward} XP & +${ws.gemReward} Gems")
            },
            onDismiss = { activeWorksheet = null }
        )
    }
}

@Composable
private fun LessonDialog(
    lesson: Lesson,
    speechHelper: SpeechHelper,
    voiceSpeed: Float,
    onRequestMicPermission: () -> Boolean,
    onNotify: (String) -> Unit,
    onComplete: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedAnswer by remember { mutableStateOf<Int?>(null) }
    var spokenAttempt by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = CardDark,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            LazyColumn(
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(lesson.title, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(lesson.summary, style = MaterialTheme.typography.bodyMedium)
                }
                item {
                    Text("Key Phrases (tap to listen)", style = MaterialTheme.typography.labelLarge, color = PurplePrimary)
                    Spacer(Modifier.height(6.dp))
                    lesson.keyPhrases.forEach { (phrase, meaning) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .background(CardElevated, RoundedCornerShape(10.dp))
                                .clickable { speechHelper.speak(phrase, voiceSpeed) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(phrase, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                Text(meaning, style = MaterialTheme.typography.labelMedium)
                            }
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = PurplePrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                item {
                    Text("Speaking Drill", style = MaterialTheme.typography.labelLarge, color = MintAccent)
                    Text(lesson.speakingPrompt, style = MaterialTheme.typography.bodyMedium)
                    Button(
                        onClick = {
                            if (onRequestMicPermission()) {
                                speechHelper.startListening(
                                    onResult = { spokenAttempt = it },
                                    onError = { onNotify(it) }
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MintDim, contentColor = MintAccent),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Mic, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Practice Speaking")
                    }
                    if (spokenAttempt.isNotBlank()) {
                        Text("You said: “$spokenAttempt”", style = MaterialTheme.typography.labelMedium, color = MintAccent)
                    }
                }
                item {
                    Text("Quick Quiz", style = MaterialTheme.typography.labelLarge, color = AmberAccent)
                    Text(lesson.quiz.question, style = MaterialTheme.typography.bodyLarge)
                    lesson.quiz.options.forEachIndexed { idx, opt ->
                        val bg = when {
                            selectedAnswer == null -> CardElevated
                            idx == lesson.quiz.correctIndex -> MintDim
                            idx == selectedAnswer -> Color(0xFF4A2028)
                            else -> CardElevated
                        }
                        Button(
                            onClick = { selectedAnswer = idx },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = bg, contentColor = TextPrimary),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(opt)
                        }
                    }
                    if (selectedAnswer != null) {
                        Text(
                            lesson.quiz.explanation,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selectedAnswer == lesson.quiz.correctIndex) MintAccent else CoralAccent
                        )
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDismiss) { Text("Close") }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onComplete,
                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                        ) {
                            Text("Mark Done")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorksheetDialog(
    item: WorksheetItem,
    onAnswered: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember { mutableStateOf<Int?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(color = CardDark, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(item.category.uppercase(), style = MaterialTheme.typography.labelMedium, color = PurplePrimary)
                Text(item.title, style = MaterialTheme.typography.titleLarge)
                Text(item.prompt, style = MaterialTheme.typography.bodyLarge)
                item.options.forEachIndexed { idx, opt ->
                    val bg = when {
                        selected == null -> CardElevated
                        idx == item.correctIndex -> MintDim
                        idx == selected -> Color(0xFF4A2028)
                        else -> CardElevated
                    }
                    Button(
                        onClick = {
                            if (selected == null) {
                                selected = idx
                                onAnswered(idx == item.correctIndex)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = bg, contentColor = TextPrimary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(opt)
                    }
                }
                if (selected != null) {
                    Text(
                        item.explanation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selected == item.correctIndex) MintAccent else CoralAccent
                    )
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text("Done")
                }
            }
        }
    }
}

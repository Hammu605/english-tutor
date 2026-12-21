package com.hammu605.englishtutor

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import com.hammu605.englishtutor.data.AppState
import com.hammu605.englishtutor.data.ContentRepository
import com.hammu605.englishtutor.ui.screens.CoursesScreen
import com.hammu605.englishtutor.ui.screens.HomeScreen
import com.hammu605.englishtutor.ui.screens.ReportsScreen
import com.hammu605.englishtutor.ui.screens.SettingsScreen
import com.hammu605.englishtutor.ui.screens.SpeakScreen
import com.hammu605.englishtutor.ui.screens.SpellingScreen
import com.hammu605.englishtutor.ui.theme.BgDark
import com.hammu605.englishtutor.ui.theme.EnglishTutorTheme
import com.hammu605.englishtutor.ui.theme.PurpleDim
import com.hammu605.englishtutor.ui.theme.PurplePrimary
import com.hammu605.englishtutor.ui.theme.SurfaceDark
import com.hammu605.englishtutor.ui.theme.TextSecondary
import com.hammu605.englishtutor.util.CallAudioManager
import com.hammu605.englishtutor.util.SpeechHelper

private data class NavTab(val label: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {

    private lateinit var speechHelper: SpeechHelper
    private lateinit var callAudioManager: CallAudioManager
    private lateinit var appState: AppState

    private val micPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                Toast.makeText(this, "Microphone permission is needed for speaking practice.", Toast.LENGTH_SHORT).show()
            }
        }

    private fun ensureMicPermission(): Boolean {
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
        return granted
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        speechHelper = SpeechHelper(this)
        callAudioManager = CallAudioManager(this)
        appState = AppState(this)

        val tabs = listOf(
            NavTab("Home", Icons.Default.Home),
            NavTab("Speak", Icons.Default.RecordVoiceOver),
            NavTab("Spelling", Icons.Default.Spellcheck),
            NavTab("Courses", Icons.Default.MenuBook),
            NavTab("Reports", Icons.Default.BarChart)
        )

        setContent {
            EnglishTutorTheme {
                var selectedTab by remember { mutableIntStateOf(0) }
                var showSettingsPage by remember { mutableStateOf(false) }
                var selectedScenario by remember { mutableStateOf(ContentRepository.scenarios.first()) }
                var startInCallMode by remember { mutableStateOf(false) }

                if (showSettingsPage) {
                    SettingsScreen(
                        appState = appState,
                        speechHelper = speechHelper,
                        onRequestMicPermission = ::ensureMicPermission,
                        onBack = { showSettingsPage = false },
                        onNotify = ::showToast
                    )
                } else {
                val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
                Scaffold(
                    containerColor = BgDark,
                    bottomBar = {
                        if (!isImeVisible) {
                            NavigationBar(containerColor = SurfaceDark) {
                                tabs.forEachIndexed { index, tab ->
                                    NavigationBarItem(
                                        selected = selectedTab == index,
                                        onClick = {
                                            if (index != 1) startInCallMode = false
                                            selectedTab = index
                                        },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = PurplePrimary,
                                            selectedTextColor = PurplePrimary,
                                            indicatorColor = PurpleDim,
                                            unselectedIconColor = TextSecondary,
                                            unselectedTextColor = TextSecondary
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { paddingValues ->
                    Box(modifier = Modifier.padding(paddingValues)) {
                        when (selectedTab) {
                            0 -> HomeScreen(
                                appState = appState,
                                onStartCall = { scenario ->
                                    selectedScenario = scenario
                                    startInCallMode = true
                                    selectedTab = 1
                                },
                                onOpenScenario = { scenario ->
                                    if (appState.isScenarioUnlocked(scenario)) {
                                        selectedScenario = scenario
                                        startInCallMode = false
                                        selectedTab = 1
                                    } else {
                                        showToast("Unlock '${scenario.title}' in Reports → Gem Store")
                                    }
                                },
                                onOpenSpelling = { selectedTab = 2 }
                            )
                            1 -> SpeakScreen(
                                appState = appState,
                                speechHelper = speechHelper,
                                callAudioManager = callAudioManager,
                                selectedScenario = selectedScenario,
                                initialCallMode = startInCallMode,
                                onScenarioChange = { selectedScenario = it },
                                onRequestMicPermission = ::ensureMicPermission,
                                onNotify = ::showToast
                            )
                            2 -> SpellingScreen(
                                appState = appState,
                                speechHelper = speechHelper,
                                onRequestMicPermission = ::ensureMicPermission,
                                onNotify = ::showToast
                            )
                            3 -> CoursesScreen(
                                appState = appState,
                                speechHelper = speechHelper,
                                onRequestMicPermission = ::ensureMicPermission,
                                onNotify = ::showToast
                            )
                            4 -> ReportsScreen(
                                appState = appState,
                                onOpenSettings = { showSettingsPage = true },
                                onNotify = ::showToast
                            )
                        }
                    }
                }
                }
            }
        }
    }

    override fun onDestroy() {
        callAudioManager.release()
        speechHelper.release()
        super.onDestroy()
    }
}

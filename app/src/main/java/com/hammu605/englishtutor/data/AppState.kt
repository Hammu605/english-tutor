package com.hammu605.englishtutor.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hammu605.englishtutor.data.ai.DailyDialogCorpus
import org.json.JSONArray
import org.json.JSONObject

class AppState(context: Context) {
    init {
        DailyDialogCorpus.init(context.applicationContext)
    }

    private val prefs: SharedPreferences =
        context.getSharedPreferences("english_tutor_prefs", Context.MODE_PRIVATE)

    var streakDays by mutableIntStateOf(prefs.getInt("streak_days", 1))
        private set
    var gems by mutableIntStateOf(prefs.getInt("gems", 60))
        private set
    var xp by mutableIntStateOf(prefs.getInt("xp", 120))
        private set
    var minutesToday by mutableIntStateOf(prefs.getInt("minutes_today", 4))
        private set
    var wordsSpoken by mutableIntStateOf(prefs.getInt("words_spoken", 85))
        private set
    var fluencyScore by mutableIntStateOf(prefs.getInt("fluency_score", 74))
        private set
    var grammarScore by mutableIntStateOf(prefs.getInt("grammar_score", 78))
        private set
    var vocabScore by mutableIntStateOf(prefs.getInt("vocab_score", 70))
        private set
    var pronunciationScore by mutableIntStateOf(prefs.getInt("pron_score", 76))
        private set

    var settings by mutableStateOf(loadSettings())
        private set

    val completedLessons = mutableStateListOf<String>().apply {
        addAll(prefs.getStringSet("completed_lessons", emptySet()).orEmpty())
    }
    val completedWorksheets = mutableStateListOf<String>().apply {
        addAll(prefs.getStringSet("completed_worksheets", emptySet()).orEmpty())
    }
    val unlockedItems = mutableStateListOf<String>().apply {
        addAll(prefs.getStringSet("unlocked_items", emptySet()).orEmpty())
    }
    val dictationHistory = mutableStateListOf<DictationItem>()
    val weeklyMinutes = mutableStateListOf(12, 18, 8, 22, 15, 25, prefs.getInt("minutes_today", 4))
    val voiceProfiles = mutableStateListOf<VoiceProfile>().apply {
        addAll(loadVoiceProfiles())
    }
    private val spellingStore = SpellingStore(prefs)
    val spellingRecords = mutableStateListOf<SpellingRecord>().apply {
        addAll(spellingStore.loadRecords())
    }
    val customSpellingWords = mutableStateListOf<SpellingWord>().apply {
        addAll(spellingStore.loadCustomWords())
    }

    fun allSpellingWords(): List<SpellingWord> {
        val seen = HashSet<String>()
        return (customSpellingWords + SpellingStore.wordBank).filter {
            seen.add(it.word.lowercase())
        }
    }

    fun addGeneratedSpellingWords(newWords: List<SpellingWord>): Int {
        val existing = allSpellingWords().map { it.word.lowercase() }.toMutableSet()
        var added = 0
        newWords.forEach { w ->
            if (existing.add(w.word.lowercase())) {
                customSpellingWords.add(0, w)
                added++
            }
        }
        if (added > 0) spellingStore.saveCustomWords(customSpellingWords)
        return added
    }

    fun recordSpellingResult(word: String, userAttempt: String, isCorrect: Boolean) {
        val cleanWord = word.trim()
        val idx = spellingRecords.indexOfFirst { it.word.equals(cleanWord, ignoreCase = true) }
        if (idx >= 0) {
            val prev = spellingRecords[idx]
            spellingRecords[idx] = prev.copy(
                userAttempt = userAttempt.trim(),
                isCorrect = isCorrect,
                attempts = prev.attempts + 1,
                lastPracticedAt = System.currentTimeMillis()
            )
        } else {
            spellingRecords.add(
                0,
                SpellingRecord(
                    word = cleanWord,
                    userAttempt = userAttempt.trim(),
                    isCorrect = isCorrect
                )
            )
        }
        spellingStore.saveRecords(spellingRecords)
        if (isCorrect) {
            xp += 10
            gems += 2
            saveStats()
        }
    }

    fun deleteSpellingRecord(word: String) {
        spellingRecords.removeAll { it.word.equals(word, ignoreCase = true) }
        spellingStore.saveRecords(spellingRecords)
    }

    private val chatStore = ChatMemoryStore(prefs)
    private val scenarioMessagesCache = mutableMapOf<String, androidx.compose.runtime.snapshots.SnapshotStateList<ChatMessage>>()

    fun getChatMessages(scenario: SpeakingScenario): androidx.compose.runtime.snapshots.SnapshotStateList<ChatMessage> {
        return scenarioMessagesCache.getOrPut(scenario.id) {
            val saved = chatStore.loadMessages(scenario.id)
            mutableStateListOf<ChatMessage>().apply {
                if (saved.isNotEmpty()) {
                    addAll(saved)
                } else {
                    add(
                        ChatMessage(
                            id = System.currentTimeMillis(),
                            isUser = false,
                            text = SmartTutorEngine.pickScenarioOpener(
                                scenario,
                                settings.micLanguage.startsWith("hi", ignoreCase = true)
                            )
                        )
                    )
                    chatStore.saveMessages(scenario.id, this)
                }
            }
        }
    }

    fun persistChatMessages(scenarioId: String, messages: List<ChatMessage>) {
        chatStore.saveMessages(scenarioId, messages)
        chatStore.updateRollingSummary(scenarioId, messages)
    }

    fun clearScenarioChat(scenario: SpeakingScenario) {
        chatStore.clearScenario(scenario.id)
        val list = scenarioMessagesCache[scenario.id]
        if (list != null) {
            list.clear()
            list.add(
                ChatMessage(
                    id = System.currentTimeMillis(),
                    isUser = false,
                    text = SmartTutorEngine.pickScenarioOpener(
                        scenario,
                        settings.micLanguage.startsWith("hi", ignoreCase = true)
                    )
                )
            )
            chatStore.saveMessages(scenario.id, list)
        }
    }

    fun getChatSummary(scenarioId: String): String = chatStore.loadSummary(scenarioId)

    var lastAiStatus by mutableStateOf(prefs.getString("last_ai_status", "Not tested yet") ?: "Not tested yet")
        private set
    var lastAiConnected by mutableStateOf(prefs.getBoolean("last_ai_connected", false))
        private set
    var lastVoiceStatus by mutableStateOf(prefs.getString("last_voice_status", "Android TTS ready") ?: "Android TTS ready")
        private set
    var lastVoiceConnected by mutableStateOf(prefs.getBoolean("last_voice_connected", true))
        private set

    fun updateAiStatus(connected: Boolean, message: String) {
        lastAiConnected = connected
        lastAiStatus = message
        prefs.edit()
            .putBoolean("last_ai_connected", connected)
            .putString("last_ai_status", message)
            .apply()
    }

    fun updateVoiceStatus(connected: Boolean, message: String) {
        lastVoiceConnected = connected
        lastVoiceStatus = message
        prefs.edit()
            .putBoolean("last_voice_connected", connected)
            .putString("last_voice_status", message)
            .apply()
    }

    private fun loadVoiceProfiles(): List<VoiceProfile> {
        val raw = prefs.getString("voice_profiles_json", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<VoiceProfile>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val fArr = obj.getJSONArray("features")
                val feats = List(fArr.length()) { idx -> fArr.getDouble(idx).toFloat() }
                val cArr = obj.optJSONArray("clipPaths")
                val clips = if (cArr != null) List(cArr.length()) { idx -> cArr.optString(idx) }.filter { it.isNotBlank() } else emptyList()
                val mArr = obj.optJSONArray("sampleMeta")
                val metas = mutableListOf<SavedSampleMeta>()
                if (mArr != null) {
                    for (j in 0 until mArr.length()) {
                        val mo = mArr.optJSONObject(j) ?: continue
                        metas.add(
                            SavedSampleMeta(
                                durationSec = mo.optDouble("durationSec", 0.0).toFloat(),
                                transcript = mo.optString("transcript", ""),
                                clipPath = mo.optString("clipPath", ""),
                                recordedAt = mo.optLong("recordedAt", System.currentTimeMillis())
                            )
                        )
                    }
                }
                list.add(
                    VoiceProfile(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        sampleCount = obj.optInt("sampleCount", 1),
                        features = feats,
                        gender = obj.optString("gender", "male"),
                        isPrimary = obj.optBoolean("isPrimary", i == 0),
                        isAutoNamed = obj.optBoolean("isAutoNamed", false),
                        clipPaths = clips,
                        sampleMeta = metas
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistVoiceProfiles() {
        val arr = JSONArray()
        voiceProfiles.forEach { vp ->
            val obj = JSONObject()
                .put("id", vp.id)
                .put("name", vp.name)
                .put("sampleCount", vp.sampleCount)
                .put("gender", vp.gender)
                .put("isPrimary", vp.isPrimary)
                .put("isAutoNamed", vp.isAutoNamed)
                .put("features", JSONArray().apply { vp.features.forEach { put(it.toDouble()) } })
                .put("clipPaths", JSONArray().apply { vp.clipPaths.forEach { put(it) } })
                .put("sampleMeta", JSONArray().apply {
                    vp.sampleMeta.forEach { sm ->
                        put(
                            JSONObject()
                                .put("durationSec", sm.durationSec.toDouble())
                                .put("transcript", sm.transcript)
                                .put("clipPath", sm.clipPath)
                                .put("recordedAt", sm.recordedAt)
                        )
                    }
                })
            arr.put(obj)
        }
        prefs.edit().putString("voice_profiles_json", arr.toString()).apply()
    }

    fun saveVoiceProfile(profile: VoiceProfile) {
        val idx = voiceProfiles.indexOfFirst { it.name.equals(profile.name, ignoreCase = true) }
        val finalProfile = if (voiceProfiles.isEmpty() || profile.isPrimary) {
            if (profile.isPrimary) {
                for (i in voiceProfiles.indices) {
                    voiceProfiles[i] = voiceProfiles[i].copy(isPrimary = false)
                }
            }
            profile.copy(isPrimary = true)
        } else profile
        if (idx >= 0) voiceProfiles[idx] = finalProfile else voiceProfiles.add(finalProfile)
        persistVoiceProfiles()
    }

    fun setPrimaryProfile(id: String) {
        for (i in voiceProfiles.indices) {
            voiceProfiles[i] = voiceProfiles[i].copy(isPrimary = voiceProfiles[i].id == id)
        }
        persistVoiceProfiles()
    }

    fun attachClipToProfile(
        id: String,
        clipPath: String,
        durationSec: Float = 2.2f,
        transcript: String = "Manual voice clip"
    ) {
        val idx = voiceProfiles.indexOfFirst { it.id == id }
        if (idx >= 0) {
            val cur = voiceProfiles[idx]
            val updated = (cur.clipPaths + clipPath).distinct().takeLast(7)
            val newMeta = (cur.sampleMeta + SavedSampleMeta(durationSec, transcript, clipPath)).takeLast(14)
            voiceProfiles[idx] = cur.copy(clipPaths = updated, sampleMeta = newMeta)
            persistVoiceProfiles()
        }
    }

    fun deleteClipFromProfile(id: String, clipPath: String) {
        try { java.io.File(clipPath).delete() } catch (_: Exception) {}
        val idx = voiceProfiles.indexOfFirst { it.id == id }
        if (idx >= 0) {
            val cur = voiceProfiles[idx]
            voiceProfiles[idx] = cur.copy(
                clipPaths = cur.clipPaths.filter { it != clipPath },
                sampleMeta = cur.sampleMeta.filter { it.clipPath != clipPath }
            )
            persistVoiceProfiles()
        }
    }

    fun deleteVoiceProfile(id: String) {
        voiceProfiles.firstOrNull { it.id == id }?.clipPaths?.forEach {
            try { java.io.File(it).delete() } catch (_: Exception) {}
        }
        voiceProfiles.removeAll { it.id == id }
        if (voiceProfiles.isNotEmpty() && voiceProfiles.none { it.isPrimary }) {
            voiceProfiles[0] = voiceProfiles[0].copy(isPrimary = true)
        }
        persistVoiceProfiles()
    }

    fun renameVoiceProfile(id: String, newName: String, gender: String? = null) {
        val idx = voiceProfiles.indexOfFirst { it.id == id }
        if (idx >= 0) {
            val cur = voiceProfiles[idx]
            voiceProfiles[idx] = cur.copy(
                name = newName.trim().ifBlank { cur.name },
                gender = gender ?: cur.gender,
                isAutoNamed = false
            )
            persistVoiceProfiles()
        }
    }

    fun recordAutoVoiceSample(
        features: List<Float>,
        detectedGender: String? = null,
        threshold: Float = 0.87f,
        transcript: String = "",
        durationMs: Long = 0L
    ): VoiceAutoLearner.TurnMatch {
        if (features.isEmpty()) return VoiceAutoLearner.TurnMatch.Skipped
        val metaEntry = if (transcript.isNotBlank() || durationMs > 0L) {
            SavedSampleMeta(
                durationSec = (durationMs / 1000f).coerceAtLeast(0.1f),
                transcript = transcript.take(90)
            )
        } else null
        if (voiceProfiles.isEmpty()) {
            val created = VoiceProfile(
                id = "vp_${System.currentTimeMillis()}",
                name = "Speaker 1",
                sampleCount = 1,
                features = features,
                gender = detectedGender ?: "male",
                isPrimary = true,
                isAutoNamed = true,
                sampleMeta = listOfNotNull(metaEntry)
            )
            voiceProfiles.add(created)
            persistVoiceProfiles()
            return VoiceAutoLearner.TurnMatch.NewSpeaker(created)
        }

        var bestIdx = -1
        var bestSim = -1f
        voiceProfiles.forEachIndexed { idx, vp ->
            // If we explicitly detected a different gender from speech, don't merge into opposite-gender profile
            if (detectedGender != null && !vp.isAutoNamed && vp.gender != detectedGender) {
                return@forEachIndexed
            }
            val sim = VoiceAutoLearner.voiceSimilarity(features, vp.features)
            if (sim > bestSim) {
                bestSim = sim
                bestIdx = idx
            }
        }
        return if (bestIdx >= 0 && bestSim >= threshold) {
            val cur = voiceProfiles[bestIdx]
            var merged = VoiceAutoLearner.mergeSample(cur, features)
            if (detectedGender != null && cur.isAutoNamed && cur.gender != detectedGender) {
                merged = merged.copy(gender = detectedGender)
            }
            if (metaEntry != null) {
                merged = merged.copy(sampleMeta = (cur.sampleMeta + metaEntry).takeLast(7))
            }
            val updated = merged.sampleCount != cur.sampleCount || merged.gender != cur.gender || metaEntry != null
            if (updated) {
                voiceProfiles[bestIdx] = merged
                persistVoiceProfiles()
            }
            VoiceAutoLearner.TurnMatch.Known(merged, updated)
        } else {
            val nextNum = voiceProfiles.size + 1
            val created = VoiceProfile(
                id = "vp_${System.currentTimeMillis()}",
                name = "Speaker $nextNum",
                sampleCount = 1,
                features = features,
                gender = detectedGender ?: "male",
                isPrimary = false,
                isAutoNamed = true,
                sampleMeta = listOfNotNull(metaEntry)
            )
            voiceProfiles.add(created)
            persistVoiceProfiles()
            VoiceAutoLearner.TurnMatch.NewSpeaker(created)
        }
    }

    private fun loadSettings(): AppSettings {
        val providerName = prefs.getString("ai_provider", AiProvider.OFFLINE.name) ?: AiProvider.OFFLINE.name
        val provider = try {
            AiProvider.valueOf(providerName)
        } catch (_: Exception) {
            AiProvider.OFFLINE
        }
        val voiceProviderName = prefs.getString("voice_provider", VoiceProvider.ANDROID_TTS.name) ?: VoiceProvider.ANDROID_TTS.name
        val voiceProvider = try {
            VoiceProvider.valueOf(voiceProviderName)
        } catch (_: Exception) {
            VoiceProvider.ANDROID_TTS
        }
        return AppSettings(
            aiProvider = provider,
            apiKey = prefs.getString("api_key", "") ?: "",
            customAiUrl = prefs.getString("custom_ai_url", "") ?: "",
            customAiModel = prefs.getString("custom_ai_model", "") ?: "",
            voiceProvider = voiceProvider,
            voiceApiKey = prefs.getString("voice_api_key", "") ?: "",
            voiceModel = prefs.getString("voice_model", "s3-pro-free") ?: "s3-pro-free",
            fishBitrateKbps = prefs.getInt("fish_bitrate_kbps", 128),
            fishVoiceLang = prefs.getString("fish_voice_lang", "en") ?: "en",
            tutorGender = prefs.getString("tutor_gender", "male") ?: "male",
            autoLearnVoices = prefs.getBoolean("auto_learn_voices", true),
            voiceId = prefs.getString("voice_id", "") ?: "",
            voiceName = prefs.getString("voice_name", "Default Voice") ?: "Default Voice",
            customVoiceUrl = prefs.getString("custom_voice_url", "") ?: "",
            alwaysOnMicInCall = prefs.getBoolean("always_on_mic", true),
            bargeInEnabled = prefs.getBoolean("barge_in_enabled", true),
            fastCallReplies = prefs.getBoolean("fast_call_replies", true),
            humanizerEnabled = prefs.getBoolean("humanizer_enabled", true),
            micLanguage = prefs.getString("mic_language", "en-IN") ?: "en-IN",
            ignoreNoiseInCall = prefs.getBoolean("ignore_noise", true),
            askBeforeOtherSpeaker = prefs.getBoolean("ask_other_speaker", true),
            showHinglishHints = prefs.getBoolean("show_hinglish", true),
            voiceSpeed = prefs.getFloat("voice_speed", 1.0f),
            englishLevel = prefs.getString("english_level", "Intermediate") ?: "Intermediate",
            nativeLanguage = prefs.getString("native_language", "Hindi") ?: "Hindi",
            userLevel = prefs.getString("user_level", "Not tested") ?: "Not tested"
        )
    }

    fun updateSettings(newSettings: AppSettings) {
        settings = newSettings
        prefs.edit()
            .putString("ai_provider", newSettings.aiProvider.name)
            .putString("api_key", newSettings.apiKey)
            .putString("custom_ai_url", newSettings.customAiUrl)
            .putString("custom_ai_model", newSettings.customAiModel)
            .putString("voice_provider", newSettings.voiceProvider.name)
            .putString("voice_api_key", newSettings.voiceApiKey)
            .putString("voice_model", newSettings.voiceModel)
            .putInt("fish_bitrate_kbps", newSettings.fishBitrateKbps)
            .putString("fish_voice_lang", newSettings.fishVoiceLang)
            .putString("tutor_gender", newSettings.tutorGender)
            .putBoolean("auto_learn_voices", newSettings.autoLearnVoices)
            .putString("voice_id", newSettings.voiceId)
            .putString("voice_name", newSettings.voiceName)
            .putString("custom_voice_url", newSettings.customVoiceUrl)
            .putBoolean("always_on_mic", newSettings.alwaysOnMicInCall)
            .putBoolean("barge_in_enabled", newSettings.bargeInEnabled)
            .putBoolean("fast_call_replies", newSettings.fastCallReplies)
            .putBoolean("humanizer_enabled", newSettings.humanizerEnabled)
            .putString("mic_language", newSettings.micLanguage)
            .putBoolean("ignore_noise", newSettings.ignoreNoiseInCall)
            .putBoolean("ask_other_speaker", newSettings.askBeforeOtherSpeaker)
            .putBoolean("show_hinglish", newSettings.showHinglishHints)
            .putFloat("voice_speed", newSettings.voiceSpeed)
            .putString("english_level", newSettings.englishLevel)
            .putString("native_language", newSettings.nativeLanguage)
            .putString("user_level", newSettings.userLevel)
            .apply()
    }

    fun recordSpeakingTurn(wordCount: Int, grammarQuality: Int) {
        wordsSpoken += wordCount
        minutesToday += 1
        weeklyMinutes[6] = minutesToday
        xp += 10
        gems += 2
        grammarScore = ((grammarScore * 4 + grammarQuality) / 5).coerceIn(40, 100)
        fluencyScore = (fluencyScore + if (wordCount >= 5) 1 else 0).coerceIn(40, 100)
        pronunciationScore = (pronunciationScore + 1).coerceIn(40, 100)
        saveStats()
    }

    fun completeLesson(lesson: Lesson) {
        if (!completedLessons.contains(lesson.id)) {
            completedLessons.add(lesson.id)
            xp += lesson.xpReward
            gems += 15
            minutesToday += lesson.durationMin
            weeklyMinutes[6] = minutesToday
            vocabScore = (vocabScore + 2).coerceIn(40, 100)
            prefs.edit().putStringSet("completed_lessons", completedLessons.toSet()).apply()
            saveStats()
        }
    }

    fun completeWorksheet(item: WorksheetItem, isCorrect: Boolean) {
        if (!completedWorksheets.contains(item.id) && isCorrect) {
            completedWorksheets.add(item.id)
            xp += item.xpReward
            gems += item.gemReward
            grammarScore = (grammarScore + 2).coerceIn(40, 100)
            prefs.edit().putStringSet("completed_worksheets", completedWorksheets.toSet()).apply()
            saveStats()
        }
    }

    fun addDictationHistory(original: String, rewritten: String, mode: ToneMode) {
        dictationHistory.add(0, DictationItem(System.currentTimeMillis(), original, rewritten, mode))
        if (dictationHistory.size > 15) dictationHistory.removeAt(dictationHistory.lastIndex)
        xp += 5
        gems += 1
        saveStats()
    }

    fun purchaseGemItem(item: GemStoreItem): Boolean {
        if (unlockedItems.contains(item.id) || gems < item.cost) return false
        gems -= item.cost
        unlockedItems.add(item.id)
        prefs.edit().putStringSet("unlocked_items", unlockedItems.toSet()).apply()
        saveStats()
        return true
    }

    fun isScenarioUnlocked(scenario: SpeakingScenario): Boolean {
        return !scenario.isLockedByGems || unlockedItems.contains(scenario.id)
    }

    fun saveUserLevel(level: String) {
        updateSettings(settings.copy(userLevel = level))
        xp += 25
        gems += 10
        saveStats()
    }

    fun resetProgress() {
        streakDays = 1
        gems = 60
        xp = 0
        minutesToday = 0
        wordsSpoken = 0
        fluencyScore = 60
        grammarScore = 60
        vocabScore = 60
        pronunciationScore = 60
        completedLessons.clear()
        completedWorksheets.clear()
        unlockedItems.clear()
        dictationHistory.clear()
        weeklyMinutes[6] = 0
        prefs.edit()
            .remove("completed_lessons")
            .remove("completed_worksheets")
            .remove("unlocked_items")
            .apply()
        saveStats()
    }

    private fun saveStats() {
        prefs.edit()
            .putInt("streak_days", streakDays)
            .putInt("gems", gems)
            .putInt("xp", xp)
            .putInt("minutes_today", minutesToday)
            .putInt("words_spoken", wordsSpoken)
            .putInt("fluency_score", fluencyScore)
            .putInt("grammar_score", grammarScore)
            .putInt("vocab_score", vocabScore)
            .putInt("pron_score", pronunciationScore)
            .apply()
    }
}

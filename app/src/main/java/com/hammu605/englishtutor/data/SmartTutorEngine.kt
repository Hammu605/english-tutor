package com.hammu605.englishtutor.data

import com.hammu605.englishtutor.data.ai.GeminiClient
import com.hammu605.englishtutor.data.ai.OfflineBrain
import com.hammu605.englishtutor.data.ai.OpenAiCompatClient
import com.hammu605.englishtutor.util.Humanizer
import org.json.JSONObject

/**
 * Clean facade routing requests to GeminiClient, OpenAiCompatClient, OfflineBrain, and Humanizer.
 */
object SmartTutorEngine {

    fun pickScenarioOpener(scenario: SpeakingScenario, hindiMode: Boolean = false): String =
        OfflineBrain.pickOpener(scenario, hindiMode)

    fun defaultModelsFor(provider: AiProvider): List<String> = when (provider) {
        AiProvider.GEMINI -> GeminiClient.DEFAULT_MODELS
        AiProvider.OPENAI, AiProvider.GROQ, AiProvider.OPENROUTER -> OpenAiCompatClient.defaultModels(provider)
        else -> emptyList()
    }

    suspend fun fetchAvailableModels(
        provider: AiProvider,
        apiKey: String,
        customUrl: String = ""
    ): Result<List<String>> = when (provider) {
        AiProvider.GEMINI -> GeminiClient.listModels(apiKey)
        AiProvider.OPENAI, AiProvider.GROQ, AiProvider.OPENROUTER, AiProvider.CUSTOM ->
            OpenAiCompatClient.listModels(provider, apiKey, customUrl)
        AiProvider.OFFLINE -> Result.success(emptyList())
    }

    suspend fun testAiConnection(settings: AppSettings): Pair<Boolean, String> {
        if (settings.aiProvider == AiProvider.OFFLINE) return true to "Offline tutor ready."
        if (settings.apiKey.isBlank()) return false to "Enter ${settings.aiProvider.label} API key."
        val start = System.currentTimeMillis()
        val (reply, err) = callCloud("Reply with OK", settings, fastMode = false, maxOutputTokens = 64, readTimeoutMs = 20000)
        val ms = System.currentTimeMillis() - start
        return if (!reply.isNullOrBlank()) {
            val modelLabel = settings.customAiModel.ifBlank { defaultModelsFor(settings.aiProvider).firstOrNull() ?: "default" }
            true to "Connected • $modelLabel (${ms}ms)"
        } else {
            false to (err ?: "Connection failed.")
        }
    }

    suspend fun generateReply(
        userText: String,
        scenario: SpeakingScenario,
        turnIndex: Int,
        settings: AppSettings,
        speakerName: String? = null,
        callerGender: String = "male",
        askForUnknownName: Boolean = false,
        fastCallMode: Boolean = false,
        recentHistory: List<ChatMessage> = emptyList(),
        rollingSummary: String = ""
    ): Pair<String, GrammarFeedback> {
        val hindiMode = settings.micLanguage.startsWith("hi", ignoreCase = true)
        val offlineFb = OfflineBrain.analyze(userText, settings.showHinglishHints)

        if (settings.aiProvider != AiProvider.OFFLINE && settings.apiKey.isNotBlank()) {
            val cloud = if (fastCallMode) {
                callFastCall(
                    userText, scenario, settings, speakerName, callerGender,
                    askForUnknownName, hindiMode, recentHistory, rollingSummary, offlineFb
                )
            } else {
                callStructuredChat(userText, scenario, settings, speakerName, callerGender, hindiMode, recentHistory)
            }
            if (cloud != null) return cloud
        }
        val base = OfflineBrain.reply(userText, scenario, speakerName, hindiMode, settings.tutorGender, callerGender)
        val finalReply = if (askForUnknownName) {
            if (hindiMode) "$base वैसे यह नई आवाज़ किसकी है? आपका नाम क्या है और आप मेल हैं या फीमेल?"
            else "$base By the way, I heard a new voice! What's your name, and are you male or female?"
        } else base
        return finalReply to offlineFb
    }

    /**
     * Translates a single tapped word into clear Hindi (Devanagari) + short meaning.
     */
    suspend fun translateWord(
        word: String,
        contextSentence: String,
        settings: AppSettings
    ): String {
        val clean = word.trim().trim { !it.isLetterOrDigit() && it != '\'' && it != '-' }
        if (clean.isBlank()) return ""
        val isPunjabi = settings.nativeLanguage.equals("Punjabi", ignoreCase = true)
        val targetLang = if (isPunjabi) "Punjabi (in Gurmukhi script ਪੰਜਾਬੀ ONLY, never Roman)" else "Hindi (in Devanagari script हिंदी ONLY, never Roman Hinglish)"
        if (settings.aiProvider != AiProvider.OFFLINE && settings.apiKey.isNotBlank()) {
            val prompt = """
                Give the simple $targetLang meaning and 1 very short Indian English example for the word "$clean" used in: "$contextSentence".
                Format cleanly in 2 short lines:
                Meaning: <meaning in native script>
                Example: <short Indian English sentence>
            """.trimIndent()
            val (res, _) = callCloud(prompt, settings, fastMode = true, maxOutputTokens = 96, readTimeoutMs = 9000)
            if (!res.isNullOrBlank()) return res.trim()
        }
        return OfflineBrain.translateSingleWord(clean)
    }

    /**
     * Translates an entire AI chat message into the user's chosen native language (Hindi or Punjabi).
     */
    suspend fun translateFullMessage(
        message: String,
        settings: AppSettings
    ): String {
        val clean = message.trim()
        if (clean.isBlank()) return ""
        val isPunjabi = settings.nativeLanguage.equals("Punjabi", ignoreCase = true)
        val target = if (isPunjabi) "natural Punjabi in Gurmukhi script (ਪੰਜਾਬੀ) ONLY — never Roman letters" else "natural Hindi in Devanagari script (हिंदी) ONLY — never Roman Hinglish"
        if (settings.aiProvider != AiProvider.OFFLINE && settings.apiKey.isNotBlank()) {
            val prompt = "Translate this English message into $target. Return only the translation:\n$clean"
            val (res, _) = callCloud(prompt, settings, fastMode = true, maxOutputTokens = 200, readTimeoutMs = 10000)
            if (!res.isNullOrBlank()) return res.replace(Regex("[\"*#`]"), "").trim()
        }
        return if (isPunjabi) "ਇਸ ਪੂਰੇ ਮੈਸੇਜ ਦੇ ਅਨੁਵਾਦ ਲਈ Settings ਵਿੱਚ AI API Key ਜੋੜੋ।"
        else "इस पूरे मैसेज के अनुवाद के लिए Settings में AI API Key जोड़ें।"
    }

    /**
     * Generates 3 contextual, level-appropriate reply suggestions tailored to the tutor's latest message.
     */
    suspend fun generateSuggestions(
        lastTutorMessage: String,
        scenario: SpeakingScenario,
        settings: AppSettings
    ): List<String> {
        if (lastTutorMessage.isBlank()) return scenario.sampleReplies.take(3)
        if (settings.aiProvider != AiProvider.OFFLINE && settings.apiKey.isNotBlank()) {
            val prompt = """
                You are helping an Indian English learner (${settings.englishLevel} level) practice "${scenario.title}".
                The tutor just said: "$lastTutorMessage"
                Write exactly 3 short, natural, grammatically correct reply options (5-10 words each) the learner can say back.
                Return ONLY a JSON array of 3 strings, e.g. ["Option 1", "Option 2", "Option 3"].
            """.trimIndent()
            val (res, _) = callCloud(prompt, settings, fastMode = true, maxOutputTokens = 120, readTimeoutMs = 9000)
            if (!res.isNullOrBlank()) {
                try {
                    val arrStr = "[" + res.substringAfter("[").substringBeforeLast("]") + "]"
                    val arr = org.json.JSONArray(arrStr)
                    val out = mutableListOf<String>()
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i).trim()
                        if (s.isNotBlank()) out.add(s)
                    }
                    if (out.isNotEmpty()) return out.take(3)
                } catch (_: Exception) {}
            }
        }
        return scenario.sampleReplies.take(3)
    }

    /**
     * Generates a full practice result & summary for the current Chat/Call session.
     */
    suspend fun generateSessionSummary(
        messages: List<ChatMessage>,
        scenario: SpeakingScenario,
        settings: AppSettings
    ): String {
        val userTurns = messages.filter { it.isUser }
        if (userTurns.isEmpty()) return "Practice a few sentences first, then tap Summary to get your full result and word-by-word meanings."
        val avgScore = userTurns.mapNotNull { it.feedback?.score }.takeIf { it.isNotEmpty() }?.average()?.toInt() ?: 85
        val transcript = messages.takeLast(16).joinToString("\n") {
            if (it.isUser) "Learner: ${it.text}" else "Tutor: ${it.text}"
        }
        if (settings.aiProvider != AiProvider.OFFLINE && settings.apiKey.isNotBlank()) {
            val prompt = """
                You are an encouraging Indian English coach. Learner level: ${settings.englishLevel}.
                Review this ${scenario.title} practice session:
                $transcript

                Write a concise, clear summary in natural Indian English (use Devanagari Hindi ONLY if explaining a Hindi meaning, never Hinglish). Include:
                1. Overall feedback (1-2 lines)
                2. Top 2 grammar improvements (Before -> Better)
                3. 3 useful vocabulary words from this chat with short meanings.
                No markdown stars or hashes.
            """.trimIndent()
            val (res, _) = callCloud(prompt, settings, fastMode = true, maxOutputTokens = 260, readTimeoutMs = 14000)
            if (!res.isNullOrBlank()) return res.replace(Regex("[\"*#`]"), "").trim()
        }
        val corrections = userTurns.mapNotNull { m ->
            val fb = m.feedback ?: return@mapNotNull null
            if (!fb.correctedText.equals(m.text.trim(), ignoreCase = true)) {
                "• ${m.text.trim()} -> ${fb.correctedText}"
            } else null
        }.take(3)
        return buildString {
            appendLine("Session Score: $avgScore% (${userTurns.size} turns practiced)")
            appendLine("Topic: ${scenario.title} • Level: ${settings.englishLevel}")
            if (corrections.isNotEmpty()) {
                appendLine("\nGrammar Improvements:")
                corrections.forEach { appendLine(it) }
            } else {
                appendLine("\nGreat fluency! Your sentences were clear and natural.")
            }
            appendLine("\nTip: Tap any word in this summary to hear it and see its Hindi meaning.")
        }.trim()
    }

    suspend fun rewriteTone(input: String, mode: ToneMode, settings: AppSettings): String {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return ""
        if (settings.aiProvider != AiProvider.OFFLINE && settings.apiKey.isNotBlank()) {
            val prompt = when (mode) {
                ToneMode.CASUAL -> "Rewrite in natural casual English. Return only the rewritten text:\n$trimmed"
                ToneMode.FORMAL -> "Rewrite in polite formal English. Return only the rewritten text:\n$trimmed"
                ToneMode.SEMI_FORMAL -> "Rewrite in clear semi-formal English. Return only the rewritten text:\n$trimmed"
                ToneMode.TRANSLATE -> "Translate this Hindi/Hinglish text into natural English. Return only the translation:\n$trimmed"
            }
            val (res, _) = callCloud(prompt, settings, fastMode = true, maxOutputTokens = 180, readTimeoutMs = 12000)
            if (!res.isNullOrBlank()) return Humanizer.clean(res, settings.humanizerEnabled)
        }
        return OfflineBrain.rewrite(trimmed, mode)
    }

    private fun genderInstruction(tutorGender: String, callerGender: String): String {
        val self = if (tutorGender.equals("female", ignoreCase = true)) {
            "Your own voice is FEMALE: in Hindi ALWAYS use feminine self verbs ('कर रही हूँ', 'समझ गई', 'सुन रही हूँ')."
        } else {
            "Your own voice is MALE: in Hindi ALWAYS use masculine self verbs ('कर रहा हूँ', 'समझ गया', 'सुन रहा हूँ')."
        }
        val user = if (callerGender.equals("female", ignoreCase = true)) {
            "The caller is FEMALE ('कैसी हो', 'कर रही हो')."
        } else {
            "The caller is MALE ('कैसे हो', 'कर रहे हो')."
        }
        return "$self $user"
    }

    private fun scriptAndLevelRule(hindiMode: Boolean, englishLevel: String): String {
        val scriptRule = if (hindiMode) {
            "LANGUAGE RULE: Speak primarily in clear, simple Indian English (about 75-80% English) so the learner practices speaking English. Use brief Hindi ONLY when explaining or encouraging, and write ALL Hindi words strictly in Devanagari script (हिंदी) — NEVER in Roman Hinglish. If using Punjabi or another language, use its native script (e.g. Gurmukhi ਪੰਜਾਬੀ)."
        } else {
            "LANGUAGE RULE: Reply in clear, natural Indian English (95%+ English). Avoid Western slang. Only if you include a Hindi word, write it strictly in Devanagari script (हिंदी) — NEVER in Roman Hinglish (never write 'kaise ho', 'aapka', 'samajh', 'nahi', 'accha' in English letters)."
        }
        return "$scriptRule Target learner level: $englishLevel (keep vocabulary & sentence length natural for $englishLevel level)."
    }

    private suspend fun callFastCall(
        userText: String,
        scenario: SpeakingScenario,
        settings: AppSettings,
        speakerName: String?,
        callerGender: String,
        askForUnknownName: Boolean,
        hindiMode: Boolean,
        recentHistory: List<ChatMessage>,
        rollingSummary: String,
        offlineFb: GrammarFeedback
    ): Pair<String, GrammarFeedback>? {
        val hist = recentHistory.takeLast(10).joinToString("\n") {
            if (it.isUser) "User: ${it.text.take(120)}" else "You: ${it.text.take(120)}"
        }
        val unknownRule = if (askForUnknownName) {
            " Also politely ask for the new speaker's name AND whether they are male or female because this sounds like a new voice."
        } else ""
        val prompt = buildString {
            append("You are a friendly Indian English practice partner (${scenario.role} in ${scenario.title}) on a live phone call. ")
            if (!speakerName.isNullOrBlank()) append("Caller: $speakerName. ")
            append("${genderInstruction(settings.tutorGender, callerGender)} ")
            append("${scriptAndLevelRule(hindiMode, settings.englishLevel)} ")
            append("Give ONE complete natural reply (2-3 crisp sentences with a follow-up question). Do not split into chunks. ")
            append("Never repeat a question or phrase already used in Recent.$unknownRule No markdown, JSON, or lists. ")
            if (settings.humanizerEnabled) append(Humanizer.PROMPT_GUIDE)
            if (rollingSummary.isNotBlank()) append("\nMemory: $rollingSummary")
            if (hist.isNotBlank()) append("\nRecent:\n$hist")
            append("\nUser: $userText\nYou:")
        }
        val (raw, _) = callCloud(prompt, settings, fastMode = true, maxOutputTokens = 140, readTimeoutMs = 11000)
        val clean = raw
            ?.replace(Regex("[\"*#`]"), "")
            ?.replace(Regex("\\s+"), " ")
            ?.removePrefix("You:")
            ?.trim()
            ?.let { Humanizer.clean(it, settings.humanizerEnabled) }
            ?.take(360)
        return if (!clean.isNullOrBlank()) clean to offlineFb else null
    }

    /**
     * Uses the user's configured AI to accurately extract a speaker's clean name and gender
     * from any natural sentence (e.g. "I am Harman and I am male" -> ("Harman", "male")).
     */
    suspend fun extractIdentityWithAI(
        userText: String,
        settings: AppSettings
    ): Pair<String?, String?> {
        if (settings.aiProvider == AiProvider.OFFLINE || settings.apiKey.isBlank()) return null to null
        val prompt = """
            Extract the speaker's first/full name and gender from this message: "$userText"
            Rules:
            - Remove filler words like "and", "I am", "male", "female", "speaking", "ji".
            - If no real person name is present, return empty string "".
            - Gender must be "male", "female", or "".
            Return STRICT JSON only: {"name":"","gender":""}
        """.trimIndent()
        val (raw, _) = callCloud(prompt, settings, fastMode = true, maxOutputTokens = 64, readTimeoutMs = 7000)
        if (raw.isNullOrBlank()) return null to null
        return try {
            val cleaned = raw.replace("```json", "").replace("```", "").trim()
            val obj = JSONObject(cleaned.substring(cleaned.indexOf('{'), cleaned.lastIndexOf('}') + 1))
            val n = obj.optString("name").trim().takeIf { it.length in 2..28 }
            val g = obj.optString("gender").trim().lowercase().takeIf { it == "male" || it == "female" }
            n to g
        } catch (_: Exception) {
            null to null
        }
    }

    /**
     * Explains an English book page / screenshot photo using Gemini Vision.
     */
    suspend fun explainBookPhoto(
        jpegBytes: ByteArray,
        userQuestion: String,
        settings: AppSettings
    ): String {
        if (settings.aiProvider != AiProvider.GEMINI || settings.apiKey.isBlank()) {
            return "Camera Book Solver works with your Google Gemini API key. Please add your Gemini key in Settings → AI Chat API."
        }
        val b64 = android.util.Base64.encodeToString(jpegBytes, android.util.Base64.NO_WRAP)
        val isPunjabi = settings.nativeLanguage.equals("Punjabi", ignoreCase = true)
        val nativeHint = if (isPunjabi) "Punjabi (Gurmukhi ਪੰਜਾਬੀ)" else "Hindi (Devanagari हिंदी)"
        val promptText = """
            You are an expert Indian English teacher helping a ${settings.englishLevel} learner read this book/screen photo.
            Learner's question: "${userQuestion.ifBlank { "Please read and explain what is written here simply." }}"
            Give a clear, friendly explanation in Indian English plus brief meanings of hard words in $nativeHint (never Roman Hinglish).
        """.trimIndent()
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            var conn: java.net.HttpURLConnection? = null
            try {
                val model = settings.customAiModel.trim().ifBlank { "gemini-3.5-flash-lite" }
                val url = java.net.URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=${settings.apiKey.trim()}")
                conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 12000
                    readTimeout = 20000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
                val parts = org.json.JSONArray()
                    .put(org.json.JSONObject().put("text", promptText))
                    .put(org.json.JSONObject().put("inlineData", org.json.JSONObject().put("mimeType", "image/jpeg").put("data", b64)))
                val body = org.json.JSONObject().put("contents", org.json.JSONArray().put(org.json.JSONObject().put("parts", parts)))
                java.io.OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
                val code = conn.responseCode
                if (code in 200..299) {
                    val resStr = conn.inputStream.bufferedReader().readText()
                    val text = org.json.JSONObject(resStr)
                        .optJSONArray("candidates")?.optJSONObject(0)
                        ?.optJSONObject("content")?.optJSONArray("parts")?.optJSONObject(0)
                        ?.optString("text").orEmpty()
                    if (text.isNotBlank()) text.replace(Regex("[\"*#`]"), "").trim()
                    else "I could not read text from this photo clearly. Try a closer, brighter shot."
                } else {
                    "Vision error (HTTP $code). Make sure your Gemini model supports images."
                }
            } catch (e: Exception) {
                "Photo error: ${e.message ?: "Unable to analyze photo."}"
            } finally {
                try { conn?.disconnect() } catch (_: Exception) {}
            }
        }
    }

    private suspend fun callStructuredChat(
        userText: String,
        scenario: SpeakingScenario,
        settings: AppSettings,
        speakerName: String?,
        callerGender: String,
        hindiMode: Boolean,
        recentHistory: List<ChatMessage>
    ): Pair<String, GrammarFeedback>? {
        val hist = recentHistory.takeLast(10).joinToString("\n") {
            if (it.isUser) "User: ${it.text.take(150)}" else "You: ${it.text.take(150)}"
        }
        val nativeScript = if (settings.nativeLanguage.equals("Punjabi", ignoreCase = true)) "Gurmukhi Punjabi (ਪੰਜਾਬੀ)" else "Devanagari Hindi (हिंदी)"
        val prompt = """
            Role: "${scenario.role}" (${scenario.title}). ${speakerName?.let { "Caller: $it." } ?: ""} ${genderInstruction(settings.tutorGender, callerGender)} ${scriptAndLevelRule(hindiMode, settings.englishLevel)}
            STRICT CONSISTENCY RULE: Stay 100% on the exact topic the user just spoke about in Recent. NEVER jump to a random unrelated question.
            ${if (hist.isNotBlank()) "Recent conversation:\n$hist\n" else ""}User just said: "$userText"
            Strict JSON only (no markdown):
            {"reply":"direct on-topic reply with 1 natural follow-up question","corrected":"corrected Indian English sentence","tip":"brief clear tip","hinglishHint":"short $nativeScript tip (never Roman Hinglish)","score":88}
        """.trimIndent()
        val (raw, _) = callCloud(prompt, settings, fastMode = true, maxOutputTokens = 360, readTimeoutMs = 14000)
        if (raw.isNullOrBlank()) return null
        val offlineFb = OfflineBrain.analyze(userText, settings.showHinglishHints)
        return try {
            val cleaned = raw.replace("```json", "").replace("```", "").trim()
            val start = cleaned.indexOf('{')
            val end = cleaned.lastIndexOf('}')
            if (start >= 0 && end > start) {
                val obj = JSONObject(cleaned.substring(start, end + 1))
                val replyText = obj.optString("reply").trim()
                if (replyText.isNotBlank()) {
                    return Humanizer.clean(replyText, settings.humanizerEnabled) to GrammarFeedback(
                        correctedText = obj.optString("corrected", userText),
                        tip = obj.optString("tip", "Keep going."),
                        hinglishHint = if (settings.showHinglishHints) obj.optString("hinglishHint", "") else "",
                        score = obj.optInt("score", 88).coerceIn(50, 100)
                    )
                }
            }
            // Never drop a valid AI reply to a random offline canned question!
            Humanizer.clean(cleaned.replace(Regex("[\"*#`]"), ""), settings.humanizerEnabled) to offlineFb
        } catch (_: Exception) {
            Humanizer.clean(raw.replace(Regex("[\"*#`{}]"), "").trim(), settings.humanizerEnabled) to offlineFb
        }
    }

    private suspend fun callCloud(
        prompt: String,
        settings: AppSettings,
        fastMode: Boolean,
        maxOutputTokens: Int,
        readTimeoutMs: Int
    ): Pair<String?, String?> = when (settings.aiProvider) {
        AiProvider.GEMINI -> GeminiClient.generate(
            model = settings.customAiModel,
            apiKey = settings.apiKey,
            prompt = prompt,
            fastMode = fastMode,
            maxOutputTokens = maxOutputTokens,
            readTimeoutMs = readTimeoutMs
        )
        AiProvider.OPENAI, AiProvider.GROQ, AiProvider.OPENROUTER, AiProvider.CUSTOM ->
            OpenAiCompatClient.generate(
                provider = settings.aiProvider,
                apiKey = settings.apiKey,
                customUrl = settings.customAiUrl,
                model = settings.customAiModel,
                prompt = prompt,
                maxOutputTokens = maxOutputTokens,
                readTimeoutMs = readTimeoutMs
            )
        AiProvider.OFFLINE -> null to null
    }
}

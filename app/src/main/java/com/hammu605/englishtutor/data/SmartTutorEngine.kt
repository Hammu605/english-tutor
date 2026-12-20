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

    fun instantReaction(userText: String, hindiMode: Boolean): String {
        val lower = userText.lowercase()
        val pool = if (hindiMode) {
            when {
                lower.contains("?") -> listOf("Haan, dekho!", "Achha sawal hai!", "Suno!")
                lower.contains("tired") || lower.contains("thak") || lower.contains("busy") -> listOf("Ohho!", "Arre!", "Samajh sakta hoon!")
                lower.contains("happy") || lower.contains("good") || lower.contains("great") -> listOf("Wah!", "Kya baat hai!", "Bahut badhiya!")
                else -> listOf("Achha!", "Haan!", "Sahi hai!", "Oh, achha!")
            }
        } else {
            when {
                lower.contains("?") -> listOf("Good question!", "Oh, let's see!", "Hmm, well—")
                lower.contains("tired") || lower.contains("busy") || lower.contains("bad") || lower.contains("hard") -> listOf("Oh man!", "Ah, I get that.", "Yeah, fair enough.")
                lower.contains("happy") || lower.contains("great") || lower.contains("awesome") || lower.contains("won") -> listOf("Oh nice!", "Love that!", "No way, awesome!")
                else -> listOf("Gotcha!", "Oh really?", "Right!", "Makes sense!", "Interesting!")
            }
        }
        return pool[kotlin.random.Random.nextInt(pool.size)]
    }

    fun wantsLongReply(userText: String): Boolean {
        val lower = userText.lowercase()
        return listOf(
            "detail", "explain more", "tell me more", "elaborate", "longer", "long reply",
            "story", "paragraph", "lamba", "vistar", "poora batao", "pura batao", "samjhao"
        ).any { lower.contains(it) }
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
            if (hindiMode) "$base Waise yeh nayi aawaz kiski hai?"
            else "$base By the way, I heard a new voice—who am I speaking with?"
        } else base
        return finalReply to offlineFb
    }

    /**
     * Generates the second chunk of a longer reply in the background while chunk 1 is being spoken,
     * keeping perceived latency near zero even for detailed explanations or stories.
     */
    suspend fun generateChunkedContinuation(
        userText: String,
        firstChunk: String,
        scenario: SpeakingScenario,
        settings: AppSettings
    ): String? {
        if (settings.aiProvider == AiProvider.OFFLINE || settings.apiKey.isBlank()) return null
        val hindiMode = settings.micLanguage.startsWith("hi", ignoreCase = true)
        val langRule = if (hindiMode) "Continue in natural Hindi/Hinglish + English." else "Continue in natural English."
        val prompt = """
            You are a close friend on a voice call (${scenario.title}).
            User asked: "$userText"
            You already started saying: "$firstChunk"
            $langRule Add 3–4 more helpful, engaging sentences continuing seamlessly (no greeting, no repeating "$firstChunk"), and end with a friendly question.
            ${if (settings.humanizerEnabled) Humanizer.PROMPT_GUIDE else ""}
        """.trimIndent()
        val (raw, _) = callCloud(prompt, settings, fastMode = true, maxOutputTokens = 160, readTimeoutMs = 12000)
        return raw
            ?.replace(Regex("[\"*#`]"), "")
            ?.trim()
            ?.let { Humanizer.clean(it, settings.humanizerEnabled) }
            ?.takeIf { it.length > 15 }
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
            "Your own voice is FEMALE: in Hindi/Hinglish ALWAYS use feminine self verbs ('kar rahi hoon', 'samajh gayi', 'sun rahi hoon')."
        } else {
            "Your own voice is MALE: in Hindi/Hinglish ALWAYS use masculine self verbs ('kar raha hoon', 'samajh gaya', 'sun raha hoon')."
        }
        val user = if (callerGender.equals("female", ignoreCase = true)) {
            "The caller is FEMALE ('kaisi ho', 'kar rahi ho')."
        } else {
            "The caller is MALE ('kaise ho', 'kar rahe ho')."
        }
        return "$self $user"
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
        val langRule = if (hindiMode) "Respond naturally in Hindi/Hinglish mixed with simple English coaching." else "Respond in warm, natural spoken English."
        val unknownRule = if (askForUnknownName) " Also casually ask who is speaking because this sounds like a new voice." else ""
        val prompt = buildString {
            append("You are a close friend & English practice partner (${scenario.role} in ${scenario.title}) on a live call. ")
            if (!speakerName.isNullOrBlank()) append("Caller: $speakerName. ")
            append("${genderInstruction(settings.tutorGender, callerGender)} ")
            append("$langRule Give a natural answer/comment + 1 engaging follow-up question (18-28 words max). Do NOT start with a generic filler reaction like 'Oh nice!' or 'Gotcha!'. ")
            append("Never repeat a question or phrase you already used in Recent.$unknownRule No markdown, JSON, or lists. ")
            if (settings.humanizerEnabled) append(Humanizer.PROMPT_GUIDE)
            if (rollingSummary.isNotBlank()) append("\nMemory: $rollingSummary")
            if (hist.isNotBlank()) append("\nRecent:\n$hist")
            append("\nUser: $userText\nYou:")
        }
        val (raw, _) = callCloud(prompt, settings, fastMode = true, maxOutputTokens = 88, readTimeoutMs = 10000)
        val clean = raw
            ?.replace(Regex("[\"*#`]"), "")
            ?.lineSequence()
            ?.map { it.trim() }
            ?.firstOrNull { it.isNotBlank() }
            ?.removePrefix("You:")
            ?.trim()
            ?.let { Humanizer.clean(it, settings.humanizerEnabled) }
            ?.take(260)
        return if (!clean.isNullOrBlank()) clean to offlineFb else null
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
        val hist = recentHistory.takeLast(8).joinToString("\n") {
            if (it.isUser) "User: ${it.text.take(120)}" else "You: ${it.text.take(120)}"
        }
        val langRule = if (hindiMode) "Reply in simple Hindi/Hinglish + English coaching." else "Reply in natural English like a supportive friend."
        val prompt = """
            Role: "${scenario.role}" (${scenario.title}). ${speakerName?.let { "Caller: $it." } ?: ""} ${genderInstruction(settings.tutorGender, callerGender)} $langRule
            React naturally and end with an engaging follow-up question. Never repeat earlier questions.
            ${if (hist.isNotBlank()) "Recent:\n$hist\n" else ""}User said: "$userText"
            Strict JSON only:
            {"reply":"1-2 short natural sentences with a follow-up question","corrected":"corrected sentence","tip":"brief tip","hinglishHint":"short Hinglish tip","score":88}
        """.trimIndent()
        val (raw, _) = callCloud(prompt, settings, fastMode = true, maxOutputTokens = 220, readTimeoutMs = 12000)
        if (raw.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(raw.substringAfter("{").substringBeforeLast("}").let { "{$it}" })
            Humanizer.clean(obj.getString("reply"), settings.humanizerEnabled) to GrammarFeedback(
                correctedText = obj.optString("corrected", userText),
                tip = obj.optString("tip", "Keep going."),
                hinglishHint = if (settings.showHinglishHints) obj.optString("hinglishHint", "") else "",
                score = obj.optInt("score", 88).coerceIn(50, 100)
            )
        } catch (_: Exception) {
            null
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

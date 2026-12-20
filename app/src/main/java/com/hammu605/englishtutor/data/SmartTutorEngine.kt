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
        fastCallMode: Boolean = false,
        recentHistory: List<ChatMessage> = emptyList()
    ): Pair<String, GrammarFeedback> {
        val hindiMode = settings.micLanguage.startsWith("hi", ignoreCase = true)
        val offlineFb = OfflineBrain.analyze(userText, settings.showHinglishHints)

        if (settings.aiProvider != AiProvider.OFFLINE && settings.apiKey.isNotBlank()) {
            val cloud = if (fastCallMode) {
                callFastCall(userText, scenario, settings, speakerName, hindiMode, recentHistory, offlineFb)
            } else {
                callStructuredChat(userText, scenario, settings, speakerName, hindiMode)
            }
            if (cloud != null) return cloud
        }
        return OfflineBrain.reply(userText, scenario, speakerName, hindiMode) to offlineFb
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

    private suspend fun callFastCall(
        userText: String,
        scenario: SpeakingScenario,
        settings: AppSettings,
        speakerName: String?,
        hindiMode: Boolean,
        recentHistory: List<ChatMessage>,
        offlineFb: GrammarFeedback
    ): Pair<String, GrammarFeedback>? {
        val hist = recentHistory.takeLast(4).joinToString("\n") {
            if (it.isUser) "User: ${it.text.take(120)}" else "You: ${it.text.take(120)}"
        }
        val langRule = if (hindiMode) "Respond naturally in Hindi/Hinglish mixed with simple English coaching." else "Respond in natural English."
        val prompt = buildString {
            append("Role: \"${scenario.role}\" (${scenario.title}) on a live voice call. ")
            if (!speakerName.isNullOrBlank()) append("Caller: $speakerName. ")
            append("$langRule Reply in 1 short spoken sentence (max 20 words). No markdown, JSON, or lists. ")
            if (settings.humanizerEnabled) append(Humanizer.PROMPT_GUIDE)
            if (hist.isNotBlank()) append("\nRecent:\n$hist")
            append("\nUser: $userText\nYou:")
        }
        val (raw, _) = callCloud(prompt, settings, fastMode = true, maxOutputTokens = 68, readTimeoutMs = 10000)
        val clean = raw
            ?.replace(Regex("[\"*#`]"), "")
            ?.lineSequence()
            ?.map { it.trim() }
            ?.firstOrNull { it.isNotBlank() }
            ?.removePrefix("You:")
            ?.trim()
            ?.let { Humanizer.clean(it, settings.humanizerEnabled) }
            ?.take(220)
        return if (!clean.isNullOrBlank()) clean to offlineFb else null
    }

    private suspend fun callStructuredChat(
        userText: String,
        scenario: SpeakingScenario,
        settings: AppSettings,
        speakerName: String?,
        hindiMode: Boolean
    ): Pair<String, GrammarFeedback>? {
        val langRule = if (hindiMode) "Reply in simple Hindi/Hinglish + English coaching." else "Reply in natural English."
        val prompt = """
            Role: "${scenario.role}" (${scenario.title}). ${speakerName?.let { "Caller: $it." } ?: ""} $langRule
            User said: "$userText"
            Strict JSON only:
            {"reply":"1-2 short natural sentences","corrected":"corrected sentence","tip":"brief tip","hinglishHint":"short Hinglish tip","score":88}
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

package com.hammu605.englishtutor.data.ai

import com.hammu605.englishtutor.data.AiProvider
import com.hammu605.englishtutor.data.AppSettings
import com.hammu605.englishtutor.data.SpellingWord
import org.json.JSONArray

/**
 * Generates fresh batches of tricky English spelling words using the user's configured
 * AI provider (Gemini / OpenAI / Groq / OpenRouter / Custom), avoiding already-known words.
 */
object SpellingWordGenerator {

    suspend fun generateBatch(
        settings: AppSettings,
        existingWords: Set<String>,
        topic: String = "daily spoken English",
        count: Int = 10
    ): Result<List<SpellingWord>> {
        if (settings.aiProvider == AiProvider.OFFLINE || settings.apiKey.isBlank()) {
            return Result.failure(
                IllegalStateException("Add a Gemini/OpenAI/Groq API key in Settings → AI Chat API to generate unlimited words.")
            )
        }
        val avoid = existingWords.take(40).joinToString(", ")
        val prompt = """
            Generate $count useful, commonly misspelled English words for an Indian learner focusing on "$topic".
            Avoid these words: $avoid.
            Return ONLY a valid JSON array with no markdown or extra text:
            [{"word":"definitely","hindi":"निश्चित रूप से","hint":"Ends with -itely","example":"I will definitely call you."}]
        """.trimIndent()

        val (raw, err) = when (settings.aiProvider) {
            AiProvider.GEMINI -> GeminiClient.generate(
                model = settings.customAiModel,
                apiKey = settings.apiKey,
                prompt = prompt,
                fastMode = true,
                maxOutputTokens = 700,
                readTimeoutMs = 18000
            )
            else -> OpenAiCompatClient.generate(
                provider = settings.aiProvider,
                apiKey = settings.apiKey,
                customUrl = settings.customAiUrl,
                model = settings.customAiModel,
                prompt = prompt,
                maxOutputTokens = 700,
                readTimeoutMs = 18000
            )
        }
        if (raw.isNullOrBlank()) {
            return Result.failure(Exception(err ?: "Could not generate words."))
        }
        return try {
            val start = raw.indexOf('[')
            val end = raw.lastIndexOf(']')
            if (start < 0 || end <= start) {
                return Result.failure(Exception("AI returned unexpected format. Try again."))
            }
            val arr = JSONArray(raw.substring(start, end + 1))
            val out = mutableListOf<SpellingWord>()
            val existingLower = existingWords.map { it.lowercase() }.toSet()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val w = obj.optString("word").trim().lowercase()
                if (w.length < 3 || w in existingLower || out.any { it.word.equals(w, ignoreCase = true) }) continue
                out.add(
                    SpellingWord(
                        word = w,
                        hindi = obj.optString("hindi", "").trim(),
                        hint = obj.optString("hint", "").trim(),
                        example = obj.optString("example", "").trim()
                    )
                )
            }
            if (out.isEmpty()) Result.failure(Exception("No new words returned. Try another topic."))
            else Result.success(out)
        } catch (e: Exception) {
            Result.failure(Exception("Parse error: ${e.message}"))
        }
    }
}

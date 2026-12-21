package com.hammu605.englishtutor.data.ai

import com.hammu605.englishtutor.data.AiProvider
import com.hammu605.englishtutor.data.AppSettings
import com.hammu605.englishtutor.data.QuizQuestion
import org.json.JSONArray

/**
 * Generates endless 10-question English practice tests via the user's configured AI provider,
 * with a clean offline fallback bank when no API key is configured.
 */
object AiQuizGenerator {

    val TOPICS = listOf(
        "Tenses & Verbs",
        "Prepositions",
        "Articles (a/an/the)",
        "Common Mistakes",
        "Active & Passive",
        "Vocabulary",
        "Idioms & Phrases",
        "Daily Conversation",
        "Job Interview English"
    )

    suspend fun generateTenQuestionQuiz(
        topic: String,
        settings: AppSettings
    ): Result<List<QuizQuestion>> {
        if (settings.aiProvider != AiProvider.OFFLINE && settings.apiKey.isNotBlank()) {
            val isPunjabi = settings.nativeLanguage.equals("Punjabi", ignoreCase = true)
            val expLang = if (isPunjabi) "Include a very short Punjabi (Gurmukhi ਪੰਜਾਬੀ) hint in parentheses." else "Include a very short Hindi (Devanagari हिंदी) hint in parentheses."
            val prompt = """
                Create exactly 10 unique multiple-choice English quiz questions on the topic: "$topic".
                Target learner level: ${settings.englishLevel} (Indian English).
                For every question provide 4 options, the exact 0-based correctIndex, and a crisp 1-line explanation. $expLang
                Return ONLY a valid JSON array of 10 objects:
                [{"question":"...","options":["...","...","...","..."],"correctIndex":0,"explanation":"..."}]
            """.trimIndent()
            val (raw, err) = when (settings.aiProvider) {
                AiProvider.GEMINI -> GeminiClient.generate(
                    model = settings.customAiModel,
                    apiKey = settings.apiKey,
                    prompt = prompt,
                    fastMode = true,
                    maxOutputTokens = 1400,
                    readTimeoutMs = 20000
                )
                else -> OpenAiCompatClient.generate(
                    provider = settings.aiProvider,
                    apiKey = settings.apiKey,
                    customUrl = settings.customAiUrl,
                    model = settings.customAiModel,
                    prompt = prompt,
                    maxOutputTokens = 1400,
                    readTimeoutMs = 20000
                )
            }
            if (!raw.isNullOrBlank()) {
                val parsed = parseQuestions(raw)
                if (parsed.size >= 5) return Result.success(parsed.take(10))
            }
            if (err != null && settings.aiProvider != AiProvider.OFFLINE) {
                // Fall back to built-in 10-Q test so user is never blocked
                return Result.success(offlineTenQuestions(topic))
            }
        }
        return Result.success(offlineTenQuestions(topic))
    }

    private fun parseQuestions(raw: String): List<QuizQuestion> {
        return try {
            val start = raw.indexOf('[')
            val end = raw.lastIndexOf(']')
            if (start < 0 || end <= start) return emptyList()
            val arr = JSONArray(raw.substring(start, end + 1))
            val out = mutableListOf<QuizQuestion>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val q = o.optString("question").trim()
                val optsArr = o.optJSONArray("options") ?: continue
                val opts = List(optsArr.length()) { idx -> optsArr.optString(idx).trim() }.filter { it.isNotBlank() }
                val ci = o.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0))
                val exp = o.optString("explanation", "Review this rule and retry.").trim()
                if (q.isNotBlank() && opts.size >= 3) {
                    out.add(QuizQuestion(q, opts.take(4), ci, exp))
                }
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun offlineTenQuestions(topic: String): List<QuizQuestion> = listOf(
        QuizQuestion("Choose the correct sentence:", listOf("I didn't went there.", "I didn't go there.", "I didn't gone there.", "I not go there."), 1, "Always use base verb (go) after 'didn't'. ('didn't' के बाद verb की 1st form आती है।)"),
        QuizQuestion("She has been living in Delhi ___ 2021.", listOf("for", "since", "from", "by"), 1, "Use 'since' for a specific starting year/point in time."),
        QuizQuestion("I am good ___ spoken English.", listOf("in", "at", "on", "with"), 1, "Use 'good at' for skills and subjects."),
        QuizQuestion("Pick the natural Indian English introduction:", listOf("Myself Harman.", "I am Harman.", "Me Harman.", "Myself is Harman."), 1, "Always introduce yourself with 'I am...' instead of 'Myself...'."),
        QuizQuestion("Please ___ the light before leaving.", listOf("close", "turn off", "stop", "shut"), 1, "Use 'turn on / turn off' for electrical lights and fans."),
        QuizQuestion("They ___ playing cricket right now.", listOf("is", "are", "was", "be"), 1, "Plural subject 'They' takes 'are'."),
        QuizQuestion("Choose the correct spelling:", listOf("Recieve", "Receive", "Receve", "Recive"), 1, "Rule: 'I before E except after C' → receive."),
        QuizQuestion("We need to ___ this issue tomorrow.", listOf("discuss about", "discuss", "discussing about", "discussed about"), 1, "'Discuss' never needs 'about' right after it."),
        QuizQuestion("He is ___ honest officer.", listOf("a", "an", "the", "no article"), 1, "'Honest' starts with a vowel sound (/o/), so use 'an'."),
        QuizQuestion("Which sentence is polite and formal?", listOf("Send me file.", "Give file now.", "Could you please share the file?", "I want file fast."), 2, "Use 'Could you please...' for polite requests.")
    ).shuffled()
}

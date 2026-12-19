package com.hammu605.englishtutor.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object SmartTutorEngine {

    private val commonFixes = listOf(
        Regex("\\bi didn't went\\b", RegexOption.IGNORE_CASE) to Triple("I didn't go", "Use base verb after 'didn't'.", "'didn't' ke baad hamesha verb ki 1st form aati hai."),
        Regex("\\bi didn't understood\\b", RegexOption.IGNORE_CASE) to Triple("I didn't understand", "Use base verb after 'didn't'.", "'didn't understood' galat hai, 'didn't understand' bolo."),
        Regex("\\brevert back\\b", RegexOption.IGNORE_CASE) to Triple("reply", "'Revert' already means reply—avoid 'back'.", "'revert back' ki jagah seedha 'reply' use karo."),
        Regex("\\breturn back\\b", RegexOption.IGNORE_CASE) to Triple("return", "'Return' already means go back.", "'return back' redundant hai."),
        Regex("\\bcousin brother\\b", RegexOption.IGNORE_CASE) to Triple("cousin", "In global English, just say 'cousin'.", "Sirf 'cousin' bolna natural hota hai."),
        Regex("\\bcousin sister\\b", RegexOption.IGNORE_CASE) to Triple("cousin", "In global English, just say 'cousin'.", "Sirf 'cousin' bolna natural hota hai."),
        Regex("\\bmore better\\b", RegexOption.IGNORE_CASE) to Triple("better", "'Better' is already comparative.", "Double comparative avoid karo—sirf 'better'."),
        Regex("\\bmyself ([a-zA-Z]+)\\b", RegexOption.IGNORE_CASE) to Triple("I am $1", "Introduce yourself with 'I am...' or 'My name is...'.", "'Myself Rohan' ki jagah 'I am Rohan' bolo."),
        Regex("\\bgood in ([a-zA-Z]+)", RegexOption.IGNORE_CASE) to Triple("good at $1", "Use 'good at' for skills and activities.", "Skills ke liye 'good in' nahi 'good at' lagta hai."),
        Regex("\\bi am agree\\b", RegexOption.IGNORE_CASE) to Triple("I agree", "'Agree' is a verb—no 'am' needed.", "'I am agree' galat hai, seedha 'I agree' bolo."),
        Regex("\\bdiscuss about\\b", RegexOption.IGNORE_CASE) to Triple("discuss", "'Discuss' doesn't need 'about'.", "'discuss about' ki jagah sirf 'discuss' use karo.")
    )

    private val hinglishDictionary = listOf(
        "mujhe" to "I",
        "mera" to "my",
        "meri" to "my",
        "main" to "I",
        "aaj" to "today",
        "kal" to "tomorrow",
        "bahut" to "very",
        "accha" to "good",
        "achha" to "good",
        "theek" to "okay",
        "thik" to "okay",
        "nahi" to "not",
        "nahin" to "not",
        "chahiye" to "need",
        "kya" to "what",
        "kaise" to "how",
        "kab" to "when",
        "kahan" to "where",
        "kyun" to "why",
        "hai" to "is",
        "hoon" to "am",
        "hun" to "am",
        "karna" to "to do",
        "karo" to "do",
        "bolo" to "speak",
        "batao" to "tell me",
        "shukriya" to "thank you",
        "dhanyawad" to "thank you",
        "dost" to "friend",
        "kaam" to "work",
        "samay" to "time",
        "paani" to "water",
        "khana" to "food",
        "madad" to "help",
        "samajh" to "understand"
    )

    fun analyzeOffline(text: String, showHinglish: Boolean): GrammarFeedback {
        var corrected = text.trim()
        val tips = mutableListOf<String>()
        val hints = mutableListOf<String>()
        var score = 96

        for ((regex, fix) in commonFixes) {
            if (regex.containsMatchIn(corrected)) {
                corrected = regex.replace(corrected, fix.first)
                tips.add(fix.second)
                if (showHinglish) hints.add(fix.third)
                score -= 12
            }
        }

        if (corrected.isNotEmpty() && corrected.first().isLowerCase()) {
            corrected = corrected.replaceFirstChar { it.uppercaseChar() }
            if (tips.isEmpty()) tips.add("Start sentences with a capital letter.")
            score -= 3
        }
        if (corrected.isNotEmpty() && !corrected.last().toString().matches(Regex("[.?!]"))) {
            corrected += "."
        }
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.size in 1..2 && tips.isEmpty()) {
            tips.add("Try expanding your reply into a full sentence to boost fluency!")
            if (showHinglish) hints.add("Thoda lamba full sentence bolne ki koshish karo.")
            score = 84
        } else if (tips.isEmpty()) {
            tips.add("Great clarity and natural phrasing! Keep practicing.")
            if (showHinglish) hints.add("Bahut badhiya sentence! Flow natural lag raha hai.")
        }

        return GrammarFeedback(
            correctedText = corrected,
            tip = tips.joinToString(" "),
            hinglishHint = hints.joinToString(" "),
            score = score.coerceIn(55, 100)
        )
    }

    suspend fun generateReply(
        userText: String,
        scenario: SpeakingScenario,
        turnIndex: Int,
        settings: AppSettings
    ): Pair<String, GrammarFeedback> {
        val offlineFeedback = analyzeOffline(userText, settings.showHinglishHints)

        if (settings.aiProvider != AiProvider.OFFLINE && settings.apiKey.isNotBlank()) {
            val cloud = callCloudTutor(userText, scenario, settings)
            if (cloud != null) return cloud
        }

        val reply = when {
            userText.lowercase().contains("hello") || userText.lowercase().contains("hi ") || userText.lowercase() == "hi" ->
                "Hi there! Great to hear from you. ${scenario.tutorTurns.first()}"
            userText.lowercase().contains("thank") ->
                "You're very welcome! ${scenario.tutorTurns.getOrElse(turnIndex % scenario.tutorTurns.size) { "What would you like to talk about next?" }}"
            else ->
                scenario.tutorTurns.getOrElse(turnIndex % scenario.tutorTurns.size) {
                    "That's a great answer! Could you tell me a little more about that?"
                }
        }
        return reply to offlineFeedback
    }

    suspend fun rewriteTone(
        input: String,
        mode: ToneMode,
        settings: AppSettings
    ): String {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return ""

        if (settings.aiProvider != AiProvider.OFFLINE && settings.apiKey.isNotBlank()) {
            val prompt = when (mode) {
                ToneMode.CASUAL -> "Rewrite this message in natural casual English. Return only the rewritten text:\n$trimmed"
                ToneMode.FORMAL -> "Rewrite this message in polite formal professional English. Return only the rewritten text:\n$trimmed"
                ToneMode.SEMI_FORMAL -> "Rewrite this message in clear semi-formal friendly-professional English. Return only the rewritten text:\n$trimmed"
                ToneMode.TRANSLATE -> "Translate this Hindi/Hinglish or rough text into natural fluent English. Return only the English text:\n$trimmed"
            }
            val result = callRawCloudPrompt(prompt, settings)
            if (!result.isNullOrBlank()) return result.trim()
        }

        return rewriteOffline(trimmed, mode)
    }

    private fun rewriteOffline(text: String, mode: ToneMode): String {
        val cleaned = analyzeOffline(text, false).correctedText.removeSuffix(".")
        return when (mode) {
            ToneMode.CASUAL -> {
                cleaned
                    .replace(Regex("(?i)could you please"), "can you")
                    .replace(Regex("(?i)i would like to"), "I'd love to")
                    .replace(Regex("(?i)therefore"), "so")
                    .replace(Regex("(?i)assist"), "help")
                    .let { "Hey! $it :)" }
            }
            ToneMode.FORMAL -> {
                cleaned
                    .replace(Regex("(?i)^hey[,!\\s]*"), "")
                    .replace(Regex("(?i)^hi[,!\\s]*"), "")
                    .replace(Regex("(?i)can you"), "Could you please")
                    .replace(Regex("(?i)i want"), "I would like")
                    .replace(Regex("(?i)asap"), "at your earliest convenience")
                    .replace(Regex("(?i)pls"), "please")
                    .replace(Regex("(?i)thanks"), "Thank you")
                    .replaceFirstChar { it.uppercaseChar() }
                    .let { "Hello, $it. Thank you for your time and assistance." }
            }
            ToneMode.SEMI_FORMAL -> {
                cleaned
                    .replace(Regex("(?i)asap"), "soon")
                    .replace(Regex("(?i)pls"), "please")
                    .replace(Regex("(?i)can you"), "Could you")
                    .replaceFirstChar { it.uppercaseChar() }
                    .let { "Hi, $it. Thanks!" }
            }
            ToneMode.TRANSLATE -> {
                val lower = text.lowercase()
                when {
                    lower.contains("mujhe english seekhni hai") || lower.contains("mujhe english sikhni hai") ->
                        "I want to learn English."
                    lower.contains("aaj mera din") ->
                        "My day went really well today."
                    lower.contains("kya haal hai") || lower.contains("kaise ho") ->
                        "How are you doing?"
                    lower.contains("kal milte hain") ->
                        "See you tomorrow!"
                    lower.contains("mujhe samajh nahi aaya") ->
                        "I didn't understand that. Could you please explain again?"
                    lower.contains("kya aap meri madad kar sakte ho") ->
                        "Could you please help me?"
                    else -> {
                        var translated = text
                        for ((hi, en) in hinglishDictionary) {
                            translated = Regex("\\b$hi\\b", RegexOption.IGNORE_CASE).replace(translated, en)
                        }
                        translated.replaceFirstChar { it.uppercaseChar() } +
                            if (translated.lastOrNull() in listOf('.', '?', '!')) "" else "."
                    }
                }
            }
        }
    }

    private suspend fun callCloudTutor(
        userText: String,
        scenario: SpeakingScenario,
        settings: AppSettings
    ): Pair<String, GrammarFeedback>? {
        val prompt = """
            You are an encouraging spoken English tutor in the role of "${scenario.role}" (${scenario.title}).
            The student said: "$userText"
            Respond in strict JSON with these keys only:
            {"reply":"short natural conversational reply (1-2 sentences)","corrected":"corrected version of student sentence","tip":"brief English grammar/fluency tip","hinglishHint":"short encouraging hint in Hinglish","score":85}
        """.trimIndent()
        val raw = callRawCloudPrompt(prompt, settings) ?: return null
        return try {
            val jsonStr = raw.substringAfter("{").substringBeforeLast("}").let { "{$it}" }
            val obj = JSONObject(jsonStr)
            obj.getString("reply") to GrammarFeedback(
                correctedText = obj.optString("corrected", userText),
                tip = obj.optString("tip", "Keep practicing!"),
                hinglishHint = if (settings.showHinglishHints) obj.optString("hinglishHint", "") else "",
                score = obj.optInt("score", 88).coerceIn(50, 100)
            )
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun callRawCloudPrompt(prompt: String, settings: AppSettings): String? =
        withContext(Dispatchers.IO) {
            try {
                when (settings.aiProvider) {
                    AiProvider.GEMINI -> {
                        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=${settings.apiKey.trim()}")
                        val conn = (url.openConnection() as HttpURLConnection).apply {
                            requestMethod = "POST"
                            connectTimeout = 10000
                            readTimeout = 15000
                            doOutput = true
                            setRequestProperty("Content-Type", "application/json")
                        }
                        val body = JSONObject().put(
                            "contents",
                            JSONArray().put(
                                JSONObject().put(
                                    "parts",
                                    JSONArray().put(JSONObject().put("text", prompt))
                                )
                            )
                        )
                        OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
                        if (conn.responseCode in 200..299) {
                            val resp = BufferedReader(InputStreamReader(conn.inputStream)).readText()
                            val json = JSONObject(resp)
                            json.getJSONArray("candidates")
                                .getJSONObject(0)
                                .getJSONObject("content")
                                .getJSONArray("parts")
                                .getJSONObject(0)
                                .getString("text")
                        } else null
                    }
                    AiProvider.OPENAI -> {
                        val url = URL("https://api.openai.com/v1/chat/completions")
                        val conn = (url.openConnection() as HttpURLConnection).apply {
                            requestMethod = "POST"
                            connectTimeout = 10000
                            readTimeout = 15000
                            doOutput = true
                            setRequestProperty("Content-Type", "application/json")
                            setRequestProperty("Authorization", "Bearer ${settings.apiKey.trim()}")
                        }
                        val body = JSONObject()
                            .put("model", "gpt-4o-mini")
                            .put(
                                "messages",
                                JSONArray().put(
                                    JSONObject().put("role", "user").put("content", prompt)
                                )
                            )
                        OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
                        if (conn.responseCode in 200..299) {
                            val resp = BufferedReader(InputStreamReader(conn.inputStream)).readText()
                            val json = JSONObject(resp)
                            json.getJSONArray("choices")
                                .getJSONObject(0)
                                .getJSONObject("message")
                                .getString("content")
                        } else null
                    }
                    AiProvider.OFFLINE -> null
                }
            } catch (_: Exception) {
                null
            }
        }
}

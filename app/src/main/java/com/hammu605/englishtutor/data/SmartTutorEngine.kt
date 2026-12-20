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
        Regex("\\bi didn't saw\\b", RegexOption.IGNORE_CASE) to Triple("I didn't see", "Use base verb 'see' after 'didn't'.", "'didn't' ke baad 'see' use karo."),
        Regex("\\bi didn't knew\\b", RegexOption.IGNORE_CASE) to Triple("I didn't know", "Use base verb 'know' after 'didn't'.", "'didn't' ke baad 'know' lagta hai."),
        Regex("\\bi didn't ate\\b", RegexOption.IGNORE_CASE) to Triple("I didn't eat", "Use base verb 'eat' after 'didn't'.", "'didn't' ke baad 'eat' bolo."),
        Regex("\\bdid you went\\b", RegexOption.IGNORE_CASE) to Triple("did you go", "Use base verb after 'did'.", "'did' ke baad 1st form ('go') aati hai."),
        Regex("\\brevert back\\b", RegexOption.IGNORE_CASE) to Triple("reply", "'Revert' already means reply—avoid 'back'.", "'revert back' ki jagah seedha 'reply' use karo."),
        Regex("\\breturn back\\b", RegexOption.IGNORE_CASE) to Triple("return", "'Return' already means go back.", "'return back' redundant hai."),
        Regex("\\brepeat again\\b", RegexOption.IGNORE_CASE) to Triple("repeat", "'Repeat' already means say again.", "Sirf 'repeat' bolna kaafi hai."),
        Regex("\\bcousin brother\\b", RegexOption.IGNORE_CASE) to Triple("cousin", "In global English, just say 'cousin'.", "Sirf 'cousin' bolna natural hota hai."),
        Regex("\\bcousin sister\\b", RegexOption.IGNORE_CASE) to Triple("cousin", "In global English, just say 'cousin'.", "Sirf 'cousin' bolna natural hota hai."),
        Regex("\\breal brother\\b", RegexOption.IGNORE_CASE) to Triple("brother", "Just say 'brother' (or 'biological brother').", "Sirf 'brother' bolna natural hota hai."),
        Regex("\\bmore better\\b", RegexOption.IGNORE_CASE) to Triple("better", "'Better' is already comparative.", "Double comparative avoid karo—sirf 'better'."),
        Regex("\\bmost best\\b", RegexOption.IGNORE_CASE) to Triple("best", "'Best' is already superlative.", "Sirf 'best' bolo."),
        Regex("\\bmyself ([a-zA-Z]+)\\b", RegexOption.IGNORE_CASE) to Triple("I am $1", "Introduce yourself with 'I am...' or 'My name is...'.", "'Myself Rohan' ki jagah 'I am Rohan' bolo."),
        Regex("\\bgood in ([a-zA-Z]+)", RegexOption.IGNORE_CASE) to Triple("good at $1", "Use 'good at' for skills and activities.", "Skills ke liye 'good in' nahi 'good at' lagta hai."),
        Regex("\\bi am agree\\b", RegexOption.IGNORE_CASE) to Triple("I agree", "'Agree' is a verb—no 'am' needed.", "'I am agree' galat hai, seedha 'I agree' bolo."),
        Regex("\\bi am belong\\b", RegexOption.IGNORE_CASE) to Triple("I belong", "Use simple present 'I belong' (no 'am').", "'I am belong' ki jagah 'I belong' bolo."),
        Regex("\\bi am having ([a-zA-Z]+)\\b", RegexOption.IGNORE_CASE) to Triple("I have $1", "For possession/family, use 'I have'.", "Possession ke liye 'I have' use hota hai."),
        Regex("\\bdiscuss about\\b", RegexOption.IGNORE_CASE) to Triple("discuss", "'Discuss' doesn't need 'about'.", "'discuss about' ki jagah sirf 'discuss' use karo."),
        Regex("\\border for\\b", RegexOption.IGNORE_CASE) to Triple("order", "'Order' doesn't need 'for'.", "Seedha 'order food' bolo, 'for' mat lagao."),
        Regex("\\bmarried with\\b", RegexOption.IGNORE_CASE) to Triple("married to", "Use 'married to', not 'married with'.", "Hamesha 'married to' use karo."),
        Regex("\\bcope up with\\b", RegexOption.IGNORE_CASE) to Triple("cope with", "Say 'cope with' (no 'up').", "'cope up with' galat hai, 'cope with' bolo."),
        Regex("\\bdo the needful\\b", RegexOption.IGNORE_CASE) to Triple("please take care of this", "Replace outdated phrase with clear modern English.", "Modern English me 'please take care of this' bolo."),
        Regex("\\bprepone\\b", RegexOption.IGNORE_CASE) to Triple("move earlier", "Globally, say 'move earlier' or 'bring forward'.", "Global English me 'move earlier' zyada clear hai."),
        Regex("\\bpass out from\\b", RegexOption.IGNORE_CASE) to Triple("graduated from", "'Pass out' means faint in global English—use 'graduated'.", "College khatam karne ko 'graduated from' kehte hain."),
        Regex("\\bopen the light\\b", RegexOption.IGNORE_CASE) to Triple("turn on the light", "Use 'turn on/off' for lights and devices.", "Lights/fan ke liye 'turn on' ya 'switch on' bolo."),
        Regex("\\bclose the light\\b", RegexOption.IGNORE_CASE) to Triple("turn off the light", "Use 'turn off' for lights and devices.", "Lights band karne ke liye 'turn off' bolo."),
        Regex("\\byesterday I go\\b", RegexOption.IGNORE_CASE) to Triple("Yesterday I went", "Use past tense 'went' with 'yesterday'.", "'Yesterday' ke saath past tense 'went' lagta hai."),
        Regex("\\bshe go to\\b", RegexOption.IGNORE_CASE) to Triple("she goes to", "Add -s/-es for he/she/it in present tense.", "'he/she/it' ke saath verb me 's/es' lagta hai."),
        Regex("\\bhe don't\\b", RegexOption.IGNORE_CASE) to Triple("he doesn't", "Use 'doesn't' with he/she/it.", "'he/she/it' ke saath 'doesn't' aata hai."),
        Regex("\\bshe don't\\b", RegexOption.IGNORE_CASE) to Triple("she doesn't", "Use 'doesn't' with he/she/it.", "'he/she/it' ke saath 'doesn't' aata hai."),
        Regex("\\bpeople is\\b", RegexOption.IGNORE_CASE) to Triple("people are", "'People' is plural—use 'are'.", "'People' plural hota hai, isliye 'are' lagta hai."),
        Regex("\\binformations\\b", RegexOption.IGNORE_CASE) to Triple("information", "'Information' is uncountable (never plural).", "'Information' me kabhi 's' nahi lagta.")
    )

    private val fullPhraseTranslations = listOf(
        "mujhe english seekhni hai" to "I want to learn English.",
        "mujhe english sikhni hai" to "I want to learn English.",
        "mujhe kal office se chutti chahiye" to "I need a day off from the office tomorrow.",
        "aaj mera din bahut accha tha" to "My day went really well today.",
        "aaj mera din accha tha" to "I had a good day today.",
        "aaj mera din" to "My day went really well today.",
        "kya haal hai" to "How are you doing?",
        "kaise ho" to "How are you doing?",
        "main theek hoon" to "I'm doing well, thank you!",
        "kal milte hain" to "See you tomorrow!",
        "mujhe samajh nahi aaya" to "I didn't understand that. Could you please explain again?",
        "kya aap meri madad kar sakte ho" to "Could you please help me?",
        "thoda dheere bolo" to "Could you please speak a little slower?",
        "aap kahan se ho" to "Where are you from?",
        "aap kya karte ho" to "What do you do for work?",
        "mera naam" to "My name is",
        "bahut shukriya" to "Thank you so much!",
        "mujhe bhook lagi hai" to "I'm feeling hungry.",
        "mujhe thoda waqt chahiye" to "I need a little time.",
        "koi baat nahi" to "No problem at all!",
        "chinta mat karo" to "Don't worry about it.",
        "maaf kijiye" to "I'm sorry / Excuse me.",
        "yeh kitne ka hai" to "How much does this cost?",
        "aaj mausam accha hai" to "The weather is really nice today.",
        "main abhi busy hoon" to "I'm a bit busy right now. Can I call you back?"
    )

    private val hinglishDictionary = listOf(
        "mujhe" to "I", "mera" to "my", "meri" to "my", "mere" to "my",
        "main" to "I", "hum" to "we", "aap" to "you", "tum" to "you",
        "aaj" to "today", "kal" to "tomorrow", "abhi" to "right now", "parso" to "day after tomorrow",
        "subah" to "morning", "dopahar" to "afternoon", "shaam" to "evening", "raat" to "night",
        "bahut" to "very", "zyada" to "more", "kam" to "less", "thoda" to "a little",
        "accha" to "good", "achha" to "good", "bura" to "bad", "theek" to "okay", "thik" to "okay",
        "nahi" to "not", "nahin" to "not", "haan" to "yes", "bilkul" to "definitely",
        "chahiye" to "need", "chahta" to "want", "chahti" to "want",
        "kya" to "what", "kaise" to "how", "kab" to "when", "kahan" to "where", "kyun" to "why", "kaun" to "who",
        "hai" to "is", "hoon" to "am", "hun" to "am", "tha" to "was", "thi" to "was", "hain" to "are",
        "karna" to "to do", "karo" to "do", "kar" to "do", "raha" to "doing",
        "bolo" to "speak", "bolna" to "to speak", "sunna" to "to listen", "batao" to "tell me",
        "shukriya" to "thank you", "dhanyawad" to "thank you", "kripya" to "please",
        "dost" to "friend", "ghar" to "home", "kaam" to "work", "samay" to "time", "waqt" to "time",
        "paani" to "water", "khana" to "food", "chai" to "tea", "madad" to "help",
        "samajh" to "understand", "seekhna" to "to learn", "padhna" to "to study",
        "paisa" to "money", "paise" to "money", "kitab" to "book", "safar" to "journey",
        "dawai" to "medicine", "bukhar" to "fever", "dard" to "pain", "chutti" to "leave"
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
                score -= 10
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

        val lower = text.lowercase()
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val fillerCount = words.count { it.lowercase().trim(',', '.') in listOf("um", "uh", "like", "actually", "basically") }
        if (fillerCount >= 2) {
            tips.add("Try replacing filler words (um/uh/actually) with a short pause.")
            if (showHinglish) hints.add("Filler words ki jagah 1 second ruk kar bolo—confident lagega!")
            score -= 6
        }

        if (words.size in 1..2 && tips.isEmpty()) {
            tips.add("Try expanding into a full sentence to boost fluency!")
            if (showHinglish) hints.add("Thoda lamba full sentence bolne ki koshish karo.")
            score = 84
        } else if (lower.contains("very ")) {
            tips.add("Tip: Swap 'very + word' for a stronger word (e.g., very tired → exhausted).")
            if (showHinglish) hints.add("'very' ki jagah strong word use karo—fluent sound karta hai.")
            score = minOf(score, 91)
        } else if (tips.isEmpty()) {
            tips.add("Great clarity and natural phrasing! Keep the flow going.")
            if (showHinglish) hints.add("Bahut badhiya sentence! Flow natural lag raha hai.")
        }

        return GrammarFeedback(
            correctedText = corrected,
            tip = tips.joinToString(" "),
            hinglishHint = hints.joinToString(" "),
            score = score.coerceIn(50, 100)
        )
    }

    fun defaultModelsFor(provider: AiProvider): List<String> = when (provider) {
        AiProvider.GEMINI -> listOf("gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-2.0-flash", "gemini-2.5-pro")
        AiProvider.OPENAI -> listOf("gpt-4o-mini", "gpt-4.1-mini", "gpt-4o")
        AiProvider.GROQ -> listOf("llama-3.1-8b-instant", "llama-3.3-70b-versatile", "gemma2-9b-it")
        AiProvider.OPENROUTER -> listOf("google/gemini-2.5-flash", "openai/gpt-4o-mini", "meta-llama/llama-3.3-70b-instruct")
        else -> emptyList()
    }

    suspend fun fetchAvailableModels(
        provider: AiProvider,
        apiKey: String,
        customUrl: String = ""
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        if (provider == AiProvider.OFFLINE) return@withContext Result.success(emptyList())
        if (apiKey.isBlank()) return@withContext Result.failure(IllegalArgumentException("Enter API key first."))
        try {
            val urlStr = when (provider) {
                AiProvider.GEMINI -> "https://generativelanguage.googleapis.com/v1beta/models?key=${apiKey.trim()}"
                AiProvider.OPENAI -> "https://api.openai.com/v1/models"
                AiProvider.GROQ -> "https://api.groq.com/openai/v1/models"
                AiProvider.OPENROUTER -> "https://openrouter.ai/api/v1/models"
                AiProvider.CUSTOM -> {
                    val base = customUrl.trim().substringBefore("/chat/completions").trimEnd('/')
                    if (base.isBlank()) return@withContext Result.failure(IllegalArgumentException("Enter custom endpoint URL first."))
                    "$base/models"
                }
                AiProvider.OFFLINE -> return@withContext Result.success(emptyList())
            }
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 15000
                if (provider != AiProvider.GEMINI) {
                    setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
                }
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            if (code in 200..299) {
                val resp = BufferedReader(InputStreamReader(conn.inputStream)).readText()
                val json = JSONObject(resp)
                val models = mutableListOf<String>()
                if (provider == AiProvider.GEMINI) {
                    val arr = json.optJSONArray("models")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val name = obj.optString("name").removePrefix("models/")
                            val methods = obj.optJSONArray("supportedGenerationMethods")?.toString().orEmpty()
                            if (name.contains("gemini", ignoreCase = true) && methods.contains("generateContent")) {
                                models.add(name)
                            }
                        }
                    }
                } else {
                    val arr = json.optJSONArray("data")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val id = arr.optJSONObject(i)?.optString("id").orEmpty()
                            if (id.isNotBlank()) models.add(id)
                        }
                    }
                }
                Result.success(models.take(30))
            } else {
                val err = conn.errorStream?.bufferedReader()?.readText().orEmpty().take(180)
                Result.failure(Exception("HTTP $code: ${err.ifBlank { conn.responseMessage ?: "Failed" }}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun testAiConnection(settings: AppSettings): Pair<Boolean, String> {
        if (settings.aiProvider == AiProvider.OFFLINE) {
            return true to "Offline Smart Tutor is active (no API key needed)."
        }
        if (settings.apiKey.isBlank()) {
            return false to "Please enter your ${settings.aiProvider.label} API key."
        }
        val start = System.currentTimeMillis()
        val (reply, err) = callRawCloudPromptDetailed(
            prompt = "Reply with just: OK",
            settings = settings,
            fastMode = true,
            maxOutputTokens = 16
        )
        val ms = System.currentTimeMillis() - start
        return if (!reply.isNullOrBlank()) {
            val modelLabel = settings.customAiModel.ifBlank {
                defaultModelsFor(settings.aiProvider).firstOrNull() ?: "default"
            }
            true to "Connected! ${settings.aiProvider.label} ($modelLabel) • ${ms}ms"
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
        val offlineFeedback = analyzeOffline(userText, settings.showHinglishHints)

        if (settings.aiProvider != AiProvider.OFFLINE && settings.apiKey.isNotBlank()) {
            val cloud = if (fastCallMode) {
                callFastCallTutor(userText, scenario, settings, speakerName, recentHistory, offlineFeedback)
            } else {
                callCloudTutor(userText, scenario, settings, speakerName)
            }
            if (cloud != null) return cloud
        }

        val smartOfflineReply = buildSmartOfflineReply(userText, scenario, turnIndex, speakerName)
        return smartOfflineReply to offlineFeedback
    }

    private fun buildSmartOfflineReply(
        userText: String,
        scenario: SpeakingScenario,
        turnIndex: Int,
        speakerName: String? = null
    ): String {
        val lower = userText.lowercase().trim()
        val prefix = if (!speakerName.isNullOrBlank() && turnIndex % 2 == 0) "$speakerName, " else ""
        val scenarioTurn = scenario.tutorTurns.getOrElse(turnIndex % scenario.tutorTurns.size) {
            "That's a thoughtful point! Could you tell me a little more?"
        }

        return when {
            lower.contains("?") && (lower.contains("how are you") || lower.contains("how's it going")) ->
                "I'm doing great, ${speakerName ?: "friend"}! Thanks for asking. $scenarioTurn"
            lower.contains("?") && (lower.contains("what do you") || lower.contains("can you") || lower.contains("could you")) ->
                "Of course! That's a great polite question. Let's keep going—$scenarioTurn"
            lower.contains("tired") || lower.contains("exhausted") || lower.contains("stressed") || lower.contains("busy") ->
                "It sounds like you've had a long day${if (!speakerName.isNullOrBlank()) ", $speakerName" else ""}! Make sure to get some rest. How do you usually unwind?"
            lower.contains("happy") || lower.contains("excited") || lower.contains("great") || lower.contains("awesome") ->
                "I love that positive energy! What made you feel that way today?"
            lower.contains("sorry") || lower.contains("apologize") ->
                "No worries at all! Mistakes are part of learning. Let's try the next part: $scenarioTurn"
            lower.contains("thank") ->
                "You're very welcome! Keep up this polite tone. $scenarioTurn"
            lower.contains("salary") || lower.contains("job") || lower.contains("interview") || lower.contains("work") || lower.contains("office") ->
                "${prefix}nice work using career vocabulary! In an interview, giving a quick example really shines. $scenarioTurn"
            lower.contains("food") || lower.contains("coffee") || lower.contains("water") || lower.contains("menu") || lower.contains("order") ->
                "Sounds delicious! Using 'Could I have...' makes requests sound super natural. $scenarioTurn"
            lower.contains("flight") || lower.contains("passport") || lower.contains("hotel") || lower.contains("bag") || lower.contains("travel") ->
                "Great travel phrase! Clear short sentences work best at airports and hotels. $scenarioTurn"
            lower.contains("movie") || lower.contains("music") || lower.contains("game") || lower.contains("cricket") || lower.contains("hobby") ->
                "Oh nice, I'd love to hear more about that! What do you enjoy most about it?"
            lower.contains("fever") || lower.contains("headache") || lower.contains("pain") || lower.contains("sick") || lower.contains("doctor") ->
                "Oh, take care of yourself! Explaining symptoms clearly is really helpful. Have you been feeling this since yesterday?"
            lower.contains("hello") || lower == "hi" || lower.startsWith("hi ") || lower.startsWith("hey") ->
                "Hi ${speakerName ?: "there"}! Great to hear from you. $scenarioTurn"
            lower.contains("bye") || lower.contains("see you") ->
                "It was awesome practicing with you today${if (!speakerName.isNullOrBlank()) ", $speakerName" else ""}! See you next time!"
            lower.contains("understand") || lower.contains("repeat") || lower.contains("slower") ->
                "Sure! Let me say it more simply: $scenarioTurn"
            else -> if (prefix.isNotEmpty()) "$prefix${scenarioTurn.replaceFirstChar { it.lowercaseChar() }}" else scenarioTurn
        }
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
                    .replace(Regex("(?i)would you mind"), "could you")
                    .replace(Regex("(?i)i would like to"), "I'd love to")
                    .replace(Regex("(?i)therefore"), "so")
                    .replace(Regex("(?i)assist"), "help")
                    .replace(Regex("(?i)however"), "but")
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
                    .replace(Regex("(?i)thx|thanks"), "Thank you")
                    .replace(Regex("(?i)sorry"), "I apologize")
                    .replaceFirstChar { it.uppercaseChar() }
                    .let { "Hello, $it. Thank you for your time and assistance." }
            }
            ToneMode.SEMI_FORMAL -> {
                cleaned
                    .replace(Regex("(?i)asap"), "soon")
                    .replace(Regex("(?i)pls"), "please")
                    .replace(Regex("(?i)can you"), "Could you")
                    .replace(Regex("(?i)thx"), "thanks")
                    .replaceFirstChar { it.uppercaseChar() }
                    .let { "Hi, $it. Thanks!" }
            }
            ToneMode.TRANSLATE -> {
                val lower = text.lowercase()
                for ((phrase, translation) in fullPhraseTranslations) {
                    if (lower.contains(phrase)) return translation
                }
                var translated = text
                for ((hi, en) in hinglishDictionary) {
                    translated = Regex("\\b$hi\\b", RegexOption.IGNORE_CASE).replace(translated, en)
                }
                translated.replaceFirstChar { it.uppercaseChar() } +
                    if (translated.lastOrNull() in listOf('.', '?', '!')) "" else "."
            }
        }
    }

    private suspend fun callFastCallTutor(
        userText: String,
        scenario: SpeakingScenario,
        settings: AppSettings,
        speakerName: String?,
        recentHistory: List<ChatMessage>,
        offlineFeedback: GrammarFeedback
    ): Pair<String, GrammarFeedback>? {
        val historyLines = recentHistory.takeLast(4).joinToString("\n") { msg ->
            if (msg.isUser) "User: ${msg.text.take(120)}" else "You: ${msg.text.take(120)}"
        }
        val nameNote = if (!speakerName.isNullOrBlank()) "Caller name: $speakerName." else ""
        val prompt = buildString {
            append("You are on a LIVE phone call practicing spoken English as \"${scenario.role}\" (${scenario.title}). $nameNote ")
            append("Reply in 1 short natural spoken sentence (max 22 words). NO markdown, NO quotes, NO JSON, NO lists, NO tips. ")
            if (historyLines.isNotBlank()) {
                append("\nRecent call:\n$historyLines\n")
            }
            append("User: $userText\nYou:")
        }
        val (raw, _) = callRawCloudPromptDetailed(
            prompt = prompt,
            settings = settings,
            fastMode = true,
            maxOutputTokens = 72
        )
        val reply = raw
            ?.replace(Regex("[\"*#`]"), "")
            ?.lineSequence()
            ?.map { it.trim() }
            ?.firstOrNull { it.isNotBlank() }
            ?.removePrefix("You:")
            ?.trim()
            ?.take(220)
        return if (!reply.isNullOrBlank()) reply to offlineFeedback else null
    }

    private suspend fun callCloudTutor(
        userText: String,
        scenario: SpeakingScenario,
        settings: AppSettings,
        speakerName: String? = null
    ): Pair<String, GrammarFeedback>? {
        val speakerNote = if (!speakerName.isNullOrBlank()) "The speaker's name is $speakerName; occasionally greet them naturally by name." else ""
        val prompt = """
            You are an encouraging spoken English tutor in the role of "${scenario.role}" (${scenario.title}). $speakerNote
            The student said: "$userText"
            Respond in strict JSON with these keys only:
            {"reply":"short natural conversational reply (1-2 sentences)","corrected":"corrected version of student sentence","tip":"brief English grammar/fluency tip","hinglishHint":"short encouraging hint in Hinglish","score":85}
        """.trimIndent()
        val (raw, _) = callRawCloudPromptDetailed(
            prompt = prompt,
            settings = settings,
            fastMode = true,
            maxOutputTokens = 220
        )
        if (raw.isNullOrBlank()) return null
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

    private suspend fun callRawCloudPrompt(prompt: String, settings: AppSettings): String? {
        return callRawCloudPromptDetailed(prompt, settings, fastMode = true, maxOutputTokens = 180).first
    }

    private fun buildGeminiThinkingConfig(model: String): JSONObject? {
        val lower = model.lowercase()
        return when {
            lower.contains("gemini-3") || lower.contains("gemini-4") ->
                JSONObject().put("thinkingLevel", "MINIMAL")
            lower.contains("gemini-2.5") ->
                JSONObject().put("thinkingBudget", 0).put("includeThoughts", false)
            else -> null
        }
    }

    private suspend fun callGeminiOnce(
        model: String,
        apiKey: String,
        prompt: String,
        maxOutputTokens: Int,
        thinkingConfig: JSONObject?
    ): Triple<Int, String?, String?> {
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=${apiKey.trim()}")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8000
            readTimeout = 12000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Connection", "keep-alive")
        }
        val genConfig = JSONObject()
            .put("maxOutputTokens", maxOutputTokens)
            .put("temperature", 0.6)
        if (thinkingConfig != null) {
            genConfig.put("thinkingConfig", thinkingConfig)
        }
        val body = JSONObject()
            .put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", prompt))
                    )
                )
            )
            .put("generationConfig", genConfig)

        OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
        val code = conn.responseCode
        return if (code in 200..299) {
            val resp = BufferedReader(InputStreamReader(conn.inputStream)).readText()
            val parts = JSONObject(resp).getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
            // Skip any thought parts if the model still returned them
            var answer: String? = null
            for (i in 0 until parts.length()) {
                val p = parts.optJSONObject(i) ?: continue
                if (!p.optBoolean("thought", false)) {
                    val t = p.optString("text")
                    if (t.isNotBlank()) {
                        answer = t
                        break
                    }
                }
            }
            Triple(code, answer ?: parts.getJSONObject(0).optString("text"), null)
        } else {
            val err = conn.errorStream?.bufferedReader()?.readText().orEmpty().take(220)
            Triple(code, null, "Gemini HTTP $code: ${err.ifBlank { conn.responseMessage ?: "Error" }}")
        }
    }

    private suspend fun callRawCloudPromptDetailed(
        prompt: String,
        settings: AppSettings,
        fastMode: Boolean = false,
        maxOutputTokens: Int = 180
    ): Pair<String?, String?> = withContext(Dispatchers.IO) {
        try {
            when (settings.aiProvider) {
                AiProvider.GEMINI -> {
                    val model = settings.customAiModel.trim().ifBlank { "gemini-2.5-flash" }
                    val thinking = if (fastMode) buildGeminiThinkingConfig(model) else null
                    val (code, text, err) = callGeminiOnce(
                        model = model,
                        apiKey = settings.apiKey,
                        prompt = prompt,
                        maxOutputTokens = maxOutputTokens,
                        thinkingConfig = thinking
                    )
                    if (code in 200..299 && !text.isNullOrBlank()) {
                        text to null
                    } else if (code == 400 && thinking != null) {
                        // Retry cleanly if a specific model variant rejects thinkingConfig (e.g. minimal vs budget)
                        val altThinking = if (thinking.has("thinkingLevel")) {
                            JSONObject().put("thinkingBudget", 0).put("includeThoughts", false)
                        } else {
                            JSONObject().put("thinkingLevel", "MINIMAL")
                        }
                        val (code2, text2, _) = callGeminiOnce(model, settings.apiKey, prompt, maxOutputTokens, altThinking)
                        if (code2 in 200..299 && !text2.isNullOrBlank()) {
                            text2 to null
                        } else {
                            val (code3, text3, err3) = callGeminiOnce(model, settings.apiKey, prompt, maxOutputTokens, null)
                            if (code3 in 200..299) text3 to null else null to (err3 ?: err)
                        }
                    } else {
                        null to err
                    }
                }
                AiProvider.OPENAI, AiProvider.GROQ, AiProvider.OPENROUTER, AiProvider.CUSTOM -> {
                    val endpoint = when (settings.aiProvider) {
                        AiProvider.OPENAI -> "https://api.openai.com/v1/chat/completions"
                        AiProvider.GROQ -> "https://api.groq.com/openai/v1/chat/completions"
                        AiProvider.OPENROUTER -> "https://openrouter.ai/api/v1/chat/completions"
                        else -> settings.customAiUrl.trim()
                    }
                    if (endpoint.isBlank()) return@withContext null to "Custom endpoint URL is empty."
                    val model = settings.customAiModel.trim().ifBlank {
                        when (settings.aiProvider) {
                            AiProvider.GROQ -> "llama-3.1-8b-instant"
                            AiProvider.OPENROUTER -> "google/gemini-2.5-flash"
                            else -> "gpt-4o-mini"
                        }
                    }
                    val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 8000
                        readTimeout = 12000
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json")
                        setRequestProperty("Connection", "keep-alive")
                        setRequestProperty("Authorization", "Bearer ${settings.apiKey.trim()}")
                    }
                    val body = JSONObject()
                        .put("model", model)
                        .put("max_tokens", maxOutputTokens)
                        .put("temperature", 0.6)
                        .put(
                            "messages",
                            JSONArray().put(JSONObject().put("role", "user").put("content", prompt))
                        )
                    OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
                    val code = conn.responseCode
                    if (code in 200..299) {
                        val resp = BufferedReader(InputStreamReader(conn.inputStream)).readText()
                        val text = JSONObject(resp).getJSONArray("choices")
                            .getJSONObject(0)
                            .getJSONObject("message")
                            .getString("content")
                        text to null
                    } else {
                        val err = conn.errorStream?.bufferedReader()?.readText().orEmpty().take(200)
                        null to "${settings.aiProvider.label} HTTP $code: ${err.ifBlank { conn.responseMessage ?: "Error" }}"
                    }
                }
                AiProvider.OFFLINE -> null to null
            }
        } catch (e: Exception) {
            null to "Network error: ${e.message ?: "Unable to connect"}"
        }
    }
}

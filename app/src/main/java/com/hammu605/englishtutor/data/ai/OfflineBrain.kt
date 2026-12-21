package com.hammu605.englishtutor.data.ai

import com.hammu605.englishtutor.data.GrammarFeedback
import com.hammu605.englishtutor.data.SpeakingScenario
import com.hammu605.englishtutor.data.ToneMode
import java.util.LinkedList
import kotlin.random.Random

/**
 * Self-contained offline English & Hindi/Hinglish tutor brain.
 * Grammar fixes, translation, tone rewrites, and varied non-repetitive replies.
 */
object OfflineBrain {

    private val recentReplies = LinkedList<String>()

    private val commonFixes = listOf(
        Regex("\\bi didn't went\\b", RegexOption.IGNORE_CASE) to Triple("I didn't go", "Use base verb after 'didn't'.", "'didn't' ke baad verb ki 1st form aati hai."),
        Regex("\\bi didn't understood\\b", RegexOption.IGNORE_CASE) to Triple("I didn't understand", "Use base verb after 'didn't'.", "'didn't understand' bolo."),
        Regex("\\bi didn't saw\\b", RegexOption.IGNORE_CASE) to Triple("I didn't see", "Use base verb 'see' after 'didn't'.", "'didn't' ke baad 'see' use karo."),
        Regex("\\bi didn't knew\\b", RegexOption.IGNORE_CASE) to Triple("I didn't know", "Use base verb 'know' after 'didn't'.", "'didn't' ke baad 'know' lagta hai."),
        Regex("\\bi didn't ate\\b", RegexOption.IGNORE_CASE) to Triple("I didn't eat", "Use base verb 'eat' after 'didn't'.", "'didn't' ke baad 'eat' bolo."),
        Regex("\\bdid you went\\b", RegexOption.IGNORE_CASE) to Triple("did you go", "Use base verb after 'did'.", "'did' ke baad 'go' aata hai."),
        Regex("\\brevert back\\b", RegexOption.IGNORE_CASE) to Triple("reply", "'Revert' already means reply.", "Seedha 'reply' use karo."),
        Regex("\\breturn back\\b", RegexOption.IGNORE_CASE) to Triple("return", "'Return' already means go back.", "'return back' redundant hai."),
        Regex("\\brepeat again\\b", RegexOption.IGNORE_CASE) to Triple("repeat", "'Repeat' already means say again.", "Sirf 'repeat' bolna kaafi hai."),
        Regex("\\bcousin brother\\b", RegexOption.IGNORE_CASE) to Triple("cousin", "Just say 'cousin'.", "Sirf 'cousin' natural hai."),
        Regex("\\bcousin sister\\b", RegexOption.IGNORE_CASE) to Triple("cousin", "Just say 'cousin'.", "Sirf 'cousin' natural hai."),
        Regex("\\bmore better\\b", RegexOption.IGNORE_CASE) to Triple("better", "'Better' is already comparative.", "Sirf 'better' bolo."),
        Regex("\\bmyself ([a-zA-Z]+)\\b", RegexOption.IGNORE_CASE) to Triple("I am $1", "Introduce yourself with 'I am...'.", "'Myself' ki jagah 'I am' bolo."),
        Regex("\\bgood in ([a-zA-Z]+)", RegexOption.IGNORE_CASE) to Triple("good at $1", "Use 'good at' for skills.", "Skills ke liye 'good at' lagta hai."),
        Regex("\\bi am agree\\b", RegexOption.IGNORE_CASE) to Triple("I agree", "No 'am' needed before 'agree'.", "Seedha 'I agree' bolo."),
        Regex("\\bdiscuss about\\b", RegexOption.IGNORE_CASE) to Triple("discuss", "'Discuss' doesn't need 'about'.", "Sirf 'discuss' use karo."),
        Regex("\\bmarried with\\b", RegexOption.IGNORE_CASE) to Triple("married to", "Use 'married to'.", "Hamesha 'married to' use karo."),
        Regex("\\bcope up with\\b", RegexOption.IGNORE_CASE) to Triple("cope with", "Drop 'up' in 'cope with'.", "'cope with' bolo."),
        Regex("\\bprepone\\b", RegexOption.IGNORE_CASE) to Triple("move earlier", "Say 'move earlier'.", "'move earlier' zyada clear hai."),
        Regex("\\bpass out from\\b", RegexOption.IGNORE_CASE) to Triple("graduated from", "Use 'graduated from' for college.", "College ke liye 'graduated from' bolo."),
        Regex("\\bopen the light\\b", RegexOption.IGNORE_CASE) to Triple("turn on the light", "Use 'turn on' for lights.", "Lights ke liye 'turn on' bolo."),
        Regex("\\bclose the light\\b", RegexOption.IGNORE_CASE) to Triple("turn off the light", "Use 'turn off' for lights.", "Lights ke liye 'turn off' bolo."),
        Regex("\\bpeople is\\b", RegexOption.IGNORE_CASE) to Triple("people are", "'People' is plural.", "'People' ke saath 'are' lagta hai."),
        Regex("\\binformations\\b", RegexOption.IGNORE_CASE) to Triple("information", "'Information' has no plural 's'.", "'Information' me 's' nahi lagta.")
    )

    private val fullPhrases = listOf(
        "mujhe english seekhni hai" to "I want to learn English.",
        "mujhe english sikhni hai" to "I want to learn English.",
        "mujhe kal office se chutti chahiye" to "I need a day off from the office tomorrow.",
        "aaj mera din bahut accha tha" to "My day went really well today.",
        "kya haal hai" to "How are you doing?",
        "kaise ho" to "How are you doing?",
        "main theek hoon" to "I'm doing well, thank you!",
        "kal milte hain" to "See you tomorrow!",
        "mujhe samajh nahi aaya" to "I didn't understand that. Could you explain again?",
        "kya aap meri madad kar sakte ho" to "Could you please help me?",
        "thoda dheere bolo" to "Could you please speak a little slower?",
        "aap kahan se ho" to "Where are you from?",
        "koi baat nahi" to "No problem at all!",
        "chinta mat karo" to "Don't worry about it.",
        "yeh kitne ka hai" to "How much does this cost?",
        "main abhi busy hoon" to "I'm a bit busy right now. Can I call you back?"
    )

    private val hinglishWords = listOf(
        "mujhe" to "I", "mera" to "my", "meri" to "my", "main" to "I", "hum" to "we",
        "aap" to "you", "aaj" to "today", "kal" to "tomorrow", "abhi" to "right now",
        "bahut" to "very", "thoda" to "a little", "accha" to "good", "theek" to "okay",
        "nahi" to "not", "haan" to "yes", "chahiye" to "need", "kya" to "what",
        "kaise" to "how", "kab" to "when", "kahan" to "where", "kyun" to "why",
        "hai" to "is", "hoon" to "am", "tha" to "was", "hain" to "are",
        "karna" to "to do", "karo" to "do", "bolo" to "speak", "batao" to "tell me",
        "shukriya" to "thank you", "dost" to "friend", "ghar" to "home", "kaam" to "work",
        "samay" to "time", "waqt" to "time", "paani" to "water", "khana" to "food",
        "madad" to "help", "samajh" to "understand", "chutti" to "leave"
    )

    private fun pickFresh(options: List<String>): String {
        if (options.isEmpty()) return "Tell me a bit more about that."
        val unused = options.filter { it !in recentReplies }
        val pool = if (unused.isNotEmpty()) unused else options
        val chosen = pool[Random.nextInt(pool.size)]
        recentReplies.addLast(chosen)
        while (recentReplies.size > 24) recentReplies.removeFirst()
        return chosen
    }

    fun pickOpener(scenario: SpeakingScenario, hindiMode: Boolean = false): String {
        val pool = if (hindiMode) {
            listOf(
                "नमस्ते! आज ${scenario.title} की प्रैक्टिस करें? बोलो, कैसे शुरू करोगे?",
                "हैलो! क्या आप ${scenario.title} के लिए तैयार हैं? अपना पहला वाक्य बोलिए।"
            )
        } else {
            mutableListOf(
                scenario.opener,
                "Hey, ready for ${scenario.title.lowercase()}? Jump in whenever you're set.",
                "Hi! Let's try ${scenario.title.lowercase()}. How would you start?"
            ).apply {
                DailyDialogCorpus.pickStarter()?.let { add(it) }
            }
        }
        return pickFresh(pool)
    }

    fun translateSingleWord(word: String): String {
        val lower = word.lowercase().trim()
        val hit = hinglishWords.firstOrNull { it.second.equals(lower, ignoreCase = true) }?.first
        val offlineDict = mapOf(
            "hello" to "नमस्ते", "hi" to "नमस्ते", "good" to "अच्छा", "great" to "बहुत बढ़िया",
            "nice" to "अच्छा", "happy" to "खुश", "tired" to "थका हुआ", "busy" to "व्यस्त",
            "ready" to "तैयार", "start" to "शुरू करना", "speak" to "बोलना", "learn" to "सीखना",
            "practice" to "अभ्यास करना", "friend" to "दोस्त", "work" to "काम", "office" to "दफ्तर",
            "home" to "घर", "morning" to "सुबह", "evening" to "शाम", "night" to "रात",
            "today" to "आज", "tomorrow" to "कल", "yesterday" to "कल (बीता हुआ)",
            "water" to "पानी", "food" to "खाना", "time" to "समय", "help" to "मदद",
            "understand" to "समझना", "please" to "कृपया", "thank" to "धन्यवाद",
            "sorry" to "माफ़ कीजिए", "question" to "सवाल", "answer" to "जवाब",
            "sentence" to "वाक्य", "word" to "शब्द", "meaning" to "मतलब",
            "example" to "उदाहरण", "confidence" to "आत्मविश्वास", "improve" to "सुधारना",
            "better" to "बेहतर", "natural" to "स्वाभाविक", "fluency" to "प्रवाह (फ्लूएंसी)",
            "grammar" to "व्याकरण", "mistake" to "गलती", "correct" to "सही"
        )
        val meaning = offlineDict[lower] ?: hit
        return if (meaning != null) {
            "Meaning: $meaning\n(Connect AI key in Settings for instant meanings of every word.)"
        } else {
            "Word: $word\n(Connect Gemini/AI key in Settings to translate any word instantly.)"
        }
    }

    fun analyze(text: String, showHinglish: Boolean): GrammarFeedback {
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
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.size in 1..2 && tips.isEmpty()) {
            tips.add("Try saying a full sentence.")
            if (showHinglish) hints.add("Thoda lamba sentence bolne ki koshish karo.")
            score = 84
        } else if (tips.isEmpty()) {
            tips.add("Clear and natural.")
            if (showHinglish) hints.add("Badhiya sentence!")
        }

        return GrammarFeedback(
            correctedText = corrected,
            tip = tips.joinToString(" "),
            hinglishHint = hints.joinToString(" "),
            score = score.coerceIn(50, 100)
        )
    }

    fun reply(
        userText: String,
        scenario: SpeakingScenario,
        speakerName: String? = null,
        hindiMode: Boolean = false,
        tutorGender: String = "male",
        callerGender: String = "male"
    ): String {
        val lower = userText.lowercase().trim()
        val who = if (!speakerName.isNullOrBlank() && Random.nextBoolean()) "$speakerName, " else ""
        val isTutorFemale = tutorGender.equals("female", ignoreCase = true)
        val isCallerFemale = callerGender.equals("female", ignoreCase = true)

        if (hindiMode) {
            val selfOk = if (isTutorFemale) "theek hoon" else "theek hoon"
            val selfGot = if (isTutorFemale) "Samajh gayi" else "Samajh gaya"
            val selfHelp = if (isTutorFemale) "kar rahi hoon" else "kar raha hoon"
            val callerReady = if (isCallerFemale) "kaisi ho" else "kaise ho"
            val hindiPool = when {
                lower.contains("kaise") || lower.contains("how are") -> listOf(
                    "Main bilkul $selfOk! Aap $callerReady?",
                    "Sab badhiya hai! Main aapki practice me help $selfHelp. Aaj kya bolein?"
                )
                lower.contains("tired") || lower.contains("thak") || lower.contains("busy") -> listOf(
                    "Lagta hai aaj kaafi kaam tha. Thoda rest zaroor lena.",
                    "Busy din raha! Shaam ko relax karne ke liye kya karte ho?"
                )
                else -> listOf(
                    "Achha! Isko English me kaise bologe? Ek baar try karo.",
                    "$selfGot. Thoda aur detail me batao.",
                    "Badhiya point hai! Agla sentence English me try karo."
                )
            }
            val raw = pickFresh(hindiPool)
            return if (who.isNotEmpty()) "$who${raw.replaceFirstChar { it.lowercaseChar() }}" else raw
        }

        val topicPool = when {
            lower.contains("how are you") || lower.contains("how's it going") -> listOf(
                "Doing great, thanks! How's your day going?",
                "Pretty good here. Anything interesting today?"
            )
            lower.contains("cricket") || lower.contains("game") || lower.contains("match") -> listOf(
                "Nice, do you play often or mostly watch?",
                "Who's your favorite player?"
            )
            lower.contains("code") || lower.contains("coding") || lower.contains("app") -> listOf(
                "Cool! What are you building right now?",
                "What's the trickiest part you solved this week?"
            )
            lower.contains("tired") || lower.contains("sleep") || lower.contains("busy") -> listOf(
                "Sounds like a long day. How do you usually unwind?",
                "Fair enough. Did you get enough sleep?"
            )
            lower.contains("food") || lower.contains("coffee") || lower.contains("tea") || lower.contains("chai") -> listOf(
                "Cooking at home or ordering out?",
                "What's your go-to comfort food?"
            )
            lower.contains("movie") || lower.contains("music") || lower.contains("song") -> listOf(
                "Would you recommend it to a friend?",
                "What genre do you usually enjoy?"
            )
            lower.contains("job") || lower.contains("interview") || lower.contains("work") || lower.contains("office") -> listOf(
                "What part of your work do you enjoy most?",
                "How do you handle tight deadlines?"
            )
            lower.contains("travel") || lower.contains("trip") || lower.contains("flight") -> listOf(
                "Where's the next place on your list?",
                "Do you prefer packed trips or relaxed ones?"
            )
            lower.contains("bye") || lower.contains("see you") -> listOf(
                "Good chatting with you. Talk later!",
                "Take care, see you next time!"
            )
            else -> null
        }

        val generalPool = scenario.tutorTurns + listOf(
            "Got it! What made you think of that just now?",
            "Fair point. How did you handle it?",
            "Interesting! Would you do it the same way next time?",
            "Makes sense. What's the funniest or trickiest part of that?",
            "Nice. By the way, what are you planning to do right after this?",
            "That's cool! Have you always been into that, or did you start recently?",
            "True! If you could change one thing about your day today, what would it be?",
            "I hear you. Tell me one more detail—what happened right after?",
            "Good point! How do your friends usually react to that?",
            "Sounds solid. Quick question—what's one goal you're excited about this week?"
        )
        val corpusReply = if (topicPool == null) DailyDialogCorpus.findBestReply(userText) else null
        val raw = corpusReply ?: pickFresh(topicPool ?: generalPool)
        return if (who.isNotEmpty() && !raw.startsWith(who)) "$who${raw.replaceFirstChar { it.lowercaseChar() }}" else raw
    }

    fun rewrite(text: String, mode: ToneMode): String {
        val cleaned = analyze(text, false).correctedText.removeSuffix(".")
        return when (mode) {
            ToneMode.CASUAL -> cleaned
                .replace(Regex("(?i)could you please"), "can you")
                .replace(Regex("(?i)i would like to"), "I'd love to")
                .let { "Hey! $it" }
            ToneMode.FORMAL -> cleaned
                .replace(Regex("(?i)^hey[,!\\s]*|^hi[,!\\s]*"), "")
                .replace(Regex("(?i)can you"), "Could you please")
                .replace(Regex("(?i)pls"), "please")
                .replace(Regex("(?i)asap"), "at your earliest convenience")
                .replaceFirstChar { it.uppercaseChar() }
                .let { "Hello, $it. Thank you for your time." }
            ToneMode.SEMI_FORMAL -> cleaned
                .replace(Regex("(?i)pls"), "please")
                .replace(Regex("(?i)can you"), "Could you")
                .replaceFirstChar { it.uppercaseChar() }
                .let { "Hi, $it. Thanks!" }
            ToneMode.TRANSLATE -> {
                val lower = text.lowercase()
                for ((p, en) in fullPhrases) if (lower.contains(p)) return en
                var out = text
                for ((hi, en) in hinglishWords) {
                    out = Regex("\\b$hi\\b", RegexOption.IGNORE_CASE).replace(out, en)
                }
                out.replaceFirstChar { it.uppercaseChar() } +
                    if (out.lastOrNull() in listOf('.', '?', '!')) "" else "."
            }
        }
    }
}

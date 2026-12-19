package com.hammu605.englishtutor.data

enum class AiProvider(val label: String) {
    OFFLINE("Offline Smart Tutor"),
    GEMINI("Google Gemini"),
    OPENAI("OpenAI")
}

enum class ToneMode(val label: String, val subtitle: String) {
    CASUAL("Casual", "Friendly & relaxed"),
    FORMAL("Formal", "Professional & polite"),
    SEMI_FORMAL("Semi-Formal", "Clear & balanced"),
    TRANSLATE("Translate", "Hindi/Hinglish → English")
}

enum class Difficulty(val label: String) {
    BEGINNER("Beginner"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced")
}

data class SpeakingScenario(
    val id: String,
    val title: String,
    val subtitle: String,
    val role: String,
    val difficulty: Difficulty,
    val opener: String,
    val goal: String,
    val emoji: String,
    val sampleReplies: List<String>,
    val tutorTurns: List<String>,
    val isLockedByGems: Boolean = false,
    val gemCost: Int = 0
)

data class GrammarFeedback(
    val correctedText: String,
    val tip: String,
    val hinglishHint: String = "",
    val score: Int = 90
)

data class ChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val feedback: GrammarFeedback? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class DictationItem(
    val id: Long,
    val original: String,
    val rewritten: String,
    val mode: ToneMode
)

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class Lesson(
    val id: String,
    val title: String,
    val durationMin: Int,
    val keyPhrases: List<Pair<String, String>>,
    val summary: String,
    val speakingPrompt: String,
    val quiz: QuizQuestion,
    val xpReward: Int = 30
)

data class CourseTrack(
    val id: String,
    val title: String,
    val subtitle: String,
    val emoji: String,
    val lessons: List<Lesson>
)

data class WorksheetItem(
    val id: String,
    val title: String,
    val category: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val xpReward: Int = 20,
    val gemReward: Int = 10
)

data class GemStoreItem(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String,
    val cost: Int
)

data class AppSettings(
    val aiProvider: AiProvider = AiProvider.OFFLINE,
    val apiKey: String = "",
    val showHinglishHints: Boolean = true,
    val voiceSpeed: Float = 1.0f,
    val userLevel: String = "Not tested"
)

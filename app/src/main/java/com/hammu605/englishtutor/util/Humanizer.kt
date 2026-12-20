package com.hammu605.englishtutor.util

/**
 * Zero-latency (<1ms) text humanizer derived from the Humanizer ruleset.
 * Strips stock AI openers, chatbot residue, formal filler words, em-dash chains,
 * and redundant hedges so spoken replies and rewrites sound genuinely human.
 */
object Humanizer {

    const val PROMPT_GUIDE =
        "Write like a real person talking. No chatbot wrappers ('Great question!', 'Certainly!', 'I hope this helps'), " +
        "no stock AI words (crucial, delve, robust, leverage, seamless, tapestry, additionally), no em-dash chains, no forced lists of three."

    private val openerPatterns = listOf(
        Regex("^(great question[!,.]?\\s*)", RegexOption.IGNORE_CASE),
        Regex("^(that's a great question[!,.]?\\s*)", RegexOption.IGNORE_CASE),
        Regex("^(certainly[!,.]?\\s*)", RegexOption.IGNORE_CASE),
        Regex("^(absolutely[!,.]?\\s*)", RegexOption.IGNORE_CASE),
        Regex("^(of course[!,.]?\\s+here'?s?[^:]*:?\\s*)", RegexOption.IGNORE_CASE),
        Regex("^(sure thing[!,.]?\\s*here'?s?[^:]*:?\\s*)", RegexOption.IGNORE_CASE),
        Regex("^(i'?d be happy to help[!,.]?\\s*)", RegexOption.IGNORE_CASE),
        Regex("^(let'?s dive in[!,.]?\\s*)", RegexOption.IGNORE_CASE),
        Regex("^(here'?s the thing[:,]?\\s*)", RegexOption.IGNORE_CASE),
        Regex("^(to be honest,\\s*)", RegexOption.IGNORE_CASE),
        Regex("^(you'?re absolutely right[!,.]?\\s*)", RegexOption.IGNORE_CASE)
    )

    private val trailerPatterns = listOf(
        Regex("\\s*(i hope this helps[!.]?)$", RegexOption.IGNORE_CASE),
        Regex("\\s*(let me know if you need anything else[!.]?)$", RegexOption.IGNORE_CASE),
        Regex("\\s*(let me know if you'?d like[^.!?]*[.!?]?)$", RegexOption.IGNORE_CASE),
        Regex("\\s*(feel free to ask[^.!?]*[.!?]?)$", RegexOption.IGNORE_CASE),
        Regex("\\s*(want me to go deeper\\?)$", RegexOption.IGNORE_CASE),
        Regex("\\s*(happy to help[!.]?)$", RegexOption.IGNORE_CASE)
    )

    private val wordSwaps = listOf(
        Regex("\\bdelve into\\b", RegexOption.IGNORE_CASE) to "look into",
        Regex("\\bdelve\\b", RegexOption.IGNORE_CASE) to "dig",
        Regex("\\bcrucial\\b", RegexOption.IGNORE_CASE) to "important",
        Regex("\\bpivotal\\b", RegexOption.IGNORE_CASE) to "key",
        Regex("\\butilize\\b", RegexOption.IGNORE_CASE) to "use",
        Regex("\\butilizing\\b", RegexOption.IGNORE_CASE) to "using",
        Regex("\\bleverage\\b", RegexOption.IGNORE_CASE) to "use",
        Regex("\\bcommence\\b", RegexOption.IGNORE_CASE) to "start",
        Regex("\\bfacilitate\\b", RegexOption.IGNORE_CASE) to "help",
        Regex("\\brobust\\b", RegexOption.IGNORE_CASE) to "solid",
        Regex("\\bseamless\\b", RegexOption.IGNORE_CASE) to "smooth",
        Regex("\\bseamlessly\\b", RegexOption.IGNORE_CASE) to "smoothly",
        Regex("\\badditionally,\\s*", RegexOption.IGNORE_CASE) to "Also, ",
        Regex("\\bmoreover,\\s*", RegexOption.IGNORE_CASE) to "Plus, ",
        Regex("\\bfurthermore,\\s*", RegexOption.IGNORE_CASE) to "Also, ",
        Regex("\\bserves as\\b", RegexOption.IGNORE_CASE) to "is",
        Regex("\\bstands as\\b", RegexOption.IGNORE_CASE) to "is",
        Regex("\\bcould potentially\\b", RegexOption.IGNORE_CASE) to "might",
        Regex("\\bmight arguably\\b", RegexOption.IGNORE_CASE) to "might",
        Regex("\\bin order to\\b", RegexOption.IGNORE_CASE) to "to",
        Regex("\\bat its core,\\s*", RegexOption.IGNORE_CASE) to "",
        Regex("\\bwhat really matters is\\b", RegexOption.IGNORE_CASE) to "it comes down to",
        Regex("\\s+—\\s+", RegexOption.IGNORE_CASE) to ", ",
        Regex("\\s+--\\s+", RegexOption.IGNORE_CASE) to ", "
    )

    fun clean(raw: String, enabled: Boolean = true): String {
        if (!enabled || raw.isBlank()) return raw.trim()
        var out = raw.trim()
            .replace("\u201C", "\"")
            .replace("\u201D", "\"")
            .replace("\u2019", "'")
            .replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")
            .replace(Regex("\\s{2,}"), " ")

        for (rx in openerPatterns) out = rx.replace(out, "")
        for (rx in trailerPatterns) out = rx.replace(out, "")
        for ((rx, repl) in wordSwaps) out = rx.replace(out, repl)

        out = out.trim()
            .replace(Regex(",\\s*,"), ",")
            .replace(Regex("\\s+([,.?!])"), "$1")

        return if (out.isNotEmpty() && out.first().isLowerCase()) {
            out.replaceFirstChar { it.uppercaseChar() }
        } else {
            out
        }
    }
}

package com.hammu605.englishtutor.data.ai

import android.content.Context
import org.json.JSONObject
import java.util.LinkedList
import kotlin.random.Random

/**
 * Loads the compact XDailyDialog JSON pack from assets/daily_dialog_pack.json
 * and serves fresh, keyword-matched, non-repeating human responses.
 */
object DailyDialogCorpus {

    private data class DialogPair(val keywords: Set<String>, val reply: String)

    private var loaded = false
    private var starters: List<String> = emptyList()
    private var pairs: List<DialogPair> = emptyList()
    private val recentUsed = LinkedList<String>()

    fun init(context: Context) {
        if (loaded) return
        loaded = true
        try {
            val raw = context.assets.open("daily_dialog_pack.json").bufferedReader().use { it.readText() }
            val json = JSONObject(raw)
            val sArr = json.optJSONArray("starters")
            val sList = mutableListOf<String>()
            if (sArr != null) {
                for (i in 0 until sArr.length()) {
                    val s = sArr.optString(i).trim()
                    if (s.isNotBlank()) sList.add(s)
                }
            }
            val pArr = json.optJSONArray("pairs")
            val pList = mutableListOf<DialogPair>()
            if (pArr != null) {
                for (i in 0 until pArr.length()) {
                    val obj = pArr.optJSONObject(i) ?: continue
                    val kArr = obj.optJSONArray("k")
                    val r = obj.optString("r").trim()
                    if (kArr != null && r.isNotBlank()) {
                        val kws = HashSet<String>()
                        for (j in 0 until kArr.length()) {
                            val kw = kArr.optString(j).trim().lowercase()
                            if (kw.length >= 4) kws.add(kw)
                        }
                        if (kws.isNotEmpty()) pList.add(DialogPair(kws, r))
                    }
                }
            }
            starters = sList
            pairs = pList
        } catch (_: Exception) {
        }
    }

    fun pickStarter(): String? {
        if (starters.isEmpty()) return null
        val fresh = starters.filter { it !in recentUsed }
        val pool = if (fresh.isNotEmpty()) fresh else starters
        val chosen = pool[Random.nextInt(pool.size)]
        remember(chosen)
        return chosen
    }

    fun findBestReply(userText: String): String? {
        if (pairs.isEmpty()) return null
        val userWords = Regex("[A-Za-z]{4,}")
            .findAll(userText.lowercase())
            .map { it.value }
            .toSet()
        if (userWords.isEmpty()) return null

        var bestScore = 0
        val topMatches = mutableListOf<String>()
        for (p in pairs) {
            if (p.reply in recentUsed) continue
            val overlap = p.keywords.count { it in userWords }
            if (overlap > bestScore) {
                bestScore = overlap
                topMatches.clear()
                topMatches.add(p.reply)
            } else if (overlap == bestScore && overlap > 0) {
                topMatches.add(p.reply)
            }
        }
        if (bestScore > 0 && topMatches.isNotEmpty()) {
            val chosen = topMatches[Random.nextInt(topMatches.size)]
            remember(chosen)
            return chosen
        }
        return null
    }

    private fun remember(reply: String) {
        recentUsed.addLast(reply)
        while (recentUsed.size > 40) recentUsed.removeFirst()
    }
}

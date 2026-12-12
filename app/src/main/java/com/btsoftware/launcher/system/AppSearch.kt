package com.btsoftware.launcher.system

import com.btsoftware.launcher.data.AppInfo
import java.text.Normalizer

object AppSearch {
    private val t9 = mapOf(
        'a' to '2', 'b' to '2', 'c' to '2', 'd' to '3', 'e' to '3', 'f' to '3',
        'g' to '4', 'h' to '4', 'i' to '4', 'j' to '5', 'k' to '5', 'l' to '5',
        'm' to '6', 'n' to '6', 'o' to '6', 'p' to '7', 'q' to '7', 'r' to '7', 's' to '7',
        't' to '8', 'u' to '8', 'v' to '8', 'w' to '9', 'x' to '9', 'y' to '9', 'z' to '9'
    )

    fun matches(app: AppInfo, query: String): Boolean {
        val q = normalize(query)
        if (q.isBlank()) return true
        val label = normalize(app.label)
        if (label.contains(q) || app.packageName.contains(q, ignoreCase = true)) return true
        if (q.all { it.isDigit() } && t9Code(label).contains(q)) return true
        val words = label.split(Regex("[^a-z0-9]+" )).filter { it.isNotBlank() }
        return words.any { word ->
            val candidate = word.take(q.length + 2)
            distanceAtMostTwo(q, candidate)
        }
    }

    private fun normalize(value: String) = Normalizer.normalize(value.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "").trim()

    private fun t9Code(value: String) = value.mapNotNull { t9[it] }.joinToString("")

    private fun distanceAtMostTwo(query: String, word: String): Boolean {
        if (query.length < 3 || kotlin.math.abs(query.length - word.length) > 2) return false
        var previous = IntArray(word.length + 1) { it }
        for (i in query.indices) {
            val current = IntArray(word.length + 1)
            current[0] = i + 1
            var rowMin = current[0]
            for (j in word.indices) {
                current[j + 1] = minOf(current[j] + 1, previous[j + 1] + 1, previous[j] + if (query[i] == word[j]) 0 else 1)
                rowMin = minOf(rowMin, current[j + 1])
            }
            if (rowMin > 2) return false
            previous = current
        }
        return previous.last() <= 2
    }
}

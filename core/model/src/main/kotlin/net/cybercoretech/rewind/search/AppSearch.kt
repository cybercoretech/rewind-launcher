package net.cybercoretech.rewind.search

import net.cybercoretech.rewind.catalog.AppEntry
import java.text.Collator
import java.util.Locale

object AppSearch {
    private const val MIN_FUZZY_QUERY = 4

    /**
     * Apps matching [query], best first: label prefix, then word start, then substring, then fuzzy
     * (the query against the same-length prefix of any label word, Damerau-Levenshtein distance 1 at most,
     * only for queries of 4+ characters). Matching ignores case and accents; ties follow [locale]'s collation.
     * A blank query matches nothing.
     */
    fun rank(query: String, apps: List<AppEntry>, locale: Locale): List<AppEntry> {
        val q = fold(query.trim())
        if (q.isEmpty()) return emptyList()
        val collator = Collator.getInstance(locale).apply { strength = Collator.SECONDARY }
        return apps
            .mapNotNull { app -> tierOf(q, fold(app.label))?.let { it to app } }
            .sortedWith(compareBy<Pair<Int, AppEntry>> { it.first }.thenComparator { a, b -> collator.compare(a.second.label, b.second.label) })
            .map { it.second }
    }

    private fun fold(text: String) = stripAccents(text).lowercase(Locale.ROOT)

    private fun tierOf(q: String, label: String): Int? {
        val words = label.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
        return when {
            label.startsWith(q) -> 0
            words.any { it.startsWith(q) } -> 1
            label.contains(q) -> 2
            q.length >= MIN_FUZZY_QUERY && words.any { distance(q, it.take(q.length)) <= 1 } -> 3
            else -> null
        }
    }

    /** Optimal string alignment distance: insert, delete, substitute and adjacent transposition each cost 1. */
    private fun distance(a: String, b: String): Int {
        val d = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) d[i][0] = i
        for (j in 0..b.length) d[0][j] = j
        for (i in 1..a.length) for (j in 1..b.length) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
            if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) d[i][j] = minOf(d[i][j], d[i - 2][j - 2] + 1)
        }
        return d[a.length][b.length]
    }
}

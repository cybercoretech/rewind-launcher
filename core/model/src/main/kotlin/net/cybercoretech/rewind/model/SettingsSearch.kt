package net.cybercoretech.rewind.model

import java.text.Normalizer

/**
 * Settings search: true when every word of [query] appears somewhere in [texts] (a row's label, hint and section),
 * ignoring case and accents; matches inside words. A blank query matches nothing.
 */
fun settingMatches(query: String, texts: List<String>): Boolean {
    val words = fold(query).split(' ').filter { it.isNotEmpty() }
    if (words.isEmpty()) return false
    val haystack = fold(texts.joinToString(" "))
    return words.all { it in haystack }
}

private val marks = Regex("\\p{M}+")

private fun fold(text: String): String = marks.replace(Normalizer.normalize(text, Normalizer.Form.NFD), "").lowercase().trim()

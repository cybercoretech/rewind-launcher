package net.cybercoretech.rewind.search

import net.cybercoretech.rewind.catalog.AppEntry
import java.text.Collator
import java.text.Normalizer
import java.util.Locale
import kotlin.math.exp

/** One letter of the fast-scroll index with its apps, sorted in the order of the build locale. */
data class Section(val letter: Char, val apps: List<AppEntry>)

object AlphabetIndex {
    private const val OTHER = '#'

    /** Groups [apps] by the accent-stripped, upper-cased first letter of the label. `'#'` (anything but A..Z) comes first. */
    fun build(apps: List<AppEntry>, locale: Locale): List<Section> {
        val collator = Collator.getInstance(locale).apply { strength = Collator.SECONDARY }
        return apps
            .groupBy { letterOf(it.label) }
            .toSortedMap(compareBy<Char> { if (it == OTHER) 0 else 1 }.thenBy { it })
            .map { (letter, group) -> Section(letter, group.sortedWith { a, b -> collator.compare(a.label, b.label) }) }
    }

    internal fun letterOf(label: String): Char {
        val first = label.trimStart().firstOrNull() ?: return OTHER
        val base = stripAccents(first.toString()).firstOrNull()?.uppercaseChar() ?: return OTHER
        return if (base in 'A'..'Z') base else OTHER
    }
}

private val combiningMarks = Regex("\\p{Mn}+")

internal fun stripAccents(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD).replace(combiningMarks, "")

/** Vertical displacement of index row [index] for a finger at [touchIndex]: a Gaussian bump of height [amplitude]. */
fun waveOffset(index: Int, touchIndex: Float, amplitude: Float, radius: Float): Float {
    val d = index - touchIndex
    return amplitude * exp(-(d * d) / (2f * radius * radius))
}

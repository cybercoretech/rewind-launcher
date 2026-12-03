package net.cybercoretech.rewind.search

import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import java.util.Locale
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

class AlphabetIndexTest {
    private fun app(label: String) = AppEntry(AppKey("pkg.$label", "Main", 0), label, ProfileKind.PERSONAL)
    private fun build(vararg labels: String) = AlphabetIndex.build(labels.map(::app), Locale.US)

    @Test fun groupsByFirstLetter() {
        val sections = build("Calendar", "apple", "Camera", "Bank")
        assertEquals(listOf('A', 'B', 'C'), sections.map { it.letter })
        assertEquals(listOf("Calendar", "Camera"), sections.last().apps.map { it.label })
    }

    @Test fun accentsGoToBaseLetter() {
        val sections = build("Élan", "Eagle")
        assertEquals(listOf('E'), sections.map { it.letter })
        assertEquals(listOf("Eagle", "Élan"), sections.single().apps.map { it.label })
    }

    @Test fun nonLatinLabelsGoToHash() {
        val sections = build("Яндекс", "1Password", "😀Fun")
        assertEquals(listOf('#'), sections.map { it.letter })
        assertEquals(3, sections.single().apps.size)
    }

    @Test fun noEmptySections() {
        assertTrue(build("Zed", "Alpha").all { it.apps.isNotEmpty() })
        assertTrue(build().isEmpty())
    }

    @Test fun hashSectionFirst() {
        assertEquals(listOf('#', 'A', 'Z'), build("Zed", "1Password", "Alpha").map { it.letter })
    }

    @Test fun waveIsPeakAtTouch() {
        assertEquals(24f, waveOffset(5, 5f, 24f, 2f), 0f)
        assertTrue(waveOffset(9, 5f, 24f, 2f) < 3.5f)
    }
}

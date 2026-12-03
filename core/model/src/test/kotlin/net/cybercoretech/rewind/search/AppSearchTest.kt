package net.cybercoretech.rewind.search

import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import java.util.Locale
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

class AppSearchTest {
    private fun app(label: String) = AppEntry(AppKey("pkg.$label", "Main", 0), label, ProfileKind.PERSONAL)
    private val apps = listOf("Vacation", "Camera", "Play Store", "Gmail", "Maps").map(::app)
    private fun rank(q: String) = AppSearch.rank(q, apps, Locale.US).map { it.label }

    @Test fun prefixBeatsSubstring() = assertEquals(listOf("Camera", "Vacation"), rank("ca"))

    @Test fun wordStartCounts() = assertTrue("Play Store" in rank("store"))

    @Test fun typoFound() = assertTrue("Gmail" in rank("gmial"))

    @Test fun shortQueryNoFuzzy() {
        assertTrue("Gmail" in rank("gnai"))
        assertTrue(rank("gna").isEmpty())
    }

    @Test fun blankQueryEmpty() {
        assertTrue(rank("").isEmpty())
        assertTrue(rank("   ").isEmpty())
    }
}

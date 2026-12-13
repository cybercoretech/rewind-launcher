package net.cybercoretech.rewind.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BareIconContrastTest {
    private val plain = BuiltInPacks.PLAIN

    private fun pack(background: String, text: String, accent: String, accentAlt: String, textMuted: String, vararg glyph: String) =
        plain.copy(
            palette = plain.palette.copy(background = background, text = text, accent = accent, accentAlt = accentAlt, textMuted = textMuted),
            icons = plain.icons.copy(glyph = glyph.toList()),
        )

    // Memphis's palette, as bundled.
    private val memphis = pack("#1b1b1f", "#ffffff", "#ffd23f", "#ff4f79", "#f1e6c8", "#ff4f79", "#2b59c3")

    // Beveled's palette, as bundled.
    private val beveled = pack("#004c4c", "#ffffff", "#ffff00", "#000080", "#e0e0e0", "#000080", "#008080")

    // Neon Grid's palette, as bundled.
    private val neon = pack("#0a0418", "#f4ecff", "#22e6ff", "#ff2bd6", "#c9b8ef", "#22e6ff", "#9b6bff", "#ff2bd6")

    @Test fun neonGridKeepsItsColours() {
        assertEquals(listOf("#22e6ff", "#9b6bff", "#ff2bd6"), neon.bareGlyphColors())
    }

    @Test fun plainSwapsItsVioletForWhite() {
        assertEquals(listOf("#22e6ff", "#ffffff", "#ff2bd6"), plain.bareGlyphColors())
    }

    @Test fun memphisKeepsItsPinkAndSwapsTheBlue() {
        assertEquals(listOf("#ff4f79", "#ffffff"), memphis.bareGlyphColors())
    }

    @Test fun beveledSwapsBothNavyAndTealForWhiteAndYellow() {
        // Teal is the weaker of the two, so it takes white first; navy then takes the yellow accent.
        assertEquals(listOf("#ffff00", "#ffffff"), beveled.bareGlyphColors())
    }

    @Test fun theResultPassesTheRule() {
        listOf(plain, memphis, beveled, neon).forEach { p ->
            val (light, dark) = p.bareBackdrops()
            val ratios = p.bareGlyphColors().map { c -> c.substring(1).toInt(16) }
                .map { c -> minOf(Contrast.ratio(c, light), Contrast.ratio(c, dark)) }
            assertTrue("${p.palette.background}: mean ${ratios.average()}", ratios.average() >= 3.0)
            assertTrue("${p.palette.background}: weakest ${ratios.min()}", ratios.min() >= 1.5)
        }
    }

    @Test fun backdropsAreTheBackgroundAtTheScrimOverWhiteAndBlack() {
        val (light, dark) = plain.bareBackdrops()
        assertEquals(Contrast.composite(0x000000, 0.63f, 0xFFFFFF), light)
        assertEquals(0x000000, dark)
    }

    @Test fun aGlyphNoThemeColourCanSaveFallsBackToText() {
        // Every candidate equals the background, so nothing reads: the text colour is the last resort.
        val hopeless = pack("#808080", "#ffffff", "#808080", "#808080", "#808080", "#808080", "#808081")
        assertEquals(listOf("#ffffff", "#ffffff"), hopeless.bareGlyphColors())
    }
}

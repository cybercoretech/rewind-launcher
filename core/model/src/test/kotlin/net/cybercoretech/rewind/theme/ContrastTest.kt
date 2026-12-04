// Vendored from Ghostdeck 34bb178:core/model/src/test/kotlin/net/cybercoretech/ghostdeck/theme/ContrastTest.kt
package net.cybercoretech.rewind.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {
    private val black = 0x000000
    private val white = 0xFFFFFF

    @Test fun blackOnWhiteIs21() = assertEquals(21.0, Contrast.ratio(black, white), 0.001)

    @Test fun compositeFullAlphaIsTop() = assertEquals(0x0F0D1A, Contrast.composite(0x0F0D1A, 1f, white))

    @Test fun glassAlphaFindsLowestPassing() {
        val a = Contrast.glassAlpha(0xE7E3F4, 0x0F0D1A)
        assertNotNull(a)
        assertTrue(a!! in 0.55f..0.95f)
        // lowest: one step lower must fail (unless already at the floor)
        if (a > 0.55f) {
            val lower = a - 0.01f
            val ok = listOf(white, black).all { Contrast.ratio(0xE7E3F4, Contrast.composite(0x0F0D1A, lower, it)) >= 4.5 }
            assertTrue(!ok)
        }
    }

    @Test fun glassAlphaNullWhenImpossible() = assertNull(Contrast.glassAlpha(0x777777, 0x808080))

    @Test fun sheetAlphaRaisedWithoutBlur() {
        assertEquals(0.85f, Contrast.sheetAlpha(0.64f, blurAvailable = false), 0f)
        assertEquals(0.9f, Contrast.sheetAlpha(0.9f, blurAvailable = false), 0f)
    }

    @Test fun sheetAlphaUnchangedWithBlur() = assertEquals(0.64f, Contrast.sheetAlpha(0.64f, blurAvailable = true), 0f)

    // scrimAlpha: Rewind addition.
    private fun passesAt(a: Float, bg: Int, text: List<Pair<Int, Double>>) =
        listOf(white, black).all { under -> text.all { (c, min) -> Contrast.ratio(c, Contrast.composite(bg, a, under)) >= min } }

    @Test fun scrimAlphaIsTheFloorWhenTheFloorAlreadyPasses() {
        assertEquals(0.6f, Contrast.scrimAlpha(black, listOf(white to 4.5))!!, 0f)
        assertEquals(0.8f, Contrast.scrimAlpha(black, listOf(white to 4.5), floor = 0.8f)!!, 0f)
    }

    @Test fun scrimAlphaFindsTheLowestPassingStep() {
        val text = listOf(0xC8C8C8 to 4.5)
        val a = Contrast.scrimAlpha(0x101010, text)!!
        assertTrue(a > 0.6f && a <= 0.95f)
        assertTrue(passesAt(a, 0x101010, text))
        assertTrue("one step lower must fail", !passesAt(a - 0.01f, 0x101010, text))
    }

    @Test fun scrimAlphaNeedsEveryTextColourToPass() {
        val easy = Contrast.scrimAlpha(0x101010, listOf(white to 4.5))!!
        val both = Contrast.scrimAlpha(0x101010, listOf(white to 4.5, 0xC8C8C8 to 4.5))!!
        assertTrue("the harder colour raises the scrim: $easy -> $both", both > easy)
    }

    @Test fun scrimAlphaNullWhenEvenTheMaximumFails() = assertNull(Contrast.scrimAlpha(0x808080, listOf(0x777777 to 4.5)))
}

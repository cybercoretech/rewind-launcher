package net.cybercoretech.rewind.theme.ui.icons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BareHaloTest {
    private val dark = 0x070311
    private val clear = 0x00000000
    private val navy = 0xFF000080.toInt()
    private val white = 0xFFFFFFFF.toInt()
    private val green = 0xFF00AA00.toInt()
    private val halo = 0xFFF4ECFF.toInt()

    @Test fun darkPicturesNeedAHalo() {
        assertTrue(needsHalo(intArrayOf(clear, navy, navy, clear), dark))
    }

    @Test fun lightOrColourfulPicturesDoNot() {
        assertFalse(needsHalo(intArrayOf(clear, white, white), dark))
        assertFalse("a mid green reads on the dark side", needsHalo(intArrayOf(green, green), dark))
    }

    @Test fun anEmptyPictureDoesNot() {
        assertFalse(needsHalo(intArrayOf(clear, clear), dark))
    }

    @Test fun mostlyColourWithDarkOutlinesDoesNot() {
        // A retro drawing: a black outline around a red fill.
        val red = 0xFFFF0000.toInt()
        val black = 0xFF000000.toInt()
        assertFalse(needsHalo(IntArray(10) { if (it < 3) black else red }, dark))
    }

    @Test fun haloRingsTheDrawingWithoutTouchingIt() {
        val w = 7
        val px = IntArray(w * w) { clear }
        px[3 * w + 3] = navy
        val out = withHalo(px, w, w, halo, radius = 1)
        assertEquals("the drawing is untouched", navy, out[3 * w + 3])
        assertEquals("its neighbours are the halo", halo and 0x00FFFFFF, out[3 * w + 4] and 0x00FFFFFF)
        assertTrue("the halo is nearly opaque", (out[3 * w + 4] ushr 24) >= 0xC0)
        assertEquals(halo and 0x00FFFFFF, out[2 * w + 2] and 0x00FFFFFF)
        assertEquals("beyond the radius stays clear", 0, out[3 * w + 5] ushr 24)
        assertEquals(0, out[0] ushr 24)
    }
}

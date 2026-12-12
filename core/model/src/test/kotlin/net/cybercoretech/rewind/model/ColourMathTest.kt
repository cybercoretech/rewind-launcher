package net.cybercoretech.rewind.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ColourMathTest {
    @Test fun paletteIs32DistinctHexIncludingSwatches() {
        assertEquals(32, FOLDER_PALETTE.size)
        assertTrue(FOLDER_PALETTE.all(::isHexColor))
        assertEquals(32, FOLDER_PALETTE.map { it.lowercase() }.toSet().size)
        assertTrue(FOLDER_PALETTE.map { it.lowercase() }.containsAll(BADGE_COLORS))
    }

    @Test fun hsvRoundTrip() {
        for (c in FOLDER_PALETTE) assertEquals(c.lowercase(), hsvToHex(hexToHsv(c)!!))
    }

    @Test fun hexToHsvRejectsBad() {
        assertNull(hexToHsv("#12345"))
        assertNull(hexToHsv("zzz"))
    }

    @Test fun pureHues() {
        assertEquals("#ff0000", hsvToHex(Hsv(0f, 1f, 1f)))
        assertEquals("#00ff00", hsvToHex(Hsv(120f, 1f, 1f)))
        assertEquals("#0000ff", hsvToHex(Hsv(240f, 1f, 1f)))
    }
}

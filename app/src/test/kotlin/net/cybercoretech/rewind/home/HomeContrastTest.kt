package net.cybercoretech.rewind.home

import net.cybercoretech.rewind.pages.HomeSecondaryTextAlpha
import net.cybercoretech.rewind.theme.Contrast
import org.junit.Assert.assertTrue
import org.junit.Test

/** Spec 6.4: 4.5:1 for body text over the worst-case wallpaper (pure white) once the scrim is on it. */
class HomeContrastTest {
    private val white = 0xFFFFFF
    private val black = 0x000000

    private fun behindText(wallpaper: Int) = Contrast.composite(black, HomeScrimAlpha, wallpaper)

    @Test fun whiteBodyTextOnAWhiteWallpaperReaches4_5() {
        val ratio = Contrast.ratio(white, behindText(white))
        assertTrue("white text over white wallpaper + scrim $HomeScrimAlpha = $ratio", ratio >= 4.5)
    }

    @Test fun secondaryTextOnAWhiteWallpaperReaches4_5() {
        val bg = behindText(white)
        val text = Contrast.composite(white, HomeSecondaryTextAlpha, bg)
        val ratio = Contrast.ratio(text, bg)
        assertTrue("secondary text (alpha $HomeSecondaryTextAlpha) = $ratio", ratio >= 4.5)
    }

    @Test fun darkWallpapersStayFine() {
        assertTrue(Contrast.ratio(white, behindText(black)) >= 4.5)
    }
}

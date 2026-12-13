package net.cybercoretech.rewind.pages.widgets.retro

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot
import net.cybercoretech.rewind.model.RetroWidget
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.ui.PackLoad
import net.cybercoretech.rewind.theme.ui.widgetTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class RetroStillsTest {
    private fun pack(id: String): ThemePack {
        val read = { path: String -> File("../theme/src/main/assets/$path").takeIf { it.isFile }?.readText() }
        return (PackCatalog(read).load(id) as PackLoad.Ok).pack
    }

    private fun spec(kind: RetroWidget, w: Int, h: Int, packId: String = "plain", battery: BatteryState? = null): StillSpec {
        val p = pack(packId)
        return StillSpec(kind, p.widgetTokens(), p.surface.panel, w, h, battery)
    }

    private fun near(a: Color, b: Color, tol: Float = 40f) =
        maxOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue)) * 255 <= tol

    /** Pixels near [c] within the region [where]. */
    private fun ImageBitmap.count(c: Color, tol: Float = 40f, where: (Int, Int) -> Boolean = { _, _ -> true }): Int {
        val px = toPixelMap()
        var n = 0
        for (y in 0 until height) for (x in 0 until width) if (where(x, y) && px[x, y].alpha > 0.5f && near(px[x, y], c, tol)) n++
        return n
    }

    @Test fun stillIsDrawnAtRequestedSizeAndCapped() {
        assertEquals(320 to 160, drawStill(spec(RetroWidget.FLIP_CLOCK, 320, 160)).let { it.width to it.height })
        val big = drawStill(spec(RetroWidget.FLIP_CLOCK, 4000, 2000))
        assertTrue(maxOf(big.width, big.height) <= MAX_STILL_PX)
        assertEquals(2.0, big.width.toDouble() / big.height, 0.02)
    }

    @Test fun flipStillHasCardsButNoDigits() {
        for (id in listOf("plain", "phosphor")) {
            val s = spec(RetroWidget.FLIP_CLOCK, 320, 160, id)
            val img = drawStill(s)
            assertTrue("$id cards", img.count(s.tokens.background, 10f) >= 30)
            // Digits would be drawn in the text colour inside the cards (the middle of the image).
            val inner = { x: Int, y: Int -> x in 40..280 && y in 40..120 }
            assertEquals("$id digits", 0, img.count(s.tokens.text, 10f, inner))
        }
    }

    @Test fun lcdStillIsAnEmptyPanel() {
        // The system's TextClock draws the time over it; ghost segments would never line up with its font.
        val s = spec(RetroWidget.LCD_CLOCK, 320, 100, "phosphor")
        val img = drawStill(s)
        val ink = s.tokens.widgetInk(s.tokens.accent)
        assertEquals("no lit segment", 0, img.count(ink, 12f))
        val ghost = ink.copy(alpha = GHOST_ALPHA).compositeOver(s.tokens.surface)
        // Inside the panel only: its anti-aliased border can blend through the ghost colour.
        assertEquals("no ghost segment", 0, img.count(ghost, 4f) { x, y -> x in 24..296 && y in 24..76 })
    }

    @Test fun analogStillHasTicksButNoHands() {
        val s = spec(RetroWidget.ANALOG_CLOCK, 200, 200)
        val img = drawStill(s)
        val ink = s.tokens.surfaceText
        fun ring(lo: Float, hi: Float) = { x: Int, y: Int -> hypot(x - 100.0, y - 100.0).let { it >= lo * 100 && it <= hi * 100 } }
        // Inside the panel's inset the dial radius is a little under 100 px; hands would cross 0.3–0.45 r.
        assertEquals("no hands", 0, img.count(ink, 40f, ring(0.25f, 0.4f)))
        assertTrue("ticks", img.count(ink, 40f, ring(0.6f, 0.9f)) >= 30)
        // The cap is a separate layer over the system's hands, as in Rewind's own clock.
        assertEquals("no cap", 0, img.count(s.tokens.widgetInk(s.tokens.accentAlt), 30f, ring(0f, 0.06f)))
    }

    @Test fun batteryStillLightsSegmentsForLevel() {
        val st = BatteryState(76, charging = false)
        val s = spec(RetroWidget.BATTERY, 240, 100, battery = st)
        val img = drawStill(s)
        val px = img.toPixelMap()
        val fill = batteryFill(s.tokens, st)
        val centres = batterySegmentCentres(240, 100)
        assertEquals(10, centres.size)
        centres.forEachIndexed { i, (x, y) ->
            val lit = near(px[x, y], fill, 12f)
            assertEquals("segment $i", i < litSegments(76), lit)
        }
    }
}

package net.cybercoretech.rewind.theme.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.io.File
import net.cybercoretech.rewind.theme.Contrast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The drawer is the pack surface at 85 %, so the wallpaper shows a little, but never at the cost of readable names. */
class DrawerSurfaceTest {
    private val packs = PackCatalog { path -> File("src/main/assets/$path").takeIf { it.exists() }?.readText() }.all()

    private fun hex(s: String) = Color(0xFF000000L or s.substring(1).toLong(16))
    private fun Color.rgb() = toArgb() and 0xFFFFFF

    @Test fun everyBuiltInPackIsSeeThroughAt85() {
        for (pack in packs) {
            val alpha = drawerSurfaceAlpha(hex(pack.palette.surface), hex(pack.palette.surfaceText))
            assertEquals(pack.id, 0.85f, alpha, 0.001f)
        }
    }

    @Test fun namesStayReadableOverWhiteAndBlackWallpapers() {
        for (pack in packs) {
            val surface = hex(pack.palette.surface)
            val text = hex(pack.palette.surfaceText)
            val alpha = drawerSurfaceAlpha(surface, text)
            for (wall in listOf(0xFFFFFF, 0x000000)) {
                val ratio = Contrast.ratio(text.rgb(), Contrast.composite(surface.rgb(), alpha, wall))
                assertTrue("${pack.id} over ${"%06x".format(wall)}: $ratio", ratio >= 4.5)
            }
        }
    }

    @Test fun aPackThatNeedsMoreGetsMore() {
        // Mid-grey text on a mid-grey surface fails over white at 85 %: the drawer goes more opaque instead.
        val alpha = drawerSurfaceAlpha(Color(0xFF333333), Color(0xFFBBBBBB))
        assertTrue("alpha $alpha", alpha > 0.85f)
    }

    @Test fun watermarkKeepsNamesReadable() {
        // The Modules letter sits behind the names: accent at WATERMARK_ALPHA over the drawer, over white and black.
        for (pack in packs) {
            val surface = hex(pack.palette.surface)
            val text = hex(pack.palette.surfaceText)
            val accent = hex(pack.palette.accent)
            val alpha = drawerSurfaceAlpha(surface, text)
            for (wall in listOf(0xFFFFFF, 0x000000)) {
                val base = Contrast.composite(surface.rgb(), alpha, wall)
                val under = Contrast.composite(accent.rgb(), WATERMARK_ALPHA, base)
                val ratio = Contrast.ratio(text.rgb(), under)
                assertTrue("${pack.id} over ${"%06x".format(wall)}: $ratio", ratio >= 4.5)
            }
        }
    }
}

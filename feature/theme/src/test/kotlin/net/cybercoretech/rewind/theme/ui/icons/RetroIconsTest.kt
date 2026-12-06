package net.cybercoretech.rewind.theme.ui.icons

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class RetroIconsTest {
    private fun solid(cells: Int, ch: Char) = List(cells) { ch.toString().repeat(cells) }.joinToString("\n")

    @Test fun parsesAGrid() {
        val g = parseRetroGrid("# a comment\n.4\n4.\n", RETRO80_PALETTE)
        assertEquals(2, g.width)
        assertEquals(2, g.height)
        assertEquals(0, g.pixels[0])
        assertEquals(RETRO80_PALETTE.getValue('4'), g.pixels[1])
    }

    @Test fun badCharacterIsAnError() {
        val e = assertThrows(IllegalArgumentException::class.java) { parseRetroGrid("..\n.Z\n", RETRO80_PALETTE) }
        assertTrue(e.message, e.message!!.contains("'Z'") && e.message!!.contains("row 2"))
        assertThrows(IllegalArgumentException::class.java) { parseRetroGrid("...\n..\n", RETRO80_PALETTE) }
    }

    @Test fun artDrawsTheGridOnItsTile() {
        val icons = RetroIcons { solid(16, '4') }
        val bmp = icons.art(RetroEra.EIGHTIES, "phone", 72)!!
        assertEquals(RETRO80_PALETTE.getValue('4'), bmp.getPixel(36, 36))
        assertEquals(RETRO80_BORDER, bmp.getPixel(0, 0))
        val nineties = RetroIcons { solid(32, '0') }.art(RetroEra.NINETIES, "phone", 72)!!
        assertEquals(RETRO90_LIGHT, nineties.getPixel(0, 0))
        assertEquals(RETRO90_DARK, nineties.getPixel(71, 71))
    }

    @Test fun cellsHaveHardEdges() {
        val icons = RetroIcons { solid(16, '9') }
        val bmp = icons.art(RetroEra.EIGHTIES, "phone", 97)!!
        val allowed = RETRO80_PALETTE.values.toSet() + RETRO80_TILE + RETRO80_BORDER
        for (y in 0 until 97) for (x in 0 until 97) assertTrue("($x,$y) ${Integer.toHexString(bmp.getPixel(x, y))}", bmp.getPixel(x, y) in allowed)
    }

    @Test fun treatmentQuantisesToThePalette() {
        val icons = RetroIcons { null }
        val bmp = icons.treated(RetroEra.EIGHTIES, ColorDrawable(Color.rgb(250, 10, 10)), 72)
        assertEquals(RETRO80_PALETTE.getValue('4'), bmp.getPixel(36, 36))
        val nineties = icons.treated(RetroEra.NINETIES, ColorDrawable(Color.rgb(250, 10, 10)), 72)
        val allowed = RETRO90_PALETTE.values.toSet() + RETRO90_FACE + RETRO90_LIGHT + RETRO90_DARK + RETRO90_SHADE + RETRO90_HIGHLIGHT
        for (y in 0 until 72) for (x in 0 until 72) assertTrue(nineties.getPixel(x, y) in allowed)
    }

    @Test fun treatmentHandlesTransparentIcons() {
        val icons = RetroIcons { null }
        val bmp = icons.treated(RetroEra.EIGHTIES, ColorDrawable(Color.TRANSPARENT), 72)
        assertEquals(RETRO80_TILE, bmp.getPixel(36, 36))
        assertNotNull(icons.treated(RetroEra.NINETIES, ColorDrawable(Color.TRANSPARENT), 1))
    }

    @Test fun missingArtFallsBackToTreatment() {
        assertNull(RetroIcons { null }.art(RetroEra.EIGHTIES, "phone", 64))
        assertNull(RetroIcons { "..\nZZ" }.art(RetroEra.EIGHTIES, "phone", 64))
        assertNull("wrong size", RetroIcons { solid(8, '1') }.art(RetroEra.EIGHTIES, "phone", 64))
    }

    @Test fun bareArtHasTransparentCorners() {
        val eighties = RetroIcons { solid(16, '4') }.art(RetroEra.EIGHTIES, "phone", 72, bare = true)!!
        assertEquals(0, Color.alpha(eighties.getPixel(0, 0)))
        assertEquals(RETRO80_PALETTE.getValue('4'), eighties.getPixel(36, 36))
        val nineties = RetroIcons { solid(32, '0') }.art(RetroEra.NINETIES, "phone", 72, bare = true)!!
        assertEquals(0, Color.alpha(nineties.getPixel(0, 0)))
        assertEquals(0, Color.alpha(nineties.getPixel(71, 71)))
    }

    @Test fun bareTreatedHasTransparentCorners() {
        val icons = RetroIcons { null }
        for (era in RetroEra.entries) {
            val bmp = icons.treated(era, ColorDrawable(Color.rgb(250, 10, 10)), 72, bare = true)
            assertEquals("$era", 0, Color.alpha(bmp.getPixel(0, 0)))
            assertTrue("$era", Color.alpha(bmp.getPixel(36, 36)) > 0)
        }
    }
}

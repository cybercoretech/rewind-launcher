package net.cybercoretech.rewind.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PackValidationTest {
    private val plain = BuiltInPacks.PLAIN

    @Test fun plainIsValidWithScrim063() {
        assertNull(plain.validationError())
        assertEquals(0.63f, plain.scrimAlpha(), 0.001f)
        assertEquals(
            Palette("#000000", "#0b0b10", "#ffffff", "#ffffff", "#d9d9d9", "#ffffff", "#9b6bff", "#000000"),
            plain.palette,
        )
        assertEquals(PackFonts(PackFont.SYSTEM, PackFont.SYSTEM), plain.fonts)
        assertEquals(
            PackIcons(FrameShape.SQUIRCLE, "#ffffff", 0.08f, null, listOf("#22e6ff", "#9b6bff", "#ff2bd6"), false),
            plain.icons,
        )
        assertEquals(PackSurface(SurfaceEffect.NONE, PanelStyle.FLAT), plain.surface)
        assertEquals(PackMotion(PageTransition.SLIDE, ScrollerStyle.WAVE, false), plain.motion)
        assertEquals(IndicatorStyle.DOTS, plain.indicator)
        assertEquals("plain", plain.id)
        assertEquals(1, plain.schema)
    }

    @Test fun lowContrastTextFails() {
        val err = plain.copy(palette = plain.palette.copy(text = "#333333")).validationError()
        assertNotNull(err)
        assertTrue(err!!, err.contains("text"))
    }

    @Test fun bevelTitleBarChecked() {
        val p = plain.copy(
            palette = plain.palette.copy(accentAlt = "#ffffff"),
            surface = plain.surface.copy(panel = PanelStyle.BEVEL),
        )
        val err = p.validationError()
        assertNotNull(err)
        assertTrue(err!!, err.contains("title bar"))
    }

    @Test fun badHexAndIdRejected() {
        assertNotNull(plain.copy(palette = plain.palette.copy(text = "fff")).validationError())
        assertNotNull(plain.copy(id = "Neon Grid").validationError())
        assertNotNull(plain.copy(icons = plain.icons.copy(glyph = listOf("#22e6ff"))).validationError())
        assertNotNull(plain.copy(icons = plain.icons.copy(glyph = List(4) { "#22e6ff" })).validationError())
        assertNotNull(plain.copy(icons = plain.icons.copy(tileAlpha = 1.5f)).validationError())
    }

    @Test fun schemaMustBe1() {
        assertEquals("pack schema 2 is not supported", plain.copy(schema = 2).validationError())
    }
}

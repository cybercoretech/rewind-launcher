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

    @Test fun scrimAlphaOrMaxNeverThrows() {
        val bad = plain.copy(palette = plain.palette.copy(text = plain.palette.background))
        assertEquals(0.95f, bad.scrimAlphaOrMax(), 0.0001f)
        assertEquals(plain.scrimAlpha(), plain.scrimAlphaOrMax(), 0.0001f)
    }

    @Test fun readabilityProblemNamesTheFailingPair() {
        val p = plain.palette
        assertNull(plain.readabilityProblem())
        assertEquals(ReadabilityProblem.TEXT, plain.copy(palette = p.copy(text = "#000000")).readabilityProblem())
        assertEquals(ReadabilityProblem.MUTED_TEXT, plain.copy(palette = p.copy(textMuted = "#000000")).readabilityProblem())
        assertEquals(ReadabilityProblem.ACCENT, plain.copy(palette = p.copy(accent = "#000000")).readabilityProblem())
        assertEquals(ReadabilityProblem.PANEL_TEXT, plain.copy(palette = p.copy(surfaceText = p.surface)).readabilityProblem())
        assertEquals(
            ReadabilityProblem.BEVEL_TITLE,
            plain.copy(palette = p.copy(accentAlt = "#ffffff"), surface = plain.surface.copy(panel = PanelStyle.BEVEL)).readabilityProblem(),
        )
        assertEquals(ReadabilityProblem.OTHER, plain.copy(icons = plain.icons.copy(tile = "red")).readabilityProblem())
    }

    @Test fun drawableMeansWellFormedNotReadable() {
        assertTrue(plain.copy(palette = plain.palette.copy(text = "#000000")).isDrawable())
        assertEquals(false, plain.copy(palette = plain.palette.copy(accent = "#12")).isDrawable())
        assertEquals(false, plain.copy(icons = plain.icons.copy(glyph = listOf("#ffffff"))).isDrawable())
        assertEquals(false, plain.copy(icons = plain.icons.copy(tileAlpha = 2f)).isDrawable())
    }

    // Themes batch 1: the pattern opacity keeps text readable over the worst-case wallpapers.
    private val memphisLike = plain.copy(
        palette = Palette("#1b1b1f", "#fff3d6", "#1b1b1f", "#ffffff", "#f1e6c8", "#ffd23f", "#ff4f79", "#2ec4f0"),
        surface = PackSurface(SurfaceEffect.MEMPHIS, PanelStyle.FLAT),
    )

    private fun hex(s: String) = s.substring(1).toInt(16)

    private fun readableAt(pack: ThemePack, scrim: Float, a: Float): Boolean {
        val bg = hex(pack.palette.background)
        val checks = listOf(hex(pack.palette.text) to 4.5, hex(pack.palette.textMuted) to 4.5, hex(pack.palette.accent) to 3.0)
        return listOf(pack.palette.accent, pack.palette.accentAlt, pack.palette.glow).all { c ->
            listOf(0xFFFFFF, 0x000000).all { wall ->
                val under = Contrast.composite(hex(c), a, Contrast.composite(bg, scrim, wall))
                checks.all { (t, min) -> Contrast.ratio(t, under) >= min }
            }
        }
    }

    private fun readableAt(pack: ThemePack, layer: PatternLayer) = readableAt(pack, layer.scrim, layer.alpha)

    @Test fun patternLayerKeepsReadability() {
        val layer = memphisLike.patternLayer()
        assertTrue("$layer", layer.alpha >= PATTERN_ALPHA && layer.alpha <= PATTERN_MAX_ALPHA)
        assertTrue(readableAt(memphisLike, layer))
        if (layer.alpha < PATTERN_MAX_ALPHA) assertTrue("not the highest", !readableAt(memphisLike, layer.scrim, layer.alpha + 0.01f))
    }

    @Test fun patternLayerRaisesTheScrimOnlyAsFarAsNeeded() {
        val layer = memphisLike.patternLayer()
        assertTrue("raised: $layer", layer.scrim > memphisLike.scrimAlpha())
        assertTrue("one step less would not fit the pattern", !readableAt(memphisLike, layer.scrim - 0.01f, PATTERN_ALPHA))
    }

    @Test fun patternLayerNeverLowersTheScrim() {
        for (pack in listOf(plain, memphisLike, memphisLike.copy(palette = memphisLike.palette.copy(background = "#1d0f33")))) {
            assertTrue(pack.patternLayer().scrim >= pack.scrimAlpha())
        }
    }

    @Test fun patternLayerNeverThrowsOnInvalidDrawable() {
        val bad = memphisLike.copy(palette = memphisLike.palette.copy(text = "#222222"))
        assertNotNull(bad.validationError())
        val layer = bad.patternLayer()
        assertTrue(layer.alpha in 0f..PATTERN_MAX_ALPHA && layer.scrim <= 0.95f)
    }

    @Test fun patternLayerOfUndrawablePackIsNoPattern() {
        val broken = memphisLike.copy(palette = memphisLike.palette.copy(accent = "#12"))
        assertEquals(0f, broken.patternLayer().alpha, 0f)
    }
}

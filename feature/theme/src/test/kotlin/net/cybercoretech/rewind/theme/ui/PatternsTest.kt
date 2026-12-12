package net.cybercoretech.rewind.theme.ui

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.testing.Capturer
import net.cybercoretech.rewind.theme.Contrast
import net.cybercoretech.rewind.theme.SurfaceEffect
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.patternLayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val SHAPE_EFFECTS = listOf(SurfaceEffect.MEMPHIS, SurfaceEffect.CONFETTI, SurfaceEffect.TRACKING, SurfaceEffect.STARFIELD, SurfaceEffect.BUBBLES)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "mdpi") // 1 dp == 1 px
class PatternsTest {
    @get:Rule val rule = createComposeRule()

    @Before fun animationsOff() {
        val ctx: Context = ApplicationProvider.getApplicationContext()
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private val cap by lazy { Capturer(rule) }

    @Test fun layoutIsDeterministic() {
        for (style in SHAPE_EFFECTS) {
            val a = patternShapes(style, 1000f, 2250f, 2.5f)
            assertTrue("$style has shapes", a.size > 10)
            assertEquals(a, patternShapes(style, 1000f, 2250f, 2.5f))
        }
    }

    @Test fun layoutIsStableAcrossSizes() {
        for (style in SHAPE_EFFECTS) {
            fun inCorner(list: List<PatternShape>) = list.filter { it.centre.x < 300f && it.centre.y < 300f }
            val portrait = inCorner(patternShapes(style, 360f, 800f, 1f))
            val landscape = inCorner(patternShapes(style, 800f, 360f, 1f))
            assertTrue(portrait.isNotEmpty())
            assertEquals("$style reshuffled on rotation", portrait, landscape)
        }
    }

    @Test fun emptyCanvasHasNoShapes() {
        assertEquals(emptyList<PatternShape>(), patternShapes(SurfaceEffect.MEMPHIS, 0f, 0f, 1f))
        assertEquals(emptyList<PatternShape>(), patternShapes(SurfaceEffect.CONFETTI, 300f, 0f, 3f))
        assertEquals(emptyList<PatternShape>(), patternShapes(SurfaceEffect.NONE, 300f, 300f, 1f))
        assertEquals(emptyList<PatternShape>(), patternShapes(SurfaceEffect.TRACKING, 0f, 500f, 1f))
        assertEquals(emptyList<PatternShape>(), patternShapes(SurfaceEffect.STARFIELD, 500f, 500f, 0f))
        assertEquals(emptyList<PatternShape>(), patternShapes(SurfaceEffect.BUBBLES, 500f, 0f, 2f))
        // The LCD grid is lines, not shapes.
        assertEquals(emptyList<PatternShape>(), patternShapes(SurfaceEffect.LCD, 300f, 300f, 1f))
    }

    /** Batch 2: tape tracking is bands of red and cyan dashes, each with a ghost of the other colour, and light noise. */
    @Test fun trackingIsBandsOfFringedDashes() {
        val shapes = patternShapes(SurfaceEffect.TRACKING, 400f, 900f, 1f)
        val dashes = shapes.filter { it.kind == ShapeKind.DASH }
        assertTrue(dashes.size > 10)
        assertEquals(setOf(0, 1), dashes.map { it.colour }.toSet())
        assertEquals(setOf(2), shapes.filter { it.kind == ShapeKind.FLECK }.map { it.colour }.toSet())
        assertTrue(shapes.all { it.rotation == 0f })
        // Every dash has its ghost: same row, 2 dp to the side, the other colour.
        val main = dashes.filter { d -> dashes.any { g -> g.centre.y == d.centre.y && g.centre.x == d.centre.x + 2f && g.colour == 1 - d.colour } }
        assertEquals(dashes.size, main.size * 2)
        // Bands, not a wash: most 20 dp rows have no dash at all.
        val bandRows = dashes.map { (it.centre.y / 20f).toInt() }.toSet()
        assertTrue("$bandRows", bandRows.size in 3..(900 / 20 / 2))
    }

    /** Batch 3: unrotated bubbles (highlights all face the same way), a few sparkles, every mark inside its 80 dp cell. */
    @Test fun bubblesAreUnrotatedBubblesAndAFewSparklesInsideTheirCells() {
        val shapes = patternShapes(SurfaceEffect.BUBBLES, 400f, 900f, 1f)
        assertTrue(shapes.size > 20)
        assertTrue(shapes.all { it.rotation == 0f })
        assertEquals(setOf(ShapeKind.BUBBLE, ShapeKind.SPARKLE), shapes.map { it.kind }.toSet())
        assertTrue(shapes.count { it.kind == ShapeKind.SPARKLE } * 2 < shapes.size)
        assertEquals(setOf(0, 1, 2), shapes.map { it.colour }.toSet())
        for (sh in shapes) {
            // Bubbles reach radius + half their 2 dp ring; sparkles twice the radius.
            val reach = if (sh.kind == ShapeKind.SPARKLE) sh.radius * 2 else sh.radius + 1f
            val col = (sh.centre.x / 80f).toInt()
            val row = (sh.centre.y / 80f).toInt()
            assertTrue("$sh leaves its cell", sh.centre.x - reach >= col * 80f && sh.centre.x + reach <= (col + 1) * 80f)
            assertTrue("$sh leaves its cell", sh.centre.y - reach >= row * 80f && sh.centre.y + reach <= (row + 1) * 80f)
        }
    }

    @Test fun starfieldIsAxisAlignedPixelStarsAndAFewSparkles() {
        val shapes = patternShapes(SurfaceEffect.STARFIELD, 400f, 900f, 1f)
        assertTrue(shapes.all { it.rotation == 0f })
        assertEquals(setOf(ShapeKind.PIXEL_STAR, ShapeKind.SPARKLE), shapes.map { it.kind }.toSet())
        val sparkles = shapes.count { it.kind == ShapeKind.SPARKLE }
        assertTrue("$sparkles of ${shapes.size}", sparkles * 4 < shapes.size)
        assertEquals(setOf(0, 1, 2), shapes.map { it.colour }.toSet())    }

    @Test fun memphisUsesItsOwnKindsAndAllThreeColours() {
        val shapes = patternShapes(SurfaceEffect.MEMPHIS, 400f, 900f, 1f)
        assertEquals(setOf(0, 1, 2), shapes.map { it.colour }.toSet())
        assertEquals(setOf(ShapeKind.SQUIGGLE, ShapeKind.TRIANGLE, ShapeKind.DOT, ShapeKind.HALF_RING), shapes.map { it.kind }.toSet())
    }

    @Test fun confettiIsDenserAndUsesItsOwnKinds() {
        val memphis = patternShapes(SurfaceEffect.MEMPHIS, 400f, 900f, 1f)
        val confetti = patternShapes(SurfaceEffect.CONFETTI, 400f, 900f, 1f)
        assertTrue("${confetti.size} vs ${memphis.size}", confetti.size > 2 * memphis.size)
        assertEquals(setOf(ShapeKind.STRIP, ShapeKind.SPECK, ShapeKind.WEDGE), confetti.map { it.kind }.toSet())
        assertEquals(setOf(0, 1, 2), confetti.map { it.colour }.toSet())
    }

    private fun backdrops(pack: ThemePack, w: Int, h: Int): Pair<net.cybercoretech.rewind.testing.Pixels, net.cybercoretech.rewind.testing.Pixels> {
        cap.setContent {
            RewindTheme(pack, plainFont = false, reducedMotion = false) {
                Column {
                    Box(Modifier.size(w.dp, h.dp).background(Color.White).packBackdrop(RewindTheme.current).testTag("white"))
                    Box(Modifier.size(w.dp, h.dp).background(Color.Black).packBackdrop(RewindTheme.current).testTag("black"))
                }
            }
        }
        return cap.capture(rule.onNodeWithTag("white")) to cap.capture(rule.onNodeWithTag("black"))
    }

    @Test fun memphisDrawsShapesOverItsRaisedScrim() = drawsShapes("memphis")
    @Test fun mallRatDrawsShapesOverItsRaisedScrim() = drawsShapes("mall-rat")
    @Test fun memphisKeepsTextReadableAtEveryPixel() = readable("memphis")
    @Test fun mallRatKeepsTextReadableAtEveryPixel() = readable("mall-rat")
    @Test fun vhsDrawsTrackingOverItsScrim() = drawsShapes("vhs", minFraction = 1f / 200)
    @Test fun arcadeDrawsStarsOverItsScrim() = drawsShapes("arcade", minFraction = 1f / 200)
    @Test fun vhsKeepsTextReadableAtEveryPixel() = readable("vhs")
    @Test fun lcdPocketKeepsTextReadableAtEveryPixel() = readable("lcd-pocket")
    @Test fun arcadeKeepsTextReadableAtEveryPixel() = readable("arcade")
    @Test fun y2kChromeDrawsBubblesOverItsScrim() = drawsShapes("y2k-chrome", minFraction = 1f / 200)
    @Test fun y2kChromeKeepsTextReadableAtEveryPixel() = readable("y2k-chrome")

    /** The LCD grid shows, but leaves most of the wallpaper's light through: about a third of pixels are grid. */
    @Test fun lcdGridCoversAboutAThird() {
        val pack = bundledPack("lcd-pocket")
        val (white, _) = backdrops(pack, w, h)
        val scrim = Color(android.graphics.Color.parseColor(pack.palette.background))
            .copy(alpha = pack.patternLayer().scrim).compositeOverWhite()
        var grid = 0
        for (y in 0 until h) for (x in 0 until w) if (!near(white[x, y], scrim)) grid++
        val share = grid.toFloat() / (w * h)
        assertTrue("grid share $share", share in 0.25f..0.40f)
    }

    /** A zero-size box must not hang the LCD line loops or throw. */
    @Test fun lcdDrawsNothingOnAnEmptyBox() {
        cap.setContent {
            RewindTheme(bundledPack("lcd-pocket"), plainFont = false, reducedMotion = false) {
                Box(Modifier.size(0.dp, 0.dp).packBackdrop(RewindTheme.current).testTag("empty"))
            }
        }
        rule.onNodeWithTag("empty").assertExists()
    }

    private val w = 160
    private val h = 200

    private fun drawsShapes(id: String, minFraction: Float = 1f / 50) {
        val pack = bundledPack(id)
        val (white, _) = backdrops(pack, w, h)
        val scrim = Color(android.graphics.Color.parseColor(pack.palette.background))
            .copy(alpha = pack.patternLayer().scrim).compositeOverWhite()
        var plain = 0
        var shape = 0
        for (y in 0 until h) for (x in 0 until w) if (near(white[x, y], scrim)) plain++ else shape++
        assertTrue("$id: most pixels are the raised scrim ($plain)", plain > w * h / 2)
        assertTrue("$id: some pixels are shapes ($shape)", shape > w * h * minFraction)
    }

    private fun readable(id: String) {
        val pack = bundledPack(id)
        val (white, black) = backdrops(pack, w, h)
        val p = pack.palette
        val checks = listOf(p.text to 4.45, p.textMuted to 4.45, p.accent to 2.95) // 0.05 slack for pixel rounding
        for (px in listOf(white, black)) for (y in 0 until h) for (x in 0 until w) {
            val c = px[x, y].toArgb() and 0xFFFFFF
            for ((t, min) in checks) {
                val r = Contrast.ratio(t.substring(1).toInt(16), c)
                assertTrue("$id ($x,$y) ${Integer.toHexString(c)} vs $t = $r", r >= min)
            }
        }
    }

    private fun Color.compositeOverWhite() = Color(
        red * alpha + (1 - alpha), green * alpha + (1 - alpha), blue * alpha + (1 - alpha),
    )

    private fun near(a: Color, b: Color) =
        kotlin.math.abs(a.red - b.red) < 0.01f && kotlin.math.abs(a.green - b.green) < 0.01f && kotlin.math.abs(a.blue - b.blue) < 0.01f
}

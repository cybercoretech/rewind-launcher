package net.cybercoretech.rewind.theme.ui

import net.cybercoretech.rewind.testing.Capturer
import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import kotlin.math.abs
import net.cybercoretech.rewind.theme.SurfaceEffect
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.scrimAlpha
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "mdpi") // 1 dp == 1 px
class SurfacesTest {
    @get:Rule val rule = createComposeRule()

    @Before fun animationsOff() {
        val ctx: Context = ApplicationProvider.getApplicationContext()
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private val cap by lazy { Capturer(rule) }

    private fun backdropPixels(pack: ThemePack, w: Int, h: Int) = run {
        cap.setContent {
            RewindTheme(pack, plainFont = false, reducedMotion = false) {
                Box(Modifier.size(w.dp, h.dp).background(Color.White).packBackdrop(RewindTheme.current).testTag("box"))
            }
        }
        cap.capture(rule.onNodeWithTag("box"))
    }

    private fun close(a: Color, b: Color) =
        abs(a.red - b.red) < 0.01f && abs(a.green - b.green) < 0.01f && abs(a.blue - b.blue) < 0.01f

    @Test
    fun scanlinesDarkenEveryThirdDp() {
        val px = backdropPixels(bundledPack("phosphor"), 100, 30)
        for (y in 0 until 30 step 3) {
            assertTrue("row $y should be darker than ${y + 1}", px[50, y].luminance() < px[50, y + 1].luminance())
        }
        assertEquals(px[50, 1], px[50, 2])
        assertEquals(px[50, 1], px[50, 4])
    }

    /** Neon Grid's colours with the editor's Horizon grid backdrop, which the built-in theme no longer uses. */
    private fun horizonPack() =
        bundledPack("neon-grid").let { it.copy(surface = it.surface.copy(effect = SurfaceEffect.HORIZON_GRID)) }

    @Test
    fun neonGridDrawsNothingOverTheWallpaperButItsScrim() {
        val px = backdropPixels(bundledPack("neon-grid"), 100, 100)
        for (y in 0 until 100) for (x in 0 until 100) assertTrue("($x,$y) differs from (0,0)", close(px[x, y], px[0, 0]))
    }

    @Test
    fun horizonGridOnlyInBottom35Percent() {
        val pack = horizonPack()
        val px = backdropPixels(pack, 100, 100)
        val scrim = androidx.compose.ui.graphics.Color(
            android.graphics.Color.parseColor(pack.palette.background),
        ).copy(alpha = pack.scrimAlpha()).compositeOver(Color.White)
        for (y in 0 until 64) for (x in 0 until 100) {
            assertTrue("($x,$y) ${px[x, y]} != scrim $scrim", close(px[x, y], scrim))
        }
        var differs = false
        for (y in 66 until 100) for (x in 0 until 100) if (!close(px[x, y], scrim)) differs = true
        assertTrue("expected grid lines below y=66", differs)
    }

    @Test
    fun horizonGridDrawsAllEightRows() {
        val px = backdropPixels(horizonPack(), 100, 400)
        val scrim = Color(android.graphics.Color.parseColor(bundledPack("neon-grid").palette.background))
            .copy(alpha = bundledPack("neon-grid").scrimAlpha()).compositeOver(Color.White)
        // Columns picked so no diagonal crosses all four at the same y: only full-width rows qualify.
        val xs = listOf(13, 31, 64, 87)
        var runs = 0
        var inRun = false
        for (y in 0 until 400) {
            val bright = xs.all { !close(px[it, y], scrim) }
            if (bright && !inRun) runs++
            inRun = bright
        }
        assertEquals(8, runs)
    }

    @Test
    fun flatAndGlowPanelsRoundCornersAndGlowBordersEdge() {
        val flat = net.cybercoretech.rewind.theme.BuiltInPacks.PLAIN
        val glow = bundledPack("phosphor")
        cap.setContent {
            androidx.compose.foundation.layout.Column {
                RewindTheme(flat, plainFont = false, reducedMotion = false) {
                    PackPanel(Modifier.size(100.dp, 60.dp).testTag("flat")) {}
                }
                RewindTheme(glow, plainFont = false, reducedMotion = false) {
                    PackPanel(Modifier.size(100.dp, 60.dp).testTag("glow")) {}
                }
            }
        }
        for ((pack, tag) in listOf(flat to "flat", glow to "glow")) {
            val surface = Color(android.graphics.Color.parseColor(pack.palette.surface))
            val px = cap.capture(rule.onNodeWithTag(tag))
            assertTrue("$tag corner (0,0) is outside the 16 dp radius", !close(px[0, 0], surface))
            assertTrue("$tag centre is surface", close(px[50, 30], surface))
            if (tag == "glow") assertTrue("glow border on the top edge differs from surface", !close(px[50, 0], surface))
            else assertTrue("flat has no border", close(px[50, 0], surface))
        }
    }

    @Test
    fun bevelPanelHasTitleBar() {
        val pack = bundledPack("beveled")
        cap.setContent {
            RewindTheme(pack, plainFont = false, reducedMotion = false) {
                PackPanel(Modifier.size(120.dp, 80.dp).testTag("panel"), title = "Settings") {}
            }
        }
        rule.onNodeWithText("Settings").assertExists()
        val px = cap.capture(rule.onNodeWithTag("panel"))
        val light = Color(0xFFC0C0C0).let { lerpTo(it, Color.White) }
        val dark = Color(0xFFC0C0C0).let { lerpTo(it, Color.Black) }
        assertTrue("(1,1) ${px[1, 1]} should be light $light", close(px[1, 1], light))
        assertTrue("(118,78) ${px[118, 78]} should be dark $dark", close(px[118, 78], dark))
        // The 28 dp title bar sits inside the 2 dp bevel, so (4,4) is the accentAlt bar.
        assertTrue(close(px[4, 4], Color(0xFF000080)))
    }

    @Test
    fun bevelTitleBarIsAHeading() {
        cap.setContent {
            RewindTheme(bundledPack("beveled"), plainFont = false, reducedMotion = false) {
                PackPanel(Modifier.size(120.dp, 80.dp), title = "Settings") {}
            }
        }
        rule.onNodeWithText("Settings").assert(
            androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Heading),
        )
    }

    private fun lerpTo(a: Color, b: Color) = Color((a.red + b.red) / 2, (a.green + b.green) / 2, (a.blue + b.blue) / 2)
    private fun Color.luminance() = 0.2126f * red + 0.7152f * green + 0.0722f * blue
}

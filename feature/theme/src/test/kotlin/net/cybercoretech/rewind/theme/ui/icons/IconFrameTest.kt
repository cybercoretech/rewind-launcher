package net.cybercoretech.rewind.theme.ui.icons

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.FrameShape
import net.cybercoretech.rewind.theme.PackIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "mdpi")
class IconFrameTest {
    private fun icons(frame: FrameShape, tile: String = "#336699", alpha: Float = 1f, border: String? = null) =
        PackIcons(frame, tile, alpha, border, listOf("#ffffff"), scanlines = false)

    private fun lum(c: Int) = Color.red(c) * 0.3 + Color.green(c) * 0.59 + Color.blue(c) * 0.11

    @Test
    fun squircleCornerIsTransparent() {
        val bmp = renderFramed(icons(FrameShape.SQUIRCLE), 96) { _, _ -> }
        assertEquals(0, Color.alpha(bmp.getPixel(0, 0)))
        assertEquals(255, Color.alpha(bmp.getPixel(48, 48)))
    }

    @Test
    fun circleAndSquareCorners() {
        assertEquals(0, Color.alpha(renderFramed(icons(FrameShape.CIRCLE), 96) { _, _ -> }.getPixel(3, 3)))
        // 8 % corner = 7.7 px: the very corner pixel is cut, a pixel 10 px in is not.
        val square = renderFramed(icons(FrameShape.SQUARE), 96) { _, _ -> }
        assertEquals(0, Color.alpha(square.getPixel(0, 0)))
        assertEquals(255, Color.alpha(square.getPixel(10, 10)))
    }

    @Test
    fun tileAlphaIsApplied() {
        val bmp = renderFramed(BuiltInPacks.PLAIN.icons, 96) { _, _ -> } // Plain: tileAlpha 0.08
        assertEquals(Math.round(255 * 0.08f), Color.alpha(bmp.getPixel(48, 48)))
    }

    @Test
    fun borderIsOneFortyEighthOfTheSize() {
        val bmp = renderFramed(icons(FrameShape.SQUARE, tile = "#000000", border = "#ff0000"), 96) { _, _ -> }
        assertEquals(Color.RED, bmp.getPixel(48, 1)) // 96 / 48 = 2 px wide
        assertEquals(Color.RED, bmp.getPixel(1, 48))
        assertEquals(Color.BLACK, bmp.getPixel(48, 4))
    }

    @Test
    fun bevelEdgesLightTopDarkBottom() {
        val tile = Color.parseColor("#c0c0c0")
        val bmp = renderFramed(icons(FrameShape.BEVEL, tile = "#c0c0c0"), 96) { _, _ -> }
        assertTrue(lum(bmp.getPixel(1, 1)) > lum(tile))
        assertTrue(lum(bmp.getPixel(94, 94)) < lum(tile))
        assertEquals(tile, bmp.getPixel(48, 48))
        assertEquals(255, Color.alpha(bmp.getPixel(0, 0))) // square corners
    }

    @Test
    fun contentRectIs62PercentForGlyphsAnd72ForSystemIcons() {
        var glyphRect: Rect? = null
        var systemRect: Rect? = null
        renderFramed(icons(FrameShape.SQUIRCLE), 96) { _, r -> glyphRect = r }
        renderFramed(icons(FrameShape.SQUIRCLE), 96, GLYPH_INNER) { _, r -> glyphRect = r }
        renderFramed(icons(FrameShape.SQUIRCLE), 96, SYSTEM_INNER) { _, r -> systemRect = r }
        assertEquals(60, glyphRect!!.width())
        assertEquals(69, systemRect!!.width())
        assertEquals(glyphRect!!.left, 96 - glyphRect!!.right)
        assertTrue(kotlin.math.abs(systemRect!!.top - (96 - systemRect!!.bottom)) <= 1)
    }

    @Test
    fun scanlinesCutGlyph() {
        val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        val solid = ColorDrawable(Color.WHITE)
        drawGlyph(Canvas(bmp), Rect(0, 0, 96, 96), solid, listOf(Color.RED), scanlines = true)
        for (k in 0 until 12) {
            val y = k * 96 / 12
            assertEquals("row $y should be cut", 0, Color.alpha(bmp.getPixel(48, y)))
            assertEquals("row ${y + 4} should be intact", 255, Color.alpha(bmp.getPixel(48, y + 4)))
        }
    }

    @Test
    fun withoutScanlinesTheGlyphIsSolid() {
        val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        drawGlyph(Canvas(bmp), Rect(0, 0, 96, 96), ColorDrawable(Color.WHITE), listOf(Color.RED), scanlines = false)
        assertEquals(255, Color.alpha(bmp.getPixel(48, 0)))
        assertEquals(255, Color.alpha(bmp.getPixel(48, 8)))
    }

    @Test
    fun glyphIsFilledWithATopLeftToBottomRightGradient() {
        val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        drawGlyph(Canvas(bmp), Rect(0, 0, 96, 96), ColorDrawable(Color.WHITE), listOf(Color.RED, Color.BLUE), scanlines = false)
        assertTrue(Color.red(bmp.getPixel(2, 2)) > 200 && Color.blue(bmp.getPixel(2, 2)) < 60)
        assertTrue(Color.blue(bmp.getPixel(93, 93)) > 200 && Color.red(bmp.getPixel(93, 93)) < 60)
        // The top-right corner sits on the 50 % isoline of a diagonal gradient: a mix of both stops.
        assertTrue(Color.red(bmp.getPixel(93, 2)) in 80..180)
    }

    @Test
    fun glyphKeepsTheVectorsTransparency() {
        val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        val half = object : android.graphics.drawable.Drawable() {
            override fun draw(canvas: Canvas) {
                canvas.drawRect(bounds.left.toFloat(), bounds.top.toFloat(), bounds.exactCenterX(), bounds.bottom.toFloat(),
                    android.graphics.Paint().apply { color = Color.WHITE })
            }
            override fun setAlpha(alpha: Int) = Unit
            override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) = Unit
            @Deprecated("Deprecated in Java") override fun getOpacity() = android.graphics.PixelFormat.TRANSLUCENT
        }
        drawGlyph(Canvas(bmp), Rect(0, 0, 96, 96), half, listOf(Color.GREEN), scanlines = false)
        assertEquals(255, Color.alpha(bmp.getPixel(10, 40)))
        assertEquals(0, Color.alpha(bmp.getPixel(80, 40)))
    }

    @Test
    fun duotoneUsesOnlyTheTwoTones() {
        val dark = Color.rgb(20, 0, 60)
        val light = Color.rgb(255, 120, 220)
        val src = android.graphics.Bitmap.createBitmap(4, 1, android.graphics.Bitmap.Config.ARGB_8888)
        src.setPixel(0, 0, Color.RED); src.setPixel(1, 0, Color.GREEN); src.setPixel(2, 0, Color.WHITE)
        src.setPixel(3, 0, Color.argb(128, 0, 0, 255))
        val out = duotone(src, dark, light)
        for (x in 0 until 4) {
            val c = out.getPixel(x, 0)
            val t = (Color.red(c) - Color.red(dark)).toDouble() / (Color.red(light) - Color.red(dark))
            val expG = Color.green(dark) + t * (Color.green(light) - Color.green(dark))
            val expB = Color.blue(dark) + t * (Color.blue(light) - Color.blue(dark))
            assertTrue("pixel $x off the tone line", Math.abs(Color.green(c) - expG) <= 3 && Math.abs(Color.blue(c) - expB) <= 3)
        }
        assertEquals(light, out.getPixel(2, 0))
        assertEquals(128, Color.alpha(out.getPixel(3, 0)))
    }
}

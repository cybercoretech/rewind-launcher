package net.cybercoretech.rewind.theme.ui.icons

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "mdpi")
class GlyphAssetsTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val names = listOf(
        "phone", "messages", "contacts", "camera", "gallery", "browser", "settings", "clock", "calendar", "mail",
        "maps", "music", "files", "store", "calculator", "notes", "recorder", "wallet", "health", "devices",
    )

    @Suppress("DiscouragedApi")
    private fun drawableId(glyph: String) = ctx.resources.getIdentifier("rw_glyph_$glyph", "drawable", ctx.packageName)

    @Test
    fun everyGlyphExistsAndIsListed() {
        val assets = File("../../ASSETS.md").readText()
        for (n in names) {
            assertTrue("rw_glyph_$n has no drawable", drawableId(n) != 0)
            assertTrue("rw_glyph_$n missing from ASSETS.md", assets.contains("rw_glyph_$n"))
        }
        assertTrue(assets.contains("original, drawn for Rewind, GPL-3.0-or-later"))
        val filter = File("src/main/res/xml/rewind_appfilter.xml").readText()
        val used = Regex("""drawable="([^"]+)"""").findAll(filter).map { it.groupValues[1] }.toSet()
        assertTrue(used.isNotEmpty())
        for (d in used) assertTrue("appfilter names unknown drawable $d", d.removePrefix("rw_glyph_") in names && d.startsWith("rw_glyph_"))
        assertEquals(20, File("src/main/res/drawable").listFiles { f -> f.name.startsWith("rw_glyph_") }!!.size)
    }

    @Test
    fun everyGlyphIsWhiteBoldAndStaysTwoUnitsFromTheEdges() {
        val size = 240 // 10 px per viewport unit
        for (n in names) {
            val d = assertNotNull_(ctx.getDrawable(drawableId(n)), n)
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            d.setBounds(0, 0, size, size)
            d.draw(Canvas(bmp))
            var minX = size; var minY = size; var maxX = -1; var maxY = -1; var covered = 0
            for (y in 0 until size) for (x in 0 until size) {
                val p = bmp.getPixel(x, y)
                if (Color.alpha(p) > 8) {
                    minX = minOf(minX, x); maxX = maxOf(maxX, x); minY = minOf(minY, y); maxY = maxOf(maxY, y); covered++
                    assertTrue("$n has a non-white pixel", Color.red(p) > 250 && Color.green(p) > 250 && Color.blue(p) > 250)
                }
            }
            val m = 19 // 2 units minus one pixel of anti-aliasing
            assertTrue("$n touches the safe margin: $minX,$minY..$maxX,$maxY", minX >= m && minY >= m && maxX < size - m && maxY < size - m)
            assertTrue("$n is too thin or empty (${covered * 100 / (size * size)} % covered)", covered > size * size * 12 / 100)
            assertTrue("$n is too heavy", covered < size * size * 60 / 100)
            assertTrue("$n spans less than 12 units", maxX - minX > 120 || maxY - minY > 120)
        }
    }

    private fun <T> assertNotNull_(v: T?, msg: String): T { assertNotNull(msg, v); return v!! }
}

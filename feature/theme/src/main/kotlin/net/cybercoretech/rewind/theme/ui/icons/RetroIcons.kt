package net.cybercoretech.rewind.theme.ui.icons

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.Drawable
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/** The two built-in retro styles: drawings [cells] wide, read from `retro/<dir>/<glyph>.txt`. */
enum class RetroEra(val cells: Int, val dir: String, internal val pad: Int) {
    EIGHTIES(16, "80s", 1),
    NINETIES(32, "90s", 2),
}

/** A parsed drawing: [pixels] row by row as ARGB, 0 where clear. */
class RetroGrid(val width: Int, val height: Int, val pixels: IntArray)

/** Rewind's own 16 colours for the 80s drawings: `0`–`9`, `a`–`f`. */
val RETRO80_PALETTE: Map<Char, Int> = palette(
    0x000000, 0xFFFFFF, 0x7A7A7A, 0xC8C8C8, 0xC0262D, 0xFF7A45, 0xFFD23F, 0x2E9E44,
    0x8AE65C, 0x1F5FD1, 0x5EC8FF, 0x7B3FC4, 0xFF5EC8, 0x7A4A24, 0xE8B48A, 0x134A52,
)

/** The 90s drawings' 16 colours (the common desktop set of the time): `0`–`9`, `a`–`f`. */
val RETRO90_PALETTE: Map<Char, Int> = palette(
    0x000000, 0xFFFFFF, 0xC0C0C0, 0x808080, 0x000080, 0x0000FF, 0x008080, 0x00FFFF,
    0x800000, 0xFF0000, 0x808000, 0xFFFF00, 0x008000, 0x00FF00, 0x800080, 0xFF00FF,
)

/** The 80s tile: black inside a one-cell border. */
val RETRO80_TILE: Int = Color.BLACK
val RETRO80_BORDER: Int = Color.rgb(0x3C, 0x3C, 0x58)

/** The 90s tile: a grey face raised by a two-cell bevel, light top-left and dark bottom-right. */
val RETRO90_FACE: Int = Color.rgb(0xC0, 0xC0, 0xC0)
val RETRO90_LIGHT: Int = Color.WHITE
val RETRO90_HIGHLIGHT: Int = Color.rgb(0xDF, 0xDF, 0xDF)
val RETRO90_SHADE: Int = Color.rgb(0x80, 0x80, 0x80)
val RETRO90_DARK: Int = Color.rgb(0x40, 0x40, 0x40)

private fun palette(vararg rgb: Int): Map<Char, Int> =
    "0123456789abcdef".toList().zip(rgb.map { Color.rgb(it shr 16 and 0xFF, it shr 8 and 0xFF, it and 0xFF) }).toMap()

/**
 * Parses a drawing: one row per line, one character per cell, `.` clear, any other character a [palette] key. Blank
 * lines and lines starting with `#` are skipped. Throws [IllegalArgumentException] for an unknown character or rows of
 * different lengths.
 */
fun parseRetroGrid(text: String, palette: Map<Char, Int>): RetroGrid {
    val rows = text.lines().map { it.trimEnd() }.filter { it.isNotEmpty() && !it.startsWith("#") }
    require(rows.isNotEmpty()) { "no rows" }
    val width = rows[0].length
    val pixels = IntArray(width * rows.size)
    rows.forEachIndexed { y, row ->
        require(row.length == width) { "row ${y + 1} is ${row.length} wide, not $width" }
        row.forEachIndexed { x, ch ->
            pixels[y * width + x] = if (ch == '.') 0 else palette[ch] ?: throw IllegalArgumentException("unknown '$ch' in row ${y + 1}")
        }
    }
    return RetroGrid(width, rows.size, pixels)
}

private val BAYER = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
private const val DITHER_SPREAD = 48f
private const val NINETIES_OWN = 24

/**
 * Draws the Retro 80s and 90s icons: a drawing ([art]) or an app's own icon in the era's style ([treated]), on the
 * era's tile, cell by cell with hard edges. [read] gives a drawing's text by asset path, or null.
 */
class RetroIcons(private val read: (String) -> String?) {
    private val grids = ConcurrentHashMap<String, Any>()
    private object Missing

    /** [glyph]'s drawing for [era] on its tile at [size], or null when the drawing is missing or malformed. */
    fun art(era: RetroEra, glyph: String, size: Int, bare: Boolean = false): Bitmap? {
        val path = "retro/${era.dir}/$glyph.txt"
        val grid = grids.getOrPut(path) {
            runCatching { parseRetroGrid(read(path)!!, era.palette()) }.getOrNull()
                ?.takeIf { it.width == era.cells && it.height == era.cells } ?: Missing
        } as? RetroGrid ?: return null
        return compose(era, grid.pixels, size, bare)
    }

    /**
     * [own] (an app's own icon) in [era]'s style: 80s pixels in the palette, 90s dithered on the beveled tile.
     * [bare] (here and in [art]) leaves the tile out: transparent around the drawing.
     */
    fun treated(era: RetroEra, own: Drawable, size: Int, bare: Boolean = false): Bitmap {
        val n = if (era == RetroEra.EIGHTIES) era.cells else NINETIES_OWN
        val small = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val saved = android.graphics.Rect(own.bounds)
        own.setBounds(0, 0, n, n)
        own.draw(Canvas(small))
        own.bounds = saved
        val colours = era.palette().values.toList()
        val cells = IntArray(era.cells * era.cells)
        val offset = (era.cells - n) / 2
        for (y in 0 until n) for (x in 0 until n) {
            val p = small.getPixel(x, y)
            if (Color.alpha(p) < 128) continue
            val d = if (era == RetroEra.NINETIES) ((BAYER[(y % 4) * 4 + x % 4] + 0.5f) / 16f - 0.5f) * DITHER_SPREAD else 0f
            cells[(y + offset) * era.cells + x + offset] = nearest(colours, Color.red(p) + d, Color.green(p) + d, Color.blue(p) + d)
        }
        return compose(era, cells, size, bare)
    }

    private fun compose(era: RetroEra, art: IntArray, size: Int, bare: Boolean): Bitmap {
        val t = era.cells + 2 * era.pad
        val tile = IntArray(t * t) { i -> if (bare) 0 else tileColour(era, i % t, i / t, t) }
        for (y in 0 until era.cells) for (x in 0 until era.cells) {
            val c = art[y * era.cells + x]
            val at = (y + era.pad) * t + x + era.pad
            if (c != 0) tile[at] = c
            // The 90s drop shadow: a dithered cell down-right of the drawing, on the face.
            else if (era == RetroEra.NINETIES && x > 0 && y > 0 && art[(y - 1) * era.cells + x - 1] != 0 && (x + y) % 2 == 0) tile[at] = RETRO90_SHADE
        }
        val s = size.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply { isAntiAlias = false; isFilterBitmap = false }
        val edges = IntArray(t + 1) { (it * s.toFloat() / t).roundToInt() }
        for (y in 0 until t) for (x in 0 until t) {
            if (edges[x + 1] == edges[x] || edges[y + 1] == edges[y]) continue
            if (tile[y * t + x] == 0) continue
            paint.color = tile[y * t + x]
            canvas.drawRect(edges[x].toFloat(), edges[y].toFloat(), edges[x + 1].toFloat(), edges[y + 1].toFloat(), paint)
        }
        return bitmap
    }

    private fun tileColour(era: RetroEra, x: Int, y: Int, t: Int): Int = when (era) {
        RetroEra.EIGHTIES -> if (x == 0 || y == 0 || x == t - 1 || y == t - 1) RETRO80_BORDER else RETRO80_TILE
        RetroEra.NINETIES -> when {
            x == t - 1 || y == t - 1 -> RETRO90_DARK
            x == 0 || y == 0 -> RETRO90_LIGHT
            x == t - 2 || y == t - 2 -> RETRO90_SHADE
            x == 1 || y == 1 -> RETRO90_HIGHLIGHT
            else -> RETRO90_FACE
        }
    }
}

private fun RetroEra.palette() = if (this == RetroEra.EIGHTIES) RETRO80_PALETTE else RETRO90_PALETTE

private fun nearest(colours: List<Int>, r: Float, g: Float, b: Float): Int = colours.minBy {
    val dr = Color.red(it) - r
    val dg = Color.green(it) - g
    val db = Color.blue(it) - b
    dr * dr + dg * dg + db * db
}

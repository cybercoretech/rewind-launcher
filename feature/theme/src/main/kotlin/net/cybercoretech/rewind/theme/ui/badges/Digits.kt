package net.cybercoretech.rewind.theme.ui.badges

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope

// Digits drawn in code, so the retro badges need no font files: a seven-segment display and a 3×5 pixel font.

/** Width of one glyph as a share of its height. */
internal const val LED_GLYPH_WIDTH = 0.55f
internal const val PIXEL_GLYPH_WIDTH = 0.6f
/** Gap between glyphs as a share of their height. */
internal const val GLYPH_GAP = 0.18f

/** Segments a–g lit per digit, as bits: a=1 (top), b=2 (top right), c=4 (bottom right), d=8 (bottom), e=16, f=32, g=64. */
private val SEGMENTS = intArrayOf(0x3F, 0x06, 0x5B, 0x4F, 0x66, 0x6D, 0x7D, 0x07, 0x7F, 0x6F)

/** Rows of three pixels, top to bottom, most significant bit on the left. */
private val PIXELS: Map<Char, IntArray> = mapOf(
    '0' to intArrayOf(7, 5, 5, 5, 7), '1' to intArrayOf(2, 6, 2, 2, 7), '2' to intArrayOf(7, 1, 7, 4, 7),
    '3' to intArrayOf(7, 1, 7, 1, 7), '4' to intArrayOf(5, 5, 7, 1, 1), '5' to intArrayOf(7, 4, 7, 1, 7),
    '6' to intArrayOf(7, 4, 7, 5, 7), '7' to intArrayOf(7, 1, 1, 1, 1), '8' to intArrayOf(7, 5, 7, 5, 7),
    '9' to intArrayOf(7, 5, 7, 1, 7), '+' to intArrayOf(0, 2, 7, 2, 0),
)

/** Total width of [text] at glyph height [h]. */
internal fun digitsWidth(text: String, h: Float, glyphWidth: Float): Float =
    if (text.isEmpty()) 0f else text.length * glyphWidth * h + (text.length - 1) * GLYPH_GAP * h

/** Draws [text] (digits and `+`) as lit seven-segment strokes, glyph height [h], starting at [origin]. */
internal fun DrawScope.drawLed(text: String, origin: Offset, h: Float, color: Color) {
    val w = LED_GLYPH_WIDTH * h
    val stroke = h * 0.13f
    var x = origin.x
    for (ch in text) {
        val top = origin.y
        val mid = origin.y + h / 2
        val bottom = origin.y + h
        val l = x + stroke / 2
        val r = x + w - stroke / 2
        fun seg(a: Offset, b: Offset) = drawLine(color, a, b, stroke, StrokeCap.Round)
        if (ch == '+') {
            seg(Offset(l, mid), Offset(r, mid))
            seg(Offset((l + r) / 2, mid - (r - l) / 2), Offset((l + r) / 2, mid + (r - l) / 2))
        } else {
            val bits = SEGMENTS[ch - '0']
            if (bits and 1 != 0) seg(Offset(l, top), Offset(r, top))
            if (bits and 2 != 0) seg(Offset(r, top), Offset(r, mid))
            if (bits and 4 != 0) seg(Offset(r, mid), Offset(r, bottom))
            if (bits and 8 != 0) seg(Offset(l, bottom), Offset(r, bottom))
            if (bits and 16 != 0) seg(Offset(l, mid), Offset(l, bottom))
            if (bits and 32 != 0) seg(Offset(l, top), Offset(l, mid))
            if (bits and 64 != 0) seg(Offset(l, mid), Offset(r, mid))
        }
        x += w + GLYPH_GAP * h
    }
}

/** Draws [text] (digits and `+`) in the 3×5 pixel font, glyph height [h], starting at [origin]. */
internal fun DrawScope.drawPixels(text: String, origin: Offset, h: Float, color: Color) {
    val cell = h / 5f
    var x = origin.x
    for (ch in text) {
        val rows = PIXELS[ch] ?: continue
        rows.forEachIndexed { row, bits ->
            for (col in 0 until 3) {
                if (bits and (4 shr col) != 0) {
                    drawRect(color, Offset(x + col * cell, origin.y + row * cell), Size(cell, cell))
                }
            }
        }
        x += PIXEL_GLYPH_WIDTH * h + GLYPH_GAP * h
    }
}

package net.cybercoretech.rewind.theme.ui.icons

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import kotlin.math.max
import kotlin.math.roundToInt
import net.cybercoretech.rewind.theme.FrameShape
import net.cybercoretech.rewind.theme.PackIcons

/** Share of the tile a glyph occupies. */
const val GLYPH_INNER = 0.62f

/** Share of the tile a system (or icon-pack) icon occupies. */
const val SYSTEM_INNER = 0.72f

private const val SQUIRCLE_CORNER = 0.22f
private const val SQUARE_CORNER = 0.08f
private const val BORDER_DIV = 48f
private const val BEVEL_DIV = 24f
private const val SCANLINE_PERIOD_DIV = 12f

private fun lerpToward(color: Int, target: Int): Int = Color.rgb(
    (Color.red(color) + Color.red(target)) / 2,
    (Color.green(color) + Color.green(target)) / 2,
    (Color.blue(color) + Color.blue(target)) / 2,
)

/**
 * Draws the pack's tile into a new [size] x [size] bitmap: the [PackIcons.frame] shape filled with [PackIcons.tile] at
 * [PackIcons.tileAlpha], a border of 1/48 of the size when the pack has one, then calls [content] with the centred inner
 * rectangle ([innerFraction] of the size: [GLYPH_INNER] for a glyph, [SYSTEM_INNER] for an app icon).
 *
 * `BEVEL` is square with light top-left and dark bottom-right edges of 1/24 of the size (the same look as the bevel panel).
 */
fun renderFramed(
    icons: PackIcons,
    size: Int,
    innerFraction: Float = GLYPH_INNER,
    content: (Canvas, Rect) -> Unit,
): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val s = size.toFloat()
    val tile = Color.parseColor(icons.tile)
    val alpha = (icons.tileAlpha.coerceIn(0f, 1f) * 255f).roundToInt()
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tile; this.alpha = alpha }

    val shape = framePath(icons.frame, RectF(0f, 0f, s, s))
    canvas.drawPath(shape, fill)

    if (icons.frame == FrameShape.BEVEL) {
        val e = s / BEVEL_DIV
        val edge = Paint()
        edge.color = lerpToward(tile, Color.WHITE); edge.alpha = alpha
        canvas.drawRect(0f, 0f, s, e, edge)
        canvas.drawRect(0f, 0f, e, s, edge)
        edge.color = lerpToward(tile, Color.BLACK); edge.alpha = alpha
        canvas.drawRect(0f, s - e, s, s, edge)
        canvas.drawRect(s - e, 0f, s, s, edge)
    }

    icons.border?.let {
        val stroke = s / BORDER_DIV
        val half = stroke / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = stroke; color = Color.parseColor(it)
        }
        canvas.drawPath(framePath(icons.frame, RectF(half, half, s - half, s - half)), paint)
    }

    val inner = (s * innerFraction).roundToInt()
    val left = (size - inner) / 2
    val top = (size - inner) / 2
    canvas.save()
    content(canvas, Rect(left, top, left + inner, top + inner))
    canvas.restore()
    return bitmap
}

private fun framePath(frame: FrameShape, r: RectF): Path = Path().apply {
    val side = r.width()
    when (frame) {
        FrameShape.SQUIRCLE -> addRoundRect(r, side * SQUIRCLE_CORNER, side * SQUIRCLE_CORNER, Path.Direction.CW)
        FrameShape.SQUARE -> addRoundRect(r, side * SQUARE_CORNER, side * SQUARE_CORNER, Path.Direction.CW)
        FrameShape.CIRCLE -> addOval(r, Path.Direction.CW)
        FrameShape.BEVEL -> addRect(r, Path.Direction.CW)
    }
}

/**
 * Fills [glyph] (a white vector) with a top-left to bottom-right linear gradient over [stops], inside [rect] of [canvas].
 * With [scanlines], rows 1/48 high are cleared every 1/12 of the rect's width, starting at its top edge.
 *
 * The glyph is drawn into its own layer, tinted through `SRC_IN` and cut through `DST_OUT`, so the cuts never touch the
 * frame underneath. The drawable's bounds are restored afterwards.
 */
fun drawGlyph(canvas: Canvas, rect: Rect, glyph: Drawable, stops: List<Int>, scanlines: Boolean) {
    val w = rect.width()
    val h = rect.height()
    if (w <= 0 || h <= 0) return
    val layer = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val lc = Canvas(layer)

    val savedBounds = Rect(glyph.bounds)
    glyph.setBounds(0, 0, w, h)
    glyph.draw(lc)
    glyph.bounds = savedBounds

    val colors = when (stops.size) {
        0 -> intArrayOf(Color.WHITE, Color.WHITE)
        1 -> intArrayOf(stops[0], stops[0])
        else -> stops.toIntArray()
    }
    val tint = Paint().apply {
        shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), colors, null, Shader.TileMode.CLAMP)
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
    }
    lc.drawRect(0f, 0f, w.toFloat(), h.toFloat(), tint)

    if (scanlines) {
        val cut = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT); color = Color.BLACK }
        val period = w / SCANLINE_PERIOD_DIV
        val thickness = max(1f, w / BORDER_DIV)
        for (k in 0 until SCANLINE_PERIOD_DIV.toInt()) {
            val y = k * period
            lc.drawRect(0f, y, w.toFloat(), y + thickness, cut)
        }
    }
    canvas.drawBitmap(layer, rect.left.toFloat(), rect.top.toFloat(), null)
    layer.recycle()
}

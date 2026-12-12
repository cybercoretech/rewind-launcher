package net.cybercoretech.rewind.theme.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import net.cybercoretech.rewind.theme.SurfaceEffect

/**
 * The shapes the pattern effects are made of: Memphis uses squiggles to half rings, confetti strips to wedges, tape
 * tracking dashes and flecks, the starfield pixel stars and sparkles, Y2K bubbles and sparkles.
 */
internal enum class ShapeKind { SQUIGGLE, TRIANGLE, DOT, HALF_RING, STRIP, SPECK, WEDGE, DASH, FLECK, PIXEL_STAR, SPARKLE, BUBBLE }

/** One shape of a backdrop pattern, in pixels. [colour] indexes accent, accentAlt, glow. */
internal data class PatternShape(val kind: ShapeKind, val centre: Offset, val radius: Float, val rotation: Float, val colour: Int)

private class PatternSpec(
    val cellDp: Float,
    val seed: Int,
    val skipEvery: Int,
    val kinds: List<ShapeKind>,
    val radiusDp: ClosedFloatingPointRange<Float>,
    /** Pixel art stays axis-aligned. */
    val rotates: Boolean = true,
)

private val MEMPHIS = PatternSpec(76f, 0x4d454d, 5, listOf(ShapeKind.SQUIGGLE, ShapeKind.TRIANGLE, ShapeKind.DOT, ShapeKind.HALF_RING), 13f..18f)
private val CONFETTI = PatternSpec(26f, 0x434f4e, 4, listOf(ShapeKind.STRIP, ShapeKind.SPECK, ShapeKind.WEDGE), 3.5f..6f)

/** One sparkle for every six pixel stars; the radius is the pixel star's side, a sparkle reaches twice as far. */
private val STARFIELD = PatternSpec(
    34f, 0x535446, 3, List(6) { ShapeKind.PIXEL_STAR } + ShapeKind.SPARKLE, 1.5f..4f, rotates = false,
)

/**
 * Three bubbles for every sparkle. A sparkle reaches twice the radius, at most 20 dp: the cell margin (0.25 × 80 dp),
 * so no mark leaves its cell. Unrotated, so every bubble's highlight faces the same way.
 */
private val BUBBLES = PatternSpec(
    80f, 0x59324b, 3, List(3) { ShapeKind.BUBBLE } + ShapeKind.SPARKLE, 6f..10f, rotates = false,
)

private const val TRACK_SEED = 0x564853
private const val TRACK_ROW_DP = 20f
private const val TRACK_COLUMN_DP = 32f
private const val TRACK_BAND_EVERY = 4
private const val TRACK_GHOST_DP = 2f
private const val LCD_PERIOD_DP = 6f
/** Shapes keep inside the middle half of their cell, so no two ever touch. */
private const val CELL_MARGIN = 0.25f

/** A fixed integer hash: the same cell always gets the same shape, on every device and every draw. */
private fun hash(col: Int, row: Int, seed: Int, salt: Int): Int {
    var h = col * 73856093 xor (row * 19349663) xor (seed * 83492791) xor (salt * 2654435761L.toInt())
    h = h xor (h ushr 13)
    h *= 0x5bd1e995
    h = h xor (h ushr 15)
    return h and 0x7fffffff
}

private fun unit(col: Int, row: Int, seed: Int, salt: Int) = (hash(col, row, seed, salt) % 1000) / 1000f

/**
 * The pattern for [style] on a [width] × [height] px canvas: a grid of cells anchored at the top-left, one shape per
 * cell (some left empty), everything picked by a fixed hash of the cell. A bigger canvas only adds cells, so what was
 * on screen stays put. Empty for any other effect or an empty canvas.
 */
internal fun patternShapes(style: SurfaceEffect, width: Float, height: Float, density: Float): List<PatternShape> {
    if (width <= 0f || height <= 0f || density <= 0f) return emptyList()
    val spec = when (style) {
        SurfaceEffect.MEMPHIS -> MEMPHIS
        SurfaceEffect.CONFETTI -> CONFETTI
        SurfaceEffect.STARFIELD -> STARFIELD
        SurfaceEffect.BUBBLES -> BUBBLES
        SurfaceEffect.TRACKING -> return trackingShapes(width, height, density)
        else -> return emptyList()
    }
    val cell = spec.cellDp * density
    val cols = (width / cell).toInt() + 1
    val rows = (height / cell).toInt() + 1
    val out = ArrayList<PatternShape>(cols * rows)
    for (row in 0 until rows) for (col in 0 until cols) {
        if (hash(col, row, spec.seed, 0) % spec.skipEvery == 0) continue
        val span = 1f - 2 * CELL_MARGIN
        val centre = Offset(
            (col + CELL_MARGIN + span * unit(col, row, spec.seed, 1)) * cell,
            (row + CELL_MARGIN + span * unit(col, row, spec.seed, 2)) * cell,
        )
        if (centre.x >= width || centre.y >= height) continue
        val r = spec.radiusDp.start + (spec.radiusDp.endInclusive - spec.radiusDp.start) * unit(col, row, spec.seed, 3)
        out += PatternShape(
            kind = spec.kinds[hash(col, row, spec.seed, 4) % spec.kinds.size],
            centre = centre,
            radius = r * density,
            rotation = if (spec.rotates) (hash(col, row, spec.seed, 5) % 24) * 15f else 0f,
            colour = hash(col, row, spec.seed, 6) % 3,
        )
    }
    return out
}

/**
 * Tape tracking: 20 dp rows anchored at the top. One row in four is a band: a dash of 8–28 dp in most 32 dp columns,
 * red or cyan, with a ghost of the other colour 2 dp to the right (drawn first, so the dash sits on top). Other rows get
 * a rare short fleck of noise in the third colour. Like the grid patterns, a bigger canvas only adds marks.
 */
private fun trackingShapes(width: Float, height: Float, density: Float): List<PatternShape> {
    val rowH = TRACK_ROW_DP * density
    val colW = TRACK_COLUMN_DP * density
    val cols = (width / colW).toInt() + 1
    val rows = (height / rowH).toInt() + 1
    val out = ArrayList<PatternShape>()
    for (row in 0 until rows) {
        val band = hash(0, row, TRACK_SEED, 7) % TRACK_BAND_EVERY == 0
        val y = (row + 0.3f + 0.4f * unit(0, row, TRACK_SEED, 8)) * rowH
        if (y >= height) continue
        for (col in 0 until cols) {
            val x = (col + 0.2f + 0.6f * unit(col, row, TRACK_SEED, 1)) * colW
            if (x >= width) continue
            if (band) {
                if (hash(col, row, TRACK_SEED, 0) % 5 == 0) continue
                val half = (4f + 10f * unit(col, row, TRACK_SEED, 3)) * density
                val colour = hash(col, row, TRACK_SEED, 6) % 2
                out += PatternShape(ShapeKind.DASH, Offset(x + TRACK_GHOST_DP * density, y), half, 0f, 1 - colour)
                out += PatternShape(ShapeKind.DASH, Offset(x, y), half, 0f, colour)
            } else if (hash(col, row, TRACK_SEED, 0) % 9 == 0) {
                val half = (1f + 1.5f * unit(col, row, TRACK_SEED, 3)) * density
                out += PatternShape(ShapeKind.FLECK, Offset(x, y), half, 0f, 2)
            }
        }
    }
    return out
}

/**
 * The LCD grid: 1 dp lines every 6 dp both ways from the top-left, in [colour], laid down as one layer at [alpha] so
 * crossings never get darker or lighter than a single line.
 */
internal fun DrawScope.drawLcdGrid(colour: Color, alpha: Float) {
    if (alpha <= 0f || size.width <= 0f || size.height <= 0f || density <= 0f) return
    val period = LCD_PERIOD_DP * density
    val line = density
    val canvas = drawContext.canvas
    canvas.saveLayer(Rect(Offset.Zero, size), Paint().apply { this.alpha = alpha })
    var x = 0f
    while (x < size.width) {
        drawRect(colour, Offset(x, 0f), Size(line, size.height))
        x += period
    }
    var y = 0f
    while (y < size.height) {
        drawRect(colour, Offset(0f, y), Size(size.width, line))
        y += period
    }
    canvas.restore()
}

/**
 * Draws [shapes] in full colour into one layer, then lays that layer down at [alpha]: overlapping strokes never stack
 * up past [alpha], which is what keeps text over the pattern readable.
 */
internal fun DrawScope.drawPattern(shapes: List<PatternShape>, colours: List<Color>, alpha: Float) {
    if (shapes.isEmpty() || alpha <= 0f) return
    val canvas = drawContext.canvas
    canvas.saveLayer(Rect(Offset.Zero, size), Paint().apply { this.alpha = alpha })
    for (s in shapes) drawShape(s, colours[s.colour])
    canvas.restore()
}

private fun DrawScope.drawShape(s: PatternShape, colour: Color) {
    val r = s.radius
    val stroke = Stroke(width = 3f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
    rotate(s.rotation, pivot = s.centre) {
        val c = s.centre
        when (s.kind) {
            ShapeKind.SQUIGGLE -> {
                val path = Path().apply {
                    moveTo(c.x - r, c.y)
                    for (i in 1..5) lineTo(c.x - r + i * (2 * r / 5), c.y + if (i % 2 == 1) -r * 0.35f else r * 0.35f)
                }
                drawPath(path, colour, style = stroke)
            }
            ShapeKind.TRIANGLE -> drawPath(triangle(c, r * 0.9f), colour, style = stroke)
            ShapeKind.DOT -> drawCircle(colour, r * 0.55f, c)
            ShapeKind.HALF_RING -> drawArc(
                colour, 180f, 180f, false,
                topLeft = Offset(c.x - r * 0.8f, c.y - r * 0.8f), size = Size(r * 1.6f, r * 1.6f), style = Stroke(3.5f * density, cap = StrokeCap.Round),
            )
            ShapeKind.STRIP -> withTransform({}) {
                drawRoundRect(
                    colour, topLeft = Offset(c.x - r * 0.3f, c.y - r), size = Size(r * 0.6f, r * 2f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(r * 0.3f),
                )
            }
            ShapeKind.SPECK -> drawCircle(colour, r * 0.5f, c)
            ShapeKind.WEDGE -> drawPath(triangle(c, r), colour)
            ShapeKind.DASH -> drawRect(colour, Offset(c.x - r, c.y - 1.5f * density), Size(2 * r, 3f * density))
            ShapeKind.FLECK -> drawRect(colour, Offset(c.x - r, c.y - 0.75f * density), Size(2 * r, 1.5f * density))
            ShapeKind.PIXEL_STAR -> drawRect(colour, Offset(c.x - r / 2, c.y - r / 2), Size(r, r))
            ShapeKind.SPARKLE -> drawPath(sparkle(c, r * 2f), colour)
            ShapeKind.BUBBLE -> {
                drawCircle(colour, r, c, style = Stroke(2f * density))
                // The gloss: a short arc up and to the left, inside the ring.
                val h = r * 0.6f
                drawArc(
                    colour, 200f, 50f, false, topLeft = Offset(c.x - h, c.y - h), size = Size(2 * h, 2 * h),
                    style = Stroke(1.5f * density, cap = StrokeCap.Round),
                )
            }
        }
    }
}

/** A four-point star: long points up, down and to the sides, pinched to a quarter between them. */
private fun sparkle(c: Offset, r: Float) = Path().apply {
    val inner = r * 0.25f
    moveTo(c.x, c.y - r)
    lineTo(c.x + inner, c.y - inner)
    lineTo(c.x + r, c.y)
    lineTo(c.x + inner, c.y + inner)
    lineTo(c.x, c.y + r)
    lineTo(c.x - inner, c.y + inner)
    lineTo(c.x - r, c.y)
    lineTo(c.x - inner, c.y - inner)
    close()
}

private fun triangle(c: Offset, r: Float) = Path().apply {
    moveTo(c.x, c.y - r)
    lineTo(c.x + r * 0.866f, c.y + r * 0.5f)
    lineTo(c.x - r * 0.866f, c.y + r * 0.5f)
    close()
}

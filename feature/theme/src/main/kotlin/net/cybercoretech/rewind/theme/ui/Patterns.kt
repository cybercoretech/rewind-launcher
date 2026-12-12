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

/** The shapes the two pattern effects are made of: Memphis uses the first four, confetti the last three. */
internal enum class ShapeKind { SQUIGGLE, TRIANGLE, DOT, HALF_RING, STRIP, SPECK, WEDGE }

/** One shape of a backdrop pattern, in pixels. [colour] indexes accent, accentAlt, glow. */
internal data class PatternShape(val kind: ShapeKind, val centre: Offset, val radius: Float, val rotation: Float, val colour: Int)

private class PatternSpec(val cellDp: Float, val seed: Int, val skipEvery: Int, val kinds: List<ShapeKind>, val radiusDp: ClosedFloatingPointRange<Float>)

private val MEMPHIS = PatternSpec(76f, 0x4d454d, 5, listOf(ShapeKind.SQUIGGLE, ShapeKind.TRIANGLE, ShapeKind.DOT, ShapeKind.HALF_RING), 13f..18f)
private val CONFETTI = PatternSpec(26f, 0x434f4e, 4, listOf(ShapeKind.STRIP, ShapeKind.SPECK, ShapeKind.WEDGE), 3.5f..6f)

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
    val spec = when (style) {
        SurfaceEffect.MEMPHIS -> MEMPHIS
        SurfaceEffect.CONFETTI -> CONFETTI
        else -> return emptyList()
    }
    if (width <= 0f || height <= 0f || density <= 0f) return emptyList()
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
            rotation = (hash(col, row, spec.seed, 5) % 24) * 15f,
            colour = hash(col, row, spec.seed, 6) % 3,
        )
    }
    return out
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
        }
    }
}

private fun triangle(c: Offset, r: Float) = Path().apply {
    moveTo(c.x, c.y - r)
    lineTo(c.x + r * 0.866f, c.y + r * 0.5f)
    lineTo(c.x - r * 0.866f, c.y + r * 0.5f)
    close()
}

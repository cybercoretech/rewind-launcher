package net.cybercoretech.rewind.theme.ui.folders

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** How far along each edge a corner's softening reaches, as a share of the edge. */
private const val SOFT = 0.16f

/**
 * A shape whose path is built by [build] once per size: folders ask for their outline on every draw, and a path
 * (unions for Cloud, a copied mask for Match icons) is too dear to rebuild each frame. Drawn on the main thread only.
 */
internal class CachedPathShape(private val build: Path.(Size) -> Unit) : Shape {
    private var lastSize: Size? = null
    private var last: Outline? = null

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        last?.takeIf { size == lastSize }?.let { return it }
        return Outline.Generic(Path().apply { build(size) }).also { last = it; lastSize = size }
    }
}

/** A polygon through [points] (in a unit box), scaled to fill the layout and centred, with softened corners. */
private fun softPolygon(points: List<Offset>, soft: Float = SOFT): Shape = CachedPathShape { size ->
    val fitted = fit(points)
    val p = fitted.map { Offset(it.x * size.width, it.y * size.height) }
    val n = p.size
    fun lerp(a: Offset, b: Offset, t: Float) = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
    val start = lerp(p[n - 1], p[0], 1 - soft)
    moveTo(start.x, start.y)
    for (i in 0 until n) {
        val prev = p[(i - 1 + n) % n]
        val next = p[(i + 1) % n]
        val a = lerp(p[i], prev, soft)
        val b = lerp(p[i], next, soft)
        lineTo(a.x, a.y)
        quadraticTo(p[i].x, p[i].y, b.x, b.y)
    }
    close()
}

/** Scales [points] uniformly so their bounds fill the unit box along the longer side, centred. */
private fun fit(points: List<Offset>): List<Offset> {
    val minX = points.minOf { it.x }; val maxX = points.maxOf { it.x }
    val minY = points.minOf { it.y }; val maxY = points.maxOf { it.y }
    val scale = 1f / maxOf(maxX - minX, maxY - minY)
    val dx = (1f - (maxX - minX) * scale) / 2f
    val dy = (1f - (maxY - minY) * scale) / 2f
    return points.map { Offset((it.x - minX) * scale + dx, (it.y - minY) * scale + dy) }
}

/** [n] points on a circle of radius [r] round the unit box's centre, the first at [startDeg] (0 = right, -90 = top). */
private fun ring(n: Int, startDeg: Float, r: (Int) -> Float = { 0.5f }): List<Offset> = List(n) { i ->
    val a = (startDeg + 360f * i / n) * PI.toFloat() / 180f
    Offset(0.5f + r(i) * cos(a), 0.5f + r(i) * sin(a))
}

internal val PentagonShape = softPolygon(ring(5, -90f))
internal val HexagonShape = softPolygon(ring(6, 0f))
internal val OctagonShape = softPolygon(ring(8, 22.5f), soft = 0.2f)
internal val DiamondShape = softPolygon(ring(4, -90f))
internal val StarShape = softPolygon(ring(10, -90f) { if (it % 2 == 0) 0.5f else 0.25f }, soft = 0.12f)
internal val ShieldShape = softPolygon(
    listOf(Offset(0f, 0f), Offset(1f, 0f), Offset(1f, 0.55f), Offset(0.5f, 1f), Offset(0f, 0.55f)),
)

/** A flat base with three bumps on top: two circles and a larger middle one over a rounded slab. */
internal val CloudShape: Shape = CachedPathShape { size ->
    val w = size.width; val h = size.height
    fun circle(cx: Float, cy: Float, r: Float) = Path().apply { addOval(Rect(Offset(cx * w, cy * h), r * minOf(w, h))) }
    val base = Path().apply {
        addRoundRect(androidx.compose.ui.geometry.RoundRect(0.04f * w, 0.56f * h, 0.96f * w, 0.88f * h, androidx.compose.ui.geometry.CornerRadius(0.16f * h)))
    }
    var cloud = Path.combine(PathOperation.Union, base, circle(0.28f, 0.58f, 0.22f))
    cloud = Path.combine(PathOperation.Union, cloud, circle(0.54f, 0.42f, 0.3f))
    cloud = Path.combine(PathOperation.Union, cloud, circle(0.78f, 0.6f, 0.19f))
    addPath(cloud, Offset(0f, 0.02f * h))
}

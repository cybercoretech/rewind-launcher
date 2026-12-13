package net.cybercoretech.rewind.pages.widgets.retro

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.RewindTokens

/** The battery is shown as ten segments, lit up to [level] rounded up (1 % lights one). */
internal fun litSegments(level: Int): Int = (level.coerceIn(0, 100) + 9) / 10

/** The fill colour: the glow while charging, the second accent at 15 % or less, else the accent (all made readable). */
internal fun batteryFill(t: RewindTokens, s: BatteryState): Color = t.widgetInk(
    when {
        s.charging -> t.glow
        s.level <= 15 -> t.accentAlt
        else -> t.accent
    },
)

/** A segmented battery with a nub and the percentage beside it; a bolt while charging. [state] null: not known yet. */
@Composable
internal fun BatteryWidget(state: BatteryState?) {
    val theme = RewindTheme.current
    val t = theme.tokens
    val outline = t.surfaceText
    val fill = state?.let { batteryFill(t, it) } ?: outline
    val lit = state?.let { litSegments(it.level) } ?: 0
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val fontSize = with(LocalDensity.current) { (minOf(maxHeight * 0.55f, maxWidth * 0.22f)).toSp() }
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Canvas(Modifier.weight(1f).fillMaxHeight().padding(vertical = 4.dp)) {
                // Always battery-shaped: about twice as wide as tall, centred in whatever room the tile gives.
                val h0 = minOf(size.height, size.width / 2.1f)
                translate(top = (size.height - h0) / 2) { drawBattery(Size(size.width, h0), state, outline, fill, lit, t.surface) }
            }
            Text(
                state?.let { "${it.level}%" } ?: "--%",
                color = t.surfaceText,
                fontFamily = theme.display,
                fontSize = fontSize,
                maxLines = 1,
            )
        }
    }
}

/** The ten segment boxes of a battery drawn in a [size] box (left to right). */
internal fun batterySegmentRects(size: Size): List<Rect> {
    val stroke = (size.height * 0.08f).coerceAtLeast(2f)
    val body = Size(size.width - size.width * 0.06f, size.height)
    val inset = stroke * 2
    val gap = stroke * 0.6f
    val segW = (body.width - inset * 2 - gap * 9) / 10
    val segH = body.height - inset * 2
    return (0 until 10).map { i -> Rect(Offset(inset + i * (segW + gap), inset), Size(segW, segH)) }
}

/** The battery body, nub, lit segments and bolt in a [size] box. */
internal fun DrawScope.drawBattery(size: Size, state: BatteryState?, outline: Color, fill: Color, lit: Int, panel: Color) {
    val stroke = (size.height * 0.08f).coerceAtLeast(2f)
    val nubW = size.width * 0.06f
    val body = Size(size.width - nubW, size.height)
    drawRoundRect(outline, Offset(stroke / 2, stroke / 2), Size(body.width - stroke, body.height - stroke), CornerRadius(stroke * 1.5f), style = Stroke(stroke))
    drawRect(outline, Offset(body.width, size.height * 0.3f), Size(nubW, size.height * 0.4f))
    val inset = stroke * 2
    val segs = batterySegmentRects(size)
    val segH = segs[0].height
    for (i in 0 until lit) drawRect(fill, segs[i].topLeft, segs[i].size)
    if (state?.charging == true) {
        // A bolt across the middle, in the panel colour so it reads on the lit segments.
        val cx = body.width / 2
        val h = segH * 0.9f
        val top = inset + (segH - h) / 2
        val w = h * 0.5f
        val bolt = Path().apply {
            moveTo(cx + w * 0.15f, top)
            lineTo(cx - w * 0.5f, top + h * 0.55f)
            lineTo(cx - w * 0.02f, top + h * 0.55f)
            lineTo(cx - w * 0.15f, top + h)
            lineTo(cx + w * 0.5f, top + h * 0.42f)
            lineTo(cx + w * 0.02f, top + h * 0.42f)
            close()
        }
        drawPath(bolt, panel)
        drawPath(bolt, outline, style = Stroke(stroke * 0.5f))
    }
}

package net.cybercoretech.rewind.pages.widgets.retro

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import net.cybercoretech.rewind.model.RetroWidget
import net.cybercoretech.rewind.theme.PanelStyle
import net.cybercoretech.rewind.theme.ui.RewindTokens

/** The longest side of a still image, in pixels: larger widgets get a scaled-down image (the launcher stretches it back). */
const val MAX_STILL_PX = 1200

/**
 * What to draw: [kind] in [tokens] on a [panel]-style panel, [widthPx] x [heightPx] at [density] (pixels per dp).
 * [battery]: the reading for the battery (null shows it empty).
 */
data class StillSpec(
    val kind: RetroWidget,
    val tokens: RewindTokens,
    val panel: PanelStyle,
    val widthPx: Int,
    val heightPx: Int,
    val battery: BatteryState? = null,
    val density: Float = 1f,
)

/**
 * The parts of a retro widget that do not move, for a widget on another launcher: the panel, and the flip cards, the
 * unlit LCD segments, the dial without hands, or the whole battery without its percentage. The time and the
 * percentage are laid on top by the launcher. No composition is needed.
 */
fun drawStill(spec: StillSpec): ImageBitmap {
    val scale = min(1f, MAX_STILL_PX.toFloat() / max(spec.widthPx, spec.heightPx))
    val w = max(1, (spec.widthPx * scale).roundToInt())
    val h = max(1, (spec.heightPx * scale).roundToInt())
    val image = ImageBitmap(w, h)
    CanvasDrawScope().draw(Density(spec.density * scale), LayoutDirection.Ltr, Canvas(image), Size(w.toFloat(), h.toFloat())) {
        drawStillContent(spec)
    }
    return image
}

/** The panel's inset: where the widget's own drawing starts. */
private val INSET = 8.dp

/** Where the battery sits in a still [w] x [h] with [inset]: the left part, battery-shaped, centred vertically. */
internal fun batteryStillBox(w: Float, h: Float, inset: Float): Rect {
    val boxW = (w - inset * 2) * 0.62f
    val boxH = min(h - inset * 2, boxW / 2.1f)
    return Rect(Offset(inset, (h - boxH) / 2), Size(boxW, boxH))
}

/** The centre of each battery segment in a still of [w] x [h] pixels at density 1 (tests). */
internal fun batterySegmentCentres(w: Int, h: Int): List<Pair<Int, Int>> {
    val box = batteryStillBox(w.toFloat(), h.toFloat(), 8f)
    return batterySegmentRects(box.size).map { r -> (box.left + r.center.x).roundToInt() to (box.top + r.center.y).roundToInt() }
}

/**
 * The analog clock's centre cap alone (second accent), sized for a dial drawn in a [widthPx] x [heightPx] widget: a
 * small square image meant to sit centred over the system's hands, as the cap sits over the hands in Rewind's clock.
 */
fun drawAnalogCap(tokens: RewindTokens, widthPx: Int, heightPx: Int, density: Float): ImageBitmap {
    val inset = INSET.value * density
    val r = min(widthPx - inset * 2, heightPx - inset * 2).coerceAtLeast(2f) / 2
    val d = (r * 0.18f).roundToInt().coerceAtLeast(2)
    val image = ImageBitmap(d, d)
    CanvasDrawScope().draw(Density(density), LayoutDirection.Ltr, Canvas(image), Size(d.toFloat(), d.toFloat())) {
        drawCircle(tokens.widgetInk(tokens.accentAlt), d / 2f, center)
    }
    return image
}

private fun DrawScope.drawStillContent(spec: StillSpec) {
    val t = spec.tokens
    drawPanel(t, spec.panel)
    val inset = INSET.toPx()
    when (spec.kind) {
        RetroWidget.FLIP_CLOCK -> translate(inset, inset) { drawFlipCards(t, Size(size.width - inset * 2, size.height - inset * 2)) }
        RetroWidget.LCD_CLOCK -> Unit // the panel only: the system's TextClock is the display (ghost segments would not line up with its font)
        // The cap is drawAnalogCap's own layer, over the system's hands.
        RetroWidget.ANALOG_CLOCK -> inner(inset) { drawDial(t.widgetInk(t.accent), t.surfaceText) }
        RetroWidget.BATTERY -> {
            val box = batteryStillBox(size.width, size.height, inset)
            val state = spec.battery
            val fill = state?.let { batteryFill(t, it) } ?: t.surfaceText
            translate(box.left, box.top) { drawBattery(box.size, state, t.surfaceText, fill, state?.let { litSegments(it.level) } ?: 0, t.surface) }
        }
        else -> Unit
    }
}

/** Runs [block] in the panel's inner area, as its own draw size. */
private fun DrawScope.inner(inset: Float, block: DrawScope.() -> Unit) {
    val s = Size(size.width - inset * 2, size.height - inset * 2)
    translate(inset, inset) {
        drawContext.size.let { full ->
            drawContext.size = s
            block()
            drawContext.size = full
        }
    }
}

/** Two flap cards side by side in [area] (no digits), as the in-app flip clock lays them out. */
private fun DrawScope.drawFlipCards(t: RewindTokens, area: Size) {
    val gap = 6.dp.toPx()
    val cardW = (area.width - gap) / 2
    val cardH = min(area.height, cardW * 1.1f)
    val top = (area.height - cardH) / 2
    val r = CornerRadius(8.dp.toPx())
    for (i in 0..1) {
        val x = i * (cardW + gap)
        drawRoundRect(t.background, Offset(x, top), Size(cardW, cardH), r)
        drawLine(t.surface, Offset(x, top + cardH / 2), Offset(x + cardW, top + cardH / 2), strokeWidth = 2.dp.toPx())
    }
}

private fun mix(a: Color, b: Color) = Color((a.red + b.red) / 2f, (a.green + b.green) / 2f, (a.blue + b.blue) / 2f)

/** The panel behind the widget, in the pack's panel style (as PackPanel draws it in Rewind). */
private fun DrawScope.drawPanel(t: RewindTokens, panel: PanelStyle) {
    val corner = CornerRadius(16.dp.toPx())
    when (panel) {
        PanelStyle.FLAT -> drawRoundRect(t.surface, cornerRadius = corner)
        PanelStyle.GLOW -> {
            drawRoundRect(t.surface, cornerRadius = corner)
            val s = 1.dp.toPx()
            drawRoundRect(t.accent.copy(alpha = 0.6f), Offset(s / 2, s / 2), Size(size.width - s, size.height - s), corner, style = Stroke(s))
        }
        PanelStyle.BEVEL -> {
            drawRect(t.surface)
            val e = 2.dp.toPx()
            val light = mix(t.surface, Color.White)
            val dark = mix(t.surface, Color.Black)
            drawLine(light, Offset(0f, e / 2), Offset(size.width, e / 2), strokeWidth = e)
            drawLine(light, Offset(e / 2, 0f), Offset(e / 2, size.height), strokeWidth = e)
            drawLine(dark, Offset(0f, size.height - e / 2), Offset(size.width, size.height - e / 2), strokeWidth = e)
            drawLine(dark, Offset(size.width - e / 2, 0f), Offset(size.width - e / 2, size.height), strokeWidth = e)
        }
    }
}

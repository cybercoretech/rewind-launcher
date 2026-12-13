package net.cybercoretech.rewind.pages.widgets.retro

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.theme.ui.RewindTheme

/** Lit segments a..g (top, top right, bottom right, bottom, bottom left, top left, middle) per digit. */
private val SEGMENTS = arrayOf("abcdef", "bc", "abged", "abgcd", "fgbc", "afgcd", "afgedc", "abc", "abcdefg", "abcdfg")

/** Unlit segments are drawn this faintly: a hint of the digit shapes, decoration rather than ink. */
internal const val GHOST_ALPHA = 0.12f

/** Seven-segment digits in the accent with a soft glow and faint unlit segments; AM or PM beside them on a 12-hour phone. */
@Composable
internal fun LcdClock(reading: ClockReading) {
    val theme = RewindTheme.current
    val t = theme.tokens
    val ink = t.widgetInk(t.accent)
    val hour = if (reading.is24Hour) reading.time.hour else (reading.time.hour + 11) % 12 + 1
    val digits = listOf(if (reading.is24Hour || hour >= 10) hour / 10 else null, hour % 10, reading.time.minute / 10, reading.time.minute % 10)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val label = with(LocalDensity.current) { (maxHeight * 0.3f).toSp() }
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            // Lit segments glow only when lighter than the panel (a backlit display); dark ink on a light panel doesn't.
            val glow = ink.luminance() > t.surface.luminance()
            Canvas(Modifier.weight(1f).fillMaxHeight()) { drawDigits(digits, ink, glow) }
            if (!reading.is24Hour) Text(if (reading.time.hour < 12) "AM" else "PM", color = ink, fontFamily = theme.display, fontSize = label)
        }
    }
}

internal fun DrawScope.drawDigits(digits: List<Int?>, ink: Color, glow: Boolean, litColon: Boolean = true) {
    // Four digits and a colon, as large as fits, centred.
    var dh = size.height * 0.86f
    var dw = dh * 0.52f
    val colonRatio = 0.35f
    val gapRatio = 0.22f
    val total = { 4 * dw + 4 * dw * gapRatio + dw * colonRatio }
    if (total() > size.width) { dw = size.width / (4 + 4 * gapRatio + colonRatio); dh = dw / 0.52f }
    val th = dw * 0.2f
    var x = (size.width - total()) / 2
    val y = (size.height - dh) / 2
    digits.forEachIndexed { i, d ->
        drawDigit(d, Offset(x, y), dw, dh, th, ink, glow)
        x += dw + dw * gapRatio
        if (i == 1) {
            val cx = x + dw * colonRatio / 2 - dw * gapRatio / 2
            val colon = if (litColon) ink else ink.copy(alpha = GHOST_ALPHA)
            drawCircle(colon, th * 0.6f, Offset(cx, y + dh * 0.32f))
            drawCircle(colon, th * 0.6f, Offset(cx, y + dh * 0.68f))
            x += dw * colonRatio
        }
    }
}

private fun DrawScope.drawDigit(d: Int?, o: Offset, w: Float, h: Float, th: Float, ink: Color, glow: Boolean) {
    val lit = d?.let { SEGMENTS[it] } ?: ""
    val half = h / 2
    val segs = mapOf(
        'a' to (Offset(o.x + th, o.y) to Size(w - 2 * th, th)),
        'g' to (Offset(o.x + th, o.y + half - th / 2) to Size(w - 2 * th, th)),
        'd' to (Offset(o.x + th, o.y + h - th) to Size(w - 2 * th, th)),
        'f' to (Offset(o.x, o.y + th) to Size(th, half - 1.5f * th)),
        'b' to (Offset(o.x + w - th, o.y + th) to Size(th, half - 1.5f * th)),
        'e' to (Offset(o.x, o.y + half + th / 2) to Size(th, half - 1.5f * th)),
        'c' to (Offset(o.x + w - th, o.y + half + th / 2) to Size(th, half - 1.5f * th)),
    )
    val r = CornerRadius(th / 2)
    for ((k, s) in segs) {
        if (k in lit) {
            val g = th * 0.35f
            if (glow) drawRoundRect(ink.copy(alpha = 0.25f), s.first - Offset(g, g), Size(s.second.width + 2 * g, s.second.height + 2 * g), CornerRadius(th))
            drawRoundRect(ink, s.first, s.second, r)
        } else {
            drawRoundRect(ink.copy(alpha = GHOST_ALPHA), s.first, s.second, r)
        }
    }
}

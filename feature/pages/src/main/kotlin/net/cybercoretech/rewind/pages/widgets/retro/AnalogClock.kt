package net.cybercoretech.rewind.pages.widgets.retro

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import net.cybercoretech.rewind.theme.ui.RewindTheme

/** A round dial: rim in the accent, twelve ticks and the hands in the panel's text colour, the cap in the second accent. */
@Composable
internal fun AnalogClock(reading: ClockReading) {
    val t = RewindTheme.current.tokens
    val rim = t.widgetInk(t.accent)
    val ink = t.surfaceText
    val cap = t.widgetInk(t.accentAlt)
    Canvas(Modifier.fillMaxSize()) {
        drawDial(rim, ink)
        val r = min(size.width, size.height) / 2
        val c = center
        fun at(angle: Double, len: Float) = Offset(c.x + (sin(angle) * len).toFloat(), c.y - (cos(angle) * len).toFloat())
        val h = reading.time.hour % 12 + reading.time.minute / 60.0
        val m = reading.time.minute.toDouble()
        drawLine(ink, c, at(h * PI / 6, r * 0.48f), strokeWidth = r * 0.09f, cap = StrokeCap.Round)
        drawLine(ink, c, at(m * PI / 30, r * 0.72f), strokeWidth = r * 0.06f, cap = StrokeCap.Round)
        drawCircle(cap, r * 0.09f, c)
    }
}

/** The dial without hands: the rim in [rim] and twelve ticks in [ink], as large as fits, centred. */
internal fun DrawScope.drawDial(rim: Color, ink: Color) {
    val r = min(size.width, size.height) / 2
    val c = center
    val rimW = r * 0.07f
    drawCircle(rim, r - rimW / 2, c, style = Stroke(rimW))
    fun at(angle: Double, len: Float) = Offset(c.x + (sin(angle) * len).toFloat(), c.y - (cos(angle) * len).toFloat())
    for (i in 0 until 12) {
        val a = i * PI / 6
        val long = i % 3 == 0
        drawLine(ink, at(a, r * (if (long) 0.70f else 0.76f)), at(a, r * 0.86f), strokeWidth = r * (if (long) 0.06f else 0.035f), cap = StrokeCap.Round)
    }
}

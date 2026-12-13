package net.cybercoretech.rewind.pages.widgets.retro

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.theme.ui.RewindTheme

/** Two flap cards (hours, minutes) in the theme's background and text colours; each flips over in 300 ms when it changes. */
@Composable
internal fun FlipClock(reading: ClockReading) {
    val hour = if (reading.is24Hour) reading.time.hour else (reading.time.hour + 11) % 12 + 1
    val hh = if (reading.is24Hour) "%02d".format(hour) else hour.toString()
    val mm = "%02d".format(reading.time.minute)
    // Cards no taller than about square: a tall tile centres them rather than stretching them.
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    val cardH = minOf(maxHeight, (maxWidth - 6.dp) / 2 * 1.1f)
    Row(Modifier.fillMaxWidth().height(cardH), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FlapCard(hh, if (reading.is24Hour) null else if (reading.time.hour < 12) "AM" else "PM", Modifier.weight(1f))
        FlapCard(mm, null, Modifier.weight(1f))
    }
    }
}

@Composable
private fun FlapCard(text: String, corner: String?, modifier: Modifier) {
    val theme = RewindTheme.current
    val t = theme.tokens
    val fold = remember { Animatable(0f) }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(text) {
        if (first[0] || theme.reducedMotion) { first[0] = false; return@LaunchedEffect }
        fold.snapTo(-90f)
        fold.animateTo(0f, tween(300))
    }
    val shape = RoundedCornerShape(8.dp)
    BoxWithConstraints(
        modifier.fillMaxHeight()
            .graphicsLayer { rotationX = fold.value; cameraDistance = 12 * density }
            .clip(shape)
            .background(t.background, shape)
            .drawWithContent {
                drawContent()
                // The split between the two flaps, in the panel colour.
                drawLine(t.surface, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = 2.dp.toPx())
            },
        contentAlignment = Alignment.Center,
    ) {
        // Narrow enough that two digits leave room for the AM/PM corner label.
        val size = with(LocalDensity.current) { minOf(maxHeight * 0.6f, maxWidth * 0.38f).toSp() }
        Text(text, color = t.text, fontFamily = theme.display, fontSize = size, maxLines = 1, textAlign = TextAlign.Center)
        if (corner != null) {
            val small = with(LocalDensity.current) { minOf(maxHeight * 0.13f, maxWidth * 0.1f).toSp() }
            Box(Modifier.fillMaxSize().padding(4.dp), contentAlignment = Alignment.TopStart) {
                Text(corner, color = t.text, fontFamily = theme.display, fontSize = small)
            }
        }
    }
}

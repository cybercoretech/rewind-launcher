package net.cybercoretech.rewind.pages.list

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.search.waveOffset
import net.cybercoretech.rewind.theme.ScrollerStyle
import net.cybercoretech.rewind.theme.ui.RewindTheme
import androidx.compose.foundation.background

internal val ScrollerRowHeight = 22.dp
internal val ScrollerWidth = 40.dp
private val WaveAmplitude = 24.dp

/** How far off the strip the letter freezes; below the popup gap so the letter cannot change over the popup. */
private val FreezeDistance = 24.dp
private const val WAVE_RADIUS = 2.5f

/**
 * The letter strip on a screen edge. While a finger is down its letters bulge sideways in a wave around it
 * (towards the screen for [leftHanded] = false, i.e. the strip on the right edge pushes letters left).
 *
 * [onTouch] gets the touched letter index (null once the finger lifts or the gesture ends) and the finger's
 * window position; [onLift] gets the window position where the finger came up (not on cancel).
 * Once the finger moves 24 dp or more off the strip the letter freezes, so it can slide to the popup.
 * A haptic tick fires each time the touched letter changes.
 *
 * With [style] BLOCK nothing is displaced: the letter under the finger is drawn inverted instead (background
 * colour on an accent block). [textColor] is the letters' colour; the drawer, on a sheet surface, passes its own.
 */
@Composable
fun WaveScroller(
    letters: List<Char>,
    onTouch: (index: Int?, window: Offset) -> Unit,
    onLift: (window: Offset) -> Unit,
    modifier: Modifier = Modifier,
    leftHanded: Boolean = false,
    style: ScrollerStyle = ScrollerStyle.WAVE,
    textColor: Color = RewindTheme.current.tokens.text,
) {
    val tokens = RewindTheme.current.tokens
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val freezePx = with(density) { FreezeDistance.toPx() }
    val amplitudePx = with(density) { WaveAmplitude.toPx() }
    var touchIndex by remember { mutableStateOf<Float?>(null) }
    val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val direction = if (leftHanded) 1f else -1f
    // The pointer loop below lives across recompositions of the caller, so it must read the newest lambdas.
    val currentOnTouch by rememberUpdatedState(onTouch)
    val currentOnLift by rememberUpdatedState(onLift)

    // Short screens: the rows shrink so the whole strip fits (at most ScrollerRowHeight each).
    BoxWithConstraints(modifier.width(ScrollerWidth)) {
    val rowHeight = minOf(ScrollerRowHeight, maxHeight / letters.size.coerceAtLeast(1))
    val rowPx = with(density) { rowHeight.toPx() }
    Column(
        Modifier
            .width(ScrollerWidth)
            .height(rowHeight * letters.size)
            .testTag("scroller")
            .semantics { contentDescription = "App index" }
            .onGloballyPositioned { coords[0] = it }
            .pointerInput(letters, rowPx, freezePx) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var current = -1
                    fun track(local: Offset) {
                        // Well off the strip (towards the popup): freeze the letter so the finger can reach its apps.
                        if (current >= 0 && (local.x < -freezePx || local.x > size.width + freezePx)) return
                        val y = local.y.coerceIn(0f, rowPx * letters.size - 1f)
                        val idx = (y / rowPx).toInt().coerceIn(0, letters.lastIndex)
                        touchIndex = y / rowPx - 0.5f
                        if (idx != current) {
                            current = idx
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        }
                        val window = coords[0]?.takeIf { it.isAttached }?.localToWindow(local) ?: local
                        currentOnTouch(idx, window)
                    }
                    try {
                        down.consume()
                        track(down.position)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            change.consume()
                            if (change.pressed) {
                                track(change.position)
                            } else {
                                currentOnLift(coords[0]?.takeIf { it.isAttached }?.localToWindow(change.position) ?: change.position)
                                break
                            }
                        }
                    } finally {
                        touchIndex = null
                        currentOnTouch(null, Offset.Zero)
                    }
                }
            },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        letters.forEachIndexed { i, letter ->
            val inverted = style == ScrollerStyle.BLOCK && touchIndex?.let { (it + 0.5f).toInt().coerceIn(0, letters.lastIndex) } == i
            Box(
                Modifier.height(rowHeight).width(ScrollerWidth).then(if (inverted) Modifier.background(tokens.accent) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    letter.toString(),
                    color = if (inverted) tokens.background else textColor.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                    modifier = Modifier.testTag("letter-$letter").graphicsLayer {
                        val t = touchIndex
                        translationX = if (t == null || style == ScrollerStyle.BLOCK) 0f
                        else direction * waveOffset(i, t, amplitudePx, WAVE_RADIUS)
                    },
                )
            }
        }
    }
    }
}

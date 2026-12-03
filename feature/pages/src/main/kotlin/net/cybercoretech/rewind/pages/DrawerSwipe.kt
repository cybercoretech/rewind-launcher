package net.cybercoretech.rewind.pages

import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/** How far a swipe has to travel to open the drawer. */
internal val SwipeOpenDistance = 56.dp

/** A flick faster than this opens it too, once it moved past the touch slop. */
private val SwipeOpenVelocity = 1200.dp

private val FlickMinDistance = 16.dp

/**
 * Vertical swipes that open the drawer: [onSwipeUp] opens it, [onSwipeDown] opens it with the search focused.
 *
 * They are detected only from what nobody else used, so scrolling keeps working. For a scrollable (the favourites
 * list) that is the nested-scroll leftover once it reached its end; for areas that do not scroll, a plain vertical
 * drag nobody consumed. A drag or fling that a scrollable, the pager, the wave scroller or a grid edit drag
 * consumed never counts. Nothing is consumed here. While [enabled] is false (an overlay is open) nothing fires.
 */
@Composable
fun Modifier.drawerSwipe(onSwipeUp: () -> Unit, onSwipeDown: () -> Unit, enabled: Boolean = true): Modifier {
    val on by rememberUpdatedState(enabled)
    val up by rememberUpdatedState(onSwipeUp)
    val down by rememberUpdatedState(onSwipeDown)
    val density = LocalDensity.current
    val distancePx = with(density) { SwipeOpenDistance.toPx() }
    val flickPx = with(density) { FlickMinDistance.toPx() }
    val velocityPx = with(density) { SwipeOpenVelocity.toPx() }
    val connection = remember(distancePx, velocityPx) {
        object : NestedScrollConnection {
            var leftover = 0f
            var fired = false

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (!on || source != NestedScrollSource.UserInput || available.y == 0f || fired) return Offset.Zero
                if (leftover != 0f && (leftover > 0f) != (available.y > 0f)) leftover = 0f
                leftover += available.y
                if (abs(leftover) >= distancePx) {
                    fired = true
                    if (leftover < 0f) up() else down()
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                // A fling the list used (even partly) is scrolling, not a swipe.
                if (on && !fired && consumed.y == 0f && abs(available.y) >= velocityPx && abs(leftover) >= flickPx) {
                    if (available.y < 0f) up() else down()
                }
                leftover = 0f
                fired = false
                return Velocity.Zero
            }
        }
    }
    return nestedScroll(connection).pointerInput(distancePx, flickPx, velocityPx) {
        awaitEachGesture {
            val first = awaitFirstDown(requireUnconsumed = false)
            val tracker = VelocityTracker()
            tracker.addPosition(first.uptimeMillis, first.position)
            var total = Offset.Zero
            var fired = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val change = event.changes.firstOrNull { it.id == first.id } ?: break
                // Somebody (a scrollable, the pager, a drag) owns this gesture: it is not ours.
                if (change.isConsumed) break
                tracker.addPosition(change.uptimeMillis, change.position)
                total += change.positionChange()
                val vertical = abs(total.y) > abs(total.x)
                if (on && !fired && vertical && abs(total.y) >= distancePx) {
                    fired = true
                    if (total.y < 0f) up() else down()
                }
                if (!change.pressed) {
                    val v = tracker.calculateVelocity().y
                    if (on && !fired && vertical && abs(total.y) >= flickPx && abs(v) >= velocityPx) {
                        if (v < 0f) up() else down()
                    }
                    break
                }
            }
        }
    }
}

/**
 * Swallows the nested-scroll leftovers of what is inside, so a drag or fling a sheet's list could not use never
 * reaches [drawerSwipe] (or any other ancestor). Put on the root of an overlay drawn inside a page.
 */
fun Modifier.consumeNestedScrollLeftovers(): Modifier = nestedScroll(LeftoverSink)

private object LeftoverSink : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = available
    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}

/**
 * Claims horizontal drags, so a sideways swipe on an overlay's scrim is neither a page swipe nor a tap that
 * dismisses it. Put after the scrim's `clickable` so it sees the drag first.
 */
fun Modifier.swallowHorizontalDrags(): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val first = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() } ?: return@awaitEachGesture
        horizontalDrag(first.id) { it.consume() }
    }
}

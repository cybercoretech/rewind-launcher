// Adapted from Ghostdeck 34bb178:app/src/main/kotlin/net/cybercoretech/ghostdeck/home/edit/EditGestures.kt
// Adapted: EditSession/EditCallbacks (edit-mode flag, fine-grid second finger, shortcut drags) replaced by plain
// callbacks; an item long-press now reports "held" first so the menu opens only if the finger is lifted unmoved.
package net.cybercoretech.rewind.pages.grid.edit

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.withTimeoutOrNull

/** What the item gesture layer needs from the page; re-read on every event so the modifier never restarts. */
internal class EditCallbacks(
    /** The id of the editable item under [Offset], or null (empty space, or a placeholder that draws nothing). */
    val hit: (Offset) -> String?,
    /** The finger has been down on [String] for the long-press time. */
    val onHold: (String) -> Unit,
    /** The held finger moved past the touch slop: a drag begins at the given position. */
    val onDragStart: (String, Offset) -> Unit,
    val onDragMove: (Offset) -> Unit,
    /** The dragged finger lifted at the given position. */
    val onDragEnd: (Offset) -> Unit,
    /** The held finger lifted without moving: the item menu. */
    val onHoldRelease: (String) -> Unit,
    /** The gesture was cancelled by the system. */
    val onCancel: () -> Unit,
)

/**
 * Long-press on an item holds it; moving on from there drags it, lifting without moving opens its menu.
 *
 * Watches in the Initial pass so that, once the long press has started, every following change is consumed:
 * the tile's own tap and the surrounding pager never see it. Before the long press nothing is consumed, so an
 * ordinary swipe over an icon still pages.
 */
internal fun Modifier.editGestures(callbacks: State<EditCallbacks>): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val id = callbacks.value.hit(down.position) ?: return@awaitEachGesture
        val early = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            endedOrMoved(down, viewConfiguration.touchSlop)
        }
        if (early != null) return@awaitEachGesture // a tap or a swipe: not ours
        callbacks.value.onHold(id)
        var dragging = false
        // Only a normal lift completes the gesture; anything else (cancel, someone else consumed it, the
        // composable leaving) reaches the finally below as a cancel, in the hold phase as well as in a drag.
        var completed = false
        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id }
                val takenByOther = change?.isConsumed == true
                event.changes.forEach { it.consume() }
                if (change == null || takenByOther) break
                if (!change.pressed) {
                    if (dragging) callbacks.value.onDragEnd(change.position) else callbacks.value.onHoldRelease(id)
                    completed = true
                    break
                }
                if (!dragging && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                    dragging = true
                    callbacks.value.onDragStart(id, change.position)
                }
                if (dragging) callbacks.value.onDragMove(change.position)
            }
        } finally {
            if (!completed) callbacks.value.onCancel()
        }
    }
}

/**
 * A long press that swallows its own gesture (no tap on release, no pager drag); [onLongPress] fires when the
 * time is up. For tiles that are not part of the grid, such as the apps in an open folder.
 */
@Composable
internal fun Modifier.consumingLongPress(onLongPress: () -> Unit): Modifier {
    val current by rememberUpdatedState(onLongPress)
    return pointerInput(Unit) { awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val early = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            endedOrMoved(down, viewConfiguration.touchSlop)
        }
        if (early != null) return@awaitEachGesture
        current()
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            event.changes.forEach { it.consume() }
            if (event.changes.firstOrNull { it.id == down.id }?.pressed != true) break
        }
    } }
}

/** Returns when the pointer lifts, moves past the touch slop, or something else claimed it. */
internal suspend fun AwaitPointerEventScope.endedOrMoved(down: PointerInputChange, slop: Float): Boolean {
    while (true) {
        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: return true
        if (!change.pressed || change.isConsumed || (change.position - down.position).getDistance() > slop) return true
    }
}

/**
 * For the apps in an open folder: a long press that swallows its gesture (no tap, no pager drag). Moving past the
 * touch slop after it becomes a drag: [onDragStart] and [onDrag] get the finger in the tile's own coordinates and
 * [onDrop] fires on release. Letting go without moving calls [onHold] instead.
 */
@Composable
internal fun Modifier.holdOrDrag(
    onHold: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDrop: () -> Unit,
    /** The gesture was cancelled (by the system, or the pointer was lost) after the hold: neither a drop nor a hold. */
    onCancel: () -> Unit = {},
): Modifier {
    val hold by rememberUpdatedState(onHold)
    val start by rememberUpdatedState(onDragStart)
    val drag by rememberUpdatedState(onDrag)
    val drop by rememberUpdatedState(onDrop)
    val cancel by rememberUpdatedState(onCancel)
    return pointerInput(Unit) { awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val early = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            endedOrMoved(down, viewConfiguration.touchSlop)
        }
        if (early != null) return@awaitEachGesture
        var dragging = false
        // Only a normal lift completes the gesture; a cancel or the composable leaving reaches the finally as a cancel.
        var completed = false
        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id }
                // Already consumed before us (a cancel arrives that way): not a lift.
                val takenByOther = change?.isConsumed == true
                event.changes.forEach { it.consume() }
                if (change == null || takenByOther) break
                if (!change.pressed) {
                    completed = true
                    break
                }
                if (!dragging && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                    dragging = true
                    start(down.position)
                }
                if (dragging) drag(change.position)
            }
        } finally {
            if (!completed) cancel()
        }
        if (!completed) return@awaitEachGesture
        if (dragging) drop() else hold()
    } }
}


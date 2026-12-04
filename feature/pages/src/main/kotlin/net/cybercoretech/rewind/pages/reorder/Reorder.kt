package net.cybercoretech.rewind.pages.reorder

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.roundToInt
import net.cybercoretech.rewind.theme.ui.RewindTheme

private const val LIFT_SCALE = 1.03f
private const val LIFT_ALPHA = 0.85f

/** What a reorderable list shares between its items: which one is lifted and how far it has been dragged. */
class ReorderState {
    var dragging: Int? by mutableStateOf(null)
        private set
    private var delta by mutableFloatStateOf(0f)
    private var extent by mutableFloatStateOf(1f)
    private var count by mutableStateOf(0)
    private val extents = HashMap<Int, Float>()

    /** Each item reports its measured size along the axis, so rows of different heights are walked by their own extent. */
    internal fun report(index: Int, itemExtentPx: Float) {
        if (itemExtentPx > 0f) extents[index] = itemExtentPx
    }

    private fun extentOf(index: Int): Float = extents[index] ?: extent

    internal fun begin(index: Int, itemExtentPx: Float, itemCount: Int) {
        extent = itemExtentPx.coerceAtLeast(1f)
        extents.putIfAbsent(index, extent)
        count = itemCount
        delta = 0f
        dragging = index
    }

    internal fun dragBy(amount: Float) {
        delta += amount
    }

    internal fun delta(): Float = delta

    /**
     * Walks the items from the dragged one in the drag direction, stepping over one when at least half of its own
     * extent is covered by the remaining [delta]; clamped to the list.
     */
    internal fun target(): Int? = dragging?.let { from ->
        val last = (count - 1).coerceAtLeast(0)
        var pos = from.coerceIn(0, last)
        var remaining = abs(delta)
        val step = if (delta >= 0f) 1 else -1
        while (pos + step in 0..last) {
            val e = extentOf(pos + step)
            if (remaining < e / 2f) break
            remaining -= e
            pos += step
        }
        pos
    }

    internal fun end() {
        dragging = null
        delta = 0f
    }

    /** The translation along the axis for the item at [index]: the finger delta for the lifted one, a one-item shift for those between. */
    fun offsetFor(index: Int): Float {
        val from = dragging ?: return 0f
        val to = target() ?: return 0f
        val shift = extentOf(from)
        return when {
            index == from -> delta
            from < to && index in (from + 1)..to -> -shift
            from > to && index in to until from -> shift
            else -> 0f
        }
    }
}

@Composable
fun rememberReorderState(): ReorderState = remember { ReorderState() }

/**
 * Long press to lift the item at [index], then drag along [axis]. The target slot walks the
 * measured extents of the items from [index] until the delta is used up (an item is passed once half of it is covered); on release [onMove] reports a changed slot, and a
 * release that barely moved ([onLongPressNoMove]) means the long press itself was the gesture.
 * Place it inside the item's own click/swipe handling, so it sees the events first, and before any padding so the
 * lifted background covers the whole item.
 */
fun Modifier.reorderable(
    index: Int,
    count: Int,
    axis: Orientation,
    itemExtentPx: Float,
    state: ReorderState,
    onMove: (from: Int, to: Int) -> Unit,
    onLongPressNoMove: () -> Unit,
): Modifier = composed {
    val surface = RewindTheme.current.tokens.surface
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnNoMove by rememberUpdatedState(onLongPressNoMove)
    val currentCount by rememberUpdatedState(count)
    val currentExtent by rememberUpdatedState(itemExtentPx)
    val currentIndex by rememberUpdatedState(index)
    val vertical = axis == Orientation.Vertical
    SideEffect { state.report(index, itemExtentPx) }
    // A row that leaves composition mid-drag must not leave the list shifted.
    DisposableEffect(state) { onDispose { if (state.dragging == currentIndex) state.end() } }
    this
        .pointerInput(state, axis) {
            val slop = viewConfiguration.touchSlop
            detectDragGesturesAfterLongPress(
                onDragStart = { state.begin(currentIndex, currentExtent, currentCount) },
                onDrag = { change, amount ->
                    change.consume()
                    state.dragBy(if (vertical) amount.y else amount.x)
                },
                onDragEnd = {
                    val from = state.dragging
                    val to = state.target()
                    val moved = abs(state.delta())
                    state.end()
                    if (from != null && to != null) {
                        if (moved < slop) currentOnNoMove()
                        else if (to != from) currentOnMove(from, to)
                    }
                },
                onDragCancel = { state.end() },
            )
        }
        .zIndex(if (state.dragging == index) 1f else 0f)
        .graphicsLayer {
            val lifted = state.dragging == index
            val offset = state.offsetFor(index)
            if (vertical) translationY = offset else translationX = offset
            scaleX = if (lifted) LIFT_SCALE else 1f
            scaleY = if (lifted) LIFT_SCALE else 1f
        }
        .then(if (state.dragging == index) Modifier.background(surface.copy(alpha = LIFT_ALPHA)) else Modifier)
}

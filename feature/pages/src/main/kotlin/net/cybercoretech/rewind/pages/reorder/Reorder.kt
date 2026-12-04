package net.cybercoretech.rewind.pages.reorder

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.layout.PinnableContainer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import net.cybercoretech.rewind.theme.ui.RewindTheme

private const val LIFT_SCALE = 1.03f
private const val LIFT_ALPHA = 0.85f

/** What a reorderable list shares between its items: which one is lifted and how far it has been dragged. */
class ReorderState {
    var dragging: Int? by mutableStateOf(null)
        private set
    private var delta by mutableFloatStateOf(0f)
    private var cross = 0f
    private var scrolled by mutableFloatStateOf(0f)
    private var startPos = 0f
    private var currentPos by mutableFloatStateOf(0f)
    private var extent by mutableFloatStateOf(1f)
    private var count by mutableStateOf(0)
    private val extents = HashMap<Int, Float>()

    /** Each item reports its measured size along the axis, so rows of different heights are walked by their own extent. */
    internal fun report(index: Int, itemExtentPx: Float) {
        if (itemExtentPx > 0f) extents[index] = itemExtentPx
    }

    private fun extentOf(index: Int): Float = extents[index] ?: extent

    /** [posPx]: where the item starts along the axis, in window pixels, when it is lifted. */
    internal fun begin(index: Int, itemExtentPx: Float, itemCount: Int, posPx: Float = 0f) {
        extent = itemExtentPx.coerceAtLeast(1f)
        extents.putIfAbsent(index, extent)
        count = itemCount
        delta = 0f
        cross = 0f
        scrolled = 0f
        startPos = posPx
        currentPos = posPx
        dragging = index
    }

    /** The finger moved [amount] along the axis and [crossAmount] across it. */
    internal fun dragBy(amount: Float, crossAmount: Float = 0f) {
        delta += amount
        cross += crossAmount
    }

    /** The lifted item's layout moved to [posPx] (window pixels along the axis), for example because the list scrolled. */
    internal fun placed(index: Int, posPx: Float) {
        if (dragging == index) currentPos = posPx
    }

    /** The list scrolled by [px] under the lifted item (positive = towards the end). */
    fun scrolledBy(px: Float) {
        scrolled += px
    }

    internal fun delta(): Float = delta

    /** How far the finger strayed from where the long press landed, in either direction. */
    internal fun travel(): Float = maxOf(abs(delta), abs(cross))

    /** Where the lifted item is drawn along the axis, in window pixels, or null when nothing is lifted. */
    fun liftedRange(): ClosedFloatingPointRange<Float>? = dragging?.let { (startPos + delta)..(startPos + delta + extentOf(it)) }

    /**
     * Walks the items from the dragged one in the drag direction, stepping over one when at least half of its own
     * extent is covered by the remaining distance (finger plus scroll); clamped to the list.
     */
    internal fun target(): Int? = dragging?.let { from ->
        val distance = delta + scrolled
        val last = (count - 1).coerceAtLeast(0)
        var pos = from.coerceIn(0, last)
        var remaining = abs(distance)
        val step = if (distance >= 0f) 1 else -1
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
        cross = 0f
        scrolled = 0f
    }

    /**
     * The translation along the axis for the item at [index]. The lifted one is drawn where the finger is, measured
     * from where its layout actually sits (which moves when the list scrolls); those it passed shift by its extent.
     */
    fun offsetFor(index: Int): Float {
        val from = dragging ?: return 0f
        val to = target() ?: return 0f
        val shift = extentOf(from)
        return when {
            index == from -> startPos + delta - currentPos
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
    // In a lazy list the lifted item stays composed and placed while the list scrolls it out of view.
    val pinnable = LocalPinnableContainer.current
    val pin = remember { arrayOfNulls<PinnableContainer.PinnedHandle>(1) }
    val lastPos = remember { floatArrayOf(0f) }
    fun release() {
        pin[0]?.release()
        pin[0] = null
    }
    SideEffect { state.report(index, itemExtentPx) }
    // A row that leaves composition mid-drag must not leave the list shifted.
    DisposableEffect(state) {
        onDispose {
            release()
            if (state.dragging == currentIndex) state.end()
        }
    }
    this
        .pointerInput(state, axis) {
            val slop = viewConfiguration.touchSlop
            detectDragGesturesAfterLongPress(
                onDragStart = {
                    pin[0] = pinnable?.pin()
                    state.begin(currentIndex, currentExtent, currentCount, lastPos[0])
                },
                onDrag = { change, amount ->
                    change.consume()
                    state.dragBy(if (vertical) amount.y else amount.x, if (vertical) amount.x else amount.y)
                },
                onDragEnd = {
                    val from = state.dragging
                    val to = state.target()
                    val moved = state.travel()
                    state.end()
                    release()
                    if (from != null && to != null) {
                        if (moved < slop) currentOnNoMove()
                        else if (to != from) currentOnMove(from, to)
                    }
                },
                onDragCancel = {
                    state.end()
                    release()
                },
            )
        }
        // Where the layout puts the item (outside its own translation below), so the lifted one can follow a scroll.
        .onPlaced { c ->
            val p = c.positionInWindow()
            lastPos[0] = if (vertical) p.y else p.x
            state.placed(currentIndex, lastPos[0])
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

private val AUTO_SCROLL_EDGE = 64.dp
private val AUTO_SCROLL_MAX_SPEED = 900.dp // per second, at the very edge

/**
 * Scrolls [scrollable] while the lifted item of [state] sits within 64 dp of either end of [viewport] (window pixels
 * along the scroll axis), faster the deeper it goes; the distance scrolled counts towards the drop target.
 */
@Composable
fun ReorderAutoScroll(state: ReorderState, scrollable: ScrollableState, viewport: () -> ClosedFloatingPointRange<Float>?) {
    val density = LocalDensity.current
    val edge = with(density) { AUTO_SCROLL_EDGE.toPx() }
    val maxSpeed = with(density) { AUTO_SCROLL_MAX_SPEED.toPx() }
    val currentViewport by rememberUpdatedState(viewport)
    // -1..1: how deep the lifted item is in the start or end edge zone, 0 when it is not or the list can't go further.
    fun depth(): Float {
        val item = state.liftedRange() ?: return 0f
        val view = currentViewport() ?: return 0f
        return when {
            item.endInclusive > view.endInclusive - edge && scrollable.canScrollForward ->
                ((item.endInclusive - (view.endInclusive - edge)) / edge).coerceIn(0f, 1f)
            item.start < view.start + edge && scrollable.canScrollBackward ->
                -((view.start + edge - item.start) / edge).coerceIn(0f, 1f)
            else -> 0f
        }
    }
    // Frames run only while there is something to scroll, so a held finger doesn't keep the screen busy.
    val scrolling by remember(state, scrollable) { derivedStateOf { depth() != 0f } }
    LaunchedEffect(scrolling) {
        if (!scrolling) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val d = depth()
            if (d == 0f) break
            state.scrolledBy(scrollable.scrollBy(d * maxSpeed * (now - last) / 1_000_000_000f))
            last = now
        }
    }
}

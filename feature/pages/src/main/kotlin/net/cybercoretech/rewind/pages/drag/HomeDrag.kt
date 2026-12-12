package net.cybercoretech.rewind.pages.drag

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import net.cybercoretech.rewind.model.DragSource
import net.cybercoretech.rewind.model.DropTarget

/** Why a page won't take the dragged item. */
enum class DropRefusal { FULL, DUPLICATE, NOT_HERE }

/** What letting go here would do: land at [Accept.target], or snap back for [Refuse.reason]. */
sealed interface Hover {
    data class Accept(val target: DropTarget) : Hover
    data class Refuse(val reason: DropRefusal) : Hover
}

/** A page's answer for the finger at [rootPointer] (window px) carrying [source]; null means "nothing here". */
fun interface PageDropTarget {
    fun hover(rootPointer: Offset, source: DragSource): Hover?
}

/**
 * The one drag on the home screen, shared by every page. The page that owns the touch reports [start], [move] and
 * [end] (or [cancel]) in window coordinates; the settled page's [PageDropTarget] says what a drop would do
 * ([hover]). [PageHost] draws the ghost, flips pages at the edges, and gets the drop through [onDrop]. A drop made
 * while the pager is still moving waits until it settles, then resolves on the page it landed on.
 */
@Stable
class HomeDragState {
    var source: DragSource? by mutableStateOf(null)
        private set
    var pointer: Offset by mutableStateOf(Offset.Zero)
        private set
    var hover: Hover? by mutableStateOf(null)
        private set
    /** The page [hover] comes from; null while the pager moves (nothing is hovered then). */
    var hoverPageId: String? by mutableStateOf(null)
        private set
    internal var ghost: (@Composable (Dp) -> Unit)? by mutableStateOf(null)
        private set
    val active: Boolean get() = source != null

    private val targets = HashMap<String, PageDropTarget>()
    private var settledPageId: String? = null
    private var pendingEnd = false
    internal var onDrop: (DragSource, Hover?) -> Unit = { _, _ -> }

    fun start(source: DragSource, rootAt: Offset, ghost: @Composable (Dp) -> Unit) {
        this.source = source
        this.ghost = ghost
        pendingEnd = false
        move(rootAt)
    }

    fun move(rootAt: Offset) {
        pointer = rootAt
        rehover()
    }

    /** The finger lifted: report the drop now, or once the pager settles. */
    fun end() {
        if (source == null) return
        if (settledPageId == null) pendingEnd = true else finish()
    }

    fun cancel() = clear()

    fun register(pageId: String, target: PageDropTarget) {
        targets[pageId] = target
        rehover()
    }

    fun unregister(pageId: String) {
        targets.remove(pageId)
        rehover()
    }

    /** [PageHost]: the page now settled on screen, or null while the pager moves. */
    internal fun settle(pageId: String?) {
        settledPageId = pageId
        rehover()
        if (pageId != null && pendingEnd) finish()
    }

    private fun rehover() {
        val s = source
        val id = settledPageId
        if (s == null || id == null) {
            hover = null
            hoverPageId = null
            return
        }
        hover = targets[id]?.hover(pointer, s)
        hoverPageId = id
    }

    private fun finish() {
        val s = source ?: return
        rehover()
        val h = hover
        clear()
        onDrop(s, h)
    }

    private fun clear() {
        source = null
        ghost = null
        hover = null
        hoverPageId = null
        pendingEnd = false
    }
}

/** The home screen's drag, for pages to start drags and register drop targets; null outside [PageHost]. */
val LocalHomeDrag: ProvidableCompositionLocal<HomeDragState?> = staticCompositionLocalOf { null }

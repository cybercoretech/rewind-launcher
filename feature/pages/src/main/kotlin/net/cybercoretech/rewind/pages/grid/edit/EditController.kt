// Adapted from Ghostdeck 34bb178:interaction/home/src/main/kotlin/net/cybercoretech/ghostdeck/edit/EditController.kt
// Adapted: the Layout/Target/DropZone machinery collapsed to one pure function over a single GridContent.
// Removed: new-item staging, dock/Remove/Uninstall zones, whole-cell snapping, trailing-page clean-up.
package net.cybercoretech.rewind.pages.grid.edit

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.GridItem
import net.cybercoretech.rewind.model.fits
import net.cybercoretech.rewind.pages.grid.rect

/** What dropping a dragged item at a given finger position does. Pure data; the page turns it into events. */
internal sealed interface DropResult {
    /** Free area: the item moves to [cell]. */
    data class Move(val cell: Cell) : DropResult

    /** Dropped on the app or folder [targetId]. */
    data class MakeFolder(val targetId: String) : DropResult

    /** Overlaps another item without being on it, or nothing would change: the item returns to its cell. */
    data class SnapBack(val cell: Cell) : DropResult
}

/**
 * Where an item dragged from [dragId] lands when released with the finger at [finger] on a page of [pageSize].
 * An app released on another item (app or folder) joins it; otherwise the item moves to the snapped cell if
 * [fits] says it is free, and snaps back when it is not. Folders never merge, so they snap back over an item.
 * Items for which [drawn] is false (placeholders of paused profiles) are never merge targets, but stay obstacles:
 * [fits] still counts them, so a drop on one snaps back.
 */
internal fun GridContent.resolveDrop(
    dragId: String,
    finger: Offset,
    pageSize: IntSize,
    drawn: (GridItem) -> Boolean = { true },
): DropResult? {
    val dragged = items.firstOrNull { it.id == dragId } ?: return null
    val subW = pageSize.width.toFloat() / (columns * 2)
    val subH = pageSize.height.toFloat() / (rows * 2)
    val under = items.firstOrNull { it.id != dragId && drawn(it) && it.cell.rect(subW, subH).contains(finger) }
    if (under != null) {
        return if (dragged is AppItem) DropResult.MakeFolder(under.id) else DropResult.SnapBack(dragged.cell)
    }
    val cell = DropGeometry.cellAt(finger, pageSize, columns, rows, dragged.cell.w, dragged.cell.h)
    return if (cell != dragged.cell && fits(cell, ignoring = dragId)) DropResult.Move(cell) else DropResult.SnapBack(cell)
}

/**
 * Where an item that is not on this page lands: [w] x [h] half-cells, merging into the item under [finger] when
 * [isApp] (a folder snaps back there), else the snapped cell if [fits] says it is free, else a snap back. Items for
 * which [drawn] is false are never merge targets but stay obstacles.
 */
internal fun GridContent.resolveForeignDrop(
    w: Int,
    h: Int,
    isApp: Boolean,
    finger: Offset,
    pageSize: IntSize,
    drawn: (GridItem) -> Boolean = { true },
): DropResult {
    val subW = pageSize.width.toFloat() / (columns * 2)
    val subH = pageSize.height.toFloat() / (rows * 2)
    val under = items.firstOrNull { it.cell.rect(subW, subH).contains(finger) }
    if (under != null) return if (isApp && drawn(under)) DropResult.MakeFolder(under.id) else DropResult.SnapBack(under.cell)
    val cell = DropGeometry.cellAt(finger, pageSize, columns, rows, w, h)
    return if (fits(cell, ignoring = null)) DropResult.Move(cell) else DropResult.SnapBack(cell)
}

/** [this] grown around its centre to at least [minW] x [minH] px: the area Compose gives a tile for taps. */
internal fun androidx.compose.ui.geometry.Rect.atLeast(minW: Float, minH: Float): androidx.compose.ui.geometry.Rect {
    val dx = ((minW - width) / 2f).coerceAtLeast(0f)
    val dy = ((minH - height) / 2f).coerceAtLeast(0f)
    return androidx.compose.ui.geometry.Rect(left - dx, top - dy, right + dx, bottom + dy)
}

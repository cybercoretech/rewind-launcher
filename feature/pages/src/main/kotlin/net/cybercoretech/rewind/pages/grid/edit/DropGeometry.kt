// Adapted from Ghostdeck 34bb178:app/src/main/kotlin/net/cybercoretech/ghostdeck/home/edit/DropGeometry.kt
// Adapted: whole-cell mode, the finger-count "fine" switch, dock/remove/uninstall targets and the on-screen
// geometry registry removed; every drop is now a half-cell drop (SUB = 2) derived from the page size alone.
package net.cybercoretech.rewind.pages.grid.edit

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import net.cybercoretech.rewind.model.Cell

object DropGeometry {
    /**
     * The cell an item of [w] x [h] half-cells lands in when released at [offset] on a page of [pageSize] with a
     * [columns] x [rows] grid. The item is centred on the finger, its top-left snaps to the nearest half-cell and
     * is clamped so the item stays inside the grid (`x in 0..columns*2-w`, `y in 0..rows*2-h`).
     */
    fun cellAt(offset: Offset, pageSize: IntSize, columns: Int, rows: Int, w: Int, h: Int): Cell {
        val subW = pageSize.width.toFloat() / (columns * 2)
        val subH = pageSize.height.toFloat() / (rows * 2)
        val x = (offset.x / subW - w / 2f).roundToInt().coerceIn(0, (columns * 2 - w).coerceAtLeast(0))
        val y = (offset.y / subH - h / 2f).roundToInt().coerceIn(0, (rows * 2 - h).coerceAtLeast(0))
        return Cell(x, y, w, h)
    }
}

package net.cybercoretech.rewind.pages.grid.edit

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import net.cybercoretech.rewind.model.Cell
import org.junit.Assert.assertEquals
import org.junit.Test

class DropGeometryTest {
    // 300 x 360 px, 5 x 6 grid: one half-cell is 30 x 30 px.
    private val size = IntSize(300, 360)

    private fun cellAt(x: Float, y: Float, w: Int = 2, h: Int = 2) =
        DropGeometry.cellAt(Offset(x, y), size, columns = 5, rows = 6, w = w, h = h)

    @Test fun snapsToHalfCells() {
        // The item is centred on the finger: 95 px is 3.17 half-cells, minus half the 2-wide item = 2.17 -> 2.
        assertEquals(Cell(2, 2, 2, 2), cellAt(95f, 95f))
        // 112 px = 3.73 - 1 = 2.73 -> 3: the nearest half-cell, not a whole cell.
        assertEquals(Cell(3, 3, 2, 2), cellAt(112f, 112f))
        // A 3 x 1 item centres on its own half-size (1.5 x 0.5).
        assertEquals(Cell(3, 4, 3, 1), cellAt(145f, 145f, w = 3, h = 1))
    }

    @Test fun clampsAtEdges() {
        assertEquals(Cell(0, 0, 2, 2), cellAt(-50f, -50f))
        assertEquals(Cell(8, 10, 2, 2), cellAt(999f, 999f)) // x in 0..10-2, y in 0..12-2
        assertEquals(Cell(7, 11, 3, 1), cellAt(300f, 360f, w = 3, h = 1))
    }
}

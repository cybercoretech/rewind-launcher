package net.cybercoretech.rewind.pages.grid.edit

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.GridContent
import org.junit.Assert.assertEquals
import org.junit.Test

class ForeignDropTest {
    // 5 x 6 grid on 360 x 800: a half-cell is 36 x 66.67 px; the app at Cell(0,0) covers 0..72 x 0..133.
    private val size = IntSize(360, 800)
    private val app = AppItem("a", Cell(0, 0), AppKey("p", "p.Main", 0))
    private val grid = GridContent(items = listOf(app))

    @Test fun appOverAppMerges() {
        assertEquals(DropResult.MakeFolder("a"), grid.resolveForeignDrop(2, 2, isApp = true, finger = Offset(36f, 66f), pageSize = size))
    }

    @Test fun folderOverAppSnapsBack() {
        assertEquals(DropResult.SnapBack(Cell(0, 0)), grid.resolveForeignDrop(2, 2, isApp = false, finger = Offset(36f, 66f), pageSize = size))
    }

    @Test fun emptySpotMoves() {
        val finger = Offset(250f, 500f)
        val expected = DropGeometry.cellAt(finger, size, 5, 6, 2, 2)
        assertEquals(DropResult.Move(expected), grid.resolveForeignDrop(2, 2, isApp = true, finger = finger, pageSize = size))
    }

    @Test fun overlappingSpotSnapsBack() {
        // Finger just right of the app: the 2x2 cell centred there overlaps the app's cell.
        val finger = Offset(80f, 66f)
        val cell = DropGeometry.cellAt(finger, size, 5, 6, 2, 2)
        assertEquals(DropResult.SnapBack(cell), grid.resolveForeignDrop(2, 2, isApp = true, finger = finger, pageSize = size))
    }

    @Test fun placeholderUnderFingerSnapsBack() {
        val r = grid.resolveForeignDrop(2, 2, isApp = true, finger = Offset(36f, 66f), pageSize = size, drawn = { false })
        assertEquals(DropResult.SnapBack(Cell(0, 0)), r)
    }
}

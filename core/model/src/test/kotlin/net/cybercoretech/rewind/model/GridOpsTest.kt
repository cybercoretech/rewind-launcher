package net.cybercoretech.rewind.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class GridOpsTest {
    private fun key(i: Int) = AppKey("pkg$i", "pkg$i.Main", 0)

    private fun cfg(vararg items: GridItem) = RewindConfig(
        pages = listOf(Page("l", ListContent(emptyList())), Page("g", GridContent(items = items.toList()))),
        homePageId = "l",
    )

    private fun RewindConfig.items() = (pages[1].content as GridContent).items

    @Test fun fitsIsTheSharedPlacementRule() {
        val grid = GridContent(items = listOf(AppItem("a", Cell(0, 0), key(0))))
        assertEquals(false, grid.fits(Cell(1, 1), ignoring = null))
        assertEquals(true, grid.fits(Cell(1, 1), ignoring = "a"))
        assertEquals(true, grid.fits(Cell(2, 0), ignoring = null))
        assertEquals(false, grid.fits(Cell(9, 0), ignoring = null)) // sticks out of the 10-wide grid
    }

    @Test fun placeAppUsesGivenCellAndRejectsBadOnes() {
        val c = cfg(AppItem("a", Cell(0, 0), key(0)))
        val out = c.placeApp("g", key(1), Cell(2, 0))
        assertEquals(Cell(2, 0), out.items().last().cell)
        assertEquals(key(1), (out.items().last() as AppItem).key)
        assertSame(c, c.placeApp("g", key(1), Cell(1, 1)))
        assertSame(c, c.placeApp("g", key(1), Cell(9, 0)))
        assertSame(c, c.placeApp("l", key(1), Cell(2, 0)))
    }

    @Test fun moveItemMovesAndKeepsSize() {
        val c = cfg(AppItem("a", Cell(0, 0), key(0)))
        assertEquals(Cell(4, 4), c.moveItem("g", "a", Cell(4, 4)).items().single().cell)
        assertSame(c, c.moveItem("g", "a", Cell(10, 0)))
        assertSame(c, c.moveItem("g", "zz", Cell(4, 4)))
    }

    @Test fun moveOntoOccupiedIsNoop() {
        val c = cfg(AppItem("a", Cell(0, 0), key(0)), AppItem("b", Cell(2, 0), key(1)))
        assertSame(c, c.moveItem("g", "a", Cell(2, 0)))
        assertSame(c, c.moveItem("g", "a", Cell(1, 0)))
    }

    @Test fun dropOnSameAppRemovesDuplicate() {
        val c = cfg(AppItem("a", Cell(0, 0), key(0)), AppItem("b", Cell(2, 0), key(0)))
        val out = c.makeFolder("g", "a", "b")
        assertEquals(listOf<GridItem>(AppItem("b", Cell(2, 0), key(0))), out.items())
    }

    @Test fun removeItem() {
        val c = cfg(AppItem("a", Cell(0, 0), key(0)))
        assertEquals(emptyList<GridItem>(), c.removeItem("g", "a").items())
        assertSame(c, c.removeItem("g", "zz"))
    }

    @Test fun firstFreeCellNullWhenFull() {
        val full = GridContent(items = (0 until 30).map { AppItem("i$it", Cell(it % 5 * 2, it / 5 * 2), key(it)) })
        assertNull(firstFreeCell(full))
        assertEquals(Cell(0, 0), firstFreeCell(GridContent(items = emptyList())))
        val partial = GridContent(items = listOf(AppItem("a", Cell(0, 0), key(0)), AppItem("b", Cell(2, 0), key(1))))
        assertEquals(Cell(4, 0), firstFreeCell(partial))
        assertEquals(Cell(0, 2, 2, 2), firstFreeCell(GridContent(items = listOf(AppItem("a", Cell(0, 0, 10, 2), key(0))))))
    }

    @Test fun makeFolderMergesTwoApps() {
        val c = cfg(AppItem("a", Cell(0, 0), key(0)), AppItem("b", Cell(2, 0), key(1)))
        val out = c.makeFolder("g", "a", "b")
        val folder = out.items().single() as FolderItem
        assertEquals(Cell(2, 0), folder.cell)
        assertEquals(listOf(key(1), key(0)), folder.apps)
        assertNull(out.validationError())
        // dragging an app onto a folder adds it
        val c2 = out.placeApp("g", key(5), Cell(6, 6))
        val dragId = c2.items().first { it is AppItem }.id
        val merged = c2.makeFolder("g", dragId, folder.id)
        assertEquals(listOf(key(1), key(0), key(5)), (merged.items().single() as FolderItem).apps)
        assertSame(c, c.makeFolder("g", "a", "a"))
        assertSame(c, c.makeFolder("g", "a", "zz"))
        assertSame(out, out.makeFolder("g", folder.id, folder.id))
    }

    @Test fun folderOfOneBecomesApp() {
        val c = cfg(FolderItem("f", Cell(2, 2), "F", listOf(key(0), key(1))))
        val out = c.removeFromFolder("g", "f", key(0))
        assertEquals(2, out.items().size)
        val remaining = out.items().first { it.cell == Cell(2, 2) }
        assertEquals(key(1), (remaining as AppItem).key)
        val placed = out.items().first { it.cell != Cell(2, 2) } as AppItem
        assertEquals(key(0), placed.key)
        assertEquals(Cell(0, 0), placed.cell)
        assertNull(out.validationError())
        assertSame(c, c.removeFromFolder("g", "f", key(9)))
        // three apps: stays a folder
        val c3 = cfg(FolderItem("f", Cell(2, 2), "F", listOf(key(0), key(1), key(2))))
        val out3 = c3.removeFromFolder("g", "f", key(2))
        assertEquals(listOf(key(0), key(1)), (out3.items().first { it.id == "f" } as FolderItem).apps)
    }
}

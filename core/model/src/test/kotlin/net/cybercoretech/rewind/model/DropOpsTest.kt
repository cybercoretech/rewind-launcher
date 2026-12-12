package net.cybercoretech.rewind.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DropOpsTest {
    private fun key(i: Int) = AppKey("pkg$i", "pkg$i.Main", 0)

    /** Pages: l (list of [favs]), g (grid of [g]), g2 (grid of [g2]), m (Modules). */
    private fun cfg(g: List<GridItem> = emptyList(), g2: List<GridItem> = emptyList(), favs: List<AppKey> = emptyList()) = RewindConfig(
        pages = listOf(
            Page("l", ListContent(favs)),
            Page("g", GridContent(items = g)),
            Page("g2", GridContent(items = g2)),
            Page("m", ModulesContent),
        ),
        homePageId = "l",
    )

    private fun RewindConfig.grid(id: String) = (pages.first { it.id == id }.content as GridContent).items
    private fun RewindConfig.favs() = (pages.first { it.id == "l" }.content as ListContent).favourites
    private fun folder(id: String, vararg keys: Int, cell: Cell = Cell(0, 0), labels: List<FolderLabel> = emptyList()) =
        FolderItem(id, cell, "F", keys.map(::key), labels = labels)

    @Test fun gridAppToAnotherGridCell() {
        val out = cfg(g = listOf(AppItem("a", Cell(0, 0), key(0))))
            .dropItem(DragSource.Grid("g", "a"), DropTarget.GridCell("g2", Cell(4, 2)))!!
        assertTrue(out.grid("g").isEmpty())
        assertEquals(listOf(AppItem("a", Cell(4, 2, 2, 2), key(0))), out.grid("g2"))
    }

    @Test fun gridFolderToAnotherGridKeepsItsSize() {
        val f = folder("f", 0, 1, cell = Cell(0, 0, 2, 2))
        val out = cfg(g = listOf(f)).dropItem(DragSource.Grid("g", "f"), DropTarget.GridCell("g2", Cell(2, 2)))!!
        val moved = out.grid("g2").single() as FolderItem
        assertEquals(Cell(2, 2, 2, 2), moved.cell)
        assertEquals(listOf(key(0), key(1)), moved.apps)
    }

    @Test fun folderAppToEmptyCellSamePage() {
        val out = cfg(g = listOf(folder("f", 0, 1, 2)))
            .dropItem(DragSource.Folder("g", "f", key(1)), DropTarget.GridCell("g", Cell(4, 0)))!!
        assertEquals(listOf(key(0), key(2)), (out.grid("g").first { it.id == "f" } as FolderItem).apps)
        val placed = out.grid("g").filterIsInstance<AppItem>().single()
        assertEquals(key(1), placed.key)
        assertEquals(Cell(4, 0), placed.cell)
    }

    @Test fun folderOfTwoCollapsesWhenOneLeaves() {
        val out = cfg(g = listOf(folder("F", 0, 1)))
            .dropItem(DragSource.Folder("g", "F", key(1)), DropTarget.GridCell("g2", Cell(0, 0)))!!
        assertEquals(listOf(AppItem("F", Cell(0, 0), key(0))), out.grid("g"))
        assertEquals(key(1), (out.grid("g2").single() as AppItem).key)
    }

    @Test fun folderAppMergesIntoAppMakesFolder() {
        val out = cfg(g = listOf(folder("f", 0, 1, 2)), g2 = listOf(AppItem("t", Cell(0, 0), key(7))))
            .dropItem(DragSource.Folder("g", "f", key(1)), DropTarget.GridMerge("g2", "t"))!!
        val made = out.grid("g2").single() as FolderItem
        assertEquals(listOf(key(7), key(1)), made.apps)
        assertEquals(listOf(key(0), key(2)), (out.grid("g").single() as FolderItem).apps)
    }

    @Test fun folderAppJoinsAnotherFolder() {
        val out = cfg(g = listOf(folder("f", 0, 1, 2), folder("h", 5, 6, cell = Cell(4, 0))))
            .dropItem(DragSource.Folder("g", "f", key(1)), DropTarget.GridMerge("g", "h"))!!
        assertEquals(listOf(key(5), key(6), key(1)), (out.grid("g").first { it.id == "h" } as FolderItem).apps)
        assertEquals(listOf(key(0), key(2)), (out.grid("g").first { it.id == "f" } as FolderItem).apps)
    }

    @Test fun folderAppOnOwnFolderIsNull() {
        assertNull(cfg(g = listOf(folder("f", 0, 1))).dropItem(DragSource.Folder("g", "f", key(1)), DropTarget.GridMerge("g", "f")))
    }

    @Test fun folderLabelTravelsToGridAndDropsOnList() {
        val c = cfg(g = listOf(folder("f", 0, 1, 2, labels = listOf(FolderLabel(key(1), "Mail")))))
        val onGrid = c.dropItem(DragSource.Folder("g", "f", key(1)), DropTarget.GridCell("g2", Cell(0, 0)))!!
        assertEquals("Mail", (onGrid.grid("g2").single() as AppItem).label)
        val onList = c.dropItem(DragSource.Folder("g", "f", key(1)), DropTarget.ListFavourite("l", 0))!!
        assertEquals(listOf(key(1)), onList.favs())
        assertTrue((onList.grid("g").single() as FolderItem).labels.isEmpty())
    }

    @Test fun folderAppToListAtIndex() {
        val c = cfg(g = listOf(folder("f", 0, 1, 2)), favs = listOf(key(5), key(6)))
        fun at(i: Int) = c.dropItem(DragSource.Folder("g", "f", key(1)), DropTarget.ListFavourite("l", i))!!.favs()
        assertEquals(listOf(key(1), key(5), key(6)), at(0))
        assertEquals(listOf(key(5), key(1), key(6)), at(1))
        assertEquals(listOf(key(5), key(6), key(1)), at(2))
        assertEquals(listOf(key(5), key(6), key(1)), at(99))
    }

    @Test fun listFullIsNullAndReported() {
        val c = cfg(g = listOf(folder("f", 0, 1, 2)), favs = (10 until 22).map(::key))
        assertNull(c.dropItem(DragSource.Folder("g", "f", key(1)), DropTarget.ListFavourite("l", 0)))
        assertEquals(FavouriteRefusal.FULL, c.favouriteRefusal("l", key(1)))
    }

    @Test fun listDuplicateIsNullAndReported() {
        val c = cfg(g = listOf(folder("f", 0, 1, 2)), favs = listOf(key(1)))
        assertNull(c.dropItem(DragSource.Folder("g", "f", key(1)), DropTarget.ListFavourite("l", 0)))
        assertEquals(FavouriteRefusal.DUPLICATE, c.favouriteRefusal("l", key(1)))
        assertNull(c.favouriteRefusal("l", key(2)))
    }

    @Test fun gridAppToListRemovesTheTile() {
        val out = cfg(g = listOf(AppItem("a", Cell(0, 0), key(0), label = "Zed")))
            .dropItem(DragSource.Grid("g", "a"), DropTarget.ListFavourite("l", 0))!!
        assertTrue(out.grid("g").isEmpty())
        assertEquals(listOf(key(0)), out.favs())
    }

    @Test fun gridFolderOnListIsNull() {
        assertNull(cfg(g = listOf(folder("f", 0, 1))).dropItem(DragSource.Grid("g", "f"), DropTarget.ListFavourite("l", 0)))
    }

    @Test fun gridFolderOnAppIsNull() {
        val c = cfg(g = listOf(folder("f", 0, 1)), g2 = listOf(AppItem("t", Cell(0, 0), key(7))))
        assertNull(c.dropItem(DragSource.Grid("g", "f"), DropTarget.GridMerge("g2", "t")))
    }

    @Test fun cellThatDoesNotFitIsNull() {
        val c = cfg(g = listOf(folder("f", 0, 1, 2)), g2 = listOf(AppItem("t", Cell(0, 0), key(7))))
        assertNull(c.dropItem(DragSource.Folder("g", "f", key(1)), DropTarget.GridCell("g2", Cell(1, 1))))
        assertNull(c.dropItem(DragSource.Folder("g", "f", key(1)), DropTarget.GridCell("g2", Cell(9, 0))))
    }

    @Test fun modulesPageIsNeverATarget() {
        val c = cfg(g = listOf(folder("f", 0, 1, 2)))
        assertNull(c.dropItem(DragSource.Folder("g", "f", key(1)), DropTarget.GridCell("m", Cell(0, 0))))
        assertNull(c.dropItem(DragSource.Folder("g", "f", key(1)), DropTarget.ListFavourite("m", 0)))
    }

    @Test fun staleSourceIsNull() {
        val c = cfg(g = listOf(folder("f", 0, 1, 2)))
        val t = DropTarget.GridCell("g2", Cell(0, 0))
        assertNull(c.dropItem(DragSource.Grid("g", "nope"), t))
        assertNull(c.dropItem(DragSource.Folder("g", "nope", key(1)), t))
        assertNull(c.dropItem(DragSource.Folder("g", "f", key(9)), t))
        assertNull(c.dropItem(DragSource.Folder("gone", "f", key(1)), t))
    }

    @Test fun samePageGridMoveEqualsMoveItem() {
        val c = cfg(g = listOf(AppItem("a", Cell(0, 0), key(0)), AppItem("b", Cell(2, 0), key(1))))
        val out = c.dropItem(DragSource.Grid("g", "a"), DropTarget.GridCell("g", Cell(4, 4)))!!
        assertEquals(c.moveItem("g", "a", Cell(4, 4)).grid("g").toSet(), out.grid("g").toSet())
    }

    @Test fun samePageNoMoveIsNull() {
        val c = cfg(g = listOf(AppItem("a", Cell(0, 0), key(0))))
        assertNull(c.dropItem(DragSource.Grid("g", "a"), DropTarget.GridCell("g", Cell(0, 0))))
        assertNull(c.dropItem(DragSource.Grid("g", "a"), DropTarget.GridMerge("g", "a")))
    }

    @Test fun firstFreeTargetGridAndList() {
        val c = cfg(g = listOf(folder("f", 0, 1, 2)), g2 = listOf(AppItem("t", Cell(0, 0), key(7))), favs = listOf(key(5)))
        val src = DragSource.Folder("g", "f", key(1))
        assertEquals(DropTarget.GridCell("g2", Cell(2, 0)), c.firstFreeTarget("g2", src))
        assertEquals(DropTarget.ListFavourite("l", 1), c.firstFreeTarget("l", src))
        assertNull(c.firstFreeTarget("m", src))
        val full = cfg(g = listOf(folder("f", 0, 1, 2)), favs = (10 until 22).map(::key))
        assertNull(full.firstFreeTarget("l", src))
        val packed = (0 until 30).map { AppItem("p$it", Cell((it % 5) * 2, (it / 5) * 2), key(40 + it)) }
        assertNull(cfg(g = listOf(folder("f", 0, 1, 2)), g2 = packed).firstFreeTarget("g2", src))
        assertNull(c.firstFreeTarget("l", DragSource.Grid("g", "f"))) // a folder can't join a list
    }
}

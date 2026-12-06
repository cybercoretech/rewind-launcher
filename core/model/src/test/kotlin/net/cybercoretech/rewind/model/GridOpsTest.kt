package net.cybercoretech.rewind.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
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

    // ---- multi-add, add folder, rename, move in folder ----

    /** All 30 cells of the default 5 x 6 grid filled, minus the first [free]. */
    private fun filled(free: Int) = cfg(*(free until 30).map { AppItem("i$it", Cell(it % 5 * 2, it / 5 * 2), key(100 + it)) }.toTypedArray())

    @Test fun placeAppsFillsFreeCellsInOrder() {
        val out = cfg().placeApps("g", listOf(key(1), key(2)))
        assertEquals(listOf(key(1), key(2)), out.items().map { (it as AppItem).key })
        assertEquals(listOf(Cell(0, 0, 2, 2), Cell(2, 0, 2, 2)), out.items().map { it.cell })
        assertEquals(2, out.items().map { it.id }.toSet().size)
    }

    @Test fun placeAppsStopsWhenFull() {
        val almostFull = filled(free = 1)
        val out = almostFull.placeApps("g", listOf(key(7), key(8), key(9)))
        assertEquals(1, out.items().size - almostFull.items().size)
        assertTrue(out.items().any { it is AppItem && it.key == key(7) })
        assertNull(out.validationError())
        val full = filled(free = 0)
        assertSame(full, full.placeApps("g", listOf(key(7))))
    }

    @Test fun addFolderNeedsRoomAndTwoApps() {
        val empty = cfg()
        val out = empty.addFolder("g", "  Tools  ", listOf(key(1), key(2)))
        val f = out.items().single() as FolderItem
        assertEquals("Tools", f.title)
        assertEquals(listOf(key(1), key(2)), f.apps)
        assertEquals(Cell(0, 0, 2, 2), f.cell)
        assertNull(out.validationError())
        assertSame(empty, empty.addFolder("g", "T", listOf(key(1))))
        assertSame(empty, empty.addFolder("g", "T", listOf(key(1), key(1))))
        assertSame(empty, empty.addFolder("g", "   ", listOf(key(1), key(2))))
        val full = filled(free = 0)
        assertSame(full, full.addFolder("g", "T", listOf(key(1), key(2))))
        assertEquals(FOLDER_NAME_MAX, (empty.addFolder("g", "x".repeat(60), listOf(key(1), key(2))).items().single() as FolderItem).title.length)
    }

    @Test fun renameTrimsCapsAndIgnoresBlank() {
        val c = cfg(FolderItem("f", Cell(0, 0), "Folder", listOf(key(1), key(2))))
        assertEquals("AI", (c.renameFolder("g", "f", "  AI ").items().single() as FolderItem).title)
        assertEquals(40, (c.renameFolder("g", "f", "x".repeat(60)).items().single() as FolderItem).title.length)
        assertSame(c, c.renameFolder("g", "f", "   "))
        assertSame(c, c.renameFolder("g", "nope", "AI"))
    }

    @Test fun moveInFolderKeepsEveryApp() {
        val c = cfg(FolderItem("f", Cell(0, 0), "F", listOf(key(1), key(2), key(3))))
        fun apps(x: RewindConfig) = (x.items().single() as FolderItem).apps
        assertEquals(listOf(key(2), key(3), key(1)), apps(c.moveInFolder("g", "f", key(1), 2)))
        assertEquals(listOf(key(3), key(1), key(2)), apps(c.moveInFolder("g", "f", key(3), 0)))
        assertEquals(listOf(key(2), key(3), key(1)), apps(c.moveInFolder("g", "f", key(1), 99)))
        assertSame(c, c.moveInFolder("g", "f", key(9), 0))
        assertSame(c, c.moveInFolder("g", "f", key(2), 1))
    }

    // ---- grid size ----

    private fun overlap(a: Cell, b: Cell) = a.x < b.x + b.w && b.x < a.x + a.w && a.y < b.y + b.h && b.y < a.y + a.h
    private fun RewindConfig.allKeys() = pages.flatMap { p -> (p.content as? GridContent)?.items.orEmpty() }
        .flatMap { if (it is FolderItem) it.apps else listOf((it as AppItem).key) }

    @Test fun shrinkKeepsEveryItemWithoutOverlaps() {
        val c = cfg(
            AppItem("a", Cell(0, 0), key(1)), AppItem("b", Cell(3, 0, 1, 2), key(2)),
            AppItem("c", Cell(8, 0), key(3)), AppItem("d", Cell(8, 10), key(4)),
            FolderItem("f", Cell(6, 4), "F", listOf(key(5), key(6))),
        )
        val out = c.withGridSize(4, 4)
        val grids = out.pages.mapNotNull { it.content as? GridContent }
        for (g in grids) {
            assertEquals(4, g.columns); assertEquals(4, g.rows)
            g.items.forEach { assertTrue("${it.id} fits", g.fits(it.cell, ignoring = it.id)) }
            for (i in g.items.indices) for (j in i + 1 until g.items.size) assertTrue(!overlap(g.items[i].cell, g.items[j].cell))
        }
        assertEquals((1..6).map(::key).toSet(), out.allKeys().toSet())
        assertEquals(setOf("a", "b", "c", "d", "f"), grids.flatMap { g -> g.items.map { it.id } }.toSet())
        assertTrue(grids.flatMap { it.items }.single { it.id == "f" } is FolderItem)
        assertEquals(Cell(0, 0), out.items().first { it.id == "a" }.cell)
        assertNull(out.validationError())
    }

    @Test fun overflowGoesOnNewPagesRightAfter() {
        val full = GridContent(items = (0 until 30).map { AppItem("i$it", Cell(it % 5 * 2, it / 5 * 2), key(it)) })
        val c = RewindConfig(pages = listOf(Page("l", ListContent(emptyList())), Page("g", full), Page("h", GridContent(items = emptyList()))), homePageId = "l")
        val out = c.withGridSize(4, 4)
        assertEquals(4, out.pages.size)
        assertEquals(listOf("l", "g"), out.pages.take(2).map { it.id })
        assertEquals("h", out.pages.last().id)
        val added = out.pages[2].content as GridContent
        assertEquals(4, added.columns); assertEquals(4, added.rows)
        assertEquals(16, (out.pages[1].content as GridContent).items.size)
        assertEquals(14, added.items.size)
        assertEquals((0 until 30).map(::key).toSet(), out.allKeys().toSet())
        assertEquals("l", out.homePageId)
        assertNull(out.validationError())
    }

    @Test fun growingMovesNothing() {
        val c = cfg(AppItem("a", Cell(8, 10), key(1)), AppItem("b", Cell(3, 0, 1, 2), key(2)))
        val out = c.withGridSize(6, 7)
        assertEquals(c.items(), out.items())
        assertEquals(6, (out.pages[1].content as GridContent).columns)
        assertEquals(7, (out.pages[1].content as GridContent).rows)
        assertEquals(6, out.gridColumns); assertEquals(7, out.gridRows)
    }

    @Test fun sameSizeChangesNothing() {
        val c = cfg(AppItem("a", Cell(0, 0), key(1)))
        assertSame(c, c.withGridSize(5, 6))
    }

    @Test fun sizesAreClamped() {
        val out = cfg().withGridSize(2, 20)
        assertEquals(3, out.gridColumns); assertEquals(10, out.gridRows)
        assertEquals(7, cfg().withDockSize(9).dockSize)
        assertEquals(3, cfg().withDrawerColumns(1).drawerColumns)
    }

    // ---- Per-tile names and folder icons ----

    @Test fun untouchedGridEncodesAsBefore() {
        val c = cfg(AppItem("a", Cell(0, 0), key(0)), FolderItem("f", Cell(2, 0), "F", listOf(key(1), key(2)), FolderOptions(cover = true)))
        val text = RewindJson.encodeToString(RewindConfig.serializer(), c)
        assertFalse(text, "\"label\"" in text || "\"labels\"" in text || "\"icon\"" in text)
    }

    @Test fun renameAppSetsTrimsAndClears() {
        val c = cfg(AppItem("a", Cell(0, 0), key(0)), AppItem("b", Cell(2, 0), key(0)))
        val named = c.renameApp("g", "a", "  Work mail  ")
        assertEquals("Work mail", (named.items()[0] as AppItem).label)
        assertNull("only that tile", (named.items()[1] as AppItem).label)
        assertNull((named.renameApp("g", "a", "   ").items()[0] as AppItem).label)
        assertNull((named.renameApp("g", "a", null).items()[0] as AppItem).label)
        assertEquals(FOLDER_NAME_MAX, (c.renameApp("g", "a", "x".repeat(99)).items()[0] as AppItem).label!!.length)
        assertSame(c, c.renameApp("g", "zz", "X"))
    }

    @Test fun renameInFolderSetsOnlyThatApp() {
        val c = cfg(FolderItem("f", Cell(0, 0), "F", listOf(key(1), key(2))))
        val f = c.renameInFolder("g", "f", key(2), "Two").items().single() as FolderItem
        assertEquals(listOf(FolderLabel(key(2), "Two")), f.labels)
        val again = c.renameInFolder("g", "f", key(2), "Two").renameInFolder("g", "f", key(2), "Deux").items().single() as FolderItem
        assertEquals(listOf(FolderLabel(key(2), "Deux")), again.labels)
        val cleared = c.renameInFolder("g", "f", key(2), "Two").renameInFolder("g", "f", key(2), "").items().single() as FolderItem
        assertEquals(emptyList<FolderLabel>(), cleared.labels)
        assertSame(c, c.renameInFolder("g", "f", key(9), "Nope"))
    }

    @Test fun makeFolderKeepsTheDraggedAppsNames() {
        val c = cfg(AppItem("a", Cell(0, 0), key(0), label = "Zero"), AppItem("b", Cell(2, 0), key(1), label = "One"))
        val f = c.makeFolder("g", "a", "b").items().single() as FolderItem
        assertEquals(setOf(FolderLabel(key(1), "One"), FolderLabel(key(0), "Zero")), f.labels.toSet())
        val into = cfg(AppItem("a", Cell(0, 0), key(0), label = "Zero"), FolderItem("f", Cell(2, 0), "F", listOf(key(1), key(2))))
        assertEquals(listOf(FolderLabel(key(0), "Zero")), (into.makeFolder("g", "a", "f").items().single() as FolderItem).labels)
    }

    @Test fun removeFromFolderKeepsTheName() {
        val c = cfg(FolderItem("f", Cell(0, 0), "F", listOf(key(1), key(2), key(3)), labels = listOf(FolderLabel(key(3), "Three"))))
        val out = c.removeFromFolder("g", "f", key(3)).items()
        assertEquals("Three", (out.last() as AppItem).label)
        assertEquals(emptyList<FolderLabel>(), (out.first() as FolderItem).labels)
    }

    @Test fun aFolderLeftWithOneAppKeepsItsName() {
        val c = cfg(FolderItem("f", Cell(0, 0), "F", listOf(key(1), key(2)), labels = listOf(FolderLabel(key(1), "One"))))
        val out = c.removeFromFolder("g", "f", key(2)).items()
        assertEquals("One", (out.first { it.id == "f" } as AppItem).label)
    }

    @Test fun folderIconSetsAndResets() {
        val c = cfg(FolderItem("f", Cell(0, 0), "F", listOf(key(1), key(2)), FolderOptions(cover = true)))
        val set = c.setFolderIcon("g", "f", FolderIcon(ICON_REWIND, "games"))
        val opts = (set.items().single() as FolderItem).options
        assertEquals(FolderIcon(ICON_REWIND, "games"), opts.icon)
        assertEquals("other options stay", true, opts.cover)
        val text = RewindJson.encodeToString(RewindConfig.serializer(), set)
        assertEquals(set, RewindJson.decodeFromString(RewindConfig.serializer(), text))
        assertNull((set.setFolderIcon("g", "f", null).items().single() as FolderItem).options.icon)
    }
}

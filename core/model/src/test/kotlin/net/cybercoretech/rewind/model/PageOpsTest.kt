package net.cybercoretech.rewind.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PageOpsTest {
    private fun key(i: Int) = AppKey("pkg$i", "pkg$i.Main", 0)

    private fun cfg(vararg pages: Page, home: String = pages.first().id, limit: Int = 12, dock: List<AppKey> = emptyList()) =
        RewindConfig(pages = pages.toList(), homePageId = home, favouritesLimit = limit, dock = dock)

    private fun list(id: String, n: Int = 0) = Page(id, ListContent((0 until n).map(::key)))
    private fun grid(id: String, vararg items: GridItem) = Page(id, GridContent(items = items.toList()))
    private fun RewindConfig.page(id: String) = pages.first { it.id == id }

    @Test fun addPageAfterInsertsAndAppends() {
        val c = cfg(list("a"), list("b"))
        val mid = c.addPage(PageType.GRID, "a")
        assertEquals(listOf("a", mid.pages[1].id, "b"), mid.pages.map { it.id })
        assertEquals(GridContent(items = emptyList()), mid.pages[1].content)
        val end = c.addPage(PageType.LIST, null)
        assertEquals(ListContent(emptyList()), end.pages.last().content)
        assertEquals(3, end.pages.size)
        assertSame(c, c.addPage(PageType.LIST, "missing"))
    }

    @Test fun cannotRemoveLastPage() {
        val c = cfg(list("a"))
        assertSame(c, c.removePage("a"))
    }

    @Test fun removingHomeMovesHomeToFirst() {
        val c = cfg(list("a"), list("b"), list("c"), home = "b")
        val out = c.removePage("b")
        assertEquals(listOf("a", "c"), out.pages.map { it.id })
        assertEquals("a", out.homePageId)
        assertEquals("b", c.removePage("a").homePageId)
        assertSame(c, c.removePage("zz"))
    }

    @Test fun moveKeepsHome() {
        val c = cfg(list("a"), list("b"), list("c"), home = "b")
        val out = c.movePage("b", 2)
        assertEquals(listOf("a", "c", "b"), out.pages.map { it.id })
        assertEquals("b", out.homePageId)
        assertEquals(listOf("c", "a", "b"), c.movePage("c", -5).pages.map { it.id })
        assertEquals(listOf("b", "a", "c"), c.movePage("b", 0).pages.map { it.id })
        assertEquals(listOf("a", "c", "b"), c.movePage("b", 99).pages.map { it.id })
    }

    @Test fun setHomeAndShowDock() {
        val c = cfg(list("a"), list("b"))
        assertEquals("b", c.setHome("b").homePageId)
        assertSame(c, c.setHome("zz"))
        assertEquals(false, c.setShowDock("a", false).page("a").showDock)
        assertSame(c, c.setShowDock("zz", false))
    }

    @Test fun listToGridKeepsOrder() {
        val c = cfg(list("a", 7)).convertPage("a", PageType.GRID)
        val items = (c.page("a").content as GridContent).items
        assertEquals((0 until 7).map(::key), items.map { (it as AppItem).key })
        assertEquals(
            listOf(Cell(0, 0), Cell(2, 0), Cell(4, 0), Cell(6, 0), Cell(8, 0), Cell(0, 2), Cell(2, 2)),
            items.map { it.cell },
        )
        assertNull(c.validationError())
    }

    @Test fun gridToListKeepsReadingOrder() {
        val g = grid(
            "g",
            AppItem("1", Cell(2, 2), key(3)),
            FolderItem("f", Cell(0, 0), "F", listOf(key(1), key(2))),
            AppItem("2", Cell(4, 0), key(0)),
        )
        val out = cfg(g).convertPage("g", PageType.LIST)
        assertEquals(ListContent(listOf(key(1), key(2), key(0), key(3))), out.page("g").content)
        assertSame(out, out.convertPage("g", PageType.LIST))
    }

    @Test fun overflowGoesToMoreFolder() {
        val c = cfg(list("a", 33), limit = 30).convertPage("a", PageType.GRID)
        val items = (c.page("a").content as GridContent).items
        assertEquals(30, items.size)
        val folder = items.last() as FolderItem
        assertEquals("More", folder.title)
        assertEquals(Cell(8, 10), folder.cell)
        assertEquals((29 until 33).map(::key), folder.apps)
        assertEquals((0 until 29).map(::key), items.dropLast(1).map { (it as AppItem).key })
        assertNull(c.validationError())
        // exactly full: no folder
        val full = cfg(list("a", 30), limit = 30).convertPage("a", PageType.GRID)
        assertTrue((full.page("a").content as GridContent).items.all { it is AppItem })
    }

    @Test fun favouritesRespectLimit() {
        var c = cfg(list("a", 12), limit = 12)
        assertSame(c, c.addFavourite("a", key(50)))
        c = cfg(list("a", 2))
        assertSame(c, c.addFavourite("a", key(1)))
        assertEquals(listOf(key(0), key(1), key(9)), (c.addFavourite("a", key(9)).page("a").content as ListContent).favourites)
        assertSame(c, c.addFavourite("zz", key(9)))
        val g = cfg(grid("g"))
        assertSame(g, g.addFavourite("g", key(1)))
    }

    @Test fun removeAndMoveFavourite() {
        val c = cfg(list("a", 4))
        assertEquals(listOf(key(0), key(2), key(3)), (c.removeFavourite("a", key(1)).page("a").content as ListContent).favourites)
        assertEquals(listOf(key(1), key(2), key(0), key(3)), (c.moveFavourite("a", 0, 2).page("a").content as ListContent).favourites)
        assertSame(c, c.moveFavourite("a", 9, 0))
        val g = cfg(grid("g"))
        assertSame(g, g.removeFavourite("g", key(0)))
        assertSame(g, g.moveFavourite("g", 0, 1))
    }

    @Test fun setDockTruncatesAndDedupes() {
        val c = cfg(list("a"))
        assertEquals((0 until 7).map(::key), c.setDock((0 until 9).map(::key)).dock)
        assertEquals(listOf(key(1), key(2)), c.setDock(listOf(key(1), key(2), key(1))).dock)
    }

    @Test fun dockOps() {
        val c = cfg(list("a"), dock = listOf(key(0), key(1), key(2)))
        assertEquals(listOf(key(0), key(1), key(2), key(3)), c.addToDock(key(3)).dock)
        assertSame(c, c.addToDock(key(1)))
        val full = cfg(list("a"), dock = (0 until DOCK_SIZE).map(::key))
        assertSame(full, full.addToDock(key(9)))
        assertTrue(full.dockFull)
        assertFalse(c.dockFull)
        assertEquals(listOf(key(0), key(2)), c.removeFromDock(key(1)).dock)
        assertSame(c, c.removeFromDock(key(9)))
        assertEquals(listOf(key(1), key(2), key(0)), c.moveInDock(0, 9).dock)
        assertEquals(listOf(key(2), key(0), key(1)), c.moveInDock(2, -4).dock)
        assertSame(c, c.moveInDock(1, 1))
        assertEquals(listOf(key(2), key(0), key(1)), c.moveInDock(7, 0).dock)
        val empty = cfg(list("a"))
        assertSame(empty, empty.moveInDock(0, 1))
    }

    @Test fun mixedOpsKeepConfigValid() {
        val rnd = Random(42)
        var c = defaultConfig((0 until 8).map(::key))
        assertNull(c.validationError())
        repeat(600) { step ->
            val pageIds = c.pages.map { it.id } + "bogus"
            val pid = pageIds.random(rnd)
            val itemIds = c.pages.flatMap { p -> (p.content as? GridContent)?.items.orEmpty().map { it.id } } + "bogus"
            val k = key(rnd.nextInt(14))
            val cell = Cell(rnd.nextInt(-1, 11), rnd.nextInt(-1, 13))
            c = when (rnd.nextInt(18)) {
                0 -> c.addPage(PageType.values().random(rnd), pageIds.random(rnd).takeIf { rnd.nextBoolean() })
                1 -> c.removePage(pid)
                2 -> c.movePage(pid, rnd.nextInt(-1, 6))
                3 -> c.setHome(pid)
                4 -> c.convertPage(pid, PageType.values().random(rnd))
                5 -> c.setShowDock(pid, rnd.nextBoolean())
                6, 7 -> c.addFavourite(pid, k)
                8 -> c.removeFavourite(pid, k)
                9 -> c.moveFavourite(pid, rnd.nextInt(-1, 14), rnd.nextInt(-1, 14))
                10, 11 -> c.placeApp(pid, k, cell)
                12 -> c.moveItem(pid, itemIds.random(rnd), cell)
                13 -> c.removeItem(pid, itemIds.random(rnd))
                14, 15 -> c.makeFolder(pid, itemIds.random(rnd), itemIds.random(rnd))
                16 -> c.removeFromFolder(pid, itemIds.random(rnd), k)
                else -> c.setDock((0 until rnd.nextInt(9)).map { key(rnd.nextInt(14)) })
            }
            assertNull("step $step: ${c.validationError()}", c.validationError())
        }
    }

    @Test fun newGridPagesUseTheSettingsSize() {
        val c = cfg(list("l", n = 20)).copy(gridColumns = 4, gridRows = 4)
        val added = c.addPage(PageType.GRID, after = "l").pages[1].content as GridContent
        assertEquals(4 to 4, added.columns to added.rows)
        val converted = c.convertPage("l", PageType.GRID).page("l").content as GridContent
        assertEquals(4 to 4, converted.columns to converted.rows)
        assertEquals(15, converted.items.count { it is AppItem })
        assertEquals(5, (converted.items.single { it is FolderItem } as FolderItem).apps.size)
    }

    @Test fun dockShowsItsFirstNAndRemembersTheRest() {
        val d = (0 until 5).map(::key)
        val c = cfg(list("l"), dock = d).copy(dockSize = 3)
        assertEquals(d.take(3), c.shownDock)
        assertTrue(c.dockFull)
        assertEquals(listOf(d[1], d[2], d[3]), c.removeFromDock(d[0]).shownDock)
        assertEquals(7, c.setDock((0 until 9).map(::key)).dock.size)
    }

    private fun modules(id: String) = Page(id, ModulesContent)

    @Test fun addModulesPageAddsOneAfterTheGivenPage() {
        val out = cfg(list("a"), grid("b")).addPage(PageType.MODULES, "a")
        assertEquals(ModulesContent, out.pages[1].content)
        assertTrue(out.hasModulesPage)
    }

    @Test fun addModulesPageDoesNothingWhenOneExists() {
        val c = cfg(list("a"), modules("m"))
        assertSame(c, c.addPage(PageType.MODULES, "a"))
    }

    @Test fun convertLeavesAModulesPageAlone() {
        val c = cfg(list("a"), modules("m"), grid("g"))
        assertSame(c, c.convertPage("m", PageType.LIST))
        assertSame(c, c.convertPage("m", PageType.GRID))
        assertSame(c, c.convertPage("a", PageType.MODULES))
        assertSame(c, c.convertPage("g", PageType.MODULES))
    }

    @Test fun upgradeInsertsAfterTheFirstListPage() {
        val out = cfg(grid("g1"), list("l"), grid("g2")).withModulesPage()
        assertEquals(ModulesContent, out.pages[2].content)
        assertEquals(listOf("g1", "l"), out.pages.take(2).map { it.id })
        assertTrue(out.modulesPageAdded)
    }

    @Test fun upgradeWithoutAListPageInsertsAtIndexOne() {
        val out = cfg(grid("g1"), grid("g2")).withModulesPage()
        assertEquals(ModulesContent, out.pages[1].content)
        assertEquals(3, out.pages.size)
    }

    @Test fun upgradeRunsOnce() {
        val c = cfg(list("a"), grid("g")).copy(modulesPageAdded = true)
        assertSame(c, c.withModulesPage())
    }

    @Test fun upgradeKeepsAnExistingModulesPage() {
        val out = cfg(list("a"), modules("m")).withModulesPage()
        assertEquals(listOf("a", "m"), out.pages.map { it.id })
        assertTrue(out.modulesPageAdded)
    }

    @Test fun aLoneModulesPageIsKeptAndCanGainAGridPage() {
        val c = cfg(modules("m"))
        assertSame(c, c.removePage("m"))
        assertEquals(GridContent(items = emptyList()), c.addPage(PageType.GRID, "m").pages[1].content)
    }

    // ---- page type and number (Pages manager) ----

    @Test fun pageTypeFollowsContent() {
        assertEquals(PageType.LIST, list("l").type)
        assertEquals(PageType.GRID, grid("g").type)
        assertEquals(PageType.MODULES, modules("m").type)
    }

    @Test fun pageNumberCountsOnlyItsTypeInOrder() {
        val c = cfg(list("l1"), grid("g1"), list("l2"), grid("g2"), modules("m"))
        assertEquals(listOf(1, 1, 2, 2, null), c.pages.map { c.pageNumber(it.id) })
    }

    @Test fun pageNumberIsNullForASingleType() {
        val c = cfg(list("l"), grid("g"))
        assertNull(c.pageNumber("l"))
        assertNull(c.pageNumber("g"))
    }

    @Test fun pageNumberIsNullForAnUnknownId() {
        assertNull(cfg(list("l"), list("l2")).pageNumber("nope"))
    }
}

package net.cybercoretech.rewind.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetOpsTest {
    private val app = AppKey("com.a", "com.a.Main", 0)
    private val app2 = AppKey("com.b", "com.b.Main", 0)
    private fun ref(id: Int) = WidgetRef(id, "com.w/.Clock", 0)

    /** gridRows is 6 by default; pages use the default 5 x 6 grid. */
    private fun config(vararg pages: Page) = RewindConfig(pages = pages.toList(), homePageId = pages.first().id)

    private fun RewindConfig.grid(id: String = "g") = (pages.single { it.id == id }.content as GridContent).items
    private fun RewindConfig.strip(id: String) = pages.single { it.id == id }.widgets

    private val gridWithApp = config(Page("g", GridContent(items = listOf(AppItem("i", Cell(0, 0), app)))))

    @Test fun addGridWidgetTakesFirstFreeSpot() {
        val out = gridWithApp.addGridWidget("g", ref(7), 4, 2)!!
        val w = out.grid().filterIsInstance<WidgetItem>().single()
        assertEquals(Cell(2, 0, 4, 2), w.cell)
        assertEquals(ref(7), w.widget)
    }

    @Test fun addGridWidgetFullReturnsNull() {
        assertNull(gridWithApp.addGridWidget("g", ref(7), 10, 12))
    }

    @Test fun addStripWidgetAppendsAndClamps() {
        val c = config(Page("l", ListContent(listOf(app))))
        val out = c.addStripWidget("l", ref(1), 2).addStripWidget("l", ref(2), 99)
        assertEquals(listOf(ref(1), ref(2)), out.strip("l").map { it.widget })
        assertEquals(listOf(2, 12), out.strip("l").map { it.height })
    }

    @Test fun removeWidgetFromGridAndStrip() {
        val c = gridWithApp.addGridWidget("g", ref(7), 4, 2)!!
        val id = c.grid().filterIsInstance<WidgetItem>().single().id
        assertEquals(listOf("i"), c.removeWidget("g", id).grid().map { it.id })
        val l = config(Page("l", ListContent(emptyList()))).addStripWidget("l", ref(1), 2)
        assertTrue(l.removeWidget("l", l.strip("l").single().id).strip("l").isEmpty())
    }

    @Test fun resizeGridWidgetRefusesOverlapAndEdge() {
        val c = gridWithApp.addGridWidget("g", ref(7), 4, 2)!!
        val id = c.grid().filterIsInstance<WidgetItem>().single().id
        // Cell(2,0) widening left would need x < 2; it keeps x, so overlap comes from a neighbour on the right.
        val withRight = c.copy(pages = listOf(Page("g", GridContent(items = c.grid() + AppItem("r", Cell(6, 0), app2)))))
        assertFalse(withRight.canResizeGridWidget("g", id, 6, 2))
        assertSame(withRight, withRight.resizeGridWidget("g", id, 6, 2))
        assertFalse(c.canResizeGridWidget("g", id, 10, 2)) // past the right edge from x = 2
        assertFalse(c.canResizeGridWidget("g", id, 1, 2)) // below one cell
    }

    @Test fun resizeGridWidgetGrows() {
        val c = gridWithApp.addGridWidget("g", ref(7), 4, 2)!!
        val id = c.grid().filterIsInstance<WidgetItem>().single().id
        assertTrue(c.canResizeGridWidget("g", id, 8, 4))
        assertEquals(Cell(2, 0, 8, 4), c.resizeGridWidget("g", id, 8, 4).grid().first { it.id == id }.cell)
    }

    @Test fun resizeStripWidgetClamps() {
        val c = config(Page("l", ListContent(emptyList()))).addStripWidget("l", ref(1), 2)
        val id = c.strip("l").single().id
        assertEquals(6, c.resizeStripWidget("l", id, 6).strip("l").single().height)
        assertEquals(1, c.resizeStripWidget("l", id, 0).strip("l").single().height)
        assertEquals(12, c.resizeStripWidget("l", id, 40).strip("l").single().height)
    }

    @Test fun moveStripWidgetUpDownAndClamps() {
        val c = config(Page("l", ListContent(emptyList()))).addStripWidget("l", ref(1), 2).addStripWidget("l", ref(2), 2).addStripWidget("l", ref(3), 2)
        val ids = c.strip("l").map { it.id }
        assertEquals(listOf(ids[1], ids[0], ids[2]), c.moveStripWidget("l", ids[1], -1).strip("l").map { it.id })
        assertEquals(listOf(ids[0], ids[2], ids[1]), c.moveStripWidget("l", ids[1], 1).strip("l").map { it.id })
        assertSame(c, c.moveStripWidget("l", ids[0], -1))
        assertSame(c, c.moveStripWidget("l", ids[2], 1))
    }

    @Test fun rebindSwapsRef() {
        val unbound = ref(WIDGET_UNBOUND)
        val c = gridWithApp.addGridWidget("g", unbound, 4, 2)!!.addStripWidget("g", unbound, 2)
        val id = c.grid().filterIsInstance<WidgetItem>().single().id
        assertEquals(ref(9), c.rebindWidget("g", id, ref(9)).widgetRef("g", id))
        val l = config(Page("l", ListContent(emptyList()))).addStripWidget("l", unbound, 2)
        val sid = l.strip("l").single().id
        assertEquals(ref(4), l.rebindWidget("l", sid, ref(4)).widgetRef("l", sid))
    }

    @Test fun allWidgetIdsSkipsUnbound() {
        val c = gridWithApp.addGridWidget("g", ref(7), 4, 2)!!.copy()
            .let { it.copy(pages = it.pages + Page("l", ListContent(emptyList()))) }
            .addStripWidget("l", ref(8), 2).addStripWidget("l", ref(WIDGET_UNBOUND), 2)
        assertEquals(setOf(7, 8), c.allWidgetIds())
    }

    @Test fun forgetWidgetIdsUnbindsAll() {
        val c = gridWithApp.addGridWidget("g", ref(7), 4, 2)!!
            .let { it.copy(pages = it.pages + Page("l", ListContent(emptyList()))) }
            .addStripWidget("l", ref(8), 2)
        val out = c.forgetWidgetIds()
        assertTrue(out.allWidgetIds().isEmpty())
        assertEquals("com.w/.Clock", out.strip("l").single().widget.provider)
        assertNull(out.validationError())
    }

    @Test fun gridToListMovesWidgetsToStripInReadingOrder() {
        val c = config(
            Page(
                "g",
                GridContent(
                    items = listOf(
                        WidgetItem("low", Cell(0, 8, 4, 2), ref(1)),
                        WidgetItem("top", Cell(0, 0, 10, 4), ref(2)),
                        AppItem("i", Cell(0, 4), app),
                    ),
                ),
            ),
        )
        val out = c.convertPage("g", PageType.LIST)
        assertEquals(listOf(app), (out.pages.single().content as ListContent).favourites)
        assertEquals(listOf("top", "low"), out.strip("g").map { it.id })
        assertEquals(listOf(4, 2), out.strip("g").map { it.height })
        assertNull(out.validationError())
    }

    @Test fun listToGridPlacesStripWidgetsFirstFullWidth() {
        val c = config(Page("l", ListContent(listOf(app, app2)), widgets = listOf(StripWidget("a", ref(1), 4), StripWidget("b", ref(2), 2))))
        val out = c.convertPage("l", PageType.GRID)
        val items = out.grid("l")
        assertEquals(Cell(0, 0, 10, 4), items.first { it.id == "a" }.cell)
        assertEquals(Cell(0, 4, 10, 2), items.first { it.id == "b" }.cell)
        assertEquals(Cell(0, 6, 2, 2), items.filterIsInstance<AppItem>().first { it.key == app }.cell)
        assertTrue(out.strip("l").isEmpty())
        assertNull(out.validationError())
    }

    @Test fun listToGridDropsWidgetsThatDontFit() {
        // 6 rows = 12 half-rows; the apps keep the last row, so "b" (8 + 6 > 10) doesn't fit and is dropped.
        val c = config(Page("l", ListContent(listOf(app, app2)), widgets = listOf(StripWidget("a", ref(1), 8), StripWidget("b", ref(2), 6))))
        val out = c.convertPage("l", PageType.GRID)
        val items = out.grid("l")
        assertEquals(listOf("a"), items.filterIsInstance<WidgetItem>().map { it.id })
        assertEquals(setOf(1), out.allWidgetIds())
        assertEquals(setOf(app, app2), items.filterIsInstance<AppItem>().map { it.key }.toSet())
        assertEquals(Cell(0, 8, 2, 2), items.filterIsInstance<AppItem>().first { it.key == app }.cell)
        assertNull(out.validationError())
    }

    @Test fun listToGridKeepsAppsWhenAWidgetWouldFillTheGrid() {
        val c = config(Page("l", ListContent(listOf(app)), widgets = listOf(StripWidget("a", ref(1), 12))))
        val items = c.convertPage("l", PageType.GRID).grid("l")
        assertTrue(items.none { it is WidgetItem })
        assertEquals(listOf(app), items.filterIsInstance<AppItem>().map { it.key })
    }

    @Test fun modulesPageTakesStripWidgets() {
        val c = config(Page("l", ListContent(emptyList())), Page("m", ModulesContent))
        val out = c.addStripWidget("m", ref(1), 2)
        assertEquals(1, out.strip("m").size)
        assertNotNull(out.widgetRef("m", out.strip("m").single().id))
    }

    @Test fun gridToListClampsTallWidgetsToTheStripRange() {
        // A 5 x 10 grid page on a config with 6 rows: a widget 16 half-cells tall becomes 12 in the strip.
        val c = config(Page("g", GridContent(5, 10, listOf(WidgetItem("w", Cell(0, 0, 10, 16), ref(1))))))
        val out = c.convertPage("g", PageType.LIST)
        assertEquals(12, out.strip("g").single().height)
        assertNull(out.validationError())
    }

    @Test fun fewerGridRowsClampsStripHeights() {
        val c = RewindConfig(
            pages = listOf(Page("l", ListContent(emptyList()), widgets = listOf(StripWidget("s", WidgetRef(3, "com.w/.Clock", 0), 8)))),
            homePageId = "l", gridRows = 6,
        )
        assertNull(c.validationError())
        val out = c.withGridSize(c.gridColumns, 3)
        assertEquals(listOf(6), out.pages.single().widgets.map { it.height })
        assertNull("a smaller grid must still load", out.validationError())
    }

    @Test fun stripLeavesRoomForTheHeaderAndARow() {
        // 6 rows: a strip may hold 6 * 2 - 4 = 8 half-cells in all.
        val c = config(Page("l", ListContent(emptyList()))).addStripWidget("l", ref(1), 6)
        assertEquals(8, stripRoom(6))
        assertTrue(c.canAddStripWidget("l", 2))
        assertFalse(c.canAddStripWidget("l", 4))
    }
}

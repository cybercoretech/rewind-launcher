package net.cybercoretech.rewind.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RetroWidgetsTest {
    private val app = AppKey("com.a", "com.a.Main", 0)

    /** gridRows is 6 by default; a grid page is 5 x 6 cells unless given. */
    private fun config(vararg pages: Page, gridRows: Int = 6) =
        RewindConfig(pages = pages.toList(), homePageId = pages.first().id, gridRows = gridRows)

    private fun RewindConfig.grid(id: String = "g") = (pages.single { it.id == id }.content as GridContent).items
    private fun RewindConfig.strip(id: String) = pages.single { it.id == id }.widgets
    private val emptyGrid = config(Page("g", GridContent(items = emptyList())))

    @Test fun refRoundTripsAndNamesItsKind() {
        val ref = emptyGrid.newBuiltinRef(RetroWidget.FLIP_CLOCK)
        assertEquals("rewind:flip-clock", ref.provider)
        assertEquals(0L, ref.userSerial)
        val back = RewindJson.decodeFromString(WidgetRef.serializer(), RewindJson.encodeToString(WidgetRef.serializer(), ref))
        assertEquals(ref, back)
        assertTrue(back.isBuiltin)
        assertEquals(RetroWidget.FLIP_CLOCK, back.builtin)
        assertEquals(listOf("flip-clock", "lcd-clock", "analog-clock", "battery", "cassette", "pager"), RetroWidget.entries.map { it.id })
    }

    @Test fun unknownRewindKindIsBuiltinButHasNoKind() {
        val ref = WidgetRef(-9, "rewind:walkman", 0)
        assertTrue(ref.isBuiltin)
        assertNull(ref.builtin)
        assertFalse(WidgetRef(5, "com.w/.Clock", 0).isBuiltin)
    }

    @Test fun newRefsGetUniqueNegativeIds() {
        var c = emptyGrid
        repeat(3) { c = c.addBuiltinWidget("g", RetroWidget.BATTERY)!! }
        val ids = c.grid().filterIsInstance<WidgetItem>().map { it.widget.appWidgetId }
        assertEquals(listOf(-2, -3, -4), ids)
        // A strip on another page shares the same id space.
        val withList = c.copy(pages = c.pages + Page("l", ListContent(listOf(app))))
        assertEquals(-5, withList.newBuiltinRef(RetroWidget.BATTERY).appWidgetId)
    }

    @Test fun allWidgetIdsSkipsBuiltins() {
        val c = emptyGrid.addGridWidget("g", WidgetRef(7, "com.w/.Clock", 0), 2, 2)!!.addBuiltinWidget("g", RetroWidget.LCD_CLOCK)!!
        assertEquals(setOf(7), c.allWidgetIds())
    }

    @Test fun forgetWidgetIdsKeepsBuiltins() {
        val c = config(Page("g", GridContent(items = emptyList())), Page("l", ListContent(listOf(app))))
            .addGridWidget("g", WidgetRef(7, "com.w/.Clock", 0), 2, 2)!!
            .addBuiltinWidget("g", RetroWidget.ANALOG_CLOCK)!!
            .addBuiltinWidget("l", RetroWidget.BATTERY)!!
        val out = c.forgetWidgetIds()
        val grid = out.grid().filterIsInstance<WidgetItem>().map { it.widget }
        assertEquals(WIDGET_UNBOUND, grid.single { !it.isBuiltin }.appWidgetId)
        assertEquals(c.grid().filterIsInstance<WidgetItem>().single { it.widget.isBuiltin }.widget, grid.single { it.isBuiltin })
        assertEquals(c.strip("l"), out.strip("l"))
    }

    @Test fun twoBuiltinsPassValidation() {
        val c = emptyGrid.addBuiltinWidget("g", RetroWidget.BATTERY)!!.addBuiltinWidget("g", RetroWidget.BATTERY)!!
        assertNull(c.validationError())
    }

    /** The rule older builds apply on load: every id other than -1 counts as bound and must be unique, else the layout is rejected. */
    @Test fun olderBuildValidationAcceptsBuiltins() {
        val c = config(Page("g", GridContent(items = emptyList())), Page("l", ListContent(listOf(app))))
            .addBuiltinWidget("g", RetroWidget.FLIP_CLOCK)!!
            .addBuiltinWidget("g", RetroWidget.BATTERY)!!
            .addBuiltinWidget("l", RetroWidget.LCD_CLOCK)!!
        val refs = c.pages.flatMap { p -> (p.content as? GridContent)?.items.orEmpty().filterIsInstance<WidgetItem>().map { it.widget } + p.widgets.map { it.widget } }
        val bound = refs.filter { it.appWidgetId != -1 }.map { it.appWidgetId }
        assertEquals(bound.size, bound.toSet().size)
        assertTrue(refs.all { it.provider.isNotBlank() })
    }

    @Test fun placesDefaultSizeOnGrid() {
        val out = emptyGrid.addBuiltinWidget("g", RetroWidget.FLIP_CLOCK)!!
        assertEquals(Cell(0, 0, 8, 4), out.grid().single().cell)
        val battery = emptyGrid.addBuiltinWidget("g", RetroWidget.BATTERY)!!
        assertEquals(Cell(0, 0, 4, 2), battery.grid().single().cell)
    }

    @Test fun shrinksToAThreeColumnGrid() {
        val c = config(Page("g", GridContent(columns = 3, rows = 3, items = emptyList())))
        assertEquals(Cell(0, 0, 6, 4), c.addBuiltinWidget("g", RetroWidget.FLIP_CLOCK)!!.grid().single().cell)
        assertEquals(Cell(0, 0, 6, 2), c.addBuiltinWidget("g", RetroWidget.LCD_CLOCK)!!.grid().single().cell)
    }

    @Test fun stripTakesDefaultHeightShrinksToRoomAndRefusesUnderTwo() {
        val l = config(Page("l", ListContent(listOf(app))))
        assertEquals(listOf(4), l.addBuiltinWidget("l", RetroWidget.FLIP_CLOCK)!!.strip("l").map { it.height })
        // 3 rows: the strip has room for 2 half-cells, so a 4-tall clock shrinks to 2, and then nothing more fits.
        val small = config(Page("l", ListContent(listOf(app))), gridRows = 3)
        val one = small.addBuiltinWidget("l", RetroWidget.ANALOG_CLOCK)!!
        assertEquals(listOf(2), one.strip("l").map { it.height })
        assertNull(one.addBuiltinWidget("l", RetroWidget.BATTERY))
    }

    @Test fun fullGridGivesNull() {
        val items = (0 until 5).flatMap { x -> (0 until 6).map { y -> AppItem("a$x$y", Cell(x * 2, y * 2), app) } }
        val full = config(Page("g", GridContent(items = items)))
        assertNull(full.addBuiltinWidget("g", RetroWidget.BATTERY))
    }
}

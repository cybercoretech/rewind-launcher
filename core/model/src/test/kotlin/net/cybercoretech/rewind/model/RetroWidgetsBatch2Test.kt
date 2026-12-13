package net.cybercoretech.rewind.model

import org.junit.Assert.assertEquals
import org.junit.Test

class RetroWidgetsBatch2Test {
    private val app = AppKey("com.a", "com.a.Main", 0)

    @Test fun newKindsRoundTripAndShrink() {
        assertEquals(listOf("flip-clock", "lcd-clock", "analog-clock", "battery", "cassette", "pager"), RetroWidget.entries.map { it.id })
        val grid = RewindConfig(pages = listOf(Page("g", GridContent(columns = 3, rows = 3, items = emptyList()))), homePageId = "g")
        val c = grid.addBuiltinWidget("g", RetroWidget.CASSETTE)!!
        val w = (c.pages.single().content as GridContent).items.single() as WidgetItem
        assertEquals(Cell(0, 0, 6, 4), w.cell)
        assertEquals(RetroWidget.CASSETTE, RewindJson.decodeFromString(WidgetRef.serializer(), RewindJson.encodeToString(WidgetRef.serializer(), w.widget)).builtin)
        val list = RewindConfig(pages = listOf(Page("l", ListContent(listOf(app)))), homePageId = "l").addBuiltinWidget("l", RetroWidget.PAGER)!!
        assertEquals(listOf(2), list.pages.single().widgets.map { it.height })
        assertEquals(null, c.addBuiltinWidget("g", RetroWidget.PAGER)?.validationError())
    }
}

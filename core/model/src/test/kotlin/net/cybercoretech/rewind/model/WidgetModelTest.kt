package net.cybercoretech.rewind.model

import net.cybercoretech.rewind.catalog.CatalogEvent
import net.cybercoretech.rewind.catalog.CatalogState
import net.cybercoretech.rewind.catalog.reconcile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetModelTest {
    private val app = AppKey("com.a", "com.a.Main", 0)
    private val ref = WidgetRef(7, "com.w/.Clock", 0)

    private fun config(vararg pages: Page) = RewindConfig(pages = pages.toList(), homePageId = pages.first().id)

    private fun encode(c: RewindConfig) = RewindJson.encodeToString(RewindConfig.serializer(), c)
    private fun decode(s: String) = RewindJson.decodeFromString(RewindConfig.serializer(), s)

    @Test fun oldConfigEncodesUnchanged() {
        val c = config(
            Page("l", ListContent(listOf(app))),
            Page("g", GridContent(items = listOf(AppItem("i", Cell(0, 0), app)))),
            Page("m", ModulesContent),
        )
        val text = encode(c)
        assertFalse(text, "widget" in text)
        assertEquals(c, decode(text))
    }

    @Test fun widgetItemRoundTrips() {
        val c = config(Page("g", GridContent(items = listOf(WidgetItem("w1", Cell(0, 0, 4, 2), ref)))))
        val text = encode(c)
        assertTrue(text, "\"type\":\"widget\"" in text)
        assertEquals(c, decode(text))
    }

    @Test fun stripRoundTrips() {
        val c = config(Page("l", ListContent(listOf(app)), widgets = listOf(StripWidget("s1", WidgetRef(8, "com.w/.Clock", 0), 4))))
        assertEquals(c, decode(encode(c)))
    }

    @Test fun validationRejectsBlankProvider() {
        val c = config(Page("g", GridContent(items = listOf(WidgetItem("w1", Cell(0, 0, 4, 2), ref.copy(provider = " "))))))
        assertNotNull(c.validationError())
    }

    @Test fun validationRejectsStripHeightOutOfRange() {
        for (h in listOf(0, 6 * 2 + 1)) {
            val c = config(Page("l", ListContent(emptyList()), widgets = listOf(StripWidget("s1", ref, h))))
            assertNotNull("height $h", c.validationError())
        }
        assertNull(config(Page("l", ListContent(emptyList()), widgets = listOf(StripWidget("s1", ref, 12)))).validationError())
    }

    @Test fun validationRejectsDuplicateBoundIds() {
        val c = config(
            Page("g", GridContent(items = listOf(WidgetItem("w1", Cell(0, 0, 4, 2), ref)))),
            Page("l", ListContent(emptyList()), widgets = listOf(StripWidget("s1", ref, 2))),
        )
        assertNotNull(c.validationError())
    }

    @Test fun validationAllowsManyUnbound() {
        val unbound = ref.copy(appWidgetId = WIDGET_UNBOUND)
        val c = config(
            Page("g", GridContent(items = listOf(WidgetItem("w1", Cell(0, 0, 4, 2), unbound)))),
            Page("l", ListContent(emptyList()), widgets = listOf(StripWidget("s1", unbound, 2))),
        )
        assertNull(c.validationError())
        assertFalse(unbound.bound)
        assertTrue(ref.bound)
    }

    @Test fun gridToListKeepsAppsWithWidgetPresent() {
        val c = config(Page("g", GridContent(items = listOf(AppItem("i", Cell(0, 0), app), WidgetItem("w1", Cell(2, 0, 4, 2), ref)))))
        val list = c.convertPage("g", PageType.LIST).pages.single().content as ListContent
        assertEquals(listOf(app), list.favourites)
    }

    @Test fun reconcileIgnoresWidgets() {
        val c = config(Page("g", GridContent(items = listOf(AppItem("i", Cell(0, 0), app), WidgetItem("w1", Cell(2, 0, 4, 2), ref)))))
        val out = c.reconcile(CatalogEvent.PackageRemoved(0, "com.a"), CatalogState())
        assertEquals(listOf("w1"), (out.pages.single().content as GridContent).items.map { it.id })
    }
}

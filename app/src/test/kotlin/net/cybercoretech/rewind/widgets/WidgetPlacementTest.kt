package net.cybercoretech.rewind.widgets

import android.content.ComponentName
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.ModulesContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.WIDGET_UNBOUND
import net.cybercoretech.rewind.model.WidgetItem
import net.cybercoretech.rewind.model.WidgetRef
import net.cybercoretech.rewind.model.addGridWidget
import net.cybercoretech.rewind.model.allWidgetIds
import net.cybercoretech.rewind.model.removeWidget
import net.cybercoretech.rewind.model.widgetRef
import net.cybercoretech.rewind.testutil.FakeHostOps
import net.cybercoretech.rewind.widgets.host.ProviderEntry
import net.cybercoretech.rewind.widgets.host.WidgetBindCoordinator
import net.cybercoretech.rewind.widgets.host.WidgetBindFlow
import net.cybercoretech.rewind.widgets.host.WidgetManagerOps
import net.cybercoretech.rewind.widgets.host.WidgetTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WidgetPlacementTest {
    private val app = AppKey("com.a", "Main", 0)
    private val user = android.os.Process.myUserHandle()
    /** 180 x 110 dp: on a 400 x 800 dp page with 5 x 6 cells (80 x 133.3 dp) that is 3 x 1 cells. */
    private val entry = ProviderEntry(ComponentName("com.w", "com.w.Clock"), user, "Clock", "Clocks", 0, minWidthDp = 180, minHeightDp = 110)
    private val ref = WidgetRef(7, "com.w/.Clock", 0)
    private val page = PageSizeDp(400f, 800f)

    private val config = RewindConfig(
        pages = listOf(
            Page("g", GridContent(5, 6, listOf(AppItem("i", Cell(0, 0), app)))),
            Page("l", ListContent(listOf(app))),
            Page("m", ModulesContent),
        ),
        homePageId = "g",
    )

    @Test fun addToGridPlacesAtMinSize() {
        val out = config.placeWidget(ref, entry, WidgetTarget("g", null), page)!!
        val w = (out.pages.first().content as GridContent).items.filterIsInstance<WidgetItem>().single()
        assertEquals(Cell(2, 0, 6, 2), w.cell)
    }

    @Test fun addToListAppendsToStrip() {
        // 800 / 12 = 66.7 dp per half-cell: 110 dp needs 2.
        val out = config.placeWidget(ref, entry, WidgetTarget("l", null), page)!!
        assertEquals(listOf(2), out.pages[1].widgets.map { it.height })
    }

    @Test fun addToModulesAppendsToStrip() {
        // 200 / 66.7 = 3 half-cells, rounded up to whole cells (the resize sheet steps in cells): 4.
        val out = config.placeWidget(ref, entry.copy(minHeightDp = 200), WidgetTarget("m", null), page)!!
        assertEquals(listOf(4), out.pages[2].widgets.map { it.height })
    }

    @Test fun fullStripIsNull() {
        val full = config.copy(pages = config.pages.map { if (it.id == "l") it.copy(widgets = listOf(net.cybercoretech.rewind.model.StripWidget("s", ref, 8))) else it })
        assertNull(full.placeWidget(ref.copy(appWidgetId = 8), entry, WidgetTarget("l", null), page))
    }

    @Test fun noRoomOnGridIsNull() {
        assertNull(config.placeWidget(ref, entry.copy(minWidthDp = 2000), WidgetTarget("g", null), page))
    }

    @Test fun setUpAgainRebinds() {
        val withUnbound = config.addGridWidget("g", ref.copy(appWidgetId = WIDGET_UNBOUND), 4, 2)!!
        val id = (withUnbound.pages.first().content as GridContent).items.filterIsInstance<WidgetItem>().single().id
        val out = withUnbound.placeWidget(ref.copy(appWidgetId = 9), entry, WidgetTarget("g", id), page)!!
        assertEquals(9, out.widgetRef("g", id)!!.appWidgetId)
    }

    @Test fun setUpAgainForAGoneItemIsNull() {
        assertNull(config.placeWidget(ref, entry, WidgetTarget("g", "nope"), page))
    }

    private class Manager : WidgetManagerOps {
        override fun bindIfAllowed(id: Int, user: android.os.UserHandle, provider: ComponentName) = true
        override fun needsConfigure(id: Int) = false
        override fun userSerial(user: android.os.UserHandle) = 0L
    }

    /** Review Focus 3: a full grid adds nothing, gives the id back and says why. */
    @Test fun noRoomReleasesIdAndSays() {
        val host = FakeHostOps()
        var current = config
        val said = mutableListOf<String>()
        val coordinator = WidgetBindCoordinator(
            WidgetBindFlow(host, Manager()), launchBind = {}, launchConfigure = {},
            addWidget = widgetAdder({ current }, { current = it }, { page }, { said += it }, noRoom = "No room for that widget on this page"),
        )
        coordinator.start(entry.copy(minWidthDp = 2000), WidgetTarget("g", null))
        assertEquals(listOf(100), host.deleted)
        assertEquals(listOf("No room for that widget on this page"), said)
        assertEquals(config, current)
    }

    @Test fun addedWidgetIsSavedAndIdKept() {
        val host = FakeHostOps()
        var current = config
        val coordinator = WidgetBindCoordinator(
            WidgetBindFlow(host, Manager()), launchBind = {}, launchConfigure = {},
            addWidget = widgetAdder({ current }, { current = it }, { page }, {}, noRoom = ""),
        )
        coordinator.start(entry, WidgetTarget("l", null))
        assertEquals(setOf(100), current.allWidgetIds())
        assertTrue(host.deleted.isEmpty())
    }

    @Test fun cleanupDeletesOrphans() {
        val host = FakeHostOps(allocated = mutableSetOf(3, 5))
        assertEquals(listOf(3), cleanupWidgets(host, inUse = { setOf(5) }, inFlight = { null }))
        assertEquals(setOf(5), host.allocatedIds())
    }

    @Test fun cleanupSkipsWhenIdsUnknown() {
        val host = FakeHostOps(allocated = mutableSetOf(3, 5))
        assertTrue(cleanupWidgets(host, inUse = { null }, inFlight = { null }).isEmpty())
    }

    @Test fun cleanupKeepsInFlight() {
        val host = FakeHostOps(allocated = mutableSetOf(3, 5))
        assertEquals(listOf(5), cleanupWidgets(host, inUse = { emptySet() }, inFlight = { 3 }))
    }

    @Test fun removeReleasesId() {
        val host = FakeHostOps(allocated = mutableSetOf(7))
        val withWidget = config.addGridWidget("g", ref, 4, 2)!!
        val id = (withWidget.pages.first().content as GridContent).items.filterIsInstance<WidgetItem>().single().id
        assertTrue(cleanupWidgets(host, { withWidget.allWidgetIds() }, { null }).isEmpty())
        assertEquals(listOf(7), cleanupWidgets(host, { withWidget.removeWidget("g", id).allWidgetIds() }, { null }))
    }

    /**
     * Review M1: a bind can start, or finish and be saved, while cleanup runs off the main thread. The host's ids
     * are read first, then the bind in flight, then the config, so an id is never seen allocated but in neither.
     */
    @Test fun cleanupReadsTheHostBeforeTheBindAndTheConfig() {
        val order = mutableListOf<String>()
        val host = object : net.cybercoretech.rewind.widgets.host.WidgetHostOps {
            override fun allocate() = 0
            override fun delete(id: Int) { order += "delete $id" }
            override fun allocatedIds(): Set<Int> { order += "host"; return setOf(4) }
        }
        // The bind of id 4 finishes and is saved between the in-flight read and the config read.
        cleanupWidgets(host, inUse = { order += "config"; setOf(4) }, inFlight = { order += "bind"; null })
        assertEquals(listOf("host", "bind", "config"), order)
    }
}

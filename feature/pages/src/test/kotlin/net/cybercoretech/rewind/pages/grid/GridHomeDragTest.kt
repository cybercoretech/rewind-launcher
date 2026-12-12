package net.cybercoretech.rewind.pages.grid

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.DragSource
import net.cybercoretech.rewind.model.DropTarget
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.GridItem
import net.cybercoretech.rewind.pages.drag.HomeDragState
import net.cybercoretech.rewind.pages.drag.Hover
import net.cybercoretech.rewind.pages.drag.LocalHomeDrag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** GridPage inside the home screen's drag: drags go through [HomeDragState] and the page answers hovers. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GridHomeDragTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private val phone = AppKey("com.phone", "Main", 0)
    private val maps = AppKey("com.maps", "Main", 0)
    private val mail = AppKey("com.mail", "Main", 0)
    private val apps = listOf(
        AppEntry(phone, "Phone", ProfileKind.PERSONAL),
        AppEntry(maps, "Maps", ProfileKind.PERSONAL),
        AppEntry(mail, "Mail", ProfileKind.PERSONAL),
    ).associateBy { it.key }

    // 300 x 360 dp at density 1: 5 x 6 grid, 30 x 30 half-cells.
    private val gridSize = Modifier.size(300.dp, 360.dp)
    private val drag = HomeDragState()
    private val drops = mutableListOf<Pair<DragSource, Hover?>>()
    private val events = mutableListOf<GridEditEvent>()

    private fun show(c: GridContent, locked: Boolean = false, foreign: (DragSource) -> GridItem? = { null }) {
        rule.setContent {
            CompositionLocalProvider(LocalHomeDrag provides drag) {
                GridPage(c, apps, false, { _, _ -> }, {}, { events += it }, gridSize, pageId = "p", draggedItem = foreign, locked = locked)
            }
        }
        rule.runOnIdle {
            drag.onDrop = { s, h -> drops += s to h }
            drag.settle("p")
        }
    }

    private fun holdAndDrag(from: Offset, to: Offset) {
        rule.onNodeWithTag("page-grid").performTouchInput { down(from) }
        rule.mainClock.advanceTimeBy(800)
        rule.onNodeWithTag("page-grid").performTouchInput { moveTo((from + to) / 2f) }
        rule.onNodeWithTag("page-grid").performTouchInput { moveTo(to) }
        rule.onNodeWithTag("page-grid").performTouchInput { up() }
        rule.waitForIdle()
    }

    @Test fun dragOnSamePageReportsGridCell() {
        show(GridContent(5, 6, listOf(AppItem("a", Cell(0, 0), phone))))
        holdAndDrag(Offset(30f, 30f), Offset(150f, 150f))
        assertEquals(listOf(DragSource.Grid("p", "a") to Hover.Accept(DropTarget.GridCell("p", Cell(4, 4, 2, 2)))), drops)
        assertTrue("no direct edit events: $events", events.isEmpty())
        assertFalse(drag.active)
    }

    @Test fun dragOntoAppReportsMerge() {
        show(GridContent(5, 6, listOf(AppItem("a", Cell(0, 0), phone), AppItem("b", Cell(4, 0), maps))))
        holdAndDrag(Offset(30f, 30f), Offset(150f, 30f))
        assertEquals(listOf(DragSource.Grid("p", "a") to Hover.Accept(DropTarget.GridMerge("p", "b"))), drops)
    }

    @Test fun foreignAppOverEmptyCellAccepts() {
        val src = DragSource.Grid("other", "x")
        show(GridContent(5, 6, listOf(AppItem("a", Cell(0, 0), phone)))) { if (it == src) AppItem("x", Cell(0, 0), mail) else null }
        rule.runOnIdle {
            drag.start(src, Offset(150f, 150f)) {}
            Snapshot.sendApplyNotifications()
        }
        rule.waitForIdle()
        assertEquals(Hover.Accept(DropTarget.GridCell("p", Cell(4, 4, 2, 2))), drag.hover)
        rule.onNodeWithTag("drop-preview").assertExists()
    }

    @Test fun foreignFolderOverAppIsRefused() {
        val src = DragSource.Grid("other", "f")
        show(GridContent(5, 6, listOf(AppItem("a", Cell(0, 0), phone)))) {
            net.cybercoretech.rewind.model.FolderItem("f", Cell(0, 0), "F", listOf(maps, mail))
        }
        rule.runOnIdle { drag.start(src, Offset(30f, 30f)) {}; Snapshot.sendApplyNotifications() }
        rule.waitForIdle()
        assertEquals(Hover.Refuse(net.cybercoretech.rewind.pages.drag.DropRefusal.NOT_HERE), drag.hover)
    }

    @Test fun lockedPageStartsNoDrag() {
        show(GridContent(5, 6, listOf(AppItem("a", Cell(0, 0), phone))), locked = true)
        holdAndDrag(Offset(30f, 30f), Offset(150f, 150f))
        assertTrue(drops.isEmpty())
        assertTrue(events.isEmpty())
    }

    @Test fun standaloneStillEmitsMoveEvent() {
        rule.setContent {
            GridPage(GridContent(5, 6, listOf(AppItem("a", Cell(0, 0), phone))), apps, false, { _, _ -> }, {}, { events += it }, gridSize)
        }
        holdAndDrag(Offset(30f, 30f), Offset(150f, 150f))
        assertEquals(listOf<GridEditEvent>(GridEditEvent.Move("a", Cell(4, 4, 2, 2))), events)
    }
}

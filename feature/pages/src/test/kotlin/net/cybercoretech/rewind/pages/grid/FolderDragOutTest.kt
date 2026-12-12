package net.cybercoretech.rewind.pages.grid

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.DragSource
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.model.FolderLook
import net.cybercoretech.rewind.model.FolderOpen
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.pages.drag.HomeDragState
import net.cybercoretech.rewind.pages.drag.Hover
import net.cybercoretech.rewind.pages.drag.LocalHomeDrag
import net.cybercoretech.rewind.pages.tileTag
import net.cybercoretech.rewind.theme.ui.folders.LocalFolderLook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Dragging an app out of an open folder hands it to the home screen's drag. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FolderDragOutTest {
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
    private val folder = FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps, mail))
    private val drag = HomeDragState()
    private val drops = mutableListOf<Pair<DragSource, Hover?>>()
    private val events = mutableListOf<GridEditEvent>()
    private var active by mutableStateOf(true)

    private fun show(open: FolderOpen = FolderOpen.POPUP) {
        rule.setContent {
            CompositionLocalProvider(LocalHomeDrag provides drag, LocalFolderLook provides FolderLook(open = open)) {
                GridPage(
                    GridContent(5, 6, listOf(folder)), apps, false, { _, _ -> }, {}, { events += it },
                    Modifier.fillMaxSize(), active = active, pageId = "p",
                )
            }
        }
        rule.runOnIdle {
            drag.onDrop = { s, h -> drops += s to h }
            drag.settle("p")
        }
        rule.onNodeWithContentDescription("Folder Tools, 3 apps").performClick()
        rule.waitForIdle()
    }

    private val root get() = rule.onRoot().fetchSemanticsNode().size
    private fun tileCentre(key: AppKey): Offset {
        val b = rule.onNode(hasTestTag(key.tileTag()) and hasAnyAncestor(hasTestTag("folder-sheet"))).fetchSemanticsNode().boundsInRoot
        return b.center
    }

    /** Holds [key]'s tile in the open folder and drags it (window coordinates) through each point of [path]. */
    private fun holdAndMove(key: AppKey, to: Offset) {
        val path = listOf(to)
        val start = tileCentre(key)
        rule.onRoot().performTouchInput { down(start) }
        rule.mainClock.advanceTimeBy(800)
        var last = start
        for (to in path) {
            rule.onRoot().performTouchInput { moveTo((last + to) / 2f) }
            rule.onRoot().performTouchInput { moveTo(to) }
            last = to
        }
        rule.waitForIdle()
    }

    private fun lift() {
        rule.onRoot().performTouchInput { up() }
        rule.waitForIdle()
    }

    @Test fun dragBelowThePanelHandsOff() {
        show()
        val c = tileCentre(phone)
        holdAndMove(phone, Offset(c.x, root.height - 10f))
        assertEquals(DragSource.Folder("p", "f", phone), drag.source)
        rule.onNodeWithTag("folder-sheet").assertDoesNotExist()
        lift()
        assertEquals(1, drops.size)
        assertEquals(DragSource.Folder("p", "f", phone), drops.single().first)
        assertFalse(drag.active)
        rule.onNodeWithTag("folder-scrim").assertDoesNotExist()
    }

    @Test fun dragToScreenEdgeHandsOffInFullScreenFolder() {
        show(FolderOpen.FULL_SCREEN)
        val c = tileCentre(phone)
        holdAndMove(phone, Offset(root.width - 8f, c.y))
        assertEquals(DragSource.Folder("p", "f", phone), drag.source)
        lift()
    }

    @Test fun reorderInsidePanelUnchanged() {
        show()
        holdAndMove(phone, tileCentre(mail))
        lift()
        assertTrue("stayed in the folder: $drops", drops.isEmpty())
        assertEquals(listOf<GridEditEvent>(GridEditEvent.MoveInFolder("f", phone, 2)), events)
    }

    @Test fun folderStaysOpenWhilePageFlips() {
        show()
        val c = tileCentre(phone)
        holdAndMove(phone, Offset(c.x, root.height - 10f))
        rule.runOnIdle { active = false } // the pager flipped away from this page
        rule.waitForIdle()
        rule.onNodeWithTag("folder-handed-off").assertExists() // hidden, but still composed and following the finger
        rule.onRoot().performTouchInput { moveTo(Offset(c.x + 5f, root.height - 12f)) }
        lift()
        // No page took over the drop; in the app PageHost ends the wait after a moment.
        rule.runOnIdle { drag.giveUp() }
        rule.waitForIdle()
        assertEquals(1, drops.size)
        rule.onNodeWithTag("folder-handed-off").assertDoesNotExist()
    }

    @Test fun cancelAfterDragOutRestoresTheFolder() {
        show()
        val c = tileCentre(phone)
        holdAndMove(phone, Offset(c.x, root.height - 10f))
        assertTrue(drag.active)
        rule.onRoot().performTouchInput { cancel() }
        rule.waitForIdle()
        assertTrue("a cancel is not a drop: $drops", drops.isEmpty())
        assertFalse(drag.active)
        assertTrue(events.isEmpty())
        rule.onNodeWithTag("folder-handed-off").assertDoesNotExist()
        rule.onNodeWithTag("folder-scrim").assertDoesNotExist()
    }
}

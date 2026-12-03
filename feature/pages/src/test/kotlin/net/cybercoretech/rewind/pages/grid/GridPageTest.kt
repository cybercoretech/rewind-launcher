package net.cybercoretech.rewind.pages.grid

import android.content.Context
import android.graphics.Rect as AndroidRect
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.unit.width
import androidx.compose.ui.unit.height
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.pages.tileTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35]) // Robolectric's SDK ceiling
class GridPageTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private val phone = AppKey("com.phone", "Main", 0)
    private val maps = AppKey("com.maps", "Main", 0)
    private val mail = AppKey("com.mail", "Main", 0)
    private val work = AppKey("com.work", "Main", 10)
    private val apps = listOf(
        AppEntry(phone, "Phone", ProfileKind.PERSONAL),
        AppEntry(maps, "Maps", ProfileKind.PERSONAL),
        AppEntry(mail, "Mail", ProfileKind.PERSONAL),
    ).associateBy { it.key }

    // A 300 x 360 dp area at density 1: a 5 x 6 grid has 60 x 60 cells, 30 x 30 half-cells.
    private val gridSize = Modifier.size(300.dp, 360.dp)

    private fun content(vararg items: net.cybercoretech.rewind.model.GridItem) = GridContent(5, 6, items.toList())

    @Test fun itemsDrawnAtTheirCells() {
        val c = content(AppItem("a", Cell(4, 2, 2, 2), phone))
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize) }
        val b = rule.onNodeWithTag(phone.tileTag()).getBoundsInRoot()
        assertEquals(120f, b.left.value, 1f)
        assertEquals(60f, b.top.value, 1f)
        assertEquals(60f, b.width.value, 1f)
        assertEquals(60f, b.height.value, 1f)
    }

    @Test fun halfCellItemsSitBetweenColumns() {
        val c = content(AppItem("a", Cell(1, 1, 2, 2), phone))
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize) }
        val b = rule.onNodeWithTag(phone.tileTag()).getBoundsInRoot()
        assertEquals(30f, b.left.value, 1f)
        assertEquals(30f, b.top.value, 1f)
    }

    @Test fun labelsShownByDefault() {
        val c = content(AppItem("a", Cell(0, 0), phone))
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize) }
        rule.onNodeWithText("Phone").assertIsDisplayed()
    }

    @Test fun labelsHiddenWhenSetToOff() {
        val c = content(AppItem("a", Cell(0, 0), phone))
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize, showLabels = false) }
        rule.onAllNodesWithText("Phone").assertCountEquals(0)
        // Still named for screen readers.
        rule.onNodeWithContentDescription("Phone").assertExists()
    }

    @Test fun tapLaunches() {
        val c = content(AppItem("a", Cell(0, 0), phone))
        var launched: Pair<AppKey, AndroidRect?>? = null
        rule.setContent { GridPage(c, apps, false, { k, r -> launched = k to r }, {}, {}, gridSize) }
        rule.onNodeWithTag(phone.tileTag()).performClick()
        assertEquals(phone, launched?.first)
        assertNotNull(launched?.second)
    }

    @Test fun folderOpensSheet() {
        val c = content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone, maps)))
        var opened: String? = null
        var launched: AppKey? = null
        rule.setContent { GridPage(c, apps, false, { k, _ -> launched = k }, { opened = it }, {}, gridSize) }
        rule.onNodeWithContentDescription("Folder Tools, 2 apps").performClick()
        assertEquals("f", opened)
        rule.onNodeWithTag("folder-sheet").assertIsDisplayed()
        rule.onNode(hasText("Tools") and hasAnyAncestor(hasTestTag("folder-sheet"))).assertIsDisplayed()
        rule.onNodeWithText("Maps").performClick()
        assertEquals(maps, launched)
        rule.onAllNodesWithText("Maps").assertCountEquals(0) // sheet closed
    }

    @Test fun folderSheetClosesOnScrimTap() {
        val c = content(FolderItem("f", Cell(0, 0), "Tools", listOf(phone)))
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize) }
        rule.onNodeWithContentDescription("Folder Tools, 1 apps").performClick()
        rule.onNodeWithTag("folder-sheet").assertExists()
        rule.onNodeWithTag("folder-scrim").performTouchInput { click(topLeft + androidx.compose.ui.geometry.Offset(2f, 2f)) }
        rule.onAllNodes(hasTestTag("folder-sheet")).assertCountEquals(0)
    }

    @Test fun unavailableAppsHiddenSlotKept() {
        val c = content(
            AppItem("a", Cell(0, 0), work), // profile paused: not in `apps`
            AppItem("b", Cell(2, 0), phone),
        )
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize) }
        rule.onAllNodesWithText("Work").assertCountEquals(0)
        rule.onAllNodesWithTagCount(work.tileTag(), 0)
        val b = rule.onNodeWithTag(phone.tileTag()).getBoundsInRoot()
        assertEquals(60f, b.left.value, 1f) // the neighbour did not reflow into the empty slot
        assertEquals(0f, b.top.value, 1f)
    }

    @Test fun unavailableFolderAppsHiddenButFolderKept() {
        val c = content(FolderItem("f", Cell(0, 0), "Work", listOf(work)))
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize) }
        rule.onNodeWithContentDescription("Folder Work, 0 apps").performClick()
        rule.onNodeWithTag("folder-sheet").assertExists()
        rule.onAllNodesWithText("work").assertCountEquals(0)
    }

    @Test fun longPressOnEmptyCellEmitsEvent() {
        val c = content(AppItem("a", Cell(0, 0), phone))
        val events = mutableListOf<GridEditEvent>()
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, { events += it }, gridSize) }
        rule.onNodeWithTag("page-grid").performTouchInput { longClick(androidx.compose.ui.geometry.Offset(250f, 300f)) }
        assertEquals(listOf<GridEditEvent>(GridEditEvent.LongPressEmpty), events)
    }

    @Test fun longPressOnAnIconEmitsNothing() {
        val c = content(AppItem("a", Cell(0, 0), phone))
        val events = mutableListOf<GridEditEvent>()
        rule.setContent { GridPage(c, apps, false, { _, _ -> }, {}, { events += it }, gridSize) }
        rule.onNodeWithTag("page-grid").performTouchInput { longClick(androidx.compose.ui.geometry.Offset(20f, 20f)) }
        assertTrue(events.isEmpty())
    }

    @Test fun swipeOverIconsStillPagesThePager() {
        val c = content(AppItem("a", Cell(0, 0, 10, 12), phone))
        lateinit var pager: androidx.compose.foundation.pager.PagerState
        rule.setContent {
            pager = rememberPagerState { 2 }
            HorizontalPager(pager, gridSize) { GridPage(c, apps, false, { _, _ -> }, {}, {}, gridSize) }
        }
        rule.onNodeWithTag(phone.tileTag()).performTouchInput { swipeLeft() }
        rule.waitForIdle()
        assertEquals(1, pager.currentPage)
    }
}

private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTagCount(tag: String, n: Int) =
    onAllNodes(hasTestTag(tag)).assertCountEquals(n)

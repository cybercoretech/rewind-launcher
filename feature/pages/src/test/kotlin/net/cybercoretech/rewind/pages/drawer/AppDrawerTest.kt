package net.cybercoretech.rewind.pages.drawer

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.DrawerStyle
import net.cybercoretech.rewind.model.Side
import net.cybercoretech.rewind.pages.tileTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35]) // Robolectric's SDK ceiling
class AppDrawerTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private fun key(name: String) = AppKey("com.$name", "Main", 0)
    private val apps = listOf("Phone", "Messages", "Calendar", "Camera", "Maps").map {
        AppEntry(key(it.lowercase()), it, ProfileKind.PERSONAL)
    }
    private val launched = mutableListOf<AppKey>()
    private val longPressed = mutableListOf<AppKey>()
    private var closed = 0

    private fun show(
        style: DrawerStyle = DrawerStyle.LIST,
        side: Side = Side.RIGHT,
        focusSearch: Boolean = false,
        list: List<AppEntry> = apps,
    ) = rule.setContent {
        AppDrawer(
            visible = list.sortedBy { it.label },
            style = style,
            onLaunch = { k, _ -> launched += k },
            onLongPress = { longPressed += it },
            onClose = { closed++ },
            scrollerSide = side,
            focusSearch = focusSearch,
        )
    }

    private fun rowTag(label: String) = key(label.lowercase()).drawerRowTag()
    private fun top(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.top

    @Test fun listStyleIsAlphabetical() {
        show()
        val order = listOf("Calendar", "Camera", "Maps", "Messages", "Phone").map { top(rowTag(it)) }
        assertEquals(order.sorted(), order)
        rule.onNodeWithTag("drawer-header-C").assertExists()
        rule.onNodeWithTag("drawer-header-P").assertExists()
        rule.onNodeWithTag("scroller").assertExists()
        rule.onAllNodesWithTag("drawer-grid").assertCountEquals(0)
    }

    @Test fun gridStyleShowsGrid() {
        show(style = DrawerStyle.GRID)
        rule.onNodeWithTag("drawer-grid").assertExists()
        rule.onNodeWithTag(key("phone").tileTag()).assertExists()
        rule.onNodeWithText("Phone").assertExists()
        rule.onAllNodesWithTag("drawer-list").assertCountEquals(0)
    }

    @Test fun gridUsesFiveColumns() {
        show(style = DrawerStyle.GRID, list = (1..7).map { AppEntry(key("app$it"), "App $it", ProfileKind.PERSONAL) })
        val lefts = (1..7).map { rule.onNodeWithTag(key("app$it").tileTag()).fetchSemanticsNode().boundsInRoot.left }
        assertEquals(5, lefts.distinct().size)
        assertEquals(lefts[0], lefts[5], 0.5f) // sixth app wraps to column 0
    }

    @Test fun searchFiltersAndEnterLaunchesFirst() {
        show()
        rule.onNodeWithTag("drawer-search").performTextInput("ca")
        rule.onNodeWithTag(rowTag("Calendar")).assertExists()
        rule.onNodeWithTag(rowTag("Camera")).assertExists()
        rule.onNodeWithTag(rowTag("Phone")).assertDoesNotExist()
        rule.onNodeWithTag("drawer-search").performImeAction()
        assertEquals(listOf(key("calendar")), launched)
        assertEquals(1, closed)
    }

    @Test fun noResultsShowsMessage() {
        show()
        rule.onNodeWithTag("drawer-search").performTextInput("qqqq")
        rule.onNodeWithText("No apps match").assertExists()
        rule.onNodeWithTag("drawer-search").performImeAction()
        assertTrue(launched.isEmpty())
    }

    @Test fun tapLaunchesAndCloses() {
        show()
        rule.onNodeWithTag(rowTag("Maps")).performClick()
        assertEquals(listOf(key("maps")), launched)
        assertEquals(1, closed)
    }

    @Test fun longPressReportsApp() {
        show()
        rule.onNodeWithTag(rowTag("Maps")).performTouchInput { longClick() }
        assertEquals(listOf(key("maps")), longPressed)
        assertTrue(launched.isEmpty())
    }

    @Test fun gridLongPressReportsApp() {
        show(style = DrawerStyle.GRID)
        rule.onNodeWithTag(key("maps").tileTag()).performTouchInput { longClick() }
        assertEquals(listOf(key("maps")), longPressed)
        assertTrue(launched.isEmpty())
    }

    @Test fun backCloses() {
        show()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        assertEquals(1, closed)
    }

    @Test fun searchFieldIsLabelledAndFocusedOnRequest() {
        show(focusSearch = true)
        rule.onNodeWithTag("drawer-search").assertIsFocused()
        rule.onNode(androidx.compose.ui.test.hasContentDescription("Search apps")).assertExists()
    }

    @Test fun searchNotFocusedByDefault() {
        show()
        rule.onNodeWithTag("drawer-search").assertIsNotFocused()
    }

    @Test fun leftSideMirrorsScroller() {
        show(side = Side.LEFT)
        val scroller = rule.onNodeWithTag("scroller").fetchSemanticsNode().boundsInRoot
        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        assertTrue("scroller on the left edge", scroller.left < root.width / 4f)
    }

    @Test fun rightSideDefault() {
        show()
        val scroller = rule.onNodeWithTag("scroller").fetchSemanticsNode().boundsInRoot
        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        assertTrue("scroller on the right edge", scroller.right > root.width * 3f / 4f)
    }
}



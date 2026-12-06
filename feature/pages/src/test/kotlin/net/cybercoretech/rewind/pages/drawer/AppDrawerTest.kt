package net.cybercoretech.rewind.pages.drawer

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.model.BadgeSettings
import net.cybercoretech.rewind.theme.ui.badges.BadgeEnv
import net.cybercoretech.rewind.theme.ui.badges.LocalBadges
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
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

    private var hides = 0
    private val keyboard = object : androidx.compose.ui.platform.SoftwareKeyboardController {
        override fun show() {}
        override fun hide() { hides++ }
    }

    private fun show(
        style: DrawerStyle = DrawerStyle.LIST,
        side: Side = Side.RIGHT,
        focusSearch: Boolean = false,
        list: List<AppEntry> = apps,
        badges: Map<AppKey, Int> = emptyMap(),
        hiddenRow: (() -> Unit)? = null,
    ) = rule.setContent {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalSoftwareKeyboardController provides keyboard,
            LocalBadges provides BadgeEnv(BadgeSettings(enabled = badges.isNotEmpty())) { badges[it] ?: 0 },
        ) {
        AppDrawer(
            visible = list.sortedBy { it.label },
            style = style,
            onLaunch = { k, _ -> launched += k },
            onLongPress = { longPressed += it },
            onClose = { closed++ },
            scrollerSide = side,
            focusSearch = focusSearch,
            hiddenRow = hiddenRow,
        )
        }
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

    @Test fun hiddenRowIsClickable() {
        show(hiddenRow = {})
        rule.onNodeWithTag("drawer-list").performTouchInput { swipeUp() }
        rule.onNodeWithTag("drawer-list").performTouchInput { swipeUp() }
        rule.onNodeWithTag("drawer-hidden-row").assertHasClickAction()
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

    @Test fun launchingHidesTheKeyboard() {
        show(focusSearch = true)
        rule.onNodeWithTag(rowTag("Maps")).performClick()
        assertTrue("keyboard hidden on launch", hides >= 1)
    }

    @Test fun enterHidesTheKeyboard() {
        show(focusSearch = true)
        rule.onNodeWithTag("drawer-search").performTextInput("ca")
        rule.onNodeWithTag("drawer-search").performImeAction()
        assertTrue("keyboard hidden on Enter", hides >= 1)
    }

    @Test fun backHidesTheKeyboard() {
        show(focusSearch = true)
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        assertTrue("keyboard hidden on Back", hides >= 1)
        assertEquals(1, closed)
    }

    @Test fun leavingTheCompositionHidesTheKeyboard() {
        var show by androidx.compose.runtime.mutableStateOf(true)
        rule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalSoftwareKeyboardController provides keyboard) {
                if (show) AppDrawer(visible = apps, style = DrawerStyle.LIST, onLaunch = { _, _ -> }, onLongPress = {})
            }
        }
        rule.runOnIdle { show = false }
        rule.waitForIdle()
        assertTrue(hides >= 1)
    }

    @Test fun theSameLetterCanJumpAgainAfterScrollingAway() {
        val many = ('A'..'D').flatMap { c -> (1..10).map { AppEntry(key("$c$it".lowercase()), "$c app $it", ProfileKind.PERSONAL) } }
        show(list = many)
        fun headerTop(c: Char) = rule.onAllNodesWithTag("drawer-header-$c").fetchSemanticsNodes().firstOrNull()?.boundsInRoot?.top
        fun touchLetter(c: Char) {
            val scroller = rule.onNodeWithTag("scroller").fetchSemanticsNode().boundsInRoot
            val y = rule.onNodeWithTag("letter-$c").fetchSemanticsNode().boundsInRoot.center.y - scroller.top
            rule.onNodeWithTag("scroller").performTouchInput { down(androidx.compose.ui.geometry.Offset(width / 2f, y)); up() }
            rule.waitForIdle()
        }
        touchLetter('C')
        val first = headerTop('C')!!
        rule.onNodeWithTag("drawer-list").performTouchInput { swipeDown(startY = height * 0.2f, endY = height * 0.9f) }
        rule.waitForIdle()
        val away = headerTop('C')
        assertTrue("scrolled away: $first -> $away", away == null || away > first + 50f)
        touchLetter('C')
        assertEquals(first, headerTop('C')!!, 1f)
    }

    private fun inRow(label: String, tag: String) =
        rule.onNode(hasTestTag(tag) and hasAnyAncestor(hasTestTag(rowTag(label))), useUnmergedTree = true)

    @Test fun listRowsShowTheIconBeforeTheName() {
        show()
        val icon = inRow("Calendar", "badge-host").fetchSemanticsNode().boundsInRoot
        val name = rule.onNode(hasText("Calendar") and hasAnyAncestor(hasTestTag(rowTag("Calendar"))), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("icon ${icon.right} before name ${name.left}", icon.right <= name.left)
        val rowHeight = rule.onNodeWithTag(rowTag("Calendar")).fetchSemanticsNode().boundsInRoot.height
        val density = rule.density.density
        assertTrue("row ${rowHeight / density} dp, want at least 48", rowHeight >= 48f * density - 0.5f)
    }

    @Test fun listRowNamesAreSmallerAndNotBold() {
        show()
        val node = rule.onNode(hasText("Phone") and hasAnyAncestor(hasTestTag(rowTag("Phone"))), useUnmergedTree = true).fetchSemanticsNode()
        val layouts = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
        val style = layouts.single().layoutInput.style
        assertEquals(18.sp, style.fontSize)
        assertTrue("weight ${style.fontWeight}", (style.fontWeight ?: FontWeight.Normal) == FontWeight.Normal)
    }

    @Test fun aListRowShowsItsBadge() {
        show(badges = mapOf(key("messages") to 3))
        inRow("Messages", "badge").assertExists()
        rule.onAllNodes(hasTestTag("badge") and hasAnyAncestor(hasTestTag(rowTag("Phone"))), useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun gridDrawerUsesTheGivenColumns() {
        val list = (1..4).map { AppEntry(key("app$it"), "App $it", ProfileKind.PERSONAL) }
        rule.setContent {
            AppDrawer(visible = list, style = DrawerStyle.GRID, onLaunch = { _, _ -> }, onLongPress = {}, gridColumns = 3)
        }
        fun bounds(i: Int) = rule.onNodeWithTag(key("app$i").tileTag()).fetchSemanticsNode().boundsInRoot
        assertEquals(bounds(1).top, bounds(3).top, 0.5f)
        assertTrue(bounds(4).top > bounds(1).top)
        assertEquals(bounds(1).left, bounds(4).left, 0.5f)
    }
}

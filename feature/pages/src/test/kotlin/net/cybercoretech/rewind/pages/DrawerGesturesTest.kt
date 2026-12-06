package net.cybercoretech.rewind.pages

import android.content.Context
import android.provider.Settings
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.ModulesContent
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.PageContent
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.pages.grid.GridPage
import net.cybercoretech.rewind.pages.list.ListPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** R13: vertical swipes on a page open the drawer, but only from leftovers the page's own scrollables did not use. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35]) // Robolectric's SDK ceiling
class DrawerGesturesTest {
    @get:Rule val rule = createComposeRule()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private val many = (1..40).map { AppEntry(AppKey("com.app$it", "Main", 0), "App %02d".format(it), ProfileKind.PERSONAL) }
    private var up = 0
    private var down = 0

    private var options = 0

    private fun show(content: PageContent, favourites: Int = 0, dock: List<AppKey> = emptyList()) {
        val state = HomeUiState(
            config = RewindConfig(pages = listOf(Page("p", content)), homePageId = "p", dock = dock),
            apps = many.associateBy { it.key },
            visible = many,
            notice = null,
        )
        rule.setContent {
            PageHost(
                state = state,
                onSwipeUp = { up++ },
                onSwipeDown = { down++ },
                onDockOptions = { options++ },
                modifier = androidx.compose.ui.Modifier.testTag("host"),
            ) { page ->
                when (val c = page.content) {
                    is ListContent -> ListPage(
                        c, state.apps, state.visible, emptyMap(), onLaunch = { _, _ -> }, onSwipeAction = { _, _ -> },
                        onRowOptions = { options++ }, onMoveFavourite = { _, _ -> },
                    )
                    is GridContent -> GridPage(c, state.apps, editing = false, onLaunch = { _, _ -> }, onOpenFolder = {}, onEditEvent = {})
                    ModulesContent -> Unit // not exercised here
                }
            }
        }
    }

    private fun shortList() = ListContent(many.take(3).map { it.key })
    private fun longList() = ListContent(many.map { it.key })

    @Test fun swipeUpOnShortListOpensDrawer() {
        show(shortList())
        rule.onNodeWithTag("host").performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.3f) }
        rule.waitForIdle()
        assertEquals(1, up)
        assertEquals(0, down)
    }

    @Test fun swipeDownOnShortListOpensDrawerForSearch() {
        show(shortList())
        rule.onNodeWithTag("host").performTouchInput { swipeDown(startY = height * 0.3f, endY = height * 0.8f) }
        rule.waitForIdle()
        assertEquals(1, down)
        assertEquals(0, up)
    }

    @Test fun swipeUpOnGridPageOpensDrawer() {
        show(GridContent(items = emptyList()))
        rule.onNodeWithTag("host").performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.3f) }
        rule.waitForIdle()
        assertEquals(1, up)
    }

    @Test fun swipeDownOnGridPageOpensDrawerForSearch() {
        show(GridContent(items = emptyList()))
        rule.onNodeWithTag("host").performTouchInput { swipeDown(startY = height * 0.3f, endY = height * 0.8f) }
        rule.waitForIdle()
        assertEquals(1, down)
    }

    @Test fun smallDragDoesNothing() {
        show(GridContent(items = emptyList()))
        rule.onNodeWithTag("host").performTouchInput { swipeUp(startY = height * 0.5f, endY = height * 0.5f - 20f) }
        rule.waitForIdle()
        assertEquals(0, up)
        assertEquals(0, down)
    }

    @Test fun scrollingALongFavouritesListDoesNotOpenTheDrawer() {
        show(longList())
        val tag = many[0].key.rowTagForTest()
        val before = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.top
        rule.onNodeWithTag("host").performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.3f, durationMillis = 400) }
        rule.waitForIdle()
        // The first row either left the viewport (no node) or moved up.
        val after = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().firstOrNull()?.boundsInRoot?.top
        assertTrue("list scrolled: $before -> $after", after == null || after < before)
        assertEquals(0, up)
        assertEquals(0, down)
    }

    @Test fun scrollingBackUpAtTheTopOfALongListOpensTheDrawerForSearch() {
        show(longList())
        // Already at the top: a downward drag has nothing to scroll, so the leftover opens the search.
        rule.onNodeWithTag("host").performTouchInput { swipeDown(startY = height * 0.3f, endY = height * 0.8f) }
        rule.waitForIdle()
        assertEquals(1, down)
    }

    @Test fun horizontalSwipeDoesNotOpenTheDrawer() {
        show(shortList())
        rule.onNodeWithTag("host").performTouchInput { swipeLeft() }
        rule.waitForIdle()
        assertEquals(0, up)
        assertEquals(0, down)
    }

    /** Long press, then a long vertical drag: a reorder lift, never a page swipe. */
    private fun liftAndDragVertically(tag: String, dy: Float) {
        rule.onNodeWithTag(tag).performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 200)
            repeat(6) { moveBy(androidx.compose.ui.geometry.Offset(0f, dy / 6)) }
            up()
        }
        rule.waitForIdle()
    }

    @Test fun aPlainSwipeUpFromAFavouriteOpensTheDrawer() {
        // Positive control for the next test: the same rows do pass a page swipe on to the drawer.
        show(shortList())
        rule.onNodeWithTag(many[1].key.rowTagForTest()).performTouchInput { swipeUp(startY = centerY, endY = centerY - 400f) }
        rule.waitForIdle()
        assertEquals(1, up)
    }

    @Test fun draggingALiftedFavouriteUpOrDownNeverOpensTheDrawer() {
        show(shortList())
        liftAndDragVertically(many[1].key.rowTagForTest(), -400f)
        liftAndDragVertically(many[1].key.rowTagForTest(), 400f)
        assertEquals(0, up)
        assertEquals(0, down)
    }

    @Test fun aPlainSwipeUpFromTheDockOpensTheDrawer() {
        // Positive control: the dock sits inside the swipe area.
        show(GridContent(items = emptyList()), dock = many.take(3).map { it.key })
        rule.onNodeWithTag(many[1].key.tileTag()).performTouchInput { swipeUp(startY = centerY, endY = centerY - 400f) }
        rule.waitForIdle()
        assertEquals(1, up)
    }

    @Test fun draggingALiftedDockIconUpOrDownNeverOpensTheDrawer() {
        show(GridContent(items = emptyList()), dock = many.take(3).map { it.key })
        liftAndDragVertically(many[1].key.tileTag(), -400f)
        liftAndDragVertically(many[1].key.tileTag(), 300f)
        assertEquals(0, up)
        assertEquals(0, down)
    }
}

private fun AppKey.rowTagForTest() = "row-$packageName/$className/$userSerial"

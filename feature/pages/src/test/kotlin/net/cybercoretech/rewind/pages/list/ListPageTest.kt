package net.cybercoretech.rewind.pages.list

import androidx.compose.ui.semantics.getOrNull
import net.cybercoretech.rewind.pages.IconLoader
import android.content.Context
import android.provider.Settings
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performScrollToNode
import android.content.Intent
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.click
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import java.time.ZoneOffset
import java.time.ZonedDateTime
import net.cybercoretech.rewind.apps.notifications.NotificationPreview
import net.cybercoretech.rewind.apps.notifications.NotificationPreviews
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.ListContent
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
class ListPageTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private val phone = AppKey("com.phone", "Main", 0)
    private val messages = AppKey("com.messages", "Main", 0)
    private val calendar = AppKey("com.calendar", "Main", 0)
    private val camera = AppKey("com.camera", "Main", 0)
    private val numbers = AppKey("com.numbers", "Main", 0)
    private val hidden = AppKey("com.hidden", "Main", 10)

    private val apps = listOf(
        AppEntry(phone, "Phone", ProfileKind.PERSONAL),
        AppEntry(messages, "Messages", ProfileKind.PERSONAL),
        AppEntry(calendar, "Calendar", ProfileKind.PERSONAL),
        AppEntry(camera, "Camera", ProfileKind.PERSONAL),
        AppEntry(numbers, "1Password", ProfileKind.PERSONAL),
    ).associateBy { it.key }
    private val visible = apps.values.sortedBy { it.label }

    private val clock = { ZonedDateTime.of(2026, 12, 2, 9, 5, 0, 0, ZoneOffset.UTC) }

    private val launched = mutableListOf<AppKey>()
    private val swipes = mutableListOf<Pair<AppKey, SwipeDir>>()
    private val opened = mutableListOf<String>()
    private var longPresses = 0
    private val dismissed = mutableListOf<String>()
    private val rowOptions = mutableListOf<AppKey>()

    private fun show(
        favourites: List<AppKey> = listOf(phone, messages, hidden, calendar),
        previews: Map<String, NotificationPreview> = emptyMap(),
        swipeDirs: Set<SwipeDir> = setOf(SwipeDir.LEFT, SwipeDir.RIGHT),
        allApps: Map<AppKey, AppEntry> = apps,
        allVisible: List<AppEntry> = visible,
        is24Hour: Boolean? = false,
        clockFn: () -> ZonedDateTime = clock,
        leftHanded: Boolean = false,
        withRowMenu: Boolean = false,
        showIcons: Boolean = false,
        icons: IconLoader = IconLoader.None,
    ) = rule.setContent {
        ListPage(
            content = ListContent(favourites),
            apps = allApps,
            visible = allVisible,
            swipeDirs = swipeDirs,
            is24Hour = is24Hour,
            previews = previews,
            onLaunch = { key, _ -> launched += key },
            onSwipeAction = { key, dir -> swipes += key to dir },
            onOpenPreview = { opened += it },
            clock = clockFn,
            leftHanded = leftHanded,
            onLongPressEmpty = { longPresses++ },
            onDismissPreview = { dismissed += it },
            onRowOptions = { rowOptions += it },
            icons = icons,
            showIcons = showIcons,
        )
    }

    private fun rowTag(key: AppKey) = "row-${key.packageName}/${key.className}/${key.userSerial}"
    private fun popupTag(key: AppKey) = "popup-${key.packageName}/${key.className}/${key.userSerial}"

    private fun top(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.top

    private fun letterCenterInScroller(letter: Char): Offset {
        val scroller = rule.onNodeWithTag("scroller").fetchSemanticsNode().boundsInRoot
        val c = rule.onNodeWithTag("letter-$letter").fetchSemanticsNode().boundsInRoot.center
        return Offset(scroller.width / 2f, c.y - scroller.top)
    }

    @Test fun showsFavouritesInOrder() {
        show()
        val p = top(rowTag(phone))
        val m = top(rowTag(messages))
        val c = top(rowTag(calendar))
        assertTrue("$p < $m < $c", p < m && m < c)
    }

    @Test fun hiddenProfileAppsNotShown() {
        show()
        rule.onAllNodesWithTag(rowTag(hidden)).assertCountEquals(0)
        rule.onAllNodes(
            SemanticsMatcher("is a favourite row") {
                SemanticsProperties.TestTag in it.config && it.config[SemanticsProperties.TestTag].startsWith("row-")
            },
        ).assertCountEquals(3)
    }

    @Test fun scrollerShowsOnlyNonEmptyLetters() {
        show()
        rule.onAllNodes(
            SemanticsMatcher("is a letter") {
                SemanticsProperties.TestTag in it.config && it.config[SemanticsProperties.TestTag].startsWith("letter-")
            },
        ).assertCountEquals(4) // #, C, M, P
        for (l in listOf('#', 'C', 'M', 'P')) rule.onNodeWithTag("letter-$l").assertExists()
        rule.onAllNodesWithTag("letter-B").assertCountEquals(0)
    }

    @Test fun dragToLetterShowsItsApps() {
        show()
        rule.onAllNodesWithTag("letter-popup").assertCountEquals(0)
        val c = letterCenterInScroller('C')
        rule.onNodeWithTag("scroller").performTouchInput { down(c) }
        rule.waitForIdle()
        rule.onNodeWithTag("letter-popup").assertIsDisplayed()
        rule.onNodeWithTag(popupTag(calendar)).assertExists()
        rule.onNodeWithTag(popupTag(camera)).assertExists()
        rule.onAllNodesWithTag(popupTag(messages)).assertCountEquals(0)
        assertTrue(top(popupTag(calendar)) < top(popupTag(camera)))
        rule.onNodeWithTag("scroller").performTouchInput { up() }
        rule.waitForIdle()
        rule.onAllNodesWithTag("letter-popup").assertCountEquals(0)
        assertTrue(launched.isEmpty())
    }

    @Test fun liftOnAppLaunches() {
        show()
        val c = letterCenterInScroller('C')
        rule.onNodeWithTag("scroller").performTouchInput { down(c) }
        rule.waitForIdle()
        val scroller = rule.onNodeWithTag("scroller").fetchSemanticsNode().boundsInRoot
        val target = rule.onNodeWithTag(popupTag(camera)).fetchSemanticsNode().boundsInRoot.center
        rule.onNodeWithTag("scroller").performTouchInput { moveTo(Offset(target.x - scroller.left, target.y - scroller.top)) }
        rule.waitForIdle()
        rule.onNodeWithTag("scroller").performTouchInput { up() }
        rule.waitForIdle()
        assertEquals(listOf(camera), launched)
        rule.onAllNodesWithTag("letter-popup").assertCountEquals(0)
    }

    @Test fun liftElsewhereClosesPopup() {
        show()
        rule.onNodeWithTag("scroller").performTouchInput { down(letterCenterInScroller('M')) }
        rule.waitForIdle()
        rule.onNodeWithTag("letter-popup").assertExists()
        rule.onNodeWithTag("scroller").performTouchInput { up() }
        rule.waitForIdle()
        rule.onAllNodesWithTag("letter-popup").assertCountEquals(0)
        assertTrue(launched.isEmpty())
    }

    @Test fun previewShownUnderApp() {
        val previews = mapOf(
            NotificationPreviews.key(messages.packageName, messages.userSerial) to
                NotificationPreview("sbn-1", "Alice", "Lunch at noon?", 3),
        )
        show(previews = previews)
        rule.onNodeWithText("Alice: Lunch at noon?").assertExists()
        rule.onNodeWithText("+2").assertExists()
        assertTrue(top("preview-${messages.packageName}/${messages.className}/0") > top(rowTag(messages)))
        rule.onAllNodesWithTag("preview-${phone.packageName}/${phone.className}/0").assertCountEquals(0)
        rule.onNodeWithText("Alice: Lunch at noon?").performClick()
        assertEquals(listOf("sbn-1"), opened)
    }

    @Test fun swipesCallAction() {
        show()
        rule.onNodeWithTag(rowTag(phone)).performTouchInput { swipeRight() }
        rule.onNodeWithTag(rowTag(messages)).performTouchInput { swipeLeft() }
        assertEquals(listOf(phone to SwipeDir.RIGHT, messages to SwipeDir.LEFT), swipes)
        assertTrue(launched.isEmpty())
    }

    @Test fun tapOnRowLaunches() {
        show()
        rule.onNodeWithTag(rowTag(calendar)).performClick()
        assertEquals(listOf(calendar), launched)
    }

    @Test fun headerShowsTimeAndDate() {
        show()
        assertNotNull(rule.onNodeWithTag("header-time").fetchSemanticsNode())
        rule.onNodeWithTag("header-time").assertTextContainsAny("9:05")
        rule.onNodeWithTag("header-date").assertTextContainsAny("Dec")
    }

    @Test fun leftSwipeOnRowFallsThroughToPager() {
        lateinit var pager: PagerState
        rule.setContent {
            pager = rememberPagerState { 2 }
            HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                if (page == 0) {
                    ListPage(
                        content = ListContent(listOf(phone)), apps = apps, visible = visible, previews = emptyMap(),
                        onLaunch = { k, _ -> launched += k }, onSwipeAction = { k, d -> swipes += k to d }, clock = clock,
                    )
                }
            }
        }
        rule.onNodeWithTag(rowTag(phone)).performTouchInput { swipeLeft() }
        rule.waitForIdle()
        assertEquals(1, pager.currentPage)
        assertTrue(swipes.isEmpty())
    }

    @Test fun rightSwipeIsClaimedByRowNotPager() {
        lateinit var pager: PagerState
        rule.setContent {
            pager = rememberPagerState(initialPage = 1) { 2 }
            HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                if (page == 1) {
                    ListPage(
                        content = ListContent(listOf(phone)), apps = apps, visible = visible, previews = emptyMap(),
                        onLaunch = { k, _ -> launched += k }, onSwipeAction = { k, d -> swipes += k to d }, clock = clock,
                    )
                }
            }
        }
        rule.onNodeWithTag(rowTag(phone)).performTouchInput { swipeRight() }
        rule.waitForIdle()
        assertEquals(1, pager.currentPage)
        assertEquals(listOf(phone to SwipeDir.RIGHT), swipes)
    }

    private val s12 = (1..12).map { AppEntry(AppKey("com.s$it", "Main", 0), "Sapp%02d".format(it), ProfileKind.PERSONAL) }
    private val bigApps = apps + s12.associateBy { it.key }
    private val bigVisible = (apps.values + s12).sortedBy { it.label }

    private fun liftOffApp(letter: Char) {
        rule.onNodeWithTag("scroller").performTouchInput { down(letterCenterInScroller(letter)) }
        rule.waitForIdle()
        rule.onNodeWithTag("scroller").performTouchInput { up() }
        rule.waitForIdle()
    }

    @Test fun bigSectionLiftKeepsFullListOpen() {
        show(allApps = bigApps, allVisible = bigVisible)
        liftOffApp('S')
        rule.onNodeWithTag("full-list").assertExists()
        val eleventh = s12[10].key
        rule.onNodeWithTag("full-list").performScrollToNode(hasTestTag("full-${eleventh.packageName}/${eleventh.className}/0"))
        rule.onNodeWithTag("full-${eleventh.packageName}/${eleventh.className}/0").performClick()
        rule.waitForIdle()
        assertEquals(listOf(eleventh), launched)
        rule.onAllNodesWithTag("full-list").assertCountEquals(0)
    }

    @Test fun bigSectionFullListClosesOnOutsideTapAndBack() {
        show(allApps = bigApps, allVisible = bigVisible)
        liftOffApp('S')
        rule.onNodeWithTag("full-scrim").performTouchInput { click(Offset(4f, 4f)) }
        rule.waitForIdle()
        rule.onAllNodesWithTag("full-list").assertCountEquals(0)
        liftOffApp('S')
        rule.onNodeWithTag("full-list").assertExists()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onAllNodesWithTag("full-list").assertCountEquals(0)
        assertTrue(launched.isEmpty())
    }

    @Test fun smallSectionLiftElsewhereCloses() {
        show(allApps = bigApps, allVisible = bigVisible)
        liftOffApp('C')
        rule.onAllNodesWithTag("full-list").assertCountEquals(0)
        rule.onAllNodesWithTag("letter-popup").assertCountEquals(0)
    }

    @Test fun headerUses12HourFormat() {
        show(is24Hour = false, clockFn = { ZonedDateTime.of(2026, 12, 2, 14, 5, 0, 0, ZoneOffset.UTC) })
        rule.onNodeWithTag("header-time").assertTextContainsAny("2:05")
        rule.onNodeWithTag("header-time").assertTextContainsAny("PM")
    }

    @Test fun headerUses24HourFormat() {
        show(is24Hour = true, clockFn = { ZonedDateTime.of(2026, 12, 2, 14, 5, 0, 0, ZoneOffset.UTC) })
        rule.onNodeWithTag("header-time").assertTextContainsAny("14:05")
    }

    @Test fun headerRefreshesOnTimeTick() {
        var now = ZonedDateTime.of(2026, 12, 2, 14, 5, 0, 0, ZoneOffset.UTC)
        show(is24Hour = true, clockFn = { now })
        rule.onNodeWithTag("header-time").assertTextContainsAny("14:05")
        now = now.plusMinutes(1)
        rule.runOnUiThread { rule.activity.sendBroadcast(Intent(Intent.ACTION_TIME_TICK)) }
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        rule.waitForIdle()
        rule.onNodeWithTag("header-time").assertTextContainsAny("14:06")
    }

    private fun androidx.compose.ui.test.SemanticsNodeInteraction.assertTextContainsAny(s: String) {
        val text = fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
        assertTrue("'$text' should contain '$s'", text.contains(s))
    }

    @Test fun longPressOnHeaderFiresEmptyLongPress() {
        show()
        rule.onNodeWithTag("header-time").performTouchInput { longClick() }
        assertEquals(1, longPresses)
    }

    @Test fun longPressOnEmptySpaceBelowRowsFiresEmptyLongPress() {
        show(favourites = listOf(phone))
        val rows = rule.onNodeWithTag(rowTag(phone)).fetchSemanticsNode().boundsInRoot
        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        rule.onRoot().performTouchInput { down(Offset(root.width / 3f, rows.bottom + 100f)); advanceEventTime(800); up() }
        assertEquals(1, longPresses)
        assertTrue(launched.isEmpty())
    }

    @Test fun longPressOnARowDoesNotFireEmptyLongPress() {
        show()
        rule.onNodeWithTag(rowTag(phone)).performTouchInput { longClick() }
        assertEquals(0, longPresses)
    }

    @Test fun longPressOnTheScrollerDoesNotFireEmptyLongPress() {
        show()
        rule.onNodeWithTag("scroller").performTouchInput { longClick() }
        assertEquals(0, longPresses)
    }

    @Test fun leftHandedPutsTheScrollerOnTheLeftEdge() {
        show(leftHanded = true)
        val scroller = rule.onNodeWithTag("scroller").fetchSemanticsNode().boundsInRoot
        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        assertTrue("scroller on the left: ${scroller.left}", scroller.left < root.width / 4f)
    }

    @Test fun leftHandedMovesRowPaddingToTheScrollerSide() {
        show(leftHanded = true)
        val row = rule.onNodeWithTag(rowTag(phone)).fetchSemanticsNode().boundsInRoot
        val label = rule.onNodeWithText("Phone", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val scroller = rule.onNodeWithTag("scroller").fetchSemanticsNode().boundsInRoot
        assertTrue("text starts right of the scroller", label.left >= scroller.right)
        assertTrue(row.left < scroller.right)
    }

    // ---- fix wave ----

    private val msgPreview = mapOf(
        NotificationPreviews.key(messages.packageName, messages.userSerial) to NotificationPreview("sbn-1", "Alice", "Lunch at noon?", 1),
    )

    @Test fun longPressOnARowOpensItsOptionsOnly() {
        show()
        rule.onNodeWithTag(rowTag(phone)).performTouchInput { longClick() }
        rule.waitForIdle()
        assertEquals(listOf(phone), rowOptions)
        assertTrue(launched.isEmpty())
        assertTrue(swipes.isEmpty())
        assertEquals(0, longPresses)
    }

    @Test fun rowHasAnOptionsCustomAction() {
        show()
        val actions = rule.onNodeWithTag(rowTag(phone)).fetchSemanticsNode().config[SemanticsActions.CustomActions]
            .filter { it.label == "Options" }
        assertEquals(1, actions.size)
        rule.runOnUiThread { actions[0].action() }
        assertEquals(listOf(phone), rowOptions)
    }

    @Test fun swipingThePreviewDismissesIt() {
        show(previews = msgPreview)
        rule.onNodeWithTag("preview-com.messages/Main/0").performTouchInput {
            swipeLeft(startX = width - 1f, endX = width - 1f - 400f, durationMillis = 200)
        }
        rule.waitForIdle()
        assertEquals(listOf("sbn-1"), dismissed)
        assertTrue(swipes.isEmpty())
        assertTrue(opened.isEmpty())
    }

    @Test fun swipingThePreviewRightAlsoDismissesIt() {
        show(previews = msgPreview)
        rule.onNodeWithTag("preview-com.messages/Main/0").performTouchInput {
            swipeRight(startX = 1f, endX = 401f, durationMillis = 200)
        }
        rule.waitForIdle()
        assertEquals(listOf("sbn-1"), dismissed)
    }

    @Test fun shortPreviewDragDoesNotDismiss() {
        show(previews = msgPreview)
        rule.onNodeWithTag("preview-com.messages/Main/0").performTouchInput {
            swipeLeft(startX = width - 1f, endX = width - 1f - 20f, durationMillis = 200)
        }
        rule.waitForIdle()
        assertTrue(dismissed.isEmpty())
    }

    @Test fun swipingTheLabelStillSwipesTheRowNotThePreview() {
        show(previews = msgPreview)
        rule.onNodeWithTag(rowTag(messages)).performTouchInput { swipe(Offset(width * 0.9f, 20f), Offset(width * 0.1f, 20f), 200) }
        rule.waitForIdle()
        assertEquals(listOf(messages to SwipeDir.LEFT), swipes)
        assertTrue(dismissed.isEmpty())
    }

    @Test fun swipingTheLabelLeftStillPagesWhenOnlyRightIsActive() {
        lateinit var pager: PagerState
        rule.setContent {
            pager = rememberPagerState { 2 }
            HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                if (page == 0) {
                    ListPage(
                        content = ListContent(listOf(messages)), apps = apps, visible = visible, previews = msgPreview,
                        onLaunch = { k, _ -> launched += k }, onSwipeAction = { k, d -> swipes += k to d }, clock = clock,
                    )
                }
            }
        }
        rule.onNodeWithTag(rowTag(messages)).performTouchInput { swipe(Offset(width * 0.9f, 20f), Offset(width * 0.1f, 20f), 200) }
        rule.waitForIdle()
        assertEquals(1, pager.currentPage)
        assertTrue(swipes.isEmpty())
    }

    @Test fun scrollerFitsALetterStripIntoAShortBox() {
        val letters = ('A'..'Z').toList() + '#'
        rule.setContent {
            androidx.compose.foundation.layout.Box(Modifier.height400()) {
                WaveScroller(letters = letters, onTouch = { _, _ -> }, onLift = {})
            }
        }
        val box = rule.onNodeWithTag("scroller").fetchSemanticsNode().boundsInRoot
        val limit = 400f * ctx.resources.displayMetrics.density
        assertTrue("scroller height ${box.height} <= $limit", box.height <= limit + 0.5f)
        for (l in letters) {
            val b = rule.onNodeWithTag("letter-$l").fetchSemanticsNode().boundsInRoot
            assertTrue("letter $l bounds $b inside 0..$limit and visible", b.top >= -0.5f && b.bottom <= limit + 0.5f && b.height >= 10f)
        }
    }

    @Test fun scrollerUsesTheLatestCallbacksDuringAGesture() {
        var tag by androidx.compose.runtime.mutableStateOf("old")
        val seen = mutableListOf<String>()
        rule.setContent {
            val captured = tag // a new lambda (capturing a new value) on every change of tag
            WaveScroller(letters = listOf('A', 'B', 'C'), onTouch = { i, _ -> if (i != null) seen += captured }, onLift = {})
        }
        rule.onNodeWithTag("scroller").performTouchInput { down(Offset(10f, 5f)) }
        rule.waitForIdle()
        tag = "new"
        rule.waitForIdle()
        rule.onNodeWithTag("scroller").performTouchInput { moveTo(Offset(10f, height - 5f)) }
        rule.waitForIdle()
        rule.onNodeWithTag("scroller").performTouchInput { up() }
        assertEquals("new", seen.last())
    }

    private fun Modifier.height400(): Modifier = this.then(Modifier.height(400.dp))

    // ---- Favourites icons ----

    @Test fun rowShowsItsIconBeforeTheName() {
        show(showIcons = true)
        rule.onAllNodesWithTag("row-icon", useUnmergedTree = true).assertCountEquals(3)
        val icon = rule.onAllNodesWithTag("row-icon", useUnmergedTree = true)[0].fetchSemanticsNode().boundsInRoot
        val name = rule.onNodeWithText("Phone", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("icon ${icon.right} before name ${name.left}", icon.right <= name.left)
    }

    @Test fun noIconWhenSwitchedOff() {
        show()
        rule.onAllNodesWithTag("row-icon", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun talkBackReadsOnlyTheName() {
        show(favourites = listOf(phone), showIcons = true)
        val row = rule.onNodeWithTag(rowTag(phone)).fetchSemanticsNode().config
        assertEquals(listOf("Phone"), row[SemanticsProperties.Text].map { it.text })
        assertTrue(row.getOrNull(SemanticsProperties.ContentDescription).isNullOrEmpty())
    }

    @Test fun rowsAskForBareIcons() {
        val bareAsked = java.util.concurrent.CopyOnWriteArrayList<AppKey>()
        val framedAsked = java.util.concurrent.CopyOnWriteArrayList<AppKey>()
        val loader = object : IconLoader {
            override fun load(key: AppKey, sizePx: Int): androidx.compose.ui.graphics.ImageBitmap? { framedAsked += key; return null }
            override fun bare(): IconLoader = IconLoader { key, _ -> bareAsked += key; null }
        }
        show(favourites = listOf(phone), showIcons = true, icons = loader)
        rule.waitUntil(5_000) { bareAsked.isNotEmpty() }
        assertEquals(listOf(phone), bareAsked.distinct())
        assertTrue(framedAsked.isEmpty())
    }
}

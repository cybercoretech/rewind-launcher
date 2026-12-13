package net.cybercoretech.rewind.home

import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.StripWidget
import net.cybercoretech.rewind.model.WIDGET_UNBOUND
import net.cybercoretech.rewind.model.WidgetRef
import net.cybercoretech.rewind.model.allWidgetIds
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.WidgetItem
import net.cybercoretech.rewind.model.isBuiltin
import android.content.Intent
import android.provider.AlarmClock
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import org.junit.Assert.assertFalse
import org.robolectric.Shadows.shadowOf
import net.cybercoretech.rewind.pages.HomeUiState
import net.cybercoretech.rewind.widgets.PageSizeDp
import net.cybercoretech.rewind.widgets.host.ProviderEntry
import net.cybercoretech.rewind.widgets.host.WidgetTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class HomeWidgetsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val phone = AppKey("com.phone", "Main", 0)
    private val entries = listOf(AppEntry(phone, "Phone", ProfileKind.PERSONAL))
    private val user = android.os.Process.myUserHandle()
    private val clock = ProviderEntry(ComponentName("com.clock", "com.clock.Big"), user, "Big clock", "Clock", 0, 180, 110)
    private val huge = ProviderEntry(ComponentName("com.clock", "com.clock.Huge"), user, "Huge clock", "Clock", 0, 5000, 5000)
    private val added = mutableListOf<Pair<ProviderEntry, WidgetTarget>>()
    private var providers = listOf(clock, huge)
    private var held = emptySet<Int>()
    private val heldWhenApplied = mutableListOf<Set<Int>>()
    private var ui by mutableStateOf(state(RewindConfig(pages = listOf(Page("g", GridContent(items = emptyList()))), homePageId = "g")))

    private fun state(config: RewindConfig) = HomeUiState(config, entries.associateBy { it.key }, entries, notice = null)

    private fun show(config: RewindConfig, access: net.cybercoretech.rewind.onboarding.PlatformAccess? = null) {
        ui = state(config)
        rule.setContent {
            HomeScreen(
                access = access,
                ui = ui, previews = emptyMap(), icons = net.cybercoretech.rewind.pages.IconLoader.None,
                actions = HomeActions(
                    apply = { op -> heldWhenApplied += held; ui = ui.copy(config = op(ui.config)) },
                    holdWidgetIds = { ids -> held = held + ids; { held = held - ids } },
                    launch = { _, _ -> }, appInfo = {}, dismissNotice = {}, openPreview = {}, openWallpaperChooser = { true },
                    widgetProviders = { providers },
                    addWidget = { e, t, _: PageSizeDp -> added += e to t },
                ),
            )
        }
        rule.waitForIdle()
    }

    private fun openPickerOnGrid() {
        rule.onNodeWithTag("page-grid").performTouchInput { longClick(Offset(width * 0.8f, height * 0.8f)) }
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-add-widget").performClick()
        // The providers load off the main thread: wait for the rows to be there and enabled. The list is lazy and
        // the Rewind group comes first, so scroll to the row each time (it may be below the fold).
        rule.waitUntil(5_000) {
            runCatching { rule.onNodeWithTag("widget-picker-list").performScrollToNode(hasTestTag("widget-pick-com.clock/.Huge")) }
            rule.onAllNodesWithTag("widget-pick-com.clock/.Huge").fetchSemanticsNodes()
                .any { SemanticsProperties.Disabled !in it.config }
        }
    }

    private fun openPickerFor(tag: String) {
        rule.onNodeWithTag("page-grid").performTouchInput { longClick(Offset(width * 0.8f, height * 0.8f)) }
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-add-widget").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag(tag).fetchSemanticsNodes().any { SemanticsProperties.Disabled !in it.config } }
    }

    private val emptyGrid = RewindConfig(pages = listOf(Page("g", GridContent(items = emptyList()))), homePageId = "g")
    private fun RewindConfig.gridItems() = (pages.single().content as GridContent).items

    @Test fun rewindGroupComesFirstEvenWithNoOtherWidgets() {
        providers = emptyList()
        show(emptyGrid)
        openPickerFor("widget-pick-rewind:flip-clock")
        val groups = rule.onAllNodesWithTag("widget-group").fetchSemanticsNodes()
        assertEquals("Rewind", groups.first().config[SemanticsProperties.Text].single().text)
        for (id in listOf("flip-clock", "lcd-clock", "analog-clock", "battery")) rule.onNodeWithTag("widget-pick-rewind:$id").assertExists()
        rule.onAllNodesWithText("No widgets are installed.").fetchSemanticsNodes().let { assertTrue(it.isEmpty()) }
    }

    @Test fun pickingARewindWidgetPlacesItWithoutBinding() {
        show(emptyGrid)
        openPickerFor("widget-pick-rewind:battery")
        rule.onNodeWithTag("widget-pick-rewind:battery").performClick()
        rule.waitForIdle()
        assertTrue(added.isEmpty())
        val w = ui.config.gridItems().single() as WidgetItem
        assertEquals("rewind:battery", w.widget.provider)
        assertEquals(Cell(0, 0, 4, 2), w.cell)
        rule.onNodeWithTag("widget-picker").assertDoesNotExist()
    }

    @Test fun rewindWidgetOnFullPageSaysNoRoom() {
        // Every cell but one taken: nothing 2 x 1 fits... a 1-cell hole still can't take a 4-half-cell-wide battery.
        val items = (0 until 5).flatMap { x -> (0 until 6).map { y -> AppItem("a$x$y", Cell(x * 2, y * 2), phone) } }.drop(1)
        show(RewindConfig(pages = listOf(Page("g", GridContent(items = items))), homePageId = "g"))
        rule.onNodeWithTag("page-grid").performTouchInput { longClick(Offset(width * 0.1f, height * 0.05f)) }
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-add-widget").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("widget-pick-rewind:battery").fetchSemanticsNodes().any { SemanticsProperties.Disabled !in it.config } }
        rule.onNodeWithTag("widget-pick-rewind:battery").performClick()
        rule.waitForIdle()
        assertFalse(ui.config.gridItems().any { it is WidgetItem })
        rule.onNodeWithText("No room for that widget on this page").assertExists()
    }

    private fun tapBuiltin(provider: String): Intent? {
        val w = WidgetItem("w1", Cell(0, 0, 4, 4), WidgetRef(-2, provider, 0))
        show(RewindConfig(pages = listOf(Page("g", GridContent(items = listOf(w)))), homePageId = "g"))
        rule.onNodeWithTag("widget-w1").performClick()
        rule.waitForIdle()
        return shadowOf(rule.activity).nextStartedActivity
    }

    @Test fun tappingAClockOpensAlarms() {
        assertEquals(AlarmClock.ACTION_SHOW_ALARMS, tapBuiltin("rewind:analog-clock")?.action)
    }

    @Test fun tappingBatteryOpensBatteryUsage() {
        assertEquals(Intent.ACTION_POWER_USAGE_SUMMARY, tapBuiltin("rewind:battery")?.action)
    }

    @Test fun lockedLayoutAddsNoRewindWidget() {
        show(emptyGrid)
        openPickerFor("widget-pick-rewind:battery")
        ui = ui.copy(config = ui.config.copy(layoutLocked = true))
        rule.waitForIdle()
        // Review: the row must still be there, so the click below is really made with the layout locked.
        rule.onNodeWithTag("widget-pick-rewind:battery").assertExists().performClick()
        rule.waitForIdle()
        assertFalse(ui.config.gridItems().any { (it as? WidgetItem)?.widget?.isBuiltin == true })
    }

    @Test fun pickerListsCassetteAndPager() {
        show(emptyGrid)
        openPickerFor("widget-pick-rewind:cassette")
        rule.onNodeWithTag("widget-pick-rewind:pager").assertExists()
        rule.onNodeWithText("Cassette player").assertExists()
    }

    /** The owner's call: a hidden app's message never reaches the Pager on the home screen. */
    @Test fun pagerOnHomeLeavesOutHiddenApp() {
        val secret = AppEntry(AppKey("com.secret", "Main", 0), "Secret", ProfileKind.PERSONAL)
        val pager = WidgetItem("p1", Cell(0, 0, 8, 2), WidgetRef(-2, "rewind:pager", 0))
        net.cybercoretech.rewind.apps.notifications.NotificationPreviews.recompute(
            listOf(
                net.cybercoretech.rewind.apps.notifications.PreviewSource("k1", "com.phone", 0, "Ann", "hi", 5, false, false, true),
                net.cybercoretech.rewind.apps.notifications.PreviewSource("k2", "com.secret", 0, "X", "psst", 9, false, false, true),
            ),
        )
        try {
            val access = net.cybercoretech.rewind.onboarding.PlatformAccess(
                isHomeRoleHeld = { true }, isListenerEnabled = { true }, requestHomeRole = { it() }, openListenerSettings = {},
            )
            show(RewindConfig(pages = listOf(Page("g", GridContent(items = listOf(pager)))), homePageId = "g", onboarded = true), access)
            ui = ui.copy(hidden = listOf(secret))
            rule.waitForIdle()
            rule.onNodeWithContentDescription("Phone, Ann: hi, 1 of 1").assertExists()
            assertTrue(rule.onAllNodesWithText("psst", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        } finally {
            net.cybercoretech.rewind.apps.notifications.NotificationPreviews.recompute(emptyList())
        }
    }

    @Test fun pickingAWidgetStartsItsBindForThatPage() {
        show(RewindConfig(pages = listOf(Page("g", GridContent(items = emptyList()))), homePageId = "g"))
        openPickerOnGrid()
        rule.onNodeWithTag("widget-pick-com.clock/.Big").performClick()
        rule.waitForIdle()
        assertEquals(listOf(clock to WidgetTarget("g", null)), added)
        rule.onNodeWithTag("widget-picker").assertDoesNotExist()
    }

    @Test fun noRoomSaysSoWithoutBinding() {
        show(RewindConfig(pages = listOf(Page("g", GridContent(items = emptyList()))), homePageId = "g"))
        openPickerOnGrid()
        rule.onNodeWithTag("widget-pick-com.clock/.Huge").performClick()
        rule.waitForIdle()
        assertTrue(added.isEmpty())
        rule.onNodeWithText("No room for that widget on this page").assertExists()
    }

    @Test fun setUpAgainBindsTheSameProviderForThatItem() {
        val restored = StripWidget("s1", WidgetRef(WIDGET_UNBOUND, clock.provider.flattenToString(), 0), 2)
        show(RewindConfig(pages = listOf(Page("l", ListContent(listOf(phone)), widgets = listOf(restored))), homePageId = "l"))
        rule.onNodeWithTag("widget-setup", useUnmergedTree = true).performClick()
        // Set up again looks the provider up off the main thread.
        rule.waitUntil(5_000) { added.isNotEmpty() }
        assertEquals(listOf(clock to WidgetTarget("l", "s1")), added)
    }

    @Test fun removeFromTheStripMenuEditsTheConfig() {
        val w = StripWidget("s1", WidgetRef(WIDGET_UNBOUND, clock.provider.flattenToString(), 0), 2)
        show(RewindConfig(pages = listOf(Page("l", ListContent(listOf(phone)), widgets = listOf(w))), homePageId = "l"))
        rule.onNodeWithTag("strip-widget-s1").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithTag("menu-remove").performClick()
        rule.waitForIdle()
        assertTrue(ui.config.pages.single().widgets.isEmpty())
    }

    /** Review I1: Undo after Remove page must find its widgets still bound, so their ids are held meanwhile. */
    @Test fun removePageHoldsItsWidgetIdsUntilTheUndoIsGone() {
        val w = StripWidget("s1", WidgetRef(5, clock.provider.flattenToString(), 0), 2)
        show(RewindConfig(pages = listOf(Page("l", ListContent(listOf(phone)), widgets = listOf(w)), Page("g", GridContent(items = emptyList()))), homePageId = "l"))
        rule.onNodeWithTag("header-time").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-remove").performClick()
        rule.waitForIdle()
        assertEquals("held before the page went", setOf(5), heldWhenApplied.single())
        rule.onNodeWithText("Undo").performClick()
        rule.waitForIdle()
        assertEquals(setOf(5), ui.config.allWidgetIds())
        assertTrue("released once the Undo is gone", held.isEmpty())
    }
}

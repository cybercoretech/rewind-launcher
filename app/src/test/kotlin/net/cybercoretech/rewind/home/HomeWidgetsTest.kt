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
    private var held = emptySet<Int>()
    private val heldWhenApplied = mutableListOf<Set<Int>>()
    private var ui by mutableStateOf(state(RewindConfig(pages = listOf(Page("g", GridContent(items = emptyList()))), homePageId = "g")))

    private fun state(config: RewindConfig) = HomeUiState(config, entries.associateBy { it.key }, entries, notice = null)

    private fun show(config: RewindConfig) {
        ui = state(config)
        rule.setContent {
            HomeScreen(
                ui = ui, previews = emptyMap(), icons = net.cybercoretech.rewind.pages.IconLoader.None,
                actions = HomeActions(
                    apply = { op -> heldWhenApplied += held; ui = ui.copy(config = op(ui.config)) },
                    holdWidgetIds = { ids -> held = held + ids; { held = held - ids } },
                    launch = { _, _ -> }, appInfo = {}, dismissNotice = {}, openPreview = {}, openWallpaperChooser = { true },
                    widgetProviders = { listOf(clock, huge) },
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
        // The providers load off the main thread: wait for the rows to be there and enabled.
        rule.waitUntil(5_000) {
            rule.onAllNodesWithTag("widget-pick-com.clock/.Huge").fetchSemanticsNodes()
                .any { SemanticsProperties.Disabled !in it.config }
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

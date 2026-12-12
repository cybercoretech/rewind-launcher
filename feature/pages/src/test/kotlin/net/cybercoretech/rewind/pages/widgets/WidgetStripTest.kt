package net.cybercoretech.rewind.pages.widgets

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.ModuleCategory
import net.cybercoretech.rewind.model.ModulesConfig
import net.cybercoretech.rewind.model.StripWidget
import net.cybercoretech.rewind.model.WidgetRef
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.list.ListPage
import net.cybercoretech.rewind.pages.modules.ModulesPage
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-mdpi")
class WidgetStripTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private val phone = AppKey("com.phone", "Main", 0)
    private val entry = AppEntry(phone, "Phone", ProfileKind.PERSONAL)
    private val fake = FakeWidgetViews()
    private val events = mutableListOf<WidgetEvent>()
    private var emptyPresses = 0
    private val a = StripWidget("a", WidgetRef(1, "com.w/.Clock", 0), 4)
    private val b = StripWidget("b", WidgetRef(2, "com.w/.Clock", 0), 2)
    private val rowTag = "row-${phone.packageName}/${phone.className}/${phone.userSerial}"

    // 360 x 720 dp page on a config with 6 rows: one half-cell is 720 / 12 = 60 dp tall.
    private fun showList(widgets: List<StripWidget>, locked: Boolean = false) {
        rule.setContent {
            CompositionLocalProvider(LocalWidgetViews provides fake) {
                ListPage(
                    content = ListContent(listOf(phone)), apps = mapOf(phone to entry), visible = listOf(entry), previews = emptyMap(),
                    onLaunch = { _, _ -> }, onSwipeAction = { _, _ -> }, modifier = Modifier.size(360.dp, 720.dp),
                    pageId = "l", widgets = widgets, gridRows = 6, locked = locked,
                    onWidgetEvent = { events += it }, onLongPressEmpty = { emptyPresses++ },
                )
            }
        }
        rule.waitForIdle()
    }

    private fun hold(tag: String) {
        rule.onNodeWithTag(tag).performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(800)
        rule.onNodeWithTag(tag).performTouchInput { up() }
        rule.waitForIdle()
    }

    private fun bounds(tag: String) = rule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    @Test fun stripStacksFullWidthUnderHeader() {
        showList(listOf(a, b))
        val header = bounds("header-time")
        val first = bounds("strip-widget-a")
        val second = bounds("strip-widget-b")
        assertEquals(240f, first.height, 1f)
        assertEquals(120f, second.height, 1f)
        assertEquals(360f, first.width, 1f)
        assert(first.top >= header.bottom) { "strip under the header" }
        assertEquals(first.bottom, second.top, 1f)
        assert(bounds(rowTag).top >= second.bottom) { "favourites under the strip" }
    }

    @Test fun stripMenuOffersResizeMoveRemove() {
        showList(listOf(a, b))
        hold("strip-widget-a")
        rule.onNodeWithTag("menu-strip-resize").assertExists()
        rule.onNodeWithTag("menu-strip-up").assertDoesNotExist()
        rule.onNodeWithTag("menu-strip-down").assertExists()
        rule.onNodeWithTag("menu-remove").performClick()
        assertEquals(listOf<WidgetEvent>(WidgetEvent.Remove("l", "a")), events)
    }

    @Test fun stripResizeEmitsHeight() {
        showList(listOf(a, b))
        hold("strip-widget-b")
        rule.onNodeWithTag("menu-strip-resize").performClick()
        rule.onNodeWithTag("resize-width-plus").assertDoesNotExist()
        rule.onNodeWithTag("resize-height-plus").performClick()
        rule.onNodeWithTag("resize-done").performClick()
        assertEquals(listOf<WidgetEvent>(WidgetEvent.ResizeStrip("l", "b", 4)), events)
    }

    @Test fun moveEmitsDelta() {
        showList(listOf(a, b))
        hold("strip-widget-b")
        rule.onNodeWithTag("menu-strip-up").performClick()
        assertEquals(listOf<WidgetEvent>(WidgetEvent.Move("l", "b", -1)), events)
    }

    @Test fun lockedStripMenuOnlyUnlocks() {
        showList(listOf(a), locked = true)
        hold("strip-widget-a")
        rule.onNodeWithTag("menu-unlock").assertExists()
        rule.onNodeWithTag("menu-strip-resize").assertDoesNotExist()
        rule.onNodeWithTag("menu-remove").assertDoesNotExist()
    }

    @Test fun scrollerStaysBelowTheStrip() {
        showList(listOf(a, b))
        assert(bounds("scroller").top >= bounds("strip-widget-b").bottom) { "letters must not cover a widget" }
    }

    @Test fun stripResizeStopsAtTheCap() {
        // a (4) + b (2) on 6 rows: the strip holds 8, so b grows to 4 and no further.
        showList(listOf(a, b))
        hold("strip-widget-b")
        rule.onNodeWithTag("menu-strip-resize").performClick()
        rule.onNodeWithTag("resize-height-plus").performClick()
        rule.onNodeWithTag("resize-height-plus").assertIsNotEnabled()
        rule.onNodeWithTag("resize-done").performClick()
        assertEquals(listOf<WidgetEvent>(WidgetEvent.ResizeStrip("l", "b", 4)), events)
    }

    @Test fun overfullStripKeepsTheFavouritesOnScreen() {
        // Three full-height widgets (after a conversion, say): the strip scrolls instead of pushing the rows away.
        val tall = (1..3).map { StripWidget("t$it", WidgetRef(it, "com.w/.Clock", 0), 12) }
        showList(tall)
        assert(bounds("widget-strip").height <= 8 * 60f + 1f) { "strip capped at its room" }
        assert(bounds(rowTag).top < 720f) { "favourites still on the page" }
    }

    /** Review I2: a widget view that ignores touches must not let the page's own long-press through too. */
    @Test fun holdingAPlainWidgetOpensOnlyItsMenu() {
        fake.clickableViews = false
        showList(listOf(a))
        hold("strip-widget-a")
        rule.onNodeWithTag("menu-strip-resize").assertExists()
        assertEquals(0, emptyPresses)
    }

    @Test fun holdingAPlainWidgetOnModulesOpensOnlyItsMenu() {
        fake.clickableViews = false
        showModules()
        hold("strip-widget-a")
        rule.onNodeWithTag("menu-strip-resize").assertExists()
        assertEquals(0, emptyPresses)
    }

    @Test fun emptyStripTakesNoSpace() {
        showList(emptyList())
        rule.onNodeWithTag("widget-strip").assertDoesNotExist()
    }

    @Test fun modulesPageShowsStrip() {
        showModules()
        assertEquals(240f, bounds("strip-widget-a").height, 1f)
        assert(bounds("modules-page-tabs").top >= bounds("strip-widget-a").bottom) { "modules under the strip" }
    }

    private fun showModules() {
        rule.setContent {
            CompositionLocalProvider(LocalWidgetViews provides fake) {
                ModulesPage(
                    modules = ModulesConfig(setUp = true, categories = listOf(ModuleCategory("ai", "AI"))), visible = listOf(entry),
                    icons = IconLoader.None, onLaunch = { _, _ -> }, onEdit = {}, onChangeIcon = {},
                    onLongPressEmpty = { emptyPresses++ },
                    onOverlayChange = {}, selected = null, onSelect = {}, modifier = Modifier.size(360.dp, 720.dp),
                    pageId = "m", widgets = listOf(a), gridRows = 6, onWidgetEvent = { events += it },
                )
            }
        }
        rule.waitForIdle()
    }
}

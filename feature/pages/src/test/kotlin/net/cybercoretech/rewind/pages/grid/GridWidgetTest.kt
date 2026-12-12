package net.cybercoretech.rewind.pages.grid

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.GridItem
import net.cybercoretech.rewind.model.WidgetItem
import net.cybercoretech.rewind.model.WidgetRef
import net.cybercoretech.rewind.pages.widgets.FakeWidgetViews
import net.cybercoretech.rewind.pages.widgets.LocalWidgetViews
import net.cybercoretech.rewind.pages.widgets.WidgetEvent
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GridWidgetTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private val phone = AppKey("com.phone", "Main", 0)
    private val apps = listOf(AppEntry(phone, "Phone", ProfileKind.PERSONAL)).associateBy { it.key }
    private val fake = FakeWidgetViews()
    private val widgetEvents = mutableListOf<WidgetEvent>()
    private val widget = WidgetItem("w", Cell(0, 0, 4, 2), WidgetRef(7, "com.w/.Clock", 0))

    // 300 x 360 dp at density 1: on a 5 x 6 grid one half-cell is 30 x 30.
    private fun show(vararg items: GridItem, locked: Boolean = false) {
        rule.setContent {
            CompositionLocalProvider(LocalWidgetViews provides fake) {
                GridPage(
                    GridContent(5, 6, items.toList()), apps, false, { _, _ -> }, {}, {},
                    Modifier.size(300.dp, 360.dp), pageId = "g", locked = locked,
                    onWidgetEvent = { widgetEvents += it },
                )
            }
        }
        rule.waitForIdle()
    }

    private fun hold(at: Offset) {
        rule.onNodeWithTag("page-grid").performTouchInput { down(at) }
        rule.mainClock.advanceTimeBy(800)
        rule.onNodeWithTag("page-grid").performTouchInput { up() }
        rule.waitForIdle()
    }

    @Test fun widgetDrawsAtItsCell() {
        show(widget)
        val b = rule.onNodeWithTag("widget-w").fetchSemanticsNode().boundsInRoot
        assertEquals(120f, b.width, 1f)
        assertEquals(60f, b.height, 1f)
        assertEquals(0f, b.left, 1f)
    }

    @Test fun menuOffersResizeAndRemove() {
        show(widget)
        hold(Offset(60f, 30f))
        rule.onNodeWithTag("menu-widget-resize").assertExists()
        rule.onNodeWithTag("menu-remove").assertExists()
    }

    @Test fun lockedMenuOnlyUnlocks() {
        show(widget, locked = true)
        hold(Offset(60f, 30f))
        rule.onNodeWithTag("menu-unlock").assertExists()
        rule.onNodeWithTag("menu-widget-resize").assertDoesNotExist()
        rule.onNodeWithTag("menu-remove").assertDoesNotExist()
    }

    @Test fun resizeSheetDisablesOverlap() {
        // An app right of the 4-half-cell widget: growing wider would overlap it.
        show(widget, AppItem("a", Cell(4, 0), phone))
        hold(Offset(60f, 30f))
        rule.onNodeWithTag("menu-widget-resize").performClick()
        rule.onNodeWithTag("resize-width-plus").assertIsNotEnabled()
        rule.onNodeWithTag("resize-height-plus").assertIsEnabled()
    }

    @Test fun resizeEmitsEvent() {
        show(widget)
        hold(Offset(60f, 30f))
        rule.onNodeWithTag("menu-widget-resize").performClick()
        rule.onNodeWithTag("resize-height-plus").performClick()
        rule.onNodeWithTag("resize-width-plus").performClick()
        rule.onNodeWithTag("resize-done").performClick()
        assertEquals(listOf<WidgetEvent>(WidgetEvent.ResizeGrid("g", "w", 6, 4)), widgetEvents)
    }

    @Test fun widgetHasNoMoveToPageAction() {
        rule.setContent {
            CompositionLocalProvider(LocalWidgetViews provides fake) {
                GridPage(
                    GridContent(5, 6, listOf(widget)), apps, false, { _, _ -> }, {}, {},
                    Modifier.size(300.dp, 360.dp), pageId = "g", otherPages = listOf("l" to 2),
                )
            }
        }
        val actions = rule.onNodeWithTag("widget-w").fetchSemanticsNode().config.getOrNull(SemanticsActions.CustomActions).orEmpty()
        assertEquals(listOf("Edit widget"), actions.map { it.label })
        assertEquals(null, rule.onNodeWithTag("widget-w").fetchSemanticsNode().config.getOrNull(SemanticsActions.OnClick))
    }

    @Test fun removeEmitsEvent() {
        show(widget)
        hold(Offset(60f, 30f))
        rule.onNodeWithTag("menu-remove").performClick()
        assertEquals(listOf<WidgetEvent>(WidgetEvent.Remove("g", "w")), widgetEvents)
    }
}

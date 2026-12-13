package net.cybercoretech.rewind.pages.list

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import java.time.ZoneOffset
import java.time.ZonedDateTime
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.StripWidget
import net.cybercoretech.rewind.model.WidgetRef
import net.cybercoretech.rewind.pages.IconLoader
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The letter scroller sits under the widget strip, never over its lower edge (the strip starts below the clock). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class ListStripScrollerTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val entries = ('A'..'Z').map { AppEntry(AppKey("com.${it.lowercaseChar()}", "Main", 0), "$it app", ProfileKind.PERSONAL) }

    private fun show(heights: List<Int>) {
        rule.setContent {
            ListPage(
                content = ListContent(entries.take(4).map { it.key }), apps = entries.associateBy { it.key }, visible = entries,
                previews = emptyMap(), onLaunch = { _, _ -> }, onSwipeAction = { _, _ -> },
                clock = { ZonedDateTime.of(2026, 12, 12, 10, 42, 0, 0, ZoneOffset.UTC) }, is24Hour = true, icons = IconLoader.None,
                widgets = heights.mapIndexed { i, h -> StripWidget("s$i", WidgetRef(-2 - i, "rewind:battery", 0), h) },
            )
        }
        rule.waitForIdle()
    }

    private fun assertScrollerBelowStrip() {
        val strip = rule.onNodeWithTag("widget-strip").fetchSemanticsNode().boundsInRoot
        val scroller = rule.onNodeWithTag("scroller").fetchSemanticsNode().boundsInRoot
        assertTrue("scroller top ${scroller.top} above strip bottom ${strip.bottom}", scroller.top >= strip.bottom - 0.5f)
    }

    @Test fun scrollerStartsBelowAOneCellStrip() {
        show(listOf(2))
        assertScrollerBelowStrip()
    }

    @Test fun scrollerStartsBelowAFullStrip() {
        show(listOf(4, 4))
        assertScrollerBelowStrip()
    }
}

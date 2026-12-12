package net.cybercoretech.rewind.widgets

import android.content.ComponentName
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import net.cybercoretech.rewind.widgets.host.ProviderEntry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class WidgetPickerSheetTest {
    @get:Rule val rule = createComposeRule()

    private val user = android.os.Process.myUserHandle()
    private fun entry(pkg: String, cls: String, label: String, app: String, w: Int = 180, h: Int = 110) =
        ProviderEntry(ComponentName(pkg, "$pkg.$cls"), user, label, app, 0, w, h)

    private val clock = entry("com.clock", "Big", "Big clock", "Clock")
    private val small = entry("com.clock", "Small", "Small clock", "Clock", 70, 60)
    private val notes = entry("com.notes", "List", "Note list", "Notes", 250, 300)
    private val picked = mutableListOf<ProviderEntry>()

    /** Cells of 80 x 133 dp: Big clock is 3 x 1, Small clock 1 x 1. */
    private fun show(busy: Boolean = false) = rule.setContent {
        WidgetPickerSheet(
            providers = listOf(notes, small, clock),
            cellDp = 80f to 133f,
            preview = { _, _ -> null },
            busy = busy,
            onPick = { picked += it },
            onClose = {},
        )
    }

    @Test fun groupsByApp() {
        show()
        val headers = rule.onAllNodesWithTag("widget-group", useUnmergedTree = true).fetchSemanticsNodes()
            .map { it.config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString() }
        assertEquals(listOf("Clock", "Notes"), headers)
    }

    @Test fun rowShowsNameAndCells() {
        show()
        rule.onNodeWithText("Big clock").assertExists()
        rule.onNodeWithText("3 × 1").assertExists()
        rule.onNodeWithText("1 × 1").assertExists()
    }

    @Test fun tapCallsAdd() {
        show()
        rule.onNodeWithTag("widget-pick-com.clock/.Big").performClick()
        assertEquals(listOf(clock), picked)
    }

    @Test fun busyDisablesRows() {
        show(busy = true)
        rule.onNodeWithTag("widget-pick-com.clock/.Big").assertIsNotEnabled()
    }
}

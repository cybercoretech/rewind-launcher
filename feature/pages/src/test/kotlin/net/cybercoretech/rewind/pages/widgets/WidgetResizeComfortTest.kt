package net.cybercoretech.rewind.pages.widgets

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.model.ComfortSettings
import net.cybercoretech.rewind.theme.ui.ComfortProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Larger touch areas reach the widget resize sheet's steppers and Done. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WidgetResizeComfortTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun largeTouchGrowsTheResizeSteppersAndDone() {
        rule.setContent {
            ComfortProvider(ComfortSettings(largeTouch = true)) {
                WidgetResizeSheet(width = 4, height = 4, allowed = { _, _ -> true }, onDone = { _, _ -> }, onDismiss = {})
            }
        }
        rule.onNodeWithTag("resize-height-plus").assertHeightIsAtLeast(56.dp)
        rule.onNodeWithTag("resize-height-minus").assertHeightIsAtLeast(56.dp)
        rule.onNodeWithTag("resize-done").assertHeightIsAtLeast(56.dp)
    }
}

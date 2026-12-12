package net.cybercoretech.rewind.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.pages.IconLoader
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** List keys must be types a Bundle can hold: a raw AppKey crashes the sheet as soon as it shows an app. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class HiddenAppsSheetTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val apps = listOf(
        AppEntry(AppKey("com.camera", "Main", 0), "Camera", ProfileKind.PERSONAL),
        AppEntry(AppKey("com.notes", "Main", 0), "Notes", ProfileKind.PERSONAL),
    )

    @Test fun choosingSheetShowsApps() {
        rule.setContent {
            HiddenAppsSheet(apps = apps, hidden = listOf(apps[0].key), showRow = false, icons = IconLoader.None,
                onSave = {}, onShowRow = {}, onClose = {})
        }
        rule.onNodeWithText("Notes").assertExists()
    }

    @Test fun launchSheetShowsApps() {
        rule.setContent { HiddenAppsLaunchSheet(apps = apps, icons = IconLoader.None, onLaunch = { _, _ -> }, onClose = {}) }
        rule.onNodeWithText("Camera").assertExists()
    }
}

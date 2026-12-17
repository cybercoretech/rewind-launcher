package net.cybercoretech.rewind.settings

import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.FolderLook
import net.cybercoretech.rewind.model.BadgeSettings
import org.junit.Rule
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.activity.ComponentActivity
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsIndexTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private fun search(q: String) = searchSettings(q) { context.getString(it) }.map { it.id }

    @Test fun idsAreUnique() {
        assertEquals(SETTINGS_INDEX.size, SETTINGS_INDEX.map { it.id }.toSet().size)
    }

    @Test fun gridFindsDesktopGridAndGridLabelsAndDrawerStyle() {
        val hits = search("grid")
        assertTrue(hits.toString(), hits.containsAll(listOf("grid", "grid-labels", "drawer-style")))
        assertTrue(hits.indexOf("grid") < hits.indexOf("drawer-style"))
    }

    @Test fun sectionTitleMatchesEveryRowInIt() {
        assertEquals(listOf("swipe-up", "swipe-down"), search("gestures"))
    }

    @Test fun emptyQueryFindsNothing() {
        assertEquals(emptyList<String>(), search(""))
    }

    @Test fun everyIndexEntryHasItsRowOnItsScreen() {
        val config = RewindConfig(pages = listOf(Page("l", ListContent(emptyList()))), homePageId = "l")
        var screen by mutableStateOf(SettingsSection.HOME)
        rule.setContent {
            when (screen) {
                SettingsSection.FOLDERS -> FolderSettingsScreen(FolderLook(), onApply = {}, onClose = {}, apps = emptyList(), icons = IconLoader.None)
                SettingsSection.BADGES -> BadgeSettingsScreen(
                    BadgeSettings(), onApply = {}, onClose = {}, icons = IconLoader.None,
                    isListenerEnabled = { false }, onOpenListenerSettings = {},
                )
                SettingsSection.BACKUP, SettingsSection.DEFAULT_HOME, SettingsSection.ABOUT ->
                    SettingsHost(config, onApply = {}, onClose = {}, access = SettingsAccess())
                else -> SettingsHost(config, onApply = {}, onClose = {}, access = SettingsAccess(), initial = SettingsRoute.Section(screen))
            }
        }
        for (section in SettingsSection.entries) {
            screen = section
            rule.waitForIdle()
            for (e in SETTINGS_INDEX.filter { it.section == section }) {
                val tag = when (section) {
                    SettingsSection.BACKUP, SettingsSection.DEFAULT_HOME, SettingsSection.ABOUT -> "settings-section-${section.key}"
                    else -> e.tag
                }
                rule.onNodeWithTag(tag).assertExists("${e.id} has no row tagged $tag")
            }
        }
    }

    @Test fun folderOutlineAndOpenAreSearchable() {
        val hits = search("outline") + search("open")
        assertTrue(hits.toString(), hits.containsAll(listOf("folder-outline", "folder-open")))
    }
}

package net.cybercoretech.rewind.home

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.pages.HomeUiState
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.CustomEntry
import net.cybercoretech.rewind.theme.customEntries
import net.cybercoretech.rewind.theme.saveTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h900dp")
class HomeThemesTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val phone = AppKey("com.phone", "Main", 0)
    private val entries = listOf(AppEntry(phone, "Phone", ProfileKind.PERSONAL))
    private val base = RewindConfig(pages = listOf(Page("g", GridContent(items = emptyList()))), homePageId = "g", packId = "plain")
    private val mine = BuiltInPacks.PLAIN.copy(id = "my-0000000a", name = "Night Neon")
    private var ui by mutableStateOf(state(base))

    private fun state(config: RewindConfig) = HomeUiState(config, entries.associateBy { it.key }, entries, notice = null)

    private fun show(config: RewindConfig) {
        ui = state(config)
        rule.setContent {
            HomeScreen(
                ui = ui, previews = emptyMap(), icons = net.cybercoretech.rewind.pages.IconLoader.None,
                actions = HomeActions(
                    apply = { op -> ui = ui.copy(config = op(ui.config)) },
                    launch = { _, _ -> }, appInfo = {}, dismissNotice = {}, openPreview = {}, openWallpaperChooser = { true },
                    themePacks = { listOf(BuiltInPacks.PLAIN) },
                    newThemeId = { _ -> "my-000000ff" },
                ),
            )
        }
        rule.waitForIdle()
    }

    private fun openPicker() {
        rule.onNodeWithTag("page-grid").performTouchInput { longClick(Offset(width * 0.8f, height * 0.8f)) }
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-theme").performClick()
        rule.waitForIdle()
    }

    private fun menu(id: String, item: String) {
        rule.onNodeWithTag("menu-pack-$id").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(item).performClick()
        rule.waitForIdle()
    }

    @Test fun deleteShowsUndoAndUndoRestores() {
        show(base.saveTheme(mine, basedOn = "plain").copy(packId = "plain"))
        openPicker()
        menu("my-0000000a", "menu-delete")
        assertTrue(ui.config.customPacks.isEmpty())
        rule.onNodeWithText("Theme deleted").assertExists()
        rule.onNodeWithText("Undo").performClick()
        rule.waitForIdle()
        assertEquals(1, ui.config.customPacks.size)
    }

    @Test fun deleteInUseThenUndoRestoresTheme() {
        show(base.saveTheme(mine, basedOn = "neon-grid"))
        assertEquals("my-0000000a", ui.config.packId)
        openPicker()
        menu("my-0000000a", "menu-delete")
        assertEquals("neon-grid", ui.config.packId)
        rule.onNodeWithText("Undo").performClick()
        rule.waitForIdle()
        assertEquals("my-0000000a", ui.config.packId)
        assertTrue(ui.config.customEntries().single() is CustomEntry.Usable)
    }

    @Test fun renameUpdatesCard() {
        show(base.saveTheme(mine, basedOn = "plain"))
        openPicker()
        menu("my-0000000a", "menu-rename")
        rule.onNodeWithTag("rename-field").performTextReplacement("Dusk")
        rule.onNodeWithTag("rename-save").performClick()
        rule.waitForIdle()
        assertEquals("Dusk", (ui.config.customEntries().single() as CustomEntry.Usable).custom.pack.name)
        rule.onNodeWithText("Dusk").assertExists()
    }

    @Test fun duplicateOpensEditorOnCopy() {
        show(base)
        openPicker()
        menu("plain", "menu-duplicate")
        rule.onNodeWithTag("theme-editor").assertExists()
        assertEquals("Plain copy", rule.onNodeWithTag("editor-name").fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text)
    }

    @Test fun newUnsavedCopyIsNotKept() {
        show(base)
        openPicker()
        menu("plain", "menu-duplicate")
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onNodeWithTag("theme-editor").assertDoesNotExist()
        assertTrue(ui.config.customPacks.isEmpty())
    }

    @Test fun saveSwitchesHomeToTheme() {
        show(base)
        openPicker()
        menu("plain", "menu-duplicate")
        rule.onNodeWithTag("editor-save").performClick()
        rule.waitForIdle()
        assertEquals("my-000000ff", ui.config.packId)
        assertEquals(1, ui.config.customPacks.size)
        rule.onNodeWithTag("theme-editor").assertDoesNotExist()
    }

    @Test fun editOpensTheStoredTheme() {
        show(base.saveTheme(mine, basedOn = "plain"))
        openPicker()
        menu("my-0000000a", "menu-edit")
        assertEquals("Night Neon", rule.onNodeWithTag("editor-name").fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text)
    }

    /** S25 check: the preview is see-through for the wallpaper, so nothing of the picker or the pages may sit under it. */
    @Test fun editorHidesPickerAndPagesBehindIt() {
        show(base)
        openPicker()
        menu("plain", "menu-duplicate")
        rule.onNodeWithTag("theme-editor").assertExists()
        rule.onNodeWithTag("theme-picker").assertDoesNotExist()
        rule.onNodeWithTag("page-grid").assertDoesNotExist()
        rule.onNodeWithTag("settings-screen").assertDoesNotExist()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onNodeWithTag("theme-picker").assertExists()
    }

    /** Review I1: Undo puts back only the deleted theme; changes made while it was on screen survive. */
    @Test fun undoAfterDeleteKeepsChangesMadeMeanwhile() {
        val other = BuiltInPacks.PLAIN.copy(id = "my-0000000b", name = "Other")
        show(base.saveTheme(mine, basedOn = "plain").saveTheme(other, basedOn = "plain").copy(packId = "plain"))
        openPicker()
        menu("my-0000000a", "menu-delete")
        menu("my-0000000b", "menu-rename")
        rule.onNodeWithTag("rename-field").performTextReplacement("Dusk")
        rule.onNodeWithTag("rename-save").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Undo").performClick()
        rule.waitForIdle()
        val names = ui.config.customEntries().map { (it as CustomEntry.Usable).custom.pack.name }
        assertEquals(listOf("Night Neon", "Dusk"), names)
    }
}

package net.cybercoretech.rewind.pages.drawer.modules

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.AppModuleRow
import net.cybercoretech.rewind.model.ModuleCategory
import net.cybercoretech.rewind.model.ModuleFolder
import net.cybercoretech.rewind.model.ModulesConfig
import net.cybercoretech.rewind.model.ModulesEdit
import net.cybercoretech.rewind.model.OTHER_ID
import net.cybercoretech.rewind.modules.AppLine
import net.cybercoretech.rewind.modules.otherLineId
import net.cybercoretech.rewind.pages.IconLoader
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ModulesMenusTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private fun key(name: String) = AppKey("com.$name", "Main", 0)
    private val visible = listOf("Claude", "Codex", "Maps").map { AppEntry(key(it.lowercase()), it, ProfileKind.PERSONAL) }
    private val modules = ModulesConfig(
        setUp = true,
        categories = listOf(
            ModuleCategory(
                "ai", "AI",
                rows = listOf(AppModuleRow("r1", key("claude"))),
                folders = listOf(ModuleFolder("dev", "Dev")),
            ),
            ModuleCategory("music", "Music"),
        ),
    )
    private val edits = mutableListOf<ModulesEdit>()
    private lateinit var state: ModulesOverlayState

    private fun show(withBody: Boolean = false) = rule.setContent {
        state = rememberModulesOverlayState()
        Box {
            if (withBody) {
                ModulesBody(
                    visible = visible, modules = modules, query = "", icons = IconLoader.None,
                    launch = { _, _ -> }, onEdit = { edits += it }, onMenu = state::show,
                    actions = modulesActions(state, modules, onEdit = { edits += it }),
                )
            }
            ModulesOverlays(state, visible, modules, IconLoader.None, onEdit = { edits += it })
        }
    }

    private fun open(action: () -> Unit) {
        rule.runOnIdle(action)
        rule.waitForIdle()
    }

    private fun assertActions(vararg tags: String) {
        for (t in tags) rule.onNodeWithTag("modules-action-$t").assertExists()
        rule.onAllNodesWithTag("item-menu").assertCountEquals(1)
    }

    @Test fun threeDotsMenuHasItsThreeItems() {
        show()
        open { state.showOptions() }
        assertActions("add-apps", "add-category", "edit-categories")
        rule.onNodeWithText("Add apps").assertExists()
        rule.onNodeWithText("Add category").assertExists()
        rule.onNodeWithText("Edit categories").assertExists()
    }

    @Test fun addCategoryNamesAndSends() {
        show()
        open { state.showOptions() }
        rule.onNodeWithTag("modules-action-add-category").performClick()
        rule.onNodeWithTag("modules-name-field").performTextInput("Development")
        rule.onNodeWithTag("modules-name-save").performClick()
        assertEquals(listOf(ModulesEdit.AddCategory("Development")), edits)
        rule.onAllNodesWithTag("modules-name-field").assertCountEquals(0)
    }

    @Test fun saveIsDisabledForBlankNames() {
        show()
        open { state.showOptions() }
        rule.onNodeWithTag("modules-action-add-category").performClick()
        rule.onNodeWithTag("modules-name-save").assertIsNotEnabled()
        rule.onNodeWithTag("modules-name-field").performTextInput("   ")
        rule.onNodeWithTag("modules-name-save").assertIsNotEnabled()
        rule.onNodeWithTag("modules-name-field").performTextReplacement("Go")
        rule.onNodeWithTag("modules-name-save").assertIsEnabled()
    }

    @Test fun nameFieldStopsAt40() {
        show()
        open { state.show(ModulesMenu.Category("ai")) }
        rule.onNodeWithTag("modules-action-rename").performClick()
        rule.onNodeWithTag("modules-name-field").performTextReplacement("x".repeat(40))
        rule.onNodeWithTag("modules-name-field").performTextInput("y")
        rule.onNodeWithTag("modules-name-save").performClick()
        assertEquals(listOf(ModulesEdit.Rename("ai", "x".repeat(40))), edits)
    }

    @Test fun categoryMenuItems() {
        show()
        open { state.show(ModulesMenu.Category("ai")) }
        assertActions("rename", "add-folder", "add-apps", "move-up", "move-down", "delete")
        rule.onNodeWithTag("modules-action-move-down").performClick()
        assertEquals(listOf(ModulesEdit.Move("ai", 1)), edits)
    }

    @Test fun folderMenuHasNoSubFolderItem() {
        show()
        open { state.show(ModulesMenu.Folder("dev")) }
        assertActions("rename", "add-apps", "move-up", "move-down", "delete")
        rule.onAllNodesWithTag("modules-action-add-folder").assertCountEquals(0)
    }

    @Test fun otherRowsOnlyMove() {
        show()
        open { state.show(ModulesMenu.Row(AppLine(otherLineId(key("maps")), key("maps"), "Maps", OTHER_ID, 1))) }
        assertActions("move-to")
        rule.onAllNodesWithTag("modules-action-rename").assertCountEquals(0)
        rule.onAllNodesWithTag("modules-action-remove").assertCountEquals(0)
        rule.onNodeWithTag("modules-action-move-to").performClick()
        rule.onNodeWithTag("modules-target-music").performClick()
        assertEquals(listOf(ModulesEdit.AddApps("music", listOf(key("maps")))), edits)
    }

    @Test fun deleteAsksFirstAndSaysAppsReturnToOther() {
        show()
        open { state.show(ModulesMenu.Category("ai")) }
        rule.onNodeWithTag("modules-action-delete").performClick()
        rule.onNodeWithText("Delete AI? Its apps go back to Other.").assertExists()
        assertEquals(emptyList<ModulesEdit>(), edits)
        rule.onNodeWithTag("modules-delete-confirm").performClick()
        assertEquals(listOf(ModulesEdit.Delete("ai")), edits)
    }

    @Test fun multiPickerSendsOneAddApps() {
        show()
        open { state.showOptions() }
        rule.onNodeWithTag("modules-action-add-apps").performClick()
        rule.onNodeWithTag("modules-target-dev").performClick()
        rule.onNodeWithTag("modules-pick-com.codex/Main/0").performClick()
        rule.onNodeWithTag("modules-pick-com.maps/Main/0").performClick()
        rule.onNodeWithTag("modules-pick-done").assertTextContains("Done (2)")
        rule.onNodeWithTag("modules-pick-done").performClick()
        assertEquals(listOf(ModulesEdit.AddApps("dev", listOf(key("codex"), key("maps")))), edits)
    }

    @Test fun moveToSendsMoveRow() {
        show()
        open { state.show(ModulesMenu.Row(AppLine("r1", key("claude"), "Claude", "ai", 1))) }
        assertActions("rename", "move-to", "remove")
        rule.onNodeWithTag("modules-action-move-to").performClick()
        rule.onNodeWithTag("modules-target-music").performClick()
        assertEquals(listOf(ModulesEdit.MoveRow("r1", "music")), edits)
    }

    @Test fun editCategoriesOpensTheChosenMenu() {
        show()
        open { state.showOptions() }
        rule.onNodeWithTag("modules-action-edit-categories").performClick()
        rule.onNodeWithTag("modules-target-dev").performClick()
        assertActions("rename", "add-apps", "move-up", "move-down", "delete")
    }

    @Test fun holdActionsAreAlsoCustomActions() {
        show(withBody = true)
        val node = rule.onNodeWithTag("modules-category-ai").fetchSemanticsNode()
        val labels = node.config.getOrNull(SemanticsActions.CustomActions)?.map { it.label }
        assertEquals(listOf("Rename", "Add sub-folder", "Add apps", "Move up", "Move down", "Delete"), labels)
    }
}

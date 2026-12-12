package net.cybercoretech.rewind.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import net.cybercoretech.rewind.theme.CustomEntry
import net.cybercoretech.rewind.theme.CustomPack
import net.cybercoretech.rewind.theme.BuiltInPacks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class ThemePickerTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val packs = listOf("plain", "phosphor", "neon-grid", "beveled").map { BuiltInPacks.PLAIN.copy(id = it, name = it) }
    private val picked = mutableListOf<String>()

    private fun show(selected: String) = rule.setContent {
        ThemePicker(packs = packs, selectedId = selected, onPick = { picked += it }, onClose = {})
    }

    private val isPackCard = SemanticsMatcher("tag starts with pack-") {
        it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("pack-") == true
    }

    @Test fun listsFourPacksPlainFirstAndMarksSelected() {
        show("neon-grid")
        val tags = rule.onAllNodes(isPackCard).fetchSemanticsNodes().map { it.config[SemanticsProperties.TestTag] }
        assertEquals(listOf("pack-plain", "pack-phosphor", "pack-neon-grid", "pack-beveled"), tags)
        val state = rule.onNodeWithTag("pack-neon-grid").fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        assertEquals("Selected", state)
        assertEquals(null, rule.onNodeWithTag("pack-plain").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription))
    }

    @Test fun pickAppliesPackId() {
        show("neon-grid")
        rule.onNodeWithTag("pack-beveled").performClick()
        assertEquals(listOf("beveled"), picked)
    }

    private val duplicated = mutableListOf<String>()
    private val edited = mutableListOf<String>()
    private val renamed = mutableListOf<Pair<String, String>>()
    private val deleted = mutableListOf<Int>()
    private val mine = BuiltInPacks.PLAIN.copy(id = "my-0000000a", name = "Night Neon")
    private val fixMe = BuiltInPacks.PLAIN.copy(id = "my-0000000b", name = "Too Dark")
    private val newer = CustomEntry.Unreadable(2, JsonObject(mapOf("pack" to JsonObject(mapOf("id" to JsonPrimitive("my-0000000c"), "name" to JsonPrimitive("Future"))))))
    private val custom = listOf(
        CustomEntry.Usable(0, CustomPack(mine, "neon-grid")),
        CustomEntry.NeedsFixing(1, CustomPack(fixMe, "plain"), "text fails contrast"),
        newer,
    )

    private fun showMine(canDuplicate: Boolean = true) = rule.setContent {
        ThemePicker(
            packs = packs, custom = custom, selectedId = "neon-grid", canDuplicate = canDuplicate,
            onPick = { picked += it }, onDuplicate = { duplicated += it.id }, onEdit = { edited += it },
            onRename = { id, name -> renamed += id to name; name.isNotBlank() }, onDelete = { deleted += it }, onClose = {},
        )
    }

    private fun menuItems() = listOf("menu-duplicate", "menu-edit", "menu-rename", "menu-delete")
        .filter { rule.onAllNodes(androidx.compose.ui.test.hasTestTag(it)).fetchSemanticsNodes().isNotEmpty() }

    @Test fun myThemesListedAfterBuiltIns() {
        showMine()
        rule.onNodeWithTag("my-themes-header").assertExists()
        val tags = rule.onAllNodes(isPackCard).fetchSemanticsNodes().map { it.config[SemanticsProperties.TestTag] }
        assertEquals(listOf("pack-plain", "pack-phosphor", "pack-neon-grid", "pack-beveled", "pack-my-0000000a", "pack-my-0000000b", "pack-my-0000000c"), tags)
        rule.onNodeWithTag("pack-my-0000000a").performScrollTo().performClick()
        assertEquals(listOf("my-0000000a"), picked)
    }

    @Test fun builtInMenuOffersOnlyDuplicate() {
        showMine()
        rule.onNodeWithTag("menu-pack-phosphor").performClick()
        assertEquals(listOf("menu-duplicate"), menuItems())
        rule.onNodeWithTag("menu-duplicate").performClick()
        assertEquals(listOf("phosphor"), duplicated)
    }

    @Test fun customMenuOffersEditDuplicateRenameDelete() {
        showMine()
        rule.onNodeWithTag("menu-pack-my-0000000a").performScrollTo().performClick()
        assertEquals(listOf("menu-duplicate", "menu-edit", "menu-rename", "menu-delete"), menuItems())
        rule.onNodeWithTag("menu-edit").performClick()
        assertEquals(listOf("my-0000000a"), edited)
    }

    @Test fun duplicateDisabledAtLimitShowsLine() {
        showMine(canDuplicate = false)
        rule.onNodeWithText("You have 20 themes. Delete one to make another.").assertExists()
        rule.onNodeWithTag("menu-pack-phosphor").performClick()
        rule.onNodeWithTag("menu-duplicate").assertIsNotEnabled()
    }

    @Test fun needsFixingCardOffersEditAndDeleteOnly() {
        showMine()
        rule.onNodeWithTag("problem-my-0000000b", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Needs a fix to be readable", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("pack-my-0000000b").performScrollTo().performClick()
        assertTrue(picked.isEmpty())
        rule.onNodeWithTag("menu-pack-my-0000000b").performScrollTo().performClick()
        assertEquals(listOf("menu-edit", "menu-delete"), menuItems())
    }

    @Test fun unreadableCardOffersDeleteOnly() {
        showMine()
        rule.onNodeWithText("Made by a newer Rewind", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("menu-pack-my-0000000c").performScrollTo().performClick()
        assertEquals(listOf("menu-delete"), menuItems())
        rule.onNodeWithTag("menu-delete").performClick()
        assertEquals(listOf(2), deleted)
    }

    @Test fun cardActionsAreTalkBackCustomActions() {
        showMine()
        val actions = rule.onNodeWithTag("pack-my-0000000a").fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsActions.CustomActions].map { it.label }
        assertEquals(listOf("Duplicate", "Edit", "Rename", "Delete"), actions)
    }

    @Test fun longPressOpensMenu() {
        showMine()
        rule.onNodeWithTag("pack-my-0000000a").performScrollTo().performTouchInput { longClick() }
        assertEquals(listOf("menu-duplicate", "menu-edit", "menu-rename", "menu-delete"), menuItems())
    }

    @Test fun renameSendsTheNewName() {
        showMine()
        rule.onNodeWithTag("menu-pack-my-0000000a").performScrollTo().performClick()
        rule.onNodeWithTag("menu-rename").performClick()
        rule.onNodeWithTag("rename-field").performTextReplacement("Dusk")
        rule.onNodeWithTag("rename-save").performClick()
        assertEquals(listOf("my-0000000a" to "Dusk"), renamed)
        rule.onNodeWithTag("rename-field").assertDoesNotExist()
    }
}

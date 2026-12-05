package net.cybercoretech.rewind.pages.drawer.modules

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.catalog.AppCategory
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.AppModuleRow
import net.cybercoretech.rewind.model.BadgeContent
import net.cybercoretech.rewind.model.BadgeSettings
import net.cybercoretech.rewind.model.ModuleCategory
import net.cybercoretech.rewind.model.ModulesConfig
import net.cybercoretech.rewind.model.ModulesEdit
import net.cybercoretech.rewind.model.OTHER_ID
import net.cybercoretech.rewind.theme.ui.badges.BadgeEnv
import net.cybercoretech.rewind.theme.ui.badges.LocalBadges
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ModulesBodyTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private fun key(name: String) = AppKey("com.$name", "Main", 0)
    private val visible = listOf("Claude", "Codex", "Maps", "Spotify").map {
        AppEntry(key(it.lowercase()), it, ProfileKind.PERSONAL, if (it == "Spotify") AppCategory.AUDIO else AppCategory.UNDEFINED)
    }
    private val tree = ModulesConfig(
        setUp = true,
        categories = listOf(ModuleCategory("ai", "AI", rows = listOf(AppModuleRow("r1", key("claude")), AppModuleRow("r2", key("codex"))))),
    )
    private val launched = mutableListOf<AppKey>()
    private val edits = mutableListOf<ModulesEdit>()
    private val menus = mutableListOf<ModulesMenu>()

    private fun show(modules: ModulesConfig = tree, counts: Map<AppKey, Int> = emptyMap()) = rule.setContent {
        CompositionLocalProvider(
            LocalBadges provides BadgeEnv(BadgeSettings(enabled = true, content = BadgeContent.NUMBER)) { counts[it] ?: 0 },
        ) {
            ModulesBody(
                visible = visible,
                modules = modules,
                query = "",
                icons = net.cybercoretech.rewind.pages.IconLoader.None,
                launch = { k, _ -> launched += k },
                onEdit = { edits += it },
                onMenu = { menus += it },
            )
        }
    }

    private fun stateOf(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
    private fun descriptionOf(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()

    @Test fun firstRunAsksBeforeShowingTheTree() {
        show(ModulesConfig())
        rule.onNodeWithTag("modules-first-run").assertExists()
        rule.onAllNodesWithTag("modules-list").assertCountEquals(0)
    }

    @Test fun sortChoiceSendsSetUpWithAutoSort() {
        show(ModulesConfig())
        rule.onNodeWithTag("modules-first-sort").performClick()
        assertEquals(listOf(ModulesEdit.SetUp(true, visible)), edits)
        edits.clear()
        rule.onNodeWithTag("modules-first-empty").performClick()
        assertEquals(listOf(ModulesEdit.SetUp(false, visible)), edits)
    }

    @Test fun tappingACategoryExpandsAndCollapses() {
        show()
        rule.onAllNodesWithTag("modules-row-r1").assertCountEquals(0)
        rule.onNodeWithTag("modules-category-ai").performClick()
        rule.onNodeWithTag("modules-row-r1").assertExists()
        assertEquals("expanded", stateOf("modules-category-ai"))
        rule.onNodeWithTag("modules-watermark").assertExists()
        rule.onNodeWithTag("modules-category-ai").performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("modules-row-r1").assertCountEquals(0)
        rule.onAllNodesWithTag("modules-watermark").assertCountEquals(0)
    }

    @Test fun tappingAnAppRowLaunchesIt() {
        show()
        rule.onNodeWithTag("modules-category-ai").performClick()
        rule.onNodeWithTag("modules-row-r2").performClick()
        assertEquals(listOf(key("codex")), launched)
    }

    @Test fun otherIsAtTheBottom() {
        show()
        val other = rule.onNodeWithTag("modules-category-$OTHER_ID").fetchSemanticsNode().boundsInRoot.top
        val ai = rule.onNodeWithTag("modules-category-ai").fetchSemanticsNode().boundsInRoot.top
        assertTrue(other > ai)
        rule.onNodeWithTag("modules-category-$OTHER_ID").performClick()
        rule.onNodeWithTag("modules-row-other-com.maps/Main/0").assertExists()
    }

    @Test fun collapsedCategoryShowsItsBadgeTotalCappedAt999() {
        show(counts = mapOf(key("claude") to 700, key("codex") to 500))
        rule.onNode(hasTestTag("badge") and hasAnyAncestor(hasTestTag("modules-category-ai")), useUnmergedTree = true).assertExists()
        assertEquals("collapsed, 999 notifications", stateOf("modules-category-ai"))
    }

    @Test fun expandedCategoryHidesItsTotal() {
        show(counts = mapOf(key("claude") to 3))
        rule.onNodeWithTag("modules-category-ai").performClick()
        rule.onAllNodes(hasTestTag("badge") and hasAnyAncestor(hasTestTag("modules-category-ai")), useUnmergedTree = true).assertCountEquals(0)
        assertEquals("expanded", stateOf("modules-category-ai"))
    }

    @Test fun categorySaysItsNameCountAndState() {
        show()
        assertEquals("AI, category, 2 apps", descriptionOf("modules-category-ai"))
        assertEquals("collapsed", stateOf("modules-category-ai"))
    }

    @Test fun rowsAreAtLeast48dpTall() {
        show()
        rule.onNodeWithTag("modules-category-ai").performClick()
        val density = rule.density.density
        for (tag in listOf("modules-category-ai", "modules-row-r1")) {
            val h = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.height
            assertTrue("$tag ${h / density} dp", h >= 48f * density - 0.5f)
        }
    }

    @Test fun longPressACategoryOpensItsMenu() {
        show()
        rule.onNodeWithTag("modules-category-ai").performTouchInput { longClick() }
        assertEquals(listOf<ModulesMenu>(ModulesMenu.Category("ai")), menus)
    }
}

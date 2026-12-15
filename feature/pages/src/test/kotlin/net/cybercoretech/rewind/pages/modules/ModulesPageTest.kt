package net.cybercoretech.rewind.pages.modules

import org.junit.Assert.assertFalse
import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.AppModuleRow
import net.cybercoretech.rewind.model.ModuleCategory
import net.cybercoretech.rewind.model.ModuleFolder
import net.cybercoretech.rewind.model.ModulesConfig
import net.cybercoretech.rewind.model.ModulesEdit
import net.cybercoretech.rewind.pages.IconLoader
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
class ModulesPageTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private fun key(name: String) = AppKey("com.$name", "Main", 0)
    private fun pickTag(k: AppKey) = "modules-pick-${k.packageName}/${k.className}/${k.userSerial}"
    private val visible = listOf("Claude", "Codex", "Termux", "Spotify").map { AppEntry(key(it.lowercase()), it, ProfileKind.PERSONAL) }
    private val tree = ModulesConfig(
        setUp = true,
        categories = listOf(
            ModuleCategory(
                "ai", "AI",
                rows = listOf(AppModuleRow("r1", key("claude")), AppModuleRow("r2", key("codex"))),
                folders = listOf(ModuleFolder("f1", "Dev", rows = listOf(AppModuleRow("r3", key("termux"))))),
            ),
            ModuleCategory("music", "Music", rows = listOf(AppModuleRow("r4", key("spotify")))),
        ),
    )
    private val launched = mutableListOf<AppKey>()
    private val edits = mutableListOf<ModulesEdit>()
    private val iconFor = mutableListOf<AppKey>()
    private val overlays = mutableListOf<Boolean>()
    private var emptyPresses = 0
    private var modules by mutableStateOf(tree)
    private var selected by mutableStateOf<String?>(null)

    private fun show(start: ModulesConfig = tree, pick: String? = null) {
        modules = start
        selected = pick
        rule.setContent {
            ModulesPage(
                modules = modules, visible = visible, icons = IconLoader.None,
                onLaunch = { k, _ -> launched += k }, onEdit = { edits += it }, onChangeIcon = { iconFor += it },
                onLongPressEmpty = { emptyPresses++ }, onOverlayChange = { overlays += it },
                selected = selected, onSelect = { selected = it },
            )
        }
    }

    private fun exists(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    private fun longPress(tag: String) = rule.onNodeWithTag(tag).performTouchInput { longClick() }

    @Test fun firstRunAsksBeforeShowingModules() {
        show(ModulesConfig())
        rule.onNodeWithTag("modules-first-run").assertExists()
        rule.onNodeWithTag("modules-first-sort").performClick()
        assertEquals(listOf(ModulesEdit.SetUp(true, visible)), edits)
    }

    @Test fun firstModuleIsSelectedAndItsAppsShow() {
        show()
        assertTrue(exists("modules-page-app-r1"))
        assertTrue(exists("modules-page-app-r2"))
        assertTrue(!exists("modules-page-app-r4"))
    }

    @Test fun tappingAModuleShowsItsAppsAndSavesTheChoice() {
        show()
        rule.onNodeWithTag("modules-page-tab-music").performClick()
        rule.waitForIdle()
        assertEquals("music", selected)
        assertTrue(exists("modules-page-app-r4"))
        assertTrue(!exists("modules-page-app-r1"))
    }

    @Test fun folderAppsShowUnderTheirHeading() {
        show()
        assertTrue(exists("modules-page-heading-f1"))
        assertTrue(exists("modules-page-app-r3"))
    }

    @Test fun tappingAnAppLaunchesIt() {
        show()
        rule.onNodeWithTag("modules-page-app-r1").performClick()
        assertEquals(listOf(key("claude")), launched)
    }

    @Test fun newAsksForANameAndAddsAModule() {
        show()
        rule.onNodeWithTag("modules-page-new").performClick()
        rule.onNodeWithTag("modules-name-field").performTextInput("Games")
        rule.onNodeWithTag("modules-name-save").performClick()
        assertEquals(listOf(ModulesEdit.AddCategory("Games")), edits)
    }

    @Test fun addAppsTileOpensThePickerForTheSelectedModule() {
        show(pick = "music")
        rule.onNodeWithTag("modules-page-add-apps").performClick()
        rule.onNodeWithTag(pickTag(key("claude"))).performClick()
        rule.onNodeWithTag("modules-pick-done").performClick()
        assertEquals(listOf(ModulesEdit.AddApps("music", listOf(key("claude")))), edits)
    }

    @Test fun appMenuHasTheSixEntries() {
        show()
        longPress("modules-page-app-r1")
        for (a in listOf("add-apps", "also-add", "move-to", "change-icon", "rename", "remove")) {
            assertTrue(a, exists("modules-page-action-$a"))
        }
    }

    @Test fun alsoAddToKeepsTheAppHere() {
        show()
        longPress("modules-page-app-r1")
        rule.onNodeWithTag("modules-page-action-also-add").performClick()
        rule.onNodeWithTag("modules-target-music").performClick()
        assertEquals(listOf(ModulesEdit.AddApps("music", listOf(key("claude")))), edits)
    }

    @Test fun moveToMovesTheRow() {
        show()
        longPress("modules-page-app-r1")
        rule.onNodeWithTag("modules-page-action-move-to").performClick()
        rule.onNodeWithTag("modules-target-music").performClick()
        assertEquals(listOf(ModulesEdit.MoveRow("r1", "music")), edits)
    }

    @Test fun removeFromModuleSendsDelete() {
        show()
        longPress("modules-page-app-r1")
        rule.onNodeWithTag("modules-page-action-remove").performClick()
        assertEquals(listOf(ModulesEdit.Delete("r1")), edits)
    }

    @Test fun changeIconCallsOnChangeIcon() {
        show()
        longPress("modules-page-app-r2")
        rule.onNodeWithTag("modules-page-action-change-icon").performClick()
        assertEquals(listOf(key("codex")), iconFor)
    }

    @Test fun moduleMenuHasRenameAddAppsMoveDelete() {
        show()
        longPress("modules-page-tab-ai")
        for (a in listOf("rename", "add-apps", "move-up", "move-down", "delete")) assertTrue(a, exists("modules-action-$a"))
        assertTrue(!exists("modules-action-add-folder"))
        rule.onNodeWithTag("modules-action-delete").performClick()
        assertTrue(edits.isEmpty())
        rule.onNodeWithTag("modules-delete-confirm").performClick()
        assertEquals(listOf(ModulesEdit.Delete("ai")), edits)
    }

    @Test fun deletingTheSelectedModuleSelectsTheFirst() {
        show(pick = "music")
        assertTrue(exists("modules-page-app-r4"))
        modules = tree.copy(categories = tree.categories.take(1))
        rule.waitForIdle()
        assertTrue(exists("modules-page-app-r1"))
    }

    @Test fun noModulesShowsTheEmptyState() {
        show(ModulesConfig(setUp = true))
        rule.onNodeWithTag("modules-page-empty").assertExists()
        rule.onNodeWithTag("modules-page-new").assertExists()
    }

    @Test fun otherNeverShows() {
        show()
        rule.onAllNodesWithTag("modules-page-tab-other").assertCountEquals(0)
    }

    @Test fun longPressOnEmptySpaceCallsOnLongPressEmpty() {
        show()
        rule.onNodeWithTag("modules-page").performTouchInput { longClick(bottomCenter.copy(y = bottom - 40.dp.toPx())) }
        assertEquals(1, emptyPresses)
    }

    @Test fun openMenusStopThePager() {
        show()
        longPress("modules-page-app-r1")
        rule.waitForIdle()
        assertEquals(true, overlays.last())
    }

    @Test fun talkBackSeesTabsAndCustomActions() {
        show()
        val tab = rule.onNodeWithTag("modules-page-tab-ai").fetchSemanticsNode().config
        assertEquals(Role.Tab, tab.getOrNull(SemanticsProperties.Role))
        assertEquals(true, tab.getOrNull(SemanticsProperties.Selected))
        val app = rule.onNodeWithTag("modules-page-app-r1").fetchSemanticsNode().config
        // The six menu entries plus "Move later" (r1 is first, so there is no "Move earlier").
        assertEquals(7, app.getOrNull(SemanticsActions.CustomActions)?.size)
    }

    @Test fun lockedModulesPageOffersOnlyUnlock() {
        var unlocks = 0
        modules = tree
        rule.setContent {
            ModulesPage(
                modules = modules, visible = visible, icons = IconLoader.None,
                onLaunch = { k, _ -> launched += k }, onEdit = { edits += it }, onChangeIcon = { iconFor += it },
                onLongPressEmpty = { emptyPresses++ }, onOverlayChange = { overlays += it },
                selected = selected, onSelect = { selected = it }, locked = true, onUnlock = { unlocks++ },
            )
        }
        longPress("modules-page-app-r1")
        for (a in listOf("add-apps", "also-add", "move-to", "change-icon", "rename", "remove")) assertFalse(a, exists("modules-page-action-$a"))
        rule.onNodeWithTag("modules-page-action-unlock").performClick()
        assertEquals(1, unlocks)
        assertTrue(edits.isEmpty())
    }

    /** Holds [from], then drags it in a few steps to the point ([fx], [fy]) of [to]'s bounds, and lets go. */
    private fun dragTo(from: String, to: String, fx: Float, fy: Float) {
        val a = rule.onNodeWithTag(from).fetchSemanticsNode().boundsInRoot
        val b = rule.onNodeWithTag(to).fetchSemanticsNode().boundsInRoot
        val target = Offset(b.left + b.width * fx - a.left, b.top + b.height * fy - a.top)
        rule.onNodeWithTag(from).performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 200)
            for (i in 1..4) moveTo(center + (target - center) * (i / 4f))
            up()
        }
        rule.waitForIdle()
    }

    @Test fun dragBeforeAnotherAppSendsPlace() {
        show()
        dragTo("modules-page-app-r2", "modules-page-app-r1", 0.25f, 0.5f)
        assertEquals(listOf(ModulesEdit.Place("r2", "ai", "r1")), edits)
        assertTrue(launched.isEmpty())
    }

    @Test fun dragOntoAFolderHeadingLowerHalfMovesIntoIt() {
        show()
        dragTo("modules-page-app-r1", "modules-page-heading-f1", 0.5f, 0.8f)
        assertEquals(listOf(ModulesEdit.Place("r1", "f1", "r3")), edits)
    }

    @Test fun dropInPlaceSendsNothing() {
        show()
        rule.onNodeWithTag("modules-page-app-r1").performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 200)
            moveTo(centerRight - Offset(2f, 0f))
            moveTo(center)
            up()
        }
        rule.waitForIdle()
        assertTrue(edits.isEmpty())
    }

    @Test fun smallWobbleAfterTheHoldStillOpensTheMenu() {
        show()
        rule.onNodeWithTag("modules-page-app-r1").performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 200)
            moveBy(Offset(viewConfiguration.touchSlop * 1.5f, 0f))
            up()
        }
        rule.waitForIdle()
        assertTrue(exists("modules-page-action-move-to"))
        assertTrue(edits.isEmpty())
    }

    @Test fun heldStillAtTheBottomEdgeTheLiftedAppStaysUnderTheFinger() {
        val names = (0 until 60).map { "app$it" }
        val many = names.map { AppEntry(key(it), it, ProfileKind.PERSONAL) }
        modules = ModulesConfig(setUp = true, categories = listOf(
            ModuleCategory("ai", "AI", rows = names.mapIndexed { i, n -> AppModuleRow("m$i", key(n)) }),
        ))
        rule.setContent {
            ModulesPage(
                modules = modules, visible = many, icons = IconLoader.None,
                onLaunch = { k, _ -> launched += k }, onEdit = { edits += it }, onChangeIcon = { iconFor += it },
                onLongPressEmpty = { emptyPresses++ }, onOverlayChange = { overlays += it },
                selected = selected, onSelect = { selected = it },
            )
        }
        val tile = rule.onNodeWithTag("modules-page-app-m0").fetchSemanticsNode().boundsInRoot
        val grid = rule.onNodeWithTag("modules-page-apps").fetchSemanticsNode().boundsInRoot
        val fingerY = grid.bottom - 8f
        rule.onNodeWithTag("modules-page-app-m0").performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 200)
            for (i in 1..4) moveTo(Offset(center.x, center.y + (fingerY - tile.center.y) * (i / 4f)))
        }
        // Mid-drag the auto-scroll asks for every frame, so the clock is driven by hand.
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(600)
        val lifted = rule.onNodeWithTag("modules-page-app-m0").fetchSemanticsNode().boundsInRoot
        assertTrue("lifted ${lifted.center.y} finger $fingerY", kotlin.math.abs(lifted.center.y - fingerY) < tile.height / 2)
        rule.onNodeWithTag("modules-page-apps").performTouchInput { up() }
    }

    @Test fun holdWithoutMovingStillOpensTheMenu() {
        show()
        longPress("modules-page-app-r1")
        assertTrue(exists("modules-page-action-move-to"))
        assertTrue(edits.isEmpty())
    }

    @Test fun moveEarlierActionSendsPlace() {
        show()
        val actions = rule.onNodeWithTag("modules-page-app-r2").fetchSemanticsNode().config[SemanticsActions.CustomActions]
        rule.runOnIdle { actions.first { it.label == "Move earlier" }.action() }
        assertEquals(listOf(ModulesEdit.Place("r2", "ai", "r1")), edits)
    }

    @Test fun lockedPageDoesNotDrag() {
        modules = tree
        rule.setContent {
            ModulesPage(
                modules = modules, visible = visible, icons = IconLoader.None,
                onLaunch = { k, _ -> launched += k }, onEdit = { edits += it }, onChangeIcon = { iconFor += it },
                onLongPressEmpty = { emptyPresses++ }, onOverlayChange = { overlays += it },
                selected = selected, onSelect = { selected = it }, locked = true, onUnlock = {},
            )
        }
        dragTo("modules-page-app-r2", "modules-page-app-r1", 0.25f, 0.5f)
        assertTrue(edits.isEmpty())
    }
}

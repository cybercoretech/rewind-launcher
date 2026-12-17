package net.cybercoretech.rewind.settings

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.geometry.Offset
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.ModulesContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.removePage
import net.cybercoretech.rewind.home.PageChange
import androidx.compose.ui.test.assertIsNotEnabled
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Settings → Home screen → Pages: every page in order, its name, the home marker and its dock switch. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h900dp")
class PagesManagerTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val base = RewindConfig(
        pages = listOf(
            Page("l", ListContent(emptyList())),
            Page("g1", GridContent(items = emptyList())),
            Page("m", ModulesContent),
            Page("g2", GridContent(items = emptyList())),
        ),
        homePageId = "g1",
    )
    private var config by mutableStateOf(base)
    /** Each Undo offer with the config as it was when offered. */
    private val offers = mutableListOf<Pair<PageChange, RewindConfig>>()

    private fun show(start: RewindConfig = base, initial: SettingsRoute = SettingsRoute.Pages) {
        config = start
        rule.setContent {
            SettingsHost(
                config = config, onApply = { op -> config = op(config) }, onClose = {},
                access = SettingsAccess(offerPageUndo = { offers += it to config }), initial = initial,
            )
        }
        rule.waitForIdle()
    }

    @Test fun homeScreenHasAPagesRowThatOpensThePages() {
        show(initial = SettingsRoute.Section(SettingsSection.HOME))
        rule.onNodeWithTag("settings-pages").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-page-pages").assertExists()
        rule.onNodeWithTag("pages-row-l").assertExists()
    }

    @Test fun rowsFollowPageOrderWithNames() {
        show()
        for (name in listOf("List", "Grid 1", "Modules", "Grid 2")) rule.onNodeWithText(name, useUnmergedTree = true).assertExists()
        val tops = listOf("l", "g1", "m", "g2").map { id -> rule.onNodeWithTag("pages-row-$id").fetchSemanticsNode().boundsInRoot.top }
        assertEquals(tops.sorted(), tops)
    }

    @Test fun homePageIsMarked() {
        show()
        rule.onNodeWithTag("pages-home-g1", useUnmergedTree = true).assertExists()
        assertEquals(1, rule.onAllNodesWithTag("pages-home-g1", useUnmergedTree = true).fetchSemanticsNodes().size)
        rule.onNodeWithTag("pages-home-l", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun dockSwitchTogglesThatPageOnly() {
        show()
        rule.onNodeWithTag("pages-dock-m").assertIsOn().performClick()
        rule.waitForIdle()
        assertFalse(config.pages.first { it.id == "m" }.showDock)
        assertTrue(config.pages.filter { it.id != "m" }.all { it.showDock })
        rule.onNodeWithTag("pages-dock-m").assertIsOff()
    }

    @Test fun backFromPagesReturnsToHomeScreen() {
        show(initial = SettingsRoute.Section(SettingsSection.HOME))
        rule.onNodeWithTag("settings-pages").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-back").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-page-home").assertExists()
    }

    @Test fun searchPagesFindsTheRow() {
        show(initial = SettingsRoute.Home)
        rule.onNodeWithTag("settings-search").performClick()
        rule.onNodeWithTag("settings-search-field").performTextInput("pages")
        rule.waitForIdle()
        rule.onNodeWithTag("settings-hit-pages").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-page-home").assertExists()
        rule.onNodeWithTag("settings-pages").assertExists()
    }

    // ---- row menu, add page, undo, lock ----

    private fun menuOf(id: String) {
        rule.onNodeWithTag("pages-row-$id").performClick()
        rule.waitForIdle()
    }

    private fun tap(tag: String) {
        rule.onNodeWithTag(tag).performClick()
        rule.waitForIdle()
    }

    @Test fun setAsHomeMovesTheMarker() {
        show()
        menuOf("m")
        tap("pages-menu-home")
        assertEquals("m", config.homePageId)
        rule.onNodeWithTag("pages-home-m", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("pages-home-g1", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun convertOffersUndoThenChanges() {
        show()
        menuOf("l")
        tap("pages-menu-convert")
        assertEquals(listOf(PageChange.CONVERTED to base), offers)
        assertTrue(config.pages.first { it.id == "l" }.content is GridContent)
    }

    @Test fun modulesPageHasNoConvert() {
        show()
        menuOf("m")
        rule.onNodeWithTag("pages-menu-convert").assertDoesNotExist()
    }

    @Test fun removeOffersUndoThenRemoves() {
        show()
        menuOf("g2")
        tap("pages-menu-remove")
        assertEquals(listOf(PageChange.REMOVED to base), offers)
        assertEquals(listOf("l", "g1", "m"), config.pages.map { it.id })
    }

    @Test fun lastPageHasNoRemove() {
        show(RewindConfig(pages = listOf(Page("l", ListContent(emptyList()))), homePageId = "l"))
        menuOf("l")
        rule.onNodeWithTag("pages-menu-remove").assertDoesNotExist()
        rule.onNodeWithTag("pages-menu-home").assertDoesNotExist()
    }

    @Test fun removingTheHomePageMakesTheFirstHome() {
        show()
        menuOf("g1")
        tap("pages-menu-remove")
        assertEquals("l", config.homePageId)
        rule.onNodeWithTag("pages-home-l", useUnmergedTree = true).assertExists()
    }

    @Test fun addPageAddsAtTheEnd() {
        show()
        rule.onNodeWithTag("pages-add").performScrollTo().performClick()
        rule.waitForIdle()
        tap("pages-add-list")
        assertEquals(5, config.pages.size)
        assertTrue(config.pages.last().content is ListContent)
        rule.onNodeWithTag("pages-add").performScrollTo().performClick()
        rule.waitForIdle()
        tap("pages-add-grid")
        assertTrue(config.pages.last().content is GridContent)
    }

    @Test fun modulesIsOfferedOnlyWithoutAModulesPage() {
        show()
        rule.onNodeWithTag("pages-add").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("pages-add-modules").assertDoesNotExist()
        rule.onNodeWithTag("pages-add-list").assertExists()
    }

    @Test fun addingModulesPutsItLast() {
        show(base.removePage("m"))
        rule.onNodeWithTag("pages-add").performScrollTo().performClick()
        rule.waitForIdle()
        tap("pages-add-modules")
        assertTrue(config.pages.last().content is ModulesContent)
    }

    @Test fun lockedShowsNoteAndUnlock() {
        show(base.copy(layoutLocked = true))
        rule.onNodeWithTag("pages-locked-note").assertExists()
        rule.onNodeWithTag("pages-add").assertDoesNotExist()
        rule.onNodeWithTag("pages-dock-l").assertIsNotEnabled()
        menuOf("l")
        rule.onNodeWithTag("item-menu").assertDoesNotExist()
        tap("pages-unlock")
        assertFalse(config.layoutLocked)
        rule.onNodeWithTag("pages-add").assertExists()
    }

    @Test fun menuClosesWhenItsPageIsGone() {
        show()
        menuOf("m")
        rule.onNodeWithTag("item-menu").assertExists()
        config = config.removePage("m")
        rule.waitForIdle()
        rule.onNodeWithTag("item-menu").assertDoesNotExist()
    }

    // ---- reorder ----

    private fun dragRow(id: String, rows: Float) {
        val h = rule.onNodeWithTag("pages-row-$id").fetchSemanticsNode().size.height.toFloat()
        rule.onNodeWithTag("pages-row-$id").performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            repeat(10) { moveBy(Offset(0f, h * rows / 10)); advanceEventTime(16) }
            up()
        }
        rule.waitForIdle()
    }

    @Test fun draggingARowDownMovesThatPage() {
        show()
        dragRow("l", 1.6f)
        assertEquals(listOf("g1", "l", "m", "g2"), config.pages.map { it.id })
        assertEquals("g1", config.homePageId)
        rule.onNodeWithTag("item-menu").assertDoesNotExist()
    }

    @Test fun holdWithoutMovingOpensTheMenu() {
        show()
        rule.onNodeWithTag("pages-row-m").performTouchInput {
            down(center); advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100); up()
        }
        rule.waitForIdle()
        rule.onNodeWithTag("item-menu").assertExists()
        assertEquals(base, config)
    }

    private fun customAction(id: String, label: String) =
        rule.onNodeWithTag("pages-row-$id").fetchSemanticsNode().config.getOrNull(SemanticsActions.CustomActions)?.firstOrNull { it.label == label }

    @Test fun moveDownActionMovesThePage() {
        show()
        assertEquals(null, customAction("l", "Move up"))
        assertEquals(null, customAction("g2", "Move down"))
        rule.runOnUiThread { customAction("l", "Move down")!!.action() }
        rule.waitForIdle()
        assertEquals(listOf("g1", "l", "m", "g2"), config.pages.map { it.id })
        rule.runOnUiThread { customAction("g2", "Move up")!!.action() }
        rule.waitForIdle()
        assertEquals(listOf("g1", "l", "g2", "m"), config.pages.map { it.id })
    }

    @Test fun lockedListDoesNotDrag() {
        val locked = base.copy(layoutLocked = true)
        show(locked)
        dragRow("l", 1.6f)
        assertEquals(locked, config)
        assertEquals(null, customAction("l", "Move down"))
    }

    // ---- review fixes ----

    @Test fun aRowsNameAndItsMovesAreOneTalkBackStop() {
        show()
        val node = rule.onNodeWithTag("pages-row-g1").fetchSemanticsNode().config
        // The row reads its own name and Home marker (no separate stop for them).
        assertEquals(listOf("Grid 1", "Home"), node.getOrNull(SemanticsProperties.Text)?.map { it.text })
        assertEquals(listOf("Move up", "Move down"), node.getOrNull(SemanticsActions.CustomActions)?.map { it.label })
    }

    @Test fun aRowStaysWithItsPageWhenMoved() {
        show()
        val before = rule.onNodeWithTag("pages-row-l").fetchSemanticsNode().id
        rule.runOnUiThread { customAction("l", "Move down")!!.action() }
        rule.waitForIdle()
        assertEquals(before, rule.onNodeWithTag("pages-row-l").fetchSemanticsNode().id)
    }
}

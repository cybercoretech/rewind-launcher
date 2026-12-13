package net.cybercoretech.rewind.home

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.performScrollTo
import net.cybercoretech.rewind.model.ModulesContent
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.performClick
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.PageType
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.convertPage
import net.cybercoretech.rewind.model.movePage
import net.cybercoretech.rewind.model.removePage
import net.cybercoretech.rewind.model.setHome
import net.cybercoretech.rewind.model.setShowDock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h900dp") // Robolectric's SDK ceiling; a tall screen so every row is on it
class PageEditSheetTest {
    @get:Rule val rule = createComposeRule()

    private val list = Page("l", ListContent(emptyList()))
    private val grid = Page("g", GridContent(items = emptyList()))
    private val two = RewindConfig(pages = listOf(list, grid), homePageId = "l")
    private val one = RewindConfig(pages = listOf(list), homePageId = "l")

    private val ops = mutableListOf<(RewindConfig) -> RewindConfig>()
    private var addApp = 0
    private var addFolder = 0
    private var wallpaper = 0
    private var settings = 0
    private var theme = 0
    private var dismissed = 0
    private var addWidget = 0

    private fun show(config: RewindConfig, pageId: String) = rule.setContent {
        PageEditSheet(
            config = config, pageId = pageId,
            onApply = { ops += it },
            onAddApp = { addApp++ }, onAddFolder = { addFolder++ }, onWallpaper = { wallpaper++ }, onSettings = { settings++ }, onTheme = { theme++ }, onDismiss = { dismissed++ },
            onAddWidget = { addWidget++ },
        )
    }

    @Test fun themeRowOpensPicker() {
        show(two, "g")
        rule.onNodeWithTag("sheet-theme").performClick()
        assertEquals(1, theme)
        assertEquals(1, dismissed)
    }

    @Test fun removeDisabledOnLastPage() {
        show(one, "l")
        rule.onNodeWithTag("sheet-remove").assertIsNotEnabled()
        rule.onNodeWithTag("sheet-remove").performClick()
        assertTrue(ops.isEmpty())
    }

    @Test fun removeEnabledWithTwoPagesAndCallsRemovePage() {
        show(two, "g")
        rule.onNodeWithTag("sheet-remove").assertIsEnabled().performClick()
        assertEquals(two.removePage("g"), ops.single()(two))
        assertEquals(1, dismissed)
    }

    @Test fun removingTheHomePageMovesHomePerTheOp() {
        show(two, "l")
        rule.onNodeWithTag("sheet-remove").performClick()
        val next = ops.single()(two)
        assertEquals(two.removePage("l"), next)
        assertEquals("g", next.homePageId)
    }

    @Test fun convertCallsConvertPage() {
        show(two, "l")
        rule.onNodeWithText("Change to Grid").performClick()
        assertEquals(two.convertPage("l", PageType.GRID), ops.single()(two))
    }

    @Test fun gridPageOffersChangeToList() {
        show(two, "g")
        rule.onNodeWithText("Change to List").performClick()
        assertEquals(two.convertPage("g", PageType.LIST), ops.single()(two))
    }

    @Test fun makeHomeSetsHome() {
        show(two, "g")
        rule.onNodeWithTag("sheet-home").assertIsEnabled().performClick()
        assertEquals(two.setHome("g"), ops.single()(two))
        assertEquals("g", ops.single()(two).homePageId)
    }

    @Test fun makeHomeDisabledOnTheHomePage() {
        show(two, "l")
        rule.onNodeWithTag("sheet-home").assertIsNotEnabled()
    }

    @Test fun moveRowsDisabledAtEnds() {
        show(two, "l")
        rule.onNodeWithTag("sheet-move-left").assertIsNotEnabled()
        rule.onNodeWithTag("sheet-move-right").assertIsEnabled()
    }

    @Test fun moveRightDisabledOnTheLastPage() {
        show(two, "g")
        rule.onNodeWithTag("sheet-move-right").assertIsNotEnabled()
        rule.onNodeWithTag("sheet-move-left").assertIsEnabled()
    }

    @Test fun moveRightAndLeftCallMovePage() {
        show(two, "l")
        rule.onNodeWithTag("sheet-move-right").performClick()
        assertEquals(two.movePage("l", 1), ops.single()(two))
        assertEquals(1, dismissed)
    }

    @Test fun moveLeftCallsMovePage() {
        show(two, "g")
        rule.onNodeWithTag("sheet-move-left").performClick()
        assertEquals(listOf("g", "l"), ops.single()(two).pages.map { it.id })
    }

    @Test fun addPageAddsSameTypeAfterThisOne() {
        show(two, "g")
        rule.onNodeWithTag("sheet-add-page").performClick()
        val next = ops.single()(two)
        assertEquals(3, next.pages.size)
        assertEquals("g", next.pages[1].id)
        assertTrue(next.pages[2].content is GridContent)
    }

    @Test fun addPageOnListPageAddsAList() {
        show(two, "l")
        rule.onNodeWithTag("sheet-add-page").performClick()
        val next = ops.single()(two)
        assertEquals("l", next.pages[0].id)
        assertTrue(next.pages[1].content is ListContent)
        assertEquals("g", next.pages[2].id)
    }

    @Test fun dockToggleShowsTheOppositeLabel() {
        show(two, "l")
        rule.onNodeWithText("Hide dock").performClick()
        assertEquals(two.setShowDock("l", false), ops.single()(two))
    }

    @Test fun dockToggleOnAHiddenDockShowsIt() {
        val hidden = two.setShowDock("l", false)
        show(hidden, "l")
        rule.onNodeWithText("Show dock").performClick()
        assertEquals(hidden.setShowDock("l", true), ops.single()(hidden))
    }

    @Test fun addAppIsFirstRowOnGridPagesOnly() {
        show(two, "g")
        rule.onNodeWithTag("sheet-add-app").performClick()
        assertEquals(1, addApp)
        assertEquals(1, dismissed)
    }

    @Test fun addFolderShowsOnGridPagesOnly() {
        show(two, "g")
        rule.onNodeWithTag("sheet-add-folder").assertTextContains("Add folder").performClick()
        assertEquals(1, addFolder)
        assertEquals(1, dismissed)
    }

    @Test fun listPagesHaveNoAddFolder() {
        show(two, "l")
        rule.onAllNodesWithTag("sheet-add-folder").assertCountEquals(0)
    }

    @Test fun listPagesHaveNoAddApp() {
        show(two, "l")
        rule.onAllNodesWithTag("sheet-add-app").assertCountEquals(0)
    }

    @Test fun wallpaperAndSettingsAreCallbacks() {
        show(two, "l")
        rule.onNodeWithTag("sheet-wallpaper").performClick()
        rule.onNodeWithTag("sheet-settings").performClick()
        assertEquals(1, wallpaper)
        assertEquals(1, settings)
        assertTrue(ops.isEmpty())
    }

    @Test fun aboutSitsRightBelowSettingsAndOpensAbout() {
        var about = 0
        rule.setContent { PageEditSheet(config = two, pageId = "l", onApply = {}, onAddApp = {}, onWallpaper = {}, onSettings = {}, onDismiss = { dismissed++ }, onAbout = { about++ }) }
        rule.onNodeWithTag("sheet-about").performScrollTo()
        val settingsBottom = rule.onNodeWithTag("sheet-settings").fetchSemanticsNode().boundsInRoot.bottom
        val aboutTop = rule.onNodeWithTag("sheet-about").fetchSemanticsNode().boundsInRoot.top
        assertTrue("About comes right after Settings", aboutTop >= settingsBottom - 1f)
        rule.onNodeWithTag("sheet-about").performClick()
        assertEquals(1, about)
        assertEquals(1, dismissed)
    }

    private val modulesPage = Page("m", ModulesContent)
    private val withModules = RewindConfig(pages = listOf(list, modulesPage, grid), homePageId = "l")

    @Test fun modulesPageHasNoConvertRow() {
        show(withModules, "m")
        rule.onAllNodesWithTag("sheet-convert").assertCountEquals(0)
    }

    @Test fun addPageOnModulesPageAddsAGrid() {
        show(withModules, "m")
        rule.onNodeWithTag("sheet-add-page").performClick()
        assertEquals(GridContent(items = emptyList()), ops.single()(withModules).pages[2].content)
    }

    @Test fun addModulesPageShowsOnlyWhenThereIsNone() {
        show(two, "g")
        rule.onNodeWithTag("sheet-add-modules").performClick()
        val out = ops.single()(two)
        assertEquals(listOf("l", "g"), out.pages.take(2).map { it.id })
        assertEquals(ModulesContent, out.pages[2].content)
    }

    @Test fun noAddModulesPageRowWhenOneExists() {
        show(withModules, "l")
        rule.onAllNodesWithTag("sheet-add-modules").assertCountEquals(0)
    }

    @Test fun onlyModulesPageStillHasThisPage() {
        val only = RewindConfig(pages = listOf(modulesPage), homePageId = "m")
        show(only, "m")
        rule.onNodeWithTag("sheet-remove").assertIsNotEnabled()
        rule.onNodeWithTag("sheet-add-page").performClick()
        assertEquals(GridContent(items = emptyList()), ops.single()(only).pages[1].content)
    }

    @Test fun advancedEntryOpensIt() {
        var advanced = 0
        rule.setContent { PageEditSheet(config = two, pageId = "g", onApply = {}, onAddApp = {}, onWallpaper = {}, onSettings = {}, onDismiss = {}, onAdvanced = { advanced++ }) }
        rule.onNodeWithTag("sheet-advanced").performScrollTo().performClick()
        assertEquals(1, advanced)
    }

    @Test fun appDrawerEntryWhenNoSwipeOpensIt() {
        var drawer = 0
        var cfg by mutableStateOf(two)
        rule.setContent { PageEditSheet(config = cfg, pageId = "g", onApply = {}, onAddApp = {}, onWallpaper = {}, onSettings = {}, onDismiss = {}, onOpenDrawer = { drawer++ }) }
        rule.onAllNodesWithTag("sheet-drawer").assertCountEquals(0)
        cfg = two.copy(swipeUp = net.cybercoretech.rewind.model.GestureAction.NOTHING, swipeDown = net.cybercoretech.rewind.model.GestureAction.NOTHING)
        rule.onNodeWithTag("sheet-drawer").performScrollTo().performClick()
        assertEquals(1, drawer)
    }

    @Test fun lockedSheetShowsOnlySafeEntries() {
        show(two.copy(layoutLocked = true), "g")
        for (t in listOf("sheet-add-app", "sheet-add-folder", "sheet-add-page", "sheet-add-modules", "sheet-convert", "sheet-remove", "sheet-home", "sheet-move-left", "sheet-move-right", "sheet-dock"))
            rule.onAllNodesWithTag(t).assertCountEquals(0)
        for (t in listOf("sheet-unlock", "sheet-advanced", "sheet-wallpaper", "sheet-theme", "sheet-settings", "sheet-about"))
            rule.onNodeWithTag(t).performScrollTo().assertExists()
        rule.onNodeWithTag("sheet-unlock").performClick()
        assertEquals(false, ops.single()(two.copy(layoutLocked = true)).layoutLocked)
    }

    @Test fun addWidgetOnEveryPageType() {
        val modules = Page("m", net.cybercoretech.rewind.model.ModulesContent)
        val three = RewindConfig(pages = listOf(list, grid, modules), homePageId = "l")
        var page by androidx.compose.runtime.mutableStateOf("l")
        rule.setContent {
            PageEditSheet(config = three, pageId = page, onApply = {}, onAddApp = {}, onWallpaper = {}, onSettings = {}, onDismiss = { dismissed++ }, onAddWidget = { addWidget++ })
        }
        for (id in listOf("l", "g", "m")) {
            page = id
            rule.waitForIdle()
            rule.onNodeWithTag("sheet-add-widget").performClick()
        }
        assertEquals(3, addWidget)
    }

    @Test fun noAddWidgetWhenLocked() {
        show(two.copy(layoutLocked = true), "l")
        rule.onNodeWithTag("sheet-add-widget").assertDoesNotExist()
    }
}

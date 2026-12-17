package net.cybercoretech.rewind.home

import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.performTextReplacement
import org.junit.Assert.assertFalse
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipe

import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.activity.ComponentActivity
import android.content.Context
import android.provider.Settings
import androidx.compose.ui.geometry.Offset
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.DrawerStyle
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.onboarding.PlatformAccess
import net.cybercoretech.rewind.pages.HomeUiState
import net.cybercoretech.rewind.pages.tileTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import net.cybercoretech.rewind.model.FolderItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import androidx.compose.ui.test.hasAnyAncestor
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h900dp") // Robolectric's SDK ceiling; a tall screen so every row is on it
class HomeScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private fun key(n: String) = AppKey("com.$n", "Main", 0)
    private val entries = listOf("phone", "maps", "mail", "camera").map { AppEntry(key(it), it.replaceFirstChar(Char::uppercase), ProfileKind.PERSONAL) }
    private val apps = entries.associateBy { it.key }

    private val listPage = Page("l", ListContent(listOf(key("phone"))))
    private val gridPage = Page("g", GridContent(items = listOf(AppItem("a", Cell(0, 0), key("phone")))))
    private val fullGrid = Page("g", GridContent(columns = 1, rows = 1, items = listOf(AppItem("a", Cell(0, 0, 2, 2), key("phone")))))

    private var ui by mutableStateOf(state(RewindConfig(pages = listOf(listPage, gridPage), homePageId = "l")))
    private val launched = mutableListOf<AppKey>()
    private val infos = mutableListOf<AppKey>()
    private var wallpaperOk = true
    private var wallpaperCalls = 0

    private fun state(config: RewindConfig, list: List<AppEntry> = entries) =
        HomeUiState(config, list.associateBy { it.key }, list.sortedBy { it.label }, notice = null)

    private val home = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private var access: PlatformAccess? = null
    private var shades = 0

    private fun show(config: RewindConfig? = null, list: List<AppEntry> = entries) {
        if (config != null) ui = state(config, list)
        rule.setContent {
            HomeScreen(
                ui = ui,
                previews = emptyMap(),
                homePressed = home,
                access = access,
                icons = net.cybercoretech.rewind.pages.IconLoader.None,
                actions = HomeActions(
                    apply = { op -> ui = ui.copy(config = op(ui.config)) },
                    launch = { k, _ -> launched += k },
                    appInfo = { infos += it },
                    dismissNotice = {},
                    openPreview = {},
                    openWallpaperChooser = { wallpaperCalls++; wallpaperOk },
                    openShade = { shades++; true },
                ),
            )
        }
    }

    private fun gridHome() = RewindConfig(pages = listOf(gridPage, listPage), homePageId = "g")

    private fun swipeUpOnPage() = rule.onNodeWithTag("home-root").performTouchInput { swipeUp(startY = height * 0.7f, endY = height * 0.3f) }
    private fun longPressEmptyGrid() = rule.onNodeWithTag("page-grid").performTouchInput { longClick(Offset(width * 0.8f, height * 0.8f)) }

    // ---- drawer ----

    @Test fun swipeUpOpensTheDrawer() {
        show(gridHome())
        rule.onAllNodesWithTag("app-drawer").assertCountEquals(0)
        swipeUpOnPage()
        rule.waitForIdle()
        rule.onNodeWithTag("app-drawer").assertExists()
        rule.onNodeWithTag("drawer-search").assertIsNotFocused()
    }

    @Test fun theOpenDrawerHidesTheHomePageBehindIt() {
        // The drawer is see-through: only the wallpaper may show, never the home page's clock and labels.
        show(gridHome())
        rule.onNodeWithTag("page-grid").assertExists()
        swipeUpOnPage()
        rule.waitForIdle()
        rule.onNodeWithTag("app-drawer").assertExists()
        rule.onAllNodesWithTag("page-grid").assertCountEquals(0)
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onNodeWithTag("page-grid").assertExists()
    }

    @Test fun swipeDownOpensTheDrawerWithSearchFocused() {
        show(gridHome())
        rule.onNodeWithTag("home-root").performTouchInput { swipeDown(startY = height * 0.3f, endY = height * 0.7f) }
        rule.waitForIdle()
        rule.onNodeWithTag("app-drawer").assertExists()
        rule.onNodeWithTag("drawer-search").assertIsFocused()
    }

    @Test fun swipeUpAlsoWorksOnTheListPage() {
        show()
        swipeUpOnPage()
        rule.waitForIdle()
        rule.onNodeWithTag("app-drawer").assertExists()
    }

    @Test fun backClosesTheDrawer() {
        show(gridHome())
        swipeUpOnPage()
        rule.waitForIdle()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onAllNodesWithTag("app-drawer").assertCountEquals(0)
    }

    @Test fun launchingFromTheDrawerClosesIt() {
        show(gridHome())
        swipeUpOnPage()
        rule.waitForIdle()
        rule.onNodeWithTag("drawer-row-com.maps/Main/0").performClick()
        rule.waitForIdle()
        assertEquals(listOf(key("maps")), launched)
        rule.onAllNodesWithTag("app-drawer").assertCountEquals(0)
    }

    @Test fun reopeningTheDrawerResetsTheQuery() {
        show(gridHome())
        swipeUpOnPage()
        rule.waitForIdle()
        rule.onNodeWithTag("drawer-search").performTextInput("map")
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        swipeUpOnPage()
        rule.waitForIdle()
        rule.onNodeWithTag("drawer-row-com.phone/Main/0").assertExists()
    }

    @Test fun drawerStyleFollowsTheConfig() {
        show(gridHome().copy(drawerStyle = DrawerStyle.GRID))
        swipeUpOnPage()
        rule.waitForIdle()
        rule.onNodeWithTag("drawer-grid").assertExists()
    }

    // ---- drawer menu ----

    private fun openMenuFor(n: String) {
        rule.onNodeWithTag("drawer-row-com.$n/Main/0").performTouchInput { longClick() }
        rule.waitForIdle()
    }

    @Test fun drawerMenuAddsToFavouritesAndCloses() {
        show()
        swipeUpOnPage()
        rule.waitForIdle()
        openMenuFor("maps")
        rule.onNodeWithTag("drawer-menu-favourite").performClick()
        rule.waitForIdle()
        assertEquals(listOf(key("phone"), key("maps")), (ui.config.pages[0].content as ListContent).favourites)
        rule.onAllNodesWithTag("app-drawer").assertCountEquals(0)
    }

    @Test fun drawerMenuAddToThisPagePlacesAtFirstFreeCell() {
        show(gridHome())
        swipeUpOnPage()
        rule.waitForIdle()
        openMenuFor("maps")
        rule.onNodeWithTag("drawer-menu-page").performClick()
        rule.waitForIdle()
        val items = (ui.config.pages[0].content as GridContent).items
        assertEquals(2, items.size)
        assertEquals(Cell(2, 0), items.last().cell)
        rule.onAllNodesWithTag("app-drawer").assertCountEquals(0)
    }

    @Test fun drawerMenuAddToThisPageIsHiddenOnAListPage() {
        show()
        swipeUpOnPage()
        rule.waitForIdle()
        openMenuFor("maps")
        rule.onAllNodesWithTag("drawer-menu-page").assertCountEquals(0)
        rule.onNodeWithTag("drawer-menu-favourite").assertExists()
    }

    @Test fun drawerMenuAddToThisPageOnAFullGridSaysSo() {
        show(RewindConfig(pages = listOf(fullGrid), homePageId = "g"))
        swipeUpOnPage()
        rule.waitForIdle()
        openMenuFor("maps")
        rule.onNodeWithTag("drawer-menu-page").performClick()
        rule.waitForIdle()
        assertEquals(1, (ui.config.pages[0].content as GridContent).items.size)
        rule.onNodeWithText("This page is full").assertExists()
        rule.onAllNodesWithTag("app-drawer").assertCountEquals(0)
    }

    @Test fun drawerMenuAppInfoClosesTheDrawer() {
        show()
        swipeUpOnPage()
        rule.waitForIdle()
        openMenuFor("maps")
        rule.onNodeWithTag("drawer-menu-info").performClick()
        rule.waitForIdle()
        assertEquals(listOf(key("maps")), infos)
        rule.onAllNodesWithTag("app-drawer").assertCountEquals(0)
    }

    // ---- page edit sheet ----

    @Test fun longPressOnEmptyGridSpaceOpensTheEditSheet() {
        show(gridHome())
        longPressEmptyGrid()
        rule.waitForIdle()
        rule.onNodeWithTag("page-edit-sheet").assertExists()
        rule.onAllNodesWithTag("app-picker").assertCountEquals(0)
    }

    @Test fun addAppFromTheSheetOpensThatPagesPicker() {
        show(gridHome())
        longPressEmptyGrid()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-add-app").performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("page-edit-sheet").assertCountEquals(0)
        rule.onNodeWithTag("app-picker").assertExists()
    }

    @Test fun addFolderFromThePageMenuIsSaved() {
        show(gridHome())
        longPressEmptyGrid()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-add-folder").performClick()
        rule.onNodeWithTag("folder-name-save").performClick()
        listOf("maps", "mail").forEach { n ->
            rule.onNodeWithTag("picker-list").performScrollToNode(hasTestTag("picker-item-com.$n/Main/0"))
            rule.onNodeWithTag("picker-item-com.$n/Main/0").performClick()
        }
        rule.onNodeWithTag("picker-done").performClick()
        rule.waitForIdle()
        val folder = (ui.config.pages.first { it.id == "g" }.content as GridContent).items.filterIsInstance<FolderItem>().single()
        assertEquals("Folder", folder.title)
        assertEquals(listOf(key("maps"), key("mail")), folder.apps)
    }

    @Test fun longPressOnTheListHeaderOpensTheEditSheet() {
        show()
        rule.onNodeWithTag("header-time").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithTag("page-edit-sheet").assertExists()
        rule.onAllNodesWithTag("sheet-add-app").assertCountEquals(0)
    }

    @Test fun sheetActionsApplyThroughApplyAndClose() {
        show(gridHome())
        longPressEmptyGrid()
        rule.waitForIdle()
        rule.onNodeWithText("Change to List").performClick()
        rule.waitForIdle()
        assertTrue(ui.config.pages[0].content is ListContent)
        rule.onAllNodesWithTag("page-edit-sheet").assertCountEquals(0)
    }

    @Test fun wallpaperRowLaunchesTheChooser() {
        show(gridHome())
        longPressEmptyGrid()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-wallpaper").performClick()
        rule.waitForIdle()
        assertEquals(1, wallpaperCalls)
        rule.onAllNodesWithTag("page-edit-sheet").assertCountEquals(0)
    }

    @Test fun wallpaperFailureShowsASnackbar() {
        wallpaperOk = false
        show(gridHome())
        longPressEmptyGrid()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-wallpaper").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Couldn't open the wallpaper picker").assertExists()
    }

    // ---- settings ----

    @Test fun settingsOpenFromTheSheetAndBackCloses() {
        show(gridHome())
        longPressEmptyGrid()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-settings").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-screen").assertExists()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onAllNodesWithTag("settings-screen").assertCountEquals(0)
    }

    @Test fun settingsChangesGoThroughApply() {
        show(gridHome())
        longPressEmptyGrid()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-settings").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-section-drawer").performClick()
        rule.onNodeWithTag("settings-drawer-grid").performClick()
        rule.onNodeWithTag("settings-side-left").performScrollTo().performClick()
        rule.onNodeWithTag("settings-back").performClick()
        rule.onNodeWithTag("settings-section-home").performClick()
        rule.onNodeWithTag("settings-labels").performScrollTo().performClick()
        rule.onNodeWithTag("settings-limit-plus").performScrollTo().performClick()
        assertEquals(DrawerStyle.GRID, ui.config.drawerStyle)
        assertEquals(net.cybercoretech.rewind.model.Side.LEFT, ui.config.scrollerSide)
        assertEquals(false, ui.config.showGridLabels)
        assertEquals(13, ui.config.favouritesLimit)
    }

    // ---- settings reach the pages ----

    @Test fun listPageShowsIconsUnlessSwitchedOff() {
        show(RewindConfig(pages = listOf(listPage), homePageId = "l"))
        rule.onAllNodesWithTag("row-icon", useUnmergedTree = true).assertCountEquals(1)
    }

    @Test fun listIconsSwitchedOffHidesThem() {
        show(RewindConfig(pages = listOf(listPage), homePageId = "l", listIcons = false))
        rule.onAllNodesWithTag("row-icon", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun gridLabelsSettingHidesLabelsOnGridPages() {
        show(gridHome().copy(showGridLabels = false))
        rule.onAllNodesWithTag(key("phone").tileTag()).assertCountEquals(1)
        rule.onAllNodes(androidx.compose.ui.test.hasText("Phone")).assertCountEquals(0)
    }

    @Test fun leftScrollerSettingMirrorsTheListPageScroller() {
        show(RewindConfig(pages = listOf(listPage), homePageId = "l", scrollerSide = net.cybercoretech.rewind.model.Side.LEFT))
        val scroller = rule.onNodeWithTag("scroller").fetchSemanticsNode().boundsInRoot
        val root = rule.onNodeWithTag("home-root").fetchSemanticsNode().boundsInRoot
        assertTrue("scroller on the left edge: ${scroller.left}", scroller.left < root.width / 4f)
    }

    // ---- fix round 1: the drawer swipe must not fire through overlays drawn inside a page ----

    private fun openPicker() {
        longPressEmptyGrid()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-add-app").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("app-picker").assertExists()
    }

    private fun assertNoDrawer() {
        rule.waitForIdle()
        rule.onAllNodesWithTag("app-drawer").assertCountEquals(0)
    }

    @Test fun swipeOnPickerListDoesNotOpenDrawer() {
        show(gridHome())
        openPicker()
        rule.onNodeWithTag("app-picker").performTouchInput { swipeDown(startY = height * 0.3f, endY = height * 0.9f) }
        assertNoDrawer()
        rule.onNodeWithTag("app-picker").performTouchInput { swipeUp(startY = height * 0.9f, endY = height * 0.3f) }
        assertNoDrawer()
        rule.onNodeWithTag("app-picker").assertExists()
    }

    @Test fun swipeOnOpenFolderDoesNotOpenDrawer() {
        val folder = net.cybercoretech.rewind.model.FolderItem("f", Cell(0, 0), "Tools", listOf(key("phone"), key("maps")))
        show(RewindConfig(pages = listOf(Page("g", GridContent(items = listOf(folder)))), homePageId = "g"))
        rule.onNodeWithTag("folder-f").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("folder-sheet").assertExists()
        // A swipe on the scrim may also count as a tap that closes the folder; either way it must not open the drawer.
        rule.onNodeWithTag("folder-scrim").performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.5f) }
        assertNoDrawer()
        if (rule.onAllNodesWithTag("folder-sheet").fetchSemanticsNodes().isEmpty()) rule.onNodeWithTag("folder-f").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("folder-sheet").performTouchInput { swipeDown(startY = centerY - 10f, endY = centerY + 40f) }
        assertNoDrawer()
        if (rule.onAllNodesWithTag("folder-sheet").fetchSemanticsNodes().isEmpty()) rule.onNodeWithTag("folder-f").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("folder-sheet").performTouchInput { swipeUp(startY = centerY + 10f, endY = centerY - 40f) }
        assertNoDrawer()
    }

    @Test fun swipeOnGridItemMenuScrimDoesNotOpenDrawer() {
        show(gridHome())
        val actions = rule.onNodeWithTag(key("phone").tileTag()).fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsActions.CustomActions]
        rule.runOnUiThread { actions.first { it.label == "Edit" }.action() }
        rule.waitForIdle()
        rule.onNodeWithTag("item-menu").assertExists()
        rule.onNodeWithTag("item-menu-scrim").performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.2f) }
        assertNoDrawer()
    }

    @Test fun swipeOnPinnedSectionListDoesNotOpenDrawer() {
        val many = (1..12).map { AppEntry(key("a$it"), "Alpha %02d".format(it), ProfileKind.PERSONAL) }
        show(RewindConfig(pages = listOf(Page("l", ListContent(listOf(many[0].key)))), homePageId = "l"), many)
        // Scrub to "A" and lift: a section of more than 8 apps is pinned as a full list.
        rule.onNodeWithTag("scroller").performTouchInput { down(center); up() }
        rule.waitForIdle()
        rule.onNodeWithTag("full-list").assertExists()
        rule.onNodeWithTag("full-list").performTouchInput { swipeDown(startY = height * 0.2f, endY = height * 0.9f) }
        assertNoDrawer()
        rule.onNodeWithTag("full-scrim").performTouchInput { swipeUp(startY = height * 0.9f, endY = height * 0.2f) }
        assertNoDrawer()
    }

    @Test fun waveScrollerDragDoesNotOpenDrawer() {
        show()
        rule.onNodeWithTag("scroller").performTouchInput { swipeUp(startY = bottom - 1f, endY = top + 1f) }
        assertNoDrawer()
        rule.onNodeWithTag("scroller").performTouchInput { swipeDown(startY = top + 1f, endY = bottom - 1f) }
        assertNoDrawer()
    }

    @Test fun gridEditDragDoesNotOpenDrawer() {
        show(gridHome())
        // 5 x 6 grid on 360 x 800: a half-cell is 36 x 66, so the first icon centres on (36, 66).
        rule.onNodeWithTag("page-grid").performTouchInput { down(Offset(36f, 66f)) }
        rule.mainClock.advanceTimeBy(800)
        rule.onNodeWithTag("page-grid").performTouchInput { moveTo(Offset(36f, 200f)) }
        rule.onNodeWithTag("page-grid").performTouchInput { moveTo(Offset(36f, 500f)) }
        rule.onNodeWithTag("page-grid").performTouchInput { up() }
        assertNoDrawer()
        val moved = (ui.config.pages[0].content as GridContent).items.single().cell
        assertTrue("the item was dragged: $moved", moved.y > 0)
    }

    // ---- fix round 1: smaller items ----

    @Test fun homePressedClosesThePicker() {
        show(gridHome())
        openPicker()
        rule.runOnIdle { home.tryEmit(Unit) }
        rule.waitForIdle()
        rule.onAllNodesWithTag("app-picker").assertCountEquals(0)
    }

    @Test fun pickerDoesNotReopenWhenThePageComesBackAsAGrid() {
        show(gridHome())
        openPicker()
        val asList = ui.config.let { c -> c.copy(pages = c.pages.map { if (it.id == "g") it.copy(content = ListContent(emptyList())) else it }) }
        val asGrid = ui.config
        rule.runOnIdle { ui = ui.copy(config = asList) }
        rule.waitForIdle()
        rule.runOnIdle { ui = ui.copy(config = asGrid) }
        rule.waitForIdle()
        rule.onAllNodesWithTag("app-picker").assertCountEquals(0)
    }

    @Test fun backWithTheDrawerMenuOpenClosesOnlyTheMenu() {
        show()
        swipeUpOnPage()
        rule.waitForIdle()
        openMenuFor("maps")
        rule.onNodeWithTag("item-menu").assertExists()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onAllNodesWithTag("item-menu").assertCountEquals(0)
        rule.onNodeWithTag("app-drawer").assertExists()
    }

    // ---- onboarding ----

    private val platform = PlatformAccess(
        isHomeRoleHeld = { true }, isListenerEnabled = { true },
        requestHomeRole = { it() }, openListenerSettings = {},
    )

    @Test fun onboardingShowsUntilTheConfigIsOnboarded() {
        access = platform
        show(gridHome())
        rule.onNodeWithTag("onboarding-screen").assertExists()
        rule.onNodeWithTag("onboarding-action").performClick() // "Done": both permission steps are hidden
        rule.waitForIdle()
        rule.onAllNodesWithTag("onboarding-screen").assertCountEquals(0)
        assertTrue(ui.config.onboarded)
    }

    @Test fun anOnboardedConfigShowsNoOnboarding() {
        access = platform
        show(gridHome().copy(onboarded = true))
        rule.onAllNodesWithTag("onboarding-screen").assertCountEquals(0)
    }

    @Test fun drawerAndSheetCannotOpenOverOnboarding() {
        access = platform
        show(gridHome())
        swipeUpOnPage()
        rule.waitForIdle()
        rule.onAllNodesWithTag("app-drawer").assertCountEquals(0)
        longPressEmptyGrid()
        rule.waitForIdle()
        rule.onAllNodesWithTag("page-edit-sheet").assertCountEquals(0)
        rule.onNodeWithTag("onboarding-screen").assertExists()
    }

    @Test fun homePressDoesNotCloseOnboarding() {
        access = platform
        show(gridHome())
        home.tryEmit(Unit)
        rule.waitForIdle()
        rule.onNodeWithTag("onboarding-screen").assertExists()
    }

    // ---- fix wave ----

    @Test fun horizontalSwipeOnThePickerScrimDoesNotPageAway() {
        show(gridHome())
        longPressEmptyGrid()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-add-app").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("app-picker").assertExists()
        // y = 10 px is on the bare scrim above the sheet
        rule.onNodeWithTag("picker-scrim").performTouchInput { swipe(Offset(width * 0.9f, 10f), Offset(width * 0.1f, 10f), 300) }
        rule.waitForIdle()
        rule.onNodeWithTag("app-picker").assertExists()
        rule.onAllNodesWithTag("header-time").assertCountEquals(0) // still on the grid page, not the list
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onAllNodesWithTag("app-picker").assertCountEquals(0)
        swipeUpOnPage()
        rule.waitForIdle()
        rule.onNodeWithTag("app-drawer").assertExists()
    }

    @Test fun backOnTheBarePagesIsSwallowed() {
        show()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        var finishing = true
        rule.activityRule.scenario.onActivity { finishing = it.isFinishing }
        assertTrue("Back on the home screen must not finish it", !finishing)
    }

    @Test fun longPressOnAFavouriteOffersRemoveAndAppInfo() {
        show()
        rule.onNodeWithTag("row-com.phone/Main/0").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithTag("item-menu").assertExists()
        rule.onNodeWithTag("fav-menu-info").performClick()
        rule.waitForIdle()
        assertEquals(listOf(key("phone")), infos)
        assertTrue(launched.isEmpty())
        rule.onAllNodesWithTag("item-menu").assertCountEquals(0)
        rule.onNodeWithTag("row-com.phone/Main/0").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithTag("fav-menu-remove").performClick()
        rule.waitForIdle()
        assertEquals(emptyList<AppKey>(), (ui.config.pages[0].content as ListContent).favourites)
        rule.onAllNodesWithTag("item-menu").assertCountEquals(0)
    }

    private fun longPressListHeader() = rule.onNodeWithTag("header-time").performTouchInput { longClick() }

    @Test fun removingAPageCanBeUndone() {
        val before = RewindConfig(pages = listOf(listPage, gridPage), homePageId = "l")
        show(before)
        longPressListHeader()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-remove").performClick()
        rule.waitForIdle()
        assertEquals(1, ui.config.pages.size)
        rule.onNodeWithText("Page removed").assertExists()
        rule.onNodeWithText("Undo").performClick()
        rule.waitForIdle()
        assertEquals(before, ui.config)
    }

    @Test fun removeFromPagesCanBeUndone() {
        val before = RewindConfig(pages = listOf(listPage, gridPage), homePageId = "l")
        show(before)
        longPressListHeader()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-settings").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-section-home").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-pages").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("pages-row-g").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("pages-menu-remove").performClick()
        rule.waitForIdle()
        assertEquals(1, ui.config.pages.size)
        rule.onNodeWithText("Page removed").assertExists()
        rule.onNodeWithText("Undo").performClick()
        rule.waitForIdle()
        assertEquals(before, ui.config)
    }

    @Test fun removingTwoPagesFromPagesOnlyUndoesTheLast() {
        val third = Page("g2", GridContent(items = emptyList()))
        val before = RewindConfig(pages = listOf(listPage, gridPage, third), homePageId = "l")
        show(before)
        longPressListHeader()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-settings").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-section-home").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-pages").performScrollTo().performClick()
        rule.waitForIdle()
        for (id in listOf("g", "g2")) {
            rule.onNodeWithTag("pages-row-$id").performClick()
            rule.waitForIdle()
            rule.onNodeWithTag("pages-menu-remove").performClick()
            rule.waitForIdle()
        }
        assertEquals(listOf("l"), ui.config.pages.map { it.id })
        rule.onNodeWithText("Undo").performClick()
        rule.waitForIdle()
        // Only the second removal comes back, and no older Undo is left waiting.
        assertEquals(listOf("l", "g2"), ui.config.pages.map { it.id })
        rule.onNodeWithText("Page removed").assertDoesNotExist()
    }

    @Test fun changingAPageTypeCanBeUndone() {
        val before = RewindConfig(pages = listOf(listPage, gridPage), homePageId = "l")
        show(before)
        longPressListHeader()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-convert").performClick()
        rule.waitForIdle()
        assertTrue(ui.config.pages[0].content is GridContent)
        rule.onNodeWithText("Page changed").assertExists()
        rule.onNodeWithText("Undo").performClick()
        rule.waitForIdle()
        assertEquals(before, ui.config)
    }

    // ---- page reordering ----

    private fun threePages() = RewindConfig(
        pages = listOf(
            listPage,
            Page("g1", GridContent(items = listOf(AppItem("a", Cell(0, 0), key("maps"))))),
            Page("g2", GridContent(items = listOf(AppItem("b", Cell(0, 0), key("mail"))))),
        ),
        homePageId = "l",
    )

    // Mid-screen, clear of the list's edge scroller.
    private fun swipeToNextPage() = rule.onNodeWithTag("home-root").performTouchInput {
        swipe(Offset(width * 0.8f, height * 0.4f), Offset(width * 0.1f, height * 0.4f))
    }

    private fun selectedDot(i: Int) = rule.onNodeWithTag("page-dot-$i").assertIsSelected()

    @Test fun movePageRightKeepsItOnScreen() {
        show(threePages())
        swipeToNextPage()
        rule.waitForIdle()
        selectedDot(1)
        longPressEmptyGrid()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-move-right").performClick()
        rule.waitForIdle()
        assertEquals(listOf("l", "g2", "g1"), ui.config.pages.map { it.id })
        selectedDot(2)
        rule.onNodeWithTag(key("maps").tileTag()).assertIsDisplayed()
        rule.onAllNodesWithTag(key("mail").tileTag()).assertCountEquals(0)
    }

    @Test fun movePageLeftKeepsItOnScreen() {
        show(threePages())
        swipeToNextPage()
        rule.waitForIdle()
        longPressEmptyGrid()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-move-left").performClick()
        rule.waitForIdle()
        assertEquals(listOf("g1", "l", "g2"), ui.config.pages.map { it.id })
        selectedDot(0)
        rule.onNodeWithTag(key("maps").tileTag()).assertIsDisplayed()
    }

    @Test fun movingHomeKeepsHome() {
        show(threePages())
        longPressListHeader()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-move-right").performClick()
        rule.waitForIdle()
        assertEquals(listOf("g1", "l", "g2"), ui.config.pages.map { it.id })
        assertEquals("l", ui.config.homePageId)
        selectedDot(1)
    }

    @Test fun dockShowsOnlyItsSize() {
        show(RewindConfig(pages = listOf(listPage), homePageId = "l", dock = entries.map { it.key }, dockSize = 3))
        val inDock = entries.map { it.key }.count { k ->
            rule.onAllNodes(hasAnyAncestor(hasTestTag("dock")) and hasTestTag(k.tileTag())).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(3, inDock)
        rule.onAllNodes(hasAnyAncestor(hasTestTag("dock")) and hasTestTag(key("camera").tileTag())).assertCountEquals(0)
    }

    @Test fun drawerColumnsComeFromSettings() {
        val many = (1..4).map { AppEntry(key("app$it"), "App $it", ProfileKind.PERSONAL) }
        show(RewindConfig(pages = listOf(listPage), homePageId = "l", drawerStyle = DrawerStyle.GRID, drawerColumns = 3), list = many)
        swipeUpOnPage()
        rule.waitForIdle()
        fun bounds(i: Int) = rule.onNodeWithTag(key("app$i").tileTag()).fetchSemanticsNode().boundsInRoot
        assertEquals(bounds(1).top, bounds(3).top, 0.5f)
        assertTrue(bounds(4).top > bounds(1).top)
    }

    @Test fun folderLookReachesTheGrid() {
        val folder = FolderItem("f", Cell(0, 0), "Tools", listOf(key("phone"), key("maps"), key("mail")))
        val page = Page("g", GridContent(items = listOf(folder)))
        show(RewindConfig(pages = listOf(page, listPage), homePageId = "g", folders = net.cybercoretech.rewind.model.FolderLook(preview = net.cybercoretech.rewind.model.FolderPreview.FIRST)))
        rule.onAllNodesWithTag("folder-preview-icon", useUnmergedTree = true).assertCountEquals(1)
    }

    @Test fun folderOptionsOpenFromTheMenuAndSave() {
        val folder = FolderItem("f", Cell(0, 0), "Tools", listOf(key("phone"), key("maps")))
        show(RewindConfig(pages = listOf(Page("g", GridContent(items = listOf(folder))), listPage), homePageId = "g"))
        rule.onNodeWithTag("folder-f").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithTag("menu-folder-options").performClick()
        rule.onNodeWithTag("folder-options").assertExists()
        rule.onNodeWithTag("fo-hide-label").performScrollTo().performClick()
        rule.waitForIdle()
        val saved = (ui.config.pages.first { it.id == "g" }.content as GridContent).items.single() as FolderItem
        assertTrue(saved.options.hideLabel)
        rule.runOnIdle { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithTag("folder-options").assertDoesNotExist()
    }

    @Test fun iconChooserShowsPreviews() {
        show(RewindConfig(pages = listOf(gridPage, listPage), homePageId = "g", dock = listOf(key("maps"), key("mail"))))
        longPressEmptyGrid()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-settings").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-section-look").performScrollTo().performClick()
        rule.onNodeWithTag("settings-icons").performScrollTo().performClick()
        rule.waitForIdle()
        // Dock (Maps, Mail), then the home grid's Phone.
        rule.onAllNodes(
            androidx.compose.ui.test.hasTestTag("icon-preview") and androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.hasTestTag("icons-rewind-preview")),
            useUnmergedTree = true,
        ).assertCountEquals(3)
    }

    // ---- change icon ----

    @Test fun resetIconFromTheDrawerMenu() {
        val o = net.cybercoretech.rewind.model.IconOverride(key("maps"), "own")
        show(RewindConfig(pages = listOf(listPage, gridPage), homePageId = "l", iconOverrides = listOf(o)))
        swipeUpOnPage()
        rule.waitForIdle()
        openMenuFor("phone")
        rule.onAllNodesWithTag("drawer-menu-reset-icon").assertCountEquals(0)
        rule.onNodeWithTag("drawer-menu-icon").assertExists()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        openMenuFor("maps")
        rule.onNodeWithTag("drawer-menu-reset-icon").performClick()
        rule.waitForIdle()
        assertTrue(ui.config.iconOverrides.isEmpty())
    }

    @Test fun changeFolderIconSavesIt() {
        val folderPage = Page("g", GridContent(items = listOf(FolderItem("f", Cell(0, 0), "Tools", listOf(key("maps"), key("mail"))))))
        show(RewindConfig(pages = listOf(folderPage, listPage), homePageId = "g"))
        rule.onNodeWithTag("folder-f").performTouchInput { longClick(center) }
        rule.waitForIdle()
        rule.onNodeWithTag("menu-folder-change-icon").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("folder-icon-sheet").assertExists()
        rule.onNodeWithTag("fi-grid").performScrollToKey("games")
        rule.onNodeWithTag("fi-icon-games").performClick()
        rule.waitForIdle()
        val folder = (ui.config.pages[0].content as GridContent).items.single() as FolderItem
        assertEquals(net.cybercoretech.rewind.model.FolderIcon(net.cybercoretech.rewind.model.ICON_REWIND, "games"), folder.options.icon)
    }

    @Test fun changeIconClosesWhenTheAppGoes() {
        show()
        swipeUpOnPage()
        rule.waitForIdle()
        openMenuFor("maps")
        rule.onNodeWithTag("drawer-menu-icon").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("change-icon").assertExists()
        ui = state(ui.config, entries.filterNot { it.key == key("maps") })
        rule.waitForIdle()
        rule.onAllNodesWithTag("change-icon").assertCountEquals(0)
    }

    @Test fun settingsOpensBackup() {
        show(gridHome())
        longPressEmptyGrid()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-settings").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-section-backup").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("backup-screen").assertExists()
    }

    @Test fun homePressedClosesBackup() {
        settingsOpensBackup()
        home.tryEmit(Unit)
        rule.waitForIdle()
        rule.onAllNodesWithTag("backup-screen").assertCountEquals(0)
        rule.onAllNodesWithTag("settings-screen").assertCountEquals(0)
    }

    // ---- Settings sections (Advanced options folded in) ----

    @Test fun pageMenuHasNoAdvancedOptions() {
        show(gridHome())
        longPressEmptyGrid()
        rule.waitForIdle()
        rule.onAllNodesWithTag("sheet-advanced").assertCountEquals(0)
    }

    @Test fun layoutLockLivesInHomeScreenSettings() {
        show(gridHome())
        longPressEmptyGrid()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-settings").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-section-home").performClick()
        rule.onNodeWithTag("adv-lock").performScrollTo().performClick()
        rule.waitForIdle()
        assertTrue(ui.config.layoutLocked)
    }

    @Test fun pageMenuThemeOpensLookAndFeelUnderThePicker() {
        show(gridHome())
        longPressEmptyGrid()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-theme").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("theme-picker").assertExists()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onAllNodesWithTag("theme-picker").assertCountEquals(0)
        rule.onNodeWithTag("setting-theme").assertExists()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onNodeWithTag("settings-section-look").assertExists()
    }

    @Test fun settingsBannerFallsBackToDefaultAppsWhenThePromptIsRefused() {
        var opened = 0
        // The prompt answers at once without granting, as Android does after repeated refusals.
        access = PlatformAccess(
            isHomeRoleHeld = { false }, isListenerEnabled = { true },
            requestHomeRole = { it() }, openListenerSettings = {}, openDefaultApps = { opened++ },
        )
        show(gridHome().copy(onboarded = true))
        longPressEmptyGrid()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-settings").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-home-banner").performClick()
        rule.waitForIdle()
        assertEquals(1, opened)
    }

    @Test fun hiddenAppsFromAppDrawerSettingsReturnsThere() {
        show(gridHome())
        longPressEmptyGrid()
        rule.waitForIdle()
        rule.onNodeWithTag("sheet-settings").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-section-drawer").performClick()
        rule.onNodeWithTag("adv-hidden").performScrollTo().performClick()
        rule.waitForIdle()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onNodeWithTag("setting-hidden-apps").assertExists()
    }

    // ---- Layout lock ----

    private fun folderHome() = RewindConfig(
        pages = listOf(Page("g", GridContent(items = listOf(FolderItem("f", Cell(0, 0), "Tools", listOf(key("maps"), key("mail")))))), listPage),
        homePageId = "g",
    )

    @Test fun unlockFromAMenuUnlocks() {
        show(folderHome().copy(layoutLocked = true))
        rule.onNodeWithTag("folder-f").performTouchInput { longClick(center) }
        rule.waitForIdle()
        rule.onNodeWithTag("menu-unlock").performClick()
        rule.waitForIdle()
        assertFalse(ui.config.layoutLocked)
        rule.onNodeWithText("Layout unlocked").assertExists()
    }

    @Test fun lockedDropsEditOpsFromAnOpenSheet() {
        show(folderHome())
        rule.onNodeWithTag("folder-f").performTouchInput { longClick(center) }
        rule.waitForIdle()
        rule.onNodeWithTag("menu-rename").performClick()
        rule.waitForIdle()
        ui = ui.copy(config = ui.config.copy(layoutLocked = true))
        rule.waitForIdle()
        rule.onNodeWithTag("folder-name-field").performTextReplacement("Changed")
        rule.onNodeWithTag("folder-name-save").performClick()
        rule.waitForIdle()
        assertEquals("Tools", ((ui.config.pages[0].content as GridContent).items.single() as FolderItem).title)
    }

    @Test fun lockedFavouriteMenuIsAppInfoAndUnlock() {
        show(RewindConfig(pages = listOf(listPage), homePageId = "l", layoutLocked = true))
        rule.onNodeWithText("Phone").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onAllNodesWithTag("fav-menu-remove").assertCountEquals(0)
        rule.onNodeWithTag("fav-menu-info").assertExists()
        rule.onNodeWithTag("fav-menu-unlock").assertExists()
    }

    // ---- Infinite scroll and gestures ----

    @Test fun infiniteScrollSurvivesAPageRemoval() {
        val third = Page("x", ListContent(listOf(key("mail"))))
        show(RewindConfig(pages = listOf(listPage, gridPage, third), homePageId = "l", infiniteScroll = true))
        rule.onNodeWithTag("home-root").performTouchInput { swipeRight() }
        rule.waitForIdle()
        ui = state(ui.config.copy(pages = listOf(listPage, third)))
        rule.waitForIdle()
        rule.onNodeWithTag("home-root").assertExists()
    }

    private fun swipeUpHome() = rule.onNodeWithTag("home-root").performTouchInput { swipeUp(startY = height * 0.7f, endY = height * 0.3f) }
    private fun swipeDownHome() = rule.onNodeWithTag("home-root").performTouchInput { swipeDown(startY = height * 0.3f, endY = height * 0.7f) }

    @Test fun swipeUpSearchOpensSearch() {
        show(gridHome().copy(swipeUp = net.cybercoretech.rewind.model.GestureAction.SEARCH))
        swipeUpHome()
        rule.waitForIdle()
        rule.onNodeWithTag("app-drawer").assertExists()
        rule.onNodeWithTag("drawer-search").assertIsFocused()
    }

    @Test fun swipeDownDrawerOpensTheDrawerWithoutSearch() {
        show(gridHome().copy(swipeDown = net.cybercoretech.rewind.model.GestureAction.DRAWER))
        swipeDownHome()
        rule.waitForIdle()
        rule.onNodeWithTag("app-drawer").assertExists()
        rule.onNodeWithTag("drawer-search").assertIsNotFocused()
    }

    @Test fun swipeNothingOpensNothing() {
        show(gridHome().copy(swipeUp = net.cybercoretech.rewind.model.GestureAction.NOTHING, swipeDown = net.cybercoretech.rewind.model.GestureAction.NOTHING))
        swipeUpHome(); rule.waitForIdle()
        swipeDownHome(); rule.waitForIdle()
        rule.onAllNodesWithTag("app-drawer").assertCountEquals(0)
    }

    @Test fun swipeNotificationsCallsTheShade() {
        show(gridHome().copy(swipeDown = net.cybercoretech.rewind.model.GestureAction.NOTIFICATIONS))
        swipeDownHome()
        rule.waitForIdle()
        assertEquals(1, shades)
        rule.onAllNodesWithTag("app-drawer").assertCountEquals(0)
    }
}

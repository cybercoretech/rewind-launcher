package net.cybercoretech.rewind.home

import androidx.compose.ui.test.longClick
import net.cybercoretech.rewind.model.ModuleCategory
import net.cybercoretech.rewind.model.ModulesContent
import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.catalog.AppCategory
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.AppModuleRow
import net.cybercoretech.rewind.model.DrawerStyle
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.ModulesConfig
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.pages.HomeUiState
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.theme.BuiltInPacks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class HomeModulesTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private val spotify = AppEntry(AppKey("com.spotify", "Main", 0), "Spotify", ProfileKind.PERSONAL, AppCategory.AUDIO)
    private val maps = AppEntry(AppKey("com.maps", "Main", 0), "Maps", ProfileKind.PERSONAL, AppCategory.MAPS)
    private val apps = listOf(maps, spotify)

    private fun ui(config: RewindConfig) = HomeUiState(config, apps.associateBy { it.key }, apps, notice = null, pack = BuiltInPacks.PLAIN)

    private var state by mutableStateOf(
        ui(
            RewindConfig(
                pages = listOf(Page("l", ListContent(emptyList()))),
                homePageId = "l",
                onboarded = true,
                drawerStyle = DrawerStyle.MODULES,
            ),
        ),
    )
    private val config get() = state.config

    private fun show(modules: ModulesConfig = ModulesConfig()) {
        state = ui(state.config.copy(modules = modules))
        rule.setContent {
            HomeScreen(
                ui = state, previews = emptyMap(), icons = IconLoader.None,
                actions = HomeActions(
                    apply = { change -> state = ui(change(state.config)) },
                    launch = { _, _ -> }, appInfo = {}, dismissNotice = {}, openPreview = {},
                    openWallpaperChooser = { true },
                ),
            )
        }
    }

    private fun openDrawer() {
        rule.onNodeWithTag("home-root").performTouchInput { swipeUp(startY = height * 0.7f, endY = height * 0.3f) }
        rule.waitForIdle()
    }

    @Test fun modulesStyleShowsTheFirstRunQuestion() {
        show()
        openDrawer()
        rule.onNodeWithTag("modules-first-run").assertExists()
    }

    @Test fun sortChoiceIsSaved() {
        show()
        openDrawer()
        rule.onNodeWithTag("modules-first-sort").performClick()
        rule.waitForIdle()
        assertTrue(config.modules.setUp)
        val music = config.modules.categories.single { it.name == "Music" }
        assertEquals(listOf(spotify.key), music.rows.map { (it as AppModuleRow).key })
        rule.onNodeWithTag("modules-category-starter-audio").assertExists()
    }

    @Test fun addingACategoryIsSaved() {
        show(ModulesConfig(setUp = true))
        openDrawer()
        rule.onNodeWithTag("modules-options").performClick()
        rule.onNodeWithTag("modules-action-add-category").performClick()
        rule.onNodeWithTag("modules-name-field").performTextInput("AI")
        rule.onNodeWithTag("modules-name-save").performClick()
        rule.waitForIdle()
        assertEquals(listOf("AI"), config.modules.categories.map { it.name })
    }

    @Test fun searchStillWorksInModules() {
        show(ModulesConfig(setUp = true))
        openDrawer()
        rule.onNodeWithTag("drawer-search").performTextInput("spo")
        rule.waitForIdle()
        rule.onNodeWithTag("modules-row-other-com.spotify/Main/0").assertExists()
        rule.onAllNodesWithTag("modules-row-other-com.maps/Main/0").assertCountEquals(0)
    }

    @Test fun backClosesTheModulesDrawer() {
        show(ModulesConfig(setUp = true))
        openDrawer()
        rule.onNodeWithTag("app-drawer").assertExists()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onAllNodesWithTag("app-drawer").assertCountEquals(0)
    }

    @Test fun backClosesAnOpenModulesMenuBeforeTheDrawer() {
        show(ModulesConfig(setUp = true))
        openDrawer()
        rule.onNodeWithTag("modules-options").performClick()
        rule.onNodeWithTag("item-menu").assertExists()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onAllNodesWithTag("item-menu").assertCountEquals(0)
        rule.onNodeWithTag("app-drawer").assertExists()
    }

    private val ai = ModuleCategory("ai", "AI")
    private val music = ModuleCategory("music", "Music", rows = listOf(AppModuleRow("r1", spotify.key)))

    private fun showPage(modules: ModulesConfig = ModulesConfig(setUp = true, categories = listOf(ai, music))) {
        state = ui(state.config.copy(pages = listOf(Page("l", ListContent(emptyList())), Page("m", ModulesContent)), homePageId = "m"))
        show(modules)
    }

    @Test fun modulesPageIsDrawnOnHome() {
        showPage()
        rule.onNodeWithTag("modules-page").assertExists()
        rule.onNodeWithTag("modules-page-tab-music").assertExists()
    }

    @Test fun editOnThePageShowsInTheDrawer() {
        showPage()
        rule.onNodeWithTag("modules-page-add-apps").performClick()
        rule.onNodeWithTag("modules-pick-com.maps/Main/0").performClick()
        rule.onNodeWithTag("modules-pick-done").performClick()
        rule.waitForIdle()
        val row = config.modules.categories.single { it.id == "ai" }.rows.single() as AppModuleRow
        assertEquals(maps.key, row.key)
        openDrawer()
        rule.onNodeWithTag("modules-category-ai").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("modules-row-${row.id}").assertExists()
    }

    @Test fun swipeUpOnModulesPageOpensTheDrawer() {
        showPage()
        openDrawer()
        rule.onNodeWithTag("app-drawer").assertExists()
    }

    @Test fun selectingAModuleIsSaved() {
        showPage()
        rule.onNodeWithTag("modules-page-tab-music").performClick()
        rule.waitForIdle()
        assertEquals("music", config.modulesPageSelected)
        rule.onNodeWithTag("modules-page-app-r1").assertExists()
    }

    @Test fun changeIconOnThePageOpensTheSheet() {
        showPage()
        rule.onNodeWithTag("modules-page-tab-music").performClick()
        rule.onNodeWithTag("modules-page-app-r1").performTouchInput { longClick() }
        rule.onNodeWithTag("modules-page-action-change-icon").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("change-icon").assertExists()
    }
}

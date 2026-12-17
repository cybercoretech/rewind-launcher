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
import net.cybercoretech.rewind.model.ComfortSettings
import net.cybercoretech.rewind.model.HoldTime
import net.cybercoretech.rewind.model.Wobble
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.dp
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
/** Larger touch areas (scope A): Settings, sheets and menus grow to 56 dp; the home pages keep their size. */
class LargeTouchTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private fun key(n: String) = AppKey("com.$n", "Main", 0)
    private val entries = listOf("phone", "maps").map { AppEntry(key(it), it.replaceFirstChar(Char::uppercase), ProfileKind.PERSONAL) }
    private val folder = FolderItem("f", Cell(2, 0), "Tools", listOf(key("phone"), key("maps")))
    private val gridPage = Page("g", GridContent(items = listOf(AppItem("a", Cell(0, 0), key("phone")), folder)))
    private val listPage = Page("l", ListContent(listOf(key("phone"))))
    private var ui by mutableStateOf(HomeUiState(config(false), entries.associateBy { it.key }, entries, notice = null))

    private fun config(large: Boolean) = RewindConfig(
        pages = listOf(gridPage, listPage), homePageId = "g", onboarded = true, comfort = ComfortSettings(largeTouch = large),
    )

    private fun show(large: Boolean) {
        ui = ui.copy(config = config(large))
        rule.setContent {
            HomeScreen(
                ui = ui, previews = emptyMap(), homePressed = kotlinx.coroutines.flow.MutableSharedFlow(), access = null,
                icons = net.cybercoretech.rewind.pages.IconLoader.None,
                actions = HomeActions(
                    apply = { op -> ui = ui.copy(config = op(ui.config)) }, launch = { _, _ -> }, appInfo = {}, dismissNotice = {},
                    openPreview = {}, openWallpaperChooser = { true }, openShade = { true },
                ),
            )
        }
        rule.waitForIdle()
    }

    private fun pageMenu() {
        rule.onNodeWithTag("page-grid").performTouchInput { longClick(Offset(width * 0.8f, height * 0.8f)) }
        rule.waitForIdle()
    }

    @Test fun largeTouchGrowsSettingsRows() {
        show(large = true)
        pageMenu()
        rule.onNodeWithTag("sheet-settings").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-search").assertHeightIsAtLeast(56.dp)
        rule.onNodeWithTag("settings-section-home").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-dock-plus").performScrollTo().assertHeightIsAtLeast(56.dp)
    }

    @Test fun largeTouchGrowsThePageMenuAndAppMenu() {
        show(large = true)
        pageMenu()
        rule.onNodeWithTag("sheet-settings").performScrollTo().assertHeightIsAtLeast(56.dp)
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onNodeWithTag(key("phone").tileTag()).performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithTag("item-menu").assertExists()
        rule.onNodeWithTag("menu-app-info").assertHeightIsAtLeast(56.dp)
    }

    @Test fun largeTouchGrowsFolderOptionsAndPickers() {
        show(large = true)
        rule.onNodeWithTag("folder-f").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithTag("menu-folder-options").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("folder-options-close").assertHeightIsAtLeast(56.dp)
        rule.onNodeWithTag("folder-options-close").performClick()
        rule.waitForIdle()
        pageMenu()
        rule.onNodeWithTag("sheet-add-app").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("picker-${key("maps").tileTag()}").assertHeightIsAtLeast(56.dp)
        rule.onNodeWithTag("picker-done").assertHeightIsAtLeast(56.dp)
    }

    @Test fun largeTouchLeavesTheHomePagesAlone() {
        show(large = false)
        val tile = rule.onNodeWithTag(key("phone").tileTag()).getUnclippedBoundsInRoot()
        ui = ui.copy(config = config(true))
        rule.waitForIdle()
        rule.onNodeWithTag(key("phone").tileTag()).assertHeightIsEqualTo(tile.height)
        rule.onNodeWithTag("home-root").performTouchInput { swipeUp(startY = height * 0.7f, endY = height * 0.3f) }
        rule.waitForIdle()
        val row = rule.onNodeWithTag("drawer-row-com.maps/Main/0").getUnclippedBoundsInRoot()
        ui = ui.copy(config = config(false))
        rule.waitForIdle()
        rule.onNodeWithTag("drawer-row-com.maps/Main/0").assertHeightIsEqualTo(row.height)
    }

    @Test fun withoutLargeTouchSettingsRowsStayAt48() {
        show(large = false)
        pageMenu()
        rule.onNodeWithTag("sheet-settings").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-search").assertHeightIsEqualTo(48.dp)
    }
}

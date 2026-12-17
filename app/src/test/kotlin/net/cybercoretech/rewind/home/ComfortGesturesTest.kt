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
class ComfortGesturesTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private fun key(n: String) = AppKey("com.$n", "Main", 0)
    private val entries = listOf("phone", "maps").map { AppEntry(key(it), it.replaceFirstChar(Char::uppercase), ProfileKind.PERSONAL) }
    private val listPage = Page("l", ListContent(listOf(key("phone"))))
    private val gridPage = Page("g", GridContent(items = listOf(AppItem("a", Cell(0, 0), key("phone")))))
    private var ui by mutableStateOf(HomeUiState(RewindConfig(pages = listOf(gridPage, listPage), homePageId = "g"), entries.associateBy { it.key }, entries, notice = null))

    private fun show(config: RewindConfig) {
        ui = ui.copy(config = config)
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

    private fun config(home: String, comfort: ComfortSettings) =
        RewindConfig(pages = listOf(gridPage, listPage), homePageId = home, onboarded = true, comfort = comfort)

    /** Holds [tag] for [ms] milliseconds, then lifts. */
    private fun hold(tag: String, ms: Long) {
        rule.onNodeWithTag(tag).performTouchInput { down(center); advanceEventTime(ms); up() }
        rule.waitForIdle()
    }

    @Test fun longHoldTimeDelaysTheAppMenuOnAGridPage() {
        show(config("g", ComfortSettings(holdTime = HoldTime.LONG)))
        hold(key("phone").tileTag(), 600)
        rule.onAllNodesWithTag("item-menu").assertCountEquals(0)
        hold(key("phone").tileTag(), 900)
        rule.onNodeWithTag("item-menu").assertExists()
    }

    @Test fun longHoldTimeDelaysTheMenuOnAListFavourite() {
        show(config("l", ComfortSettings(holdTime = HoldTime.LONG)))
        hold("row-com.phone/Main/0", 600)
        rule.onAllNodesWithTag("item-menu").assertCountEquals(0)
        hold("row-com.phone/Main/0", 900)
        rule.onNodeWithTag("item-menu").assertExists()
    }

    @Test fun bigWobbleStillTurnsThePage() {
        show(config("g", ComfortSettings(wobble = Wobble.BIG)))
        rule.onNodeWithTag("page-grid").assertExists()
        rule.onNodeWithTag("home-root").performTouchInput { swipeLeft() }
        rule.waitForIdle()
        rule.onNodeWithTag("row-com.phone/Main/0").assertIsDisplayed()
    }
}

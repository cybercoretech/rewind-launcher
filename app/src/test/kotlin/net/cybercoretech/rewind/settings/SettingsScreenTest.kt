package net.cybercoretech.rewind.settings

import androidx.compose.ui.test.assertIsOn
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.performScrollTo
import net.cybercoretech.rewind.apps.icons.IconPack
import net.cybercoretech.rewind.model.DrawerStyle
import net.cybercoretech.rewind.model.IconChoice
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.Side
import net.cybercoretech.rewind.model.validationError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h900dp") // Robolectric's SDK ceiling; a tall screen so every row is on it
class SettingsScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val base = RewindConfig(pages = listOf(Page("l", ListContent(emptyList()))), homePageId = "l")
    private val ops = mutableListOf<(RewindConfig) -> RewindConfig>()
    private var closed = 0

    private var previewsOn = false
    private var previewSettingsOpened = 0

    private fun show(config: RewindConfig = base) = rule.setContent {
        SettingsScreen(
            config = config, onApply = { ops += it }, onClose = { closed++ },
            isListenerEnabled = { previewsOn }, onOpenListenerSettings = { previewSettingsOpened++ },
        )
    }

    @Test fun showsTheCurrentValues() {
        show(base.copy(drawerStyle = DrawerStyle.GRID, scrollerSide = Side.LEFT, showGridLabels = false, favouritesLimit = 9))
        rule.onNodeWithTag("settings-drawer-grid").assertIsSelected()
        rule.onNodeWithTag("settings-side-left").assertIsSelected()
        rule.onNodeWithTag("settings-labels").assertIsOff()
        rule.onNodeWithTag("settings-limit-value").assertTextEquals("9")
    }

    @Test fun iconsRowShowsRewindForMissingPack() {
        rule.setContent {
            SettingsScreen(
                config = base.copy(iconChoice = IconChoice.External("gone").encode()), onApply = {}, onClose = {},
                installedIconPacks = emptyList(),
            )
        }
        rule.onNodeWithTag("settings-icons-value", useUnmergedTree = true).assertTextEquals("Rewind")
    }

    @Test fun iconsRowShowsNoValueWhilePacksAreLoading() {
        show(base.copy(iconChoice = IconChoice.External("gone").encode()))
        rule.onNodeWithTag("settings-icons-value", useUnmergedTree = true).assertTextEquals("")
    }

    @Test fun iconsRowShowsInstalledPackLabel() {
        rule.setContent {
            SettingsScreen(
                config = base.copy(iconChoice = IconChoice.External("com.x.pack").encode()), onApply = {}, onClose = {},
                installedIconPacks = listOf(IconPack("com.x.pack", "X Pack")),
            )
        }
        rule.onNodeWithTag("settings-icons-value", useUnmergedTree = true).assertTextEquals("X Pack")
    }

    @Test fun reduceMotionAndPlainFontToggleConfig() {
        show()
        rule.onNodeWithTag("settings-reduce-motion").performClick()
        rule.onNodeWithTag("settings-plain-font").performClick()
        assertEquals(true, ops[0](base).reducedMotion)
        assertEquals(true, ops[1](base).plainFont)
    }

    @Test fun themeAndIconsRowsOpenTheirScreens() {
        var theme = 0
        var icons = 0
        rule.setContent { SettingsScreen(config = base, onApply = {}, onClose = {}, onOpenTheme = { theme++ }, onOpenIcons = { icons++ }) }
        rule.onNodeWithTag("settings-theme").performClick()
        rule.onNodeWithTag("settings-icons").performClick()
        assertEquals(1, theme)
        assertEquals(1, icons)
    }

    @Test fun drawerStyleChanges() {
        show()
        rule.onNodeWithTag("settings-drawer-grid").performClick()
        assertEquals(DrawerStyle.GRID, ops.single()(base).drawerStyle)
    }

    @Test fun drawerStyleOffersModules() {
        show()
        rule.onNodeWithTag("settings-drawer-modules").performScrollTo().assertTextContains("Modules").performClick()
        assertEquals(DrawerStyle.MODULES, ops.single()(base).drawerStyle)
    }

    @Test fun scrollerSideChanges() {
        show()
        rule.onNodeWithTag("settings-side-left").performClick()
        assertEquals(Side.LEFT, ops.single()(base).scrollerSide)
    }

    @Test fun gridLabelsToggle() {
        show()
        rule.onNodeWithTag("settings-labels").performClick()
        assertEquals(false, ops.single()(base).showGridLabels)
    }

    @Test fun limitStepsWithinTheValidatedRange() {
        show()
        rule.onNodeWithTag("settings-limit-plus").performScrollTo().performClick()
        assertEquals(13, ops.single()(base).favouritesLimit)
        rule.onNodeWithTag("settings-limit-minus").performScrollTo().performClick()
        assertEquals(11, ops.last()(base).favouritesLimit)
        assertNull(ops.last()(base).validationError())
    }

    @Test fun limitStopsAtTheEnds() {
        show(base.copy(favouritesLimit = 30))
        rule.onNodeWithTag("settings-limit-plus").assertIsNotEnabled()
        rule.onNodeWithTag("settings-limit-minus").assertIsEnabled()
    }

    @Test fun limitStopsAtOne() {
        show(base.copy(favouritesLimit = 1))
        rule.onNodeWithTag("settings-limit-minus").assertIsNotEnabled()
    }

    @Test fun closeButtonCloses() {
        show()
        rule.onNodeWithTag("settings-close").performClick()
        assertEquals(1, closed)
    }

    @Test fun notificationPreviewsRowShowsOffThenOnAfterResume() {
        show()
        rule.onNodeWithTag("settings-previews-state", useUnmergedTree = true).assertTextEquals("Off")
        previewsOn = true
        val scenario = rule.activityRule.scenario
        scenario.moveToState(Lifecycle.State.STARTED)
        scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
        rule.onNodeWithTag("settings-previews-state", useUnmergedTree = true).assertTextEquals("On")
    }

    @Test fun notificationPreviewsRowOpensListenerSettings() {
        show()
        rule.onNodeWithTag("settings-previews").performScrollTo().performClick()
        assertEquals(1, previewSettingsOpened)
    }

    // ---- Layout ----

    @Test fun layoutQuickPickResizesThroughApply() {
        show()
        rule.onNodeWithTag("settings-grid-4x4").performScrollTo().performClick()
        val out = ops.single()(base)
        assertEquals(4 to 4, out.gridColumns to out.gridRows)
    }

    @Test fun currentGridSizeIsSelectedAndShown() {
        show()
        rule.onNodeWithTag("settings-grid-5x6").performScrollTo().assertIsSelected()
        rule.onNodeWithTag("settings-grid-4x4").assertIsNotSelected()
        rule.onNodeWithTag("settings-grid-value").assertTextEquals("5 × 6")
    }

    @Test fun customSizeSaysCustom() {
        show(base.copy(gridColumns = 6, gridRows = 8))
        rule.onNodeWithTag("settings-grid-value").assertTextEquals("6 × 8 (Custom)")
        for (tag in listOf("4x4", "4x5", "5x5", "5x6", "6x6", "6x7")) rule.onNodeWithTag("settings-grid-$tag").assertIsNotSelected()
    }

    @Test fun gridSteppersStopAtTheirEnds() {
        val c = base.copy(gridColumns = 8, gridRows = 3)
        show(c)
        rule.onNodeWithTag("settings-grid-cols-plus").assertIsNotEnabled()
        rule.onNodeWithTag("settings-grid-rows-minus").assertIsNotEnabled()
        rule.onNodeWithTag("settings-grid-rows-plus").performScrollTo().performClick()
        assertEquals(4, ops.single()(c).gridRows)
    }

    @Test fun drawerAndDockSteppersApply() {
        show()
        rule.onNodeWithTag("settings-drawer-cols-minus").performScrollTo().performClick()
        assertEquals(4, ops.last()(base).drawerColumns)
        rule.onNodeWithTag("settings-dock-plus").performScrollTo().performClick()
        assertEquals(6, ops.last()(base).dockSize)
        rule.onNodeWithTag("settings-drawer-cols-value").assertTextEquals("5")
        rule.onNodeWithTag("settings-dock-value").assertTextEquals("5")
    }

    @Test fun foldersRowShowsSummaryAndOpens() {
        var opened = 0
        rule.setContent { SettingsScreen(config = base, onApply = { ops += it }, onClose = {}, onOpenFolders = { opened++ }) }
        rule.onNodeWithTag("settings-folders").performScrollTo()
        rule.onNodeWithTag("settings-folders-value", useUnmergedTree = true).assertTextEquals("Rounded · Theme · 12%")
        rule.onNodeWithTag("settings-folders").performScrollTo().performClick()
        assertEquals(1, opened)
    }

    @Test fun favouritesIconsSwitchTogglesListIcons() {
        show()
        rule.onNodeWithTag("settings-list-icons").performScrollTo().assertIsOn().performClick()
        assertEquals(false, ops.single()(base).listIcons)
    }
}

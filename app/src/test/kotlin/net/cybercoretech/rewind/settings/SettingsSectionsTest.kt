package net.cybercoretech.rewind.settings

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.DrawerStyle
import net.cybercoretech.rewind.model.GestureAction
import net.cybercoretech.rewind.model.IconScale
import net.cybercoretech.rewind.model.LabelScale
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

/** The four section screens Settings owns: Home screen, App drawer, Look & feel and Gestures (ported from the old Settings and Advanced options tests). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h900dp")
class SettingsSectionsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val base = RewindConfig(pages = listOf(Page("l", ListContent(emptyList()))), homePageId = "l")
    private var config by mutableStateOf(base)
    private val ops = mutableListOf<(RewindConfig) -> RewindConfig>()

    private fun show(section: SettingsSection, start: RewindConfig = base, access: SettingsAccess = SettingsAccess()) {
        config = start
        rule.setContent {
            SettingsHost(
                config = config, onApply = { op -> ops += op; config = op(config) }, onClose = {}, access = access,
                initial = SettingsRoute.Section(section),
            )
        }
    }

    // ---- App drawer ----

    @Test fun showsTheCurrentValues() {
        show(SettingsSection.DRAWER, base.copy(drawerStyle = DrawerStyle.GRID, scrollerSide = Side.LEFT))
        rule.onNodeWithTag("settings-drawer-grid").assertIsSelected()
        rule.onNodeWithTag("settings-side-left").performScrollTo().assertIsSelected()
    }

    @Test fun drawerStyleChanges() {
        show(SettingsSection.DRAWER)
        rule.onNodeWithTag("settings-drawer-grid").performClick()
        assertEquals(DrawerStyle.GRID, ops.single()(base).drawerStyle)
    }

    @Test fun drawerStyleOffersModules() {
        show(SettingsSection.DRAWER)
        rule.onNodeWithTag("settings-drawer-modules").performScrollTo().assertTextContains("Modules").performClick()
        assertEquals(DrawerStyle.MODULES, ops.single()(base).drawerStyle)
    }

    @Test fun scrollerSideChanges() {
        show(SettingsSection.DRAWER)
        rule.onNodeWithTag("settings-side-left").performScrollTo().performClick()
        assertEquals(Side.LEFT, ops.single()(base).scrollerSide)
    }

    @Test fun drawerColumnsStepperApplies() {
        show(SettingsSection.DRAWER)
        rule.onNodeWithTag("settings-drawer-cols-value").performScrollTo().assertTextEquals("5")
        rule.onNodeWithTag("settings-drawer-cols-minus").performScrollTo().performClick()
        assertEquals(4, ops.last()(base).drawerColumns)
    }

    @Test fun hiddenRowShowsTheCountAndOpens() {
        var opened = 0
        show(
            SettingsSection.DRAWER, base.copy(hiddenApps = listOf(AppKey("p", "A", 0), AppKey("q", "B", 0))),
            SettingsAccess(openHiddenApps = { opened++ }),
        )
        rule.onNodeWithTag("adv-hidden").performScrollTo().assertTextContains("Hidden apps (2)", substring = true).performClick()
        assertEquals(1, opened)
    }

    // ---- Home screen ----

    @Test fun homeShowsTheCurrentValues() {
        show(SettingsSection.HOME, base.copy(showGridLabels = false, favouritesLimit = 9))
        rule.onNodeWithTag("settings-labels").performScrollTo().assertIsOff()
        rule.onNodeWithTag("settings-limit-value").performScrollTo().assertTextEquals("9")
    }

    @Test fun gridLabelsToggle() {
        show(SettingsSection.HOME)
        rule.onNodeWithTag("settings-labels").performScrollTo().performClick()
        assertEquals(false, ops.single()(base).showGridLabels)
    }

    @Test fun limitStepsWithinTheValidatedRange() {
        show(SettingsSection.HOME)
        rule.onNodeWithTag("settings-limit-plus").performScrollTo().performClick()
        assertEquals(13, ops.single()(base).favouritesLimit)
        rule.onNodeWithTag("settings-limit-minus").performScrollTo().performClick()
        assertEquals(12, ops.last()(base.copy(favouritesLimit = 13)).favouritesLimit)
        assertNull(ops.last()(base).validationError())
    }

    @Test fun limitStopsAtTheEnds() {
        show(SettingsSection.HOME, base.copy(favouritesLimit = 30))
        rule.onNodeWithTag("settings-limit-plus").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithTag("settings-limit-minus").assertIsEnabled()
    }

    @Test fun limitStopsAtOne() {
        show(SettingsSection.HOME, base.copy(favouritesLimit = 1))
        rule.onNodeWithTag("settings-limit-minus").performScrollTo().assertIsNotEnabled()
    }

    @Test fun layoutQuickPickResizesThroughApply() {
        show(SettingsSection.HOME)
        rule.onNodeWithTag("settings-grid-4x4").performScrollTo().performClick()
        val out = ops.single()(base)
        assertEquals(4 to 4, out.gridColumns to out.gridRows)
    }

    @Test fun currentGridSizeIsSelectedAndShown() {
        show(SettingsSection.HOME)
        rule.onNodeWithTag("settings-grid-5x6").performScrollTo().assertIsSelected()
        rule.onNodeWithTag("settings-grid-4x4").assertIsNotSelected()
        rule.onNodeWithTag("settings-grid-value").assertTextEquals("5 × 6")
    }

    @Test fun customSizeSaysCustom() {
        show(SettingsSection.HOME, base.copy(gridColumns = 6, gridRows = 8))
        rule.onNodeWithTag("settings-grid-value").performScrollTo().assertTextEquals("6 × 8 (Custom)")
        for (tag in listOf("4x4", "4x5", "5x5", "5x6", "6x6", "6x7")) rule.onNodeWithTag("settings-grid-$tag").assertIsNotSelected()
    }

    @Test fun gridSteppersStopAtTheirEnds() {
        val c = base.copy(gridColumns = 8, gridRows = 3)
        show(SettingsSection.HOME, c)
        rule.onNodeWithTag("settings-grid-cols-plus").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithTag("settings-grid-rows-minus").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithTag("settings-grid-rows-plus").performScrollTo().performClick()
        assertEquals(4, ops.single()(c).gridRows)
    }

    @Test fun dockStepperApplies() {
        show(SettingsSection.HOME)
        rule.onNodeWithTag("settings-dock-value").performScrollTo().assertTextEquals("5")
        rule.onNodeWithTag("settings-dock-plus").performScrollTo().performClick()
        assertEquals(6, ops.last()(base).dockSize)
    }

    @Test fun favouritesIconsSwitchTogglesListIcons() {
        show(SettingsSection.HOME)
        rule.onNodeWithTag("settings-list-icons").performScrollTo().assertIsOn().performClick()
        assertEquals(false, ops.single()(base).listIcons)
    }

    @Test fun lockSwitchSavesIt() {
        show(SettingsSection.HOME)
        rule.onNodeWithTag("adv-lock").performScrollTo().performClick()
        assertEquals(true, config.layoutLocked)
    }

    @Test fun iconAndLabelChipsSaveTheScale() {
        show(SettingsSection.HOME)
        rule.onNodeWithTag("adv-icon-XL").performScrollTo().performClick()
        rule.onNodeWithTag("adv-label-L").performScrollTo().performClick()
        assertEquals(IconScale.XL, config.iconScale)
        assertEquals(LabelScale.L, config.labelScale)
    }

    @Test fun infiniteSwitchSavesIt() {
        show(SettingsSection.HOME)
        rule.onNodeWithTag("adv-infinite").performScrollTo().performClick()
        assertEquals(true, config.infiniteScroll)
    }

    // ---- Look & feel ----

    @Test fun reduceMotionAndPlainFontToggleConfig() {
        show(SettingsSection.COMFORT)
        rule.onNodeWithTag("settings-reduce-motion").performScrollTo().performClick()
        rule.onNodeWithTag("settings-plain-font").performScrollTo().performClick()
        assertEquals(true, ops[0](base).reducedMotion)
        assertEquals(true, ops[1](base).plainFont)
    }

    @Test fun wallpaperRowCallsOpenWallpaper() {
        var wallpaper = 0
        show(SettingsSection.LOOK, access = SettingsAccess(openWallpaper = { wallpaper++ }))
        rule.onNodeWithTag("settings-wallpaper").performScrollTo().performClick()
        assertEquals(1, wallpaper)
    }

    // ---- Gestures ----

    @Test fun swipeChipsSaveTheAction() {
        show(SettingsSection.GESTURES)
        rule.onNodeWithTag("adv-swipe-up-SEARCH").performScrollTo().performClick()
        rule.onNodeWithTag("adv-swipe-down-NOTIFICATIONS").performScrollTo().performClick()
        assertEquals(GestureAction.SEARCH, config.swipeUp)
        assertEquals(GestureAction.NOTIFICATIONS, config.swipeDown)
    }

    @Test fun noDrawerHintShowsWhenNeitherSwipeOpensIt() {
        show(SettingsSection.GESTURES, base.copy(swipeUp = GestureAction.NOTHING, swipeDown = GestureAction.NOTIFICATIONS))
        rule.onNodeWithText("Neither swipe opens the drawer", substring = true).performScrollTo()
    }

    // ---- Reset ----

    @Test fun resetAsksFirstThenAppliesTheSectionReset() {
        show(SettingsSection.GESTURES, base.copy(swipeUp = GestureAction.NOTHING))
        rule.onNodeWithTag("settings-reset").performScrollTo().performClick()
        assertEquals(0, ops.size)
        rule.onNodeWithTag("settings-reset-confirm").assertExists()
        rule.onNodeWithTag("settings-reset-no").performClick()
        rule.onAllNodesWithTag("settings-reset-confirm").assertCountEquals(0)
        assertEquals(0, ops.size)
        rule.onNodeWithTag("settings-reset").performScrollTo().performClick()
        rule.onNodeWithTag("settings-reset-yes").performClick()
        assertEquals(GestureAction.DRAWER, config.swipeUp)
    }

    @Test fun homeResetSaysWhenTheGridStays() {
        val big = base.copy(
            gridColumns = 8, gridRows = 10,
            pages = listOf(Page("g", net.cybercoretech.rewind.model.GridContent(8, 10, listOf(
                net.cybercoretech.rewind.model.AppItem("a", net.cybercoretech.rewind.model.Cell(14, 0), AppKey("p", "A", 0)),
            )))),
            homePageId = "g",
        )
        show(SettingsSection.HOME, big)
        rule.onNodeWithTag("settings-reset").performScrollTo().performClick()
        rule.onNodeWithText("Desktop grid stays 8×10 so nothing moves", substring = true).assertExists()
    }

    // ---- Live preview ----

    @Test fun previewFollowsTheGridAndDock() {
        show(SettingsSection.HOME, base.copy(gridColumns = 4, gridRows = 5, dockSize = 3))
        rule.onAllNodesWithTag("preview-cell", useUnmergedTree = true).assertCountEquals(20)
        rule.onAllNodesWithTag("preview-dock", useUnmergedTree = true).assertCountEquals(3)
    }

    @Test fun previewRedrawsWhenASettingChanges() {
        show(SettingsSection.HOME)
        rule.onAllNodesWithTag("preview-dock", useUnmergedTree = true).assertCountEquals(5)
        rule.onNodeWithTag("settings-dock-plus").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("preview-dock", useUnmergedTree = true).assertCountEquals(6)
    }

    @Test fun previewHidesLabelsWhenGridLabelsAreOff() {
        show(SettingsSection.HOME, base.copy(gridColumns = 4, gridRows = 4))
        rule.onAllNodesWithTag("preview-label", useUnmergedTree = true).assertCountEquals(16)
        config = config.copy(showGridLabels = false)
        rule.waitForIdle()
        rule.onAllNodesWithTag("preview-label", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun previewIsHiddenFromTalkBack() {
        show(SettingsSection.HOME)
        rule.onNodeWithTag("settings-home-preview", useUnmergedTree = true)
            .assert(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.HideFromAccessibility))
    }

    @Test fun previewShowsTheHomePageApps() {
        val k = AppKey("p", "A", 0)
        val grid = net.cybercoretech.rewind.model.GridContent(5, 6, listOf(net.cybercoretech.rewind.model.AppItem("a", net.cybercoretech.rewind.model.Cell(2, 0), k)))
        show(SettingsSection.HOME, base.copy(pages = listOf(Page("g", grid)), homePageId = "g"))
        rule.onAllNodesWithTag("preview-app", useUnmergedTree = true).assertCountEquals(1)
    }

    @Test fun lookAndFeelNoLongerHasMotionOrFont() {
        show(SettingsSection.LOOK)
        rule.onAllNodesWithTag("settings-reduce-motion").assertCountEquals(0)
        rule.onAllNodesWithTag("settings-plain-font").assertCountEquals(0)
    }
}

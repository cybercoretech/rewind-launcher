package net.cybercoretech.rewind.settings

import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performTextInput
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import net.cybercoretech.rewind.apps.icons.IconPack
import net.cybercoretech.rewind.model.IconChoice
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h900dp")
class SettingsHostTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val base = RewindConfig(pages = listOf(Page("l", ListContent(emptyList()))), homePageId = "l")
    private var closed = 0

    private fun show(config: RewindConfig = base, access: SettingsAccess = SettingsAccess(), initial: SettingsRoute = SettingsRoute.Home) =
        rule.setContent { SettingsHost(config = config, onApply = {}, onClose = { closed++ }, access = access, initial = initial) }

    private fun back() {
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun summary(section: String) = rule.onNodeWithTag("settings-section-$section-summary", useUnmergedTree = true)

    @Test fun listShowsTheTenSectionsInOrder() {
        show()
        val tops = SettingsSection.entries.map { s ->
            rule.onNodeWithTag("settings-section-${s.key}").performScrollTo().fetchSemanticsNode().boundsInRoot.top
        }
        assertEquals(10, tops.size)
        assertEquals(tops.sorted(), tops)
    }

    @Test fun sectionRowsShowLiveSummaries() {
        show(base.copy(dockSize = 4))
        summary("home").assertTextEquals("Grid 5×6 · 4 dock apps · Lock off · 1 page")
        summary("drawer").assertTextEquals("List · 5 columns · Scroller right")
        summary("gestures").assertTextEquals("Up: drawer · Down: search")
        summary("folders").assertTextEquals("Rounded · Theme · 12%")
    }

    @Test fun backPopsOneLevelThenCloses() {
        show()
        rule.onNodeWithTag("settings-section-home").performClick()
        rule.onNodeWithTag("settings-page-home").assertExists()
        back()
        rule.onAllNodesWithTag("settings-page-home").assertCountEquals(0)
        rule.onNodeWithTag("settings-section-home").assertExists()
        assertEquals(0, closed)
        back()
        assertEquals(1, closed)
    }

    @Test fun backChevronPopsToo() {
        show()
        rule.onNodeWithTag("settings-section-gestures").performScrollTo().performClick()
        rule.onNodeWithTag("settings-back").performClick()
        rule.onNodeWithTag("settings-section-gestures").assertExists()
        assertEquals(0, closed)
    }

    @Test fun closeClosesFromAnyDepth() {
        show()
        rule.onNodeWithTag("settings-section-drawer").performClick()
        rule.onNodeWithTag("settings-close").performClick()
        assertEquals(1, closed)
    }

    @Test fun closeButtonCloses() {
        show()
        rule.onNodeWithTag("settings-close").performClick()
        assertEquals(1, closed)
    }

    @Test fun bannerShowsOnlyWithoutTheHomeRole() {
        var requested = 0
        show(access = SettingsAccess(isHomeRoleHeld = { false }, requestHomeRole = { requested++ }))
        rule.onNodeWithTag("settings-home-banner").performClick()
        assertEquals(1, requested)
    }

    @Test fun noBannerWithTheHomeRole() {
        show(access = SettingsAccess(isHomeRoleHeld = { true }))
        rule.onAllNodesWithTag("settings-home-banner").assertCountEquals(0)
    }

    @Test fun bannerAndRowFollowTheRoleOnResume() {
        var held = false
        show(access = SettingsAccess(isHomeRoleHeld = { held }))
        rule.onNodeWithTag("settings-home-banner").assertExists()
        summary("default-home").assertTextEquals("Not set")
        held = true
        val scenario = rule.activityRule.scenario
        scenario.moveToState(Lifecycle.State.STARTED)
        scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
        rule.onAllNodesWithTag("settings-home-banner").assertCountEquals(0)
        summary("default-home").assertTextEquals("Rewind ✓")
    }

    @Test fun defaultHomeRowRequestsTheRoleOrOpensDefaultApps() {
        var requested = 0
        var defaults = 0
        var held = false
        show(access = SettingsAccess(isHomeRoleHeld = { held }, requestHomeRole = { requested++ }, openDefaultApps = { defaults++ }))
        rule.onNodeWithTag("settings-section-default-home").performScrollTo().performClick()
        assertEquals(1 to 0, requested to defaults)
        held = true
        rule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
        rule.onNodeWithTag("settings-section-default-home").performScrollTo().performClick()
        assertEquals(1 to 1, requested to defaults)
    }

    @Test fun iconsRowShowsRewindForMissingPack() {
        show(base.copy(iconChoice = IconChoice.External("gone").encode()), SettingsAccess(installedIconPacks = emptyList()), SettingsRoute.Section(SettingsSection.LOOK))
        rule.onNodeWithTag("settings-icons-value", useUnmergedTree = true).assertTextEquals("Rewind")
    }

    @Test fun iconsRowShowsNoValueWhilePacksAreLoading() {
        show(base.copy(iconChoice = IconChoice.External("gone").encode()), SettingsAccess(installedIconPacks = null), SettingsRoute.Section(SettingsSection.LOOK))
        rule.onNodeWithTag("settings-icons-value", useUnmergedTree = true).assertTextEquals("")
    }

    @Test fun iconsRowShowsInstalledPackLabel() {
        show(
            base.copy(iconChoice = IconChoice.External("com.x.pack").encode()),
            SettingsAccess(installedIconPacks = listOf(IconPack("com.x.pack", "X Pack"))), SettingsRoute.Section(SettingsSection.LOOK),
        )
        rule.onNodeWithTag("settings-icons-value", useUnmergedTree = true).assertTextEquals("X Pack")
        summary("look").assertDoesNotExist()
    }

    @Test fun lookSummaryNamesThePackAndIcons() {
        show(access = SettingsAccess(installedIconPacks = emptyList()))
        summary("look").assertTextContains("Rewind icons", substring = true)
    }

    @Test fun themeAndIconsRowsOpenTheirScreens() {
        var theme = 0
        var icons = 0
        show(access = SettingsAccess(openTheme = { theme++ }, openIcons = { icons++ }), initial = SettingsRoute.Section(SettingsSection.LOOK))
        rule.onNodeWithTag("settings-theme").performClick()
        rule.onNodeWithTag("settings-icons").performClick()
        assertEquals(1, theme)
        assertEquals(1, icons)
    }

    @Test fun foldersRowShowsSummaryAndOpens() {
        val opened = mutableListOf<String?>()
        show(access = SettingsAccess(openFolders = { opened += it }))
        rule.onNodeWithTag("settings-section-folders").performScrollTo().performClick()
        assertEquals(listOf<String?>(null), opened)
    }

    @Test fun badgesBackupAndAboutRowsOpenTheirScreens() {
        val calls = mutableListOf<String>()
        show(access = SettingsAccess(openBadges = { calls += "badges" }, openBackup = { calls += "backup" }, openAbout = { calls += "about" }, version = "0.3.0"))
        summary("about").assertTextEquals("Rewind 0.3.0")
        for (s in listOf("badges", "backup", "about")) rule.onNodeWithTag("settings-section-$s").performScrollTo().performClick()
        assertEquals(listOf("badges", "backup", "about"), calls)
        assertTrue(rule.onAllNodesWithTag("settings-page-home").fetchSemanticsNodes().isEmpty())
    }

    // ---- Search ----

    private fun type(q: String) {
        rule.onNodeWithTag("settings-search").performClick()
        rule.onNodeWithTag("settings-search-field").performTextInput(q)
        rule.waitForIdle()
    }

    @Test fun searchGridOpensHomeScreenAtDesktopGrid() {
        show()
        type("grid")
        rule.onNodeWithTag("settings-hit-grid").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-page-home").assertExists()
        rule.onNodeWithTag("setting-grid").assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Highlighted"))
    }

    @Test fun searchFindsARowFarDownAndScrollsToIt() {
        show()
        type("layout lock")
        rule.onNodeWithTag("settings-hit-layout-lock").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("setting-layout-lock").assertIsDisplayed()
    }

    @Test fun searchIgnoresCaseAndAccents() {
        show()
        type("GRÏD")
        rule.onNodeWithTag("settings-hit-grid").assertExists()
    }

    @Test fun searchNoMatchSaysSo() {
        show()
        type("zzz")
        rule.onNodeWithTag("settings-search-empty").assertExists()
    }

    @Test fun emptySearchShowsNothing() {
        show()
        rule.onNodeWithTag("settings-search").performClick()
        rule.onAllNodesWithTag("settings-search-empty").assertCountEquals(0)
        rule.onAllNodes(hasTestTagPrefix("settings-hit-")).assertCountEquals(0)
    }

    @Test fun searchFolderShapeOpensFolders() {
        val opened = mutableListOf<String?>()
        show(access = SettingsAccess(openFolders = { opened += it }))
        type("shape")
        rule.onNodeWithTag("settings-hit-folder-shape").performClick()
        assertEquals(listOf<String?>("folder-shape"), opened)
    }

    @Test fun searchHitShowsTheCurrentValue() {
        show(base.copy(dockSize = 4))
        type("dock")
        rule.onNodeWithTag("settings-hit-dock").assertTextContains("4", substring = true)
    }

    @Test fun backClosesSearchBeforeSettings() {
        show()
        type("grid")
        back()
        rule.onAllNodesWithTag("settings-search-field").assertCountEquals(0)
        rule.onNodeWithTag("settings-section-home").assertExists()
        assertEquals(0, closed)
    }

    private fun hasTestTagPrefix(prefix: String) =
        SemanticsMatcher("tag starts with $prefix") { it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true }

    // ---- Comfort ----

    @Test fun comfortSitsAfterGesturesWithItsSummary() {
        show()
        val top = { tag: String -> rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.top }
        rule.onNodeWithTag("settings-section-comfort").performScrollTo()
        assertTrue(top("settings-section-comfort") > top("settings-section-gestures"))
        rule.onNodeWithTag("settings-section-comfort-summary", useUnmergedTree = true).assertTextEquals("Hold: normal · Wobble: normal · Big touch off")
    }

    @Test fun searchReduceMotionOpensComfort() {
        show()
        type("reduce motion")
        rule.onNodeWithTag("settings-hit-reduce-motion").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-page-comfort").assertExists()
        rule.onNodeWithTag("setting-reduce-motion").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Highlighted"))
    }
}

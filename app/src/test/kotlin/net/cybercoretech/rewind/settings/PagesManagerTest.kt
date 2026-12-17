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
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.ModulesContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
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

    private fun show(start: RewindConfig = base, initial: SettingsRoute = SettingsRoute.Pages) {
        config = start
        rule.setContent {
            SettingsHost(config = config, onApply = { op -> config = op(config) }, onClose = {}, access = SettingsAccess(), initial = initial)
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
}

package net.cybercoretech.rewind.settings

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import net.cybercoretech.rewind.model.BADGE_COLORS
import net.cybercoretech.rewind.model.BadgeContent
import net.cybercoretech.rewind.model.BadgeLook
import net.cybercoretech.rewind.model.BadgeSettings
import net.cybercoretech.rewind.model.BadgeShape
import net.cybercoretech.rewind.model.BadgeSize
import net.cybercoretech.rewind.model.BadgeType
import net.cybercoretech.rewind.model.Corner
import net.cybercoretech.rewind.model.RetroLook
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.pages.IconLoader
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class BadgeSettingsScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var settings by mutableStateOf(BadgeSettings())

    private fun show(initial: BadgeSettings = BadgeSettings()) {
        settings = initial
        rule.setContent {
            BadgeSettingsScreen(settings = settings, onApply = { settings = it(settings) }, onClose = {}, icons = IconLoader.None)
        }
    }

    private fun click(tag: String) {
        rule.onNodeWithTag(tag).performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun tagged(prefix: String) =
        rule.onAllNodes(SemanticsMatcher("tag starts with $prefix") { it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true })

    private fun none(prefix: String) = tagged(prefix).assertCountEquals(0)

    @Test fun everyChoiceIsSaved() {
        show()
        click("badges-content-dot"); assertEquals(BadgeContent.DOT, settings.content)
        click("badges-content-number"); assertEquals(BadgeContent.NUMBER, settings.content)
        click("badges-look-heat"); assertEquals(BadgeLook.HEAT, settings.look)
        click("badges-look-custom"); assertEquals(BadgeLook.CUSTOM, settings.look)
        click("badges-color-39ff6a"); assertEquals("#39ff6a", settings.customColor)
        click("badges-shape-hexagon"); assertEquals(BadgeShape.HEXAGON, settings.customShape)
        click("badges-look-retro"); assertEquals(BadgeLook.RETRO, settings.look)
        click("badges-retro-pixel"); assertEquals(RetroLook.PIXEL, settings.retro)
        click("badges-type-ribbon"); assertEquals(BadgeType.RIBBON, settings.type)
        click("badges-size-large"); assertEquals(BadgeSize.LARGE, settings.size)
        click("badges-corner-bottom-left"); assertEquals(Corner.BOTTOM_LEFT, settings.corner)
        click("badges-type-underbar"); assertEquals(BadgeType.UNDERBAR, settings.type)
        click("badges-look-pack"); assertEquals(BadgeLook.PACK, settings.look)
        rule.onNodeWithTag("badges-look-pack").assertIsSelected()
        click("badges-enabled"); assertEquals(false, settings.enabled)
    }

    @Test fun customRowsShowOnlyForCustom() {
        show()
        none("badges-color-"); none("badges-shape-")
        click("badges-look-custom")
        tagged("badges-color-").assertCountEquals(BADGE_COLORS.size)
        tagged("badges-shape-").assertCountEquals(4)
    }

    @Test fun retroRowsShowOnlyForRetro() {
        show()
        none("badges-retro-")
        click("badges-look-retro")
        tagged("badges-retro-").assertCountEquals(3)
    }

    @Test fun cornerRowsShowOnlyForBubbleAndRibbon() {
        show(BadgeSettings(type = BadgeType.RING))
        none("badges-corner-")
        click("badges-type-ribbon")
        tagged("badges-corner-").assertCountEquals(4)
        click("badges-type-underbar")
        none("badges-corner-")
    }

    @Test fun turningBadgesOffHidesTheOptions() {
        show(BadgeSettings(enabled = false))
        rule.onNodeWithTag("badges-enabled").assertExists()
        rule.onNodeWithTag("badges-preview").assertExists()
        none("badges-content-"); none("badges-look-"); none("badges-type-"); none("badges-size-")
    }

    @Test fun thePreviewShowsThreeCounts() {
        show()
        rule.onAllNodesWithTag("badge", useUnmergedTree = true).assertCountEquals(3)
    }

    @Test fun theSettingsRowOpensBadgesAndSummarises() {
        var opened = 0
        val config = RewindConfig(pages = listOf(Page("l", ListContent(emptyList()))), homePageId = "l")
        var current by mutableStateOf(config)
        rule.setContent {
            SettingsHost(config = current, onApply = { current = it(current) }, onClose = {}, access = SettingsAccess(openBadges = { opened++ }))
        }
        val value = rule.onNodeWithTag("settings-section-badges-summary", useUnmergedTree = true)
        value.performScrollTo().assertTextEquals("Grows with count · Theme pack")
        rule.onNodeWithTag("settings-section-badges").performClick()
        assertEquals(1, opened)
        current = config.copy(badges = BadgeSettings(enabled = false))
        rule.waitForIdle()
        value.assertTextEquals("Off")
    }

    // ---- Notification previews and reset (moved here from the old Settings page) ----

    private var previewsOn = false
    private var previewSettingsOpened = 0

    private fun showWithPreviews(initial: BadgeSettings = BadgeSettings()) {
        settings = initial
        rule.setContent {
            BadgeSettingsScreen(
                settings = settings, onApply = { settings = it(settings) }, onClose = {}, icons = IconLoader.None,
                isListenerEnabled = { previewsOn }, onOpenListenerSettings = { previewSettingsOpened++ },
            )
        }
    }

    @Test fun notificationPreviewsRowShowsOffThenOnAfterResume() {
        showWithPreviews()
        rule.onNodeWithTag("settings-previews-state", useUnmergedTree = true).performScrollTo().assertTextEquals("Off")
        previewsOn = true
        val scenario = rule.activityRule.scenario
        scenario.moveToState(Lifecycle.State.STARTED)
        scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
        rule.onNodeWithTag("settings-previews-state", useUnmergedTree = true).assertTextEquals("On")
    }

    @Test fun notificationPreviewsRowOpensListenerSettings() {
        showWithPreviews()
        rule.onNodeWithTag("settings-previews").performScrollTo().performClick()
        assertEquals(1, previewSettingsOpened)
    }

    @Test fun previewsRowShowsEvenWithBadgesOff() {
        showWithPreviews(BadgeSettings(enabled = false))
        rule.onNodeWithTag("settings-previews").performScrollTo()
    }

    @Test fun resetAsksThenRestoresTheDefaults() {
        show(BadgeSettings(enabled = false))
        click("settings-reset")
        assertEquals(false, settings.enabled)
        rule.onNodeWithTag("settings-reset-yes").performClick()
        rule.waitForIdle()
        assertEquals(BadgeSettings(), settings)
    }
}

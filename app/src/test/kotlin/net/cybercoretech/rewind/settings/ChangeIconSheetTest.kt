package net.cybercoretech.rewind.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import net.cybercoretech.rewind.apps.icons.IconPack
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.ICON_OWN
import net.cybercoretech.rewind.model.ICON_REWIND
import net.cybercoretech.rewind.model.IconOverride
import net.cybercoretech.rewind.pages.IconLoader
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class ChangeIconSheetTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val key = AppKey("com.brave.browser", "Main", 0)
    private val app = AppEntry(key, "Brave", ProfileKind.PERSONAL)
    private val picks = mutableListOf<IconOverride>()
    private var resets = 0

    private fun show(current: IconOverride? = null, names: List<String> = listOf("brave_browser", "camera", "chrome"), suggestion: String? = null) =
        rule.setContent {
            ChangeIconSheet(
                app = app, current = current, packs = listOf(IconPack("com.pack", "Pack")),
                iconNames = { names }, suggested = { suggestion }, icons = IconLoader.None,
                onPick = { picks += it }, onReset = { resets++ }, onClose = {},
            )
        }

    @Test fun ownIconPicks() {
        show()
        rule.onNodeWithTag("ci-source-own").performClick()
        assertEquals(listOf(IconOverride(key, ICON_OWN)), picks)
    }

    @Test fun rewindGlyphPicks() {
        show()
        rule.onNodeWithTag("ci-source-rewind").performClick()
        rule.onNodeWithTag("ci-grid").performScrollToKey("camera") // under its group heading, below the fold
        rule.onNodeWithTag("ci-icon-camera").performClick()
        assertEquals(listOf(IconOverride(key, ICON_REWIND, "camera")), picks)
    }

    @Test fun packShowsSuggestedFirst() {
        show(suggestion = "brave_browser")
        rule.onNodeWithTag("ci-source-com.pack").performClick()
        rule.waitUntil(5_000) { rule.onAllNodes(hasTestTag("ci-icon-brave_browser")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("ci-suggested").assertExists()
        rule.onAllNodesWithTag("ci-icon-brave_browser").assertCountEquals(1)
        rule.onNodeWithTag("ci-icon-brave_browser").performClick()
        assertEquals(listOf(IconOverride(key, "com.pack", "brave_browser")), picks)
    }

    @Test fun searchFiltersByName() {
        show()
        rule.onNodeWithTag("ci-source-com.pack").performClick()
        rule.waitUntil(5_000) { rule.onAllNodes(hasTestTag("ci-icon-brave_browser")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("ci-search").performTextInput("brave b")
        rule.waitForIdle()
        rule.onAllNodes(hasTestTag("ci-icon-brave_browser")).assertCountEquals(1)
        rule.onAllNodes(hasTestTag("ci-icon-camera")).assertCountEquals(0)
        rule.onAllNodes(hasTestTag("ci-icon-chrome")).assertCountEquals(0)
        rule.onNodeWithTag("ci-search").performTextInput("zzz")
        rule.waitForIdle()
        rule.onNodeWithText("No icons match").assertExists()
    }

    @Test fun resetOnlyWithACustomIcon() {
        show()
        rule.onAllNodesWithTag("ci-reset").assertCountEquals(0)
    }

    @Test fun resetWithACustomIcon() {
        show(current = IconOverride(key, ICON_REWIND, "phone"))
        rule.onNodeWithTag("ci-reset").performClick()
        assertEquals(1, resets)
    }

    @Test fun retroSourcePicks() {
        show()
        rule.onNodeWithTag("ci-source-retro80").performClick()
        rule.onNodeWithTag("ci-icon-phone").performClick()
        assertEquals(listOf(IconOverride(key, "retro80", "phone")), picks)
    }

    private val anyGroupHeading = androidx.compose.ui.test.SemanticsMatcher("ci-group-*") { node ->
        node.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { null }?.startsWith("ci-group-") == true
    }

    @Test fun glyphsShowUnderGroupHeadings() {
        show()
        rule.onNodeWithTag("ci-source-rewind").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("ci-group-people").assertExists()
        rule.onNodeWithTag("ci-icon-phone").assertExists()
        if (net.cybercoretech.rewind.model.REWIND_GLYPH_GROUPS.first { it.id == "ai" }.glyphs.isEmpty()) {
            rule.onAllNodesWithTag("ci-group-ai").assertCountEquals(0)
        }
    }

    @Test fun searchHidesGroupHeadings() {
        show()
        rule.onNodeWithTag("ci-source-rewind").performClick()
        rule.onNodeWithTag("ci-search").performTextInput("ca")
        rule.waitForIdle()
        rule.onAllNodes(anyGroupHeading).assertCountEquals(0)
        rule.onNodeWithTag("ci-icon-camera").assertExists()
        rule.onNodeWithTag("ci-icon-calendar").assertExists()
    }

    @Test fun packSourceHasNoHeadings() {
        show()
        rule.onNodeWithTag("ci-source-com.pack").performClick()
        rule.waitUntil(5_000) { rule.onAllNodes(hasTestTag("ci-icon-camera")).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodes(anyGroupHeading).assertCountEquals(0)
    }
}

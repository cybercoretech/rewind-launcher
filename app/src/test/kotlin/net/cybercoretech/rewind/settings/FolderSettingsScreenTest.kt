package net.cybercoretech.rewind.settings

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.BADGE_COLORS
import net.cybercoretech.rewind.model.FolderColor
import net.cybercoretech.rewind.model.FolderEffect
import net.cybercoretech.rewind.model.FolderLook
import net.cybercoretech.rewind.model.FolderOpen
import net.cybercoretech.rewind.model.FolderPreview
import net.cybercoretech.rewind.model.FolderShape
import net.cybercoretech.rewind.pages.IconLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class FolderSettingsScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var look by mutableStateOf(FolderLook())
    private val apps = (1..5).map { AppEntry(AppKey("com.app$it", "Main", 0), "App $it", ProfileKind.PERSONAL) }

    private fun show(initial: FolderLook = FolderLook(), blurSupported: Boolean = true) {
        look = initial
        rule.setContent {
            FolderSettingsScreen(look = look, onApply = { look = it(look) }, onClose = {}, apps = apps, icons = IconLoader.None, blurSupported = blurSupported)
        }
    }

    private fun click(tag: String) {
        rule.onNodeWithTag(tag).performScrollTo().performClick()
        rule.waitForIdle()
    }

    @Test fun defaultsAreSelected() {
        show()
        for (tag in listOf("folders-shape-rounded", "folders-color-theme", "folders-opacity-12", "folders-outline-none", "folders-effect-none", "folders-preview-grid2", "folders-open-popup")) {
            rule.onNodeWithTag(tag).performScrollTo().assertIsSelected()
        }
        rule.onNodeWithTag("folders-blur").performScrollTo().assertIsOff()
        rule.onAllNodesWithTag("folders-swatch-0").assertCountEquals(0)
    }

    @Test fun eachChoiceApplies() {
        show()
        click("folders-shape-circle"); assertEquals(FolderShape.CIRCLE, look.shape)
        click("folders-opacity-60"); assertEquals(60, look.opacity)
        click("folders-effect-bevel"); assertEquals(FolderEffect.BEVEL, look.effect)
        click("folders-preview-stack"); assertEquals(FolderPreview.STACK, look.preview)
        click("folders-open-full"); assertEquals(FolderOpen.FULL_SCREEN, look.open)
        click("folders-outline-thick"); assertEquals(net.cybercoretech.rewind.model.FolderOutline.THICK, look.outline)
    }

    @Test fun everyShapeIsOffered() {
        show()
        for (s in FolderShape.entries) rule.onNodeWithTag("folders-shape-${s.name.lowercase()}").performScrollTo().assertExists()
        click("folders-shape-star"); assertEquals(FolderShape.STAR, look.shape)
        click("folders-shape-match_icons"); assertEquals(FolderShape.MATCH_ICONS, look.shape)
    }

    @Test fun everyPreviewIsOffered() {
        show()
        val tags = mapOf(
            FolderPreview.GRID_2 to "grid2", FolderPreview.GRID_3 to "grid3", FolderPreview.STACK to "stack", FolderPreview.FIRST to "first",
            FolderPreview.FAN to "fan", FolderPreview.LINE to "line", FolderPreview.RING to "ring", FolderPreview.CASCADE to "cascade",
        )
        assertEquals(FolderPreview.entries.toSet(), tags.keys)
        for ((v, t) in tags) { click("folders-preview-$t"); assertEquals(v, look.preview) }
    }

    @Test fun plusSwatchOpensChooserAndSaves() {
        show()
        click("folders-color-custom")
        click("folders-swatch-more")
        click("cc-cell-0")
        click("cc-use")
        assertEquals(net.cybercoretech.rewind.model.FOLDER_PALETTE[0], look.customColor)
        rule.onAllNodesWithTag("cc-use").assertCountEquals(0)
    }

    @Test fun customShowsSwatches() {
        show()
        click("folders-color-custom"); assertEquals(FolderColor.CUSTOM, look.color)
        click("folders-swatch-2"); assertEquals(BADGE_COLORS[2], look.customColor)
    }

    @Test fun blurDisabledBelow12() {
        show(blurSupported = false)
        rule.onNodeWithTag("folders-blur").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithText("Needs Android 12").assertExists()
    }

    @Test fun blurTurnsOn() {
        show()
        click("folders-blur")
        assertTrue(look.blur)
    }

    @Test fun previewFollowsTheLook() {
        show(FolderLook(preview = FolderPreview.FIRST))
        rule.onAllNodesWithTag("folder-preview-icon", useUnmergedTree = true).assertCountEquals(1)
    }

    @Test fun folderHighlightScrollsToTheRow() {
        look = FolderLook()
        rule.setContent {
            FolderSettingsScreen(look = look, onApply = {}, onClose = {}, apps = apps, icons = IconLoader.None, highlight = "folder-blur")
        }
        rule.waitForIdle()
        rule.onNodeWithTag("setting-folder-blur").assertIsDisplayed()
            .assert(androidx.compose.ui.test.SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.StateDescription, "Highlighted"))
    }

    @Test fun resetAsksThenRestoresTheDefaults() {
        show(FolderLook(opacity = 40))
        click("settings-reset")
        rule.onNodeWithTag("settings-reset-yes").performClick()
        rule.waitForIdle()
        assertEquals(FolderLook(), look)
    }
}

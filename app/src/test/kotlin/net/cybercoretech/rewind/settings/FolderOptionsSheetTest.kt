package net.cybercoretech.rewind.settings

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.BADGE_COLORS
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.FOLDER_COLOR_THEME
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.model.FolderOptions
import net.cybercoretech.rewind.model.FolderShape
import net.cybercoretech.rewind.pages.IconLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class FolderOptionsSheetTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val apps = (1..4).map { AppEntry(AppKey("com.app$it", "Main", 0), "App $it", ProfileKind.PERSONAL) }
    private var folder by mutableStateOf(FolderItem("f", Cell(0, 0), "Tools", apps.map { it.key }))

    private fun show(options: FolderOptions = FolderOptions()) {
        folder = folder.copy(options = options)
        rule.setContent {
            FolderOptionsSheet(folder = folder, apps = apps, icons = IconLoader.None, onChange = { folder = folder.copy(options = it) }, onClose = {})
        }
    }

    private fun click(tag: String) {
        rule.onNodeWithTag(tag).performScrollTo().performClick()
        rule.waitForIdle()
    }

    @Test fun defaultsSelectSameAsAll() {
        show()
        rule.onNodeWithTag("fo-shape-global").performScrollTo().assertIsSelected()
        rule.onNodeWithTag("fo-color-global").performScrollTo().assertIsSelected()
        for (tag in listOf("fo-cover", "fo-sort", "fo-hide-label")) rule.onNodeWithTag(tag).performScrollTo().assertIsOff()
    }

    @Test fun optionsOfferEveryShape() {
        show()
        for (s in FolderShape.entries) rule.onNodeWithTag("fo-shape-${s.name.lowercase()}").performScrollTo().assertExists()
        click("fo-shape-hexagon"); assertEquals(FolderShape.HEXAGON, folder.options.shape)
    }

    @Test fun plusSwatchShowsNonSwatchColour() {
        show(FolderOptions(color = "#123abc"))
        rule.onNodeWithTag("fo-swatch-more").performScrollTo().assertIsSelected()
        for (i in BADGE_COLORS.indices) rule.onNodeWithTag("fo-swatch-$i").performScrollTo().assertIsNotSelected()
    }

    @Test fun shapeAndColourChoices() {
        show()
        click("fo-shape-circle"); assertEquals(FolderShape.CIRCLE, folder.options.shape)
        click("fo-color-theme"); assertEquals(FOLDER_COLOR_THEME, folder.options.color)
        click("fo-swatch-0"); assertEquals(BADGE_COLORS[0], folder.options.color)
        click("fo-shape-global"); assertNull(folder.options.shape)
        click("fo-color-global"); assertNull(folder.options.color)
    }

    @Test fun switchesToggle() {
        show()
        click("fo-cover"); assertTrue(folder.options.cover)
        click("fo-sort"); assertTrue(folder.options.sortAz)
        click("fo-hide-label"); assertTrue(folder.options.hideLabel)
        click("fo-cover"); assertEquals(false, folder.options.cover)
    }

    @Test fun previewFollowsOptions() {
        show(FolderOptions(cover = true))
        rule.onNode(hasTestTag("folder-cover-mark") and hasAnyAncestor(hasTestTag("folder-options-preview")), useUnmergedTree = true).assertExists()
    }
}

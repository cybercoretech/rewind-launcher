package net.cybercoretech.rewind.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.GestureAction
import net.cybercoretech.rewind.model.IconScale
import net.cybercoretech.rewind.model.LabelScale
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class AdvancedOptionsSheetTest {
    @get:Rule val rule = createComposeRule()

    private var config by mutableStateOf(RewindConfig(pages = listOf(Page("l", ListContent(emptyList()))), homePageId = "l"))
    private var hiddenOpened = 0

    private fun show(start: RewindConfig = config) {
        config = start
        rule.setContent { AdvancedOptionsSheet(config, onApply = { op -> config = op(config) }, onHiddenApps = { hiddenOpened++ }, onClose = {}) }
    }

    @Test fun lockSwitchSavesIt() {
        show()
        rule.onNodeWithTag("adv-lock").performClick()
        assertEquals(true, config.layoutLocked)
    }

    @Test fun iconAndLabelChipsSaveTheScale() {
        show()
        rule.onNodeWithTag("adv-icon-XL").performScrollTo().performClick()
        rule.onNodeWithTag("adv-label-L").performScrollTo().performClick()
        assertEquals(IconScale.XL, config.iconScale)
        assertEquals(LabelScale.L, config.labelScale)
    }

    @Test fun infiniteSwitchSavesIt() {
        show()
        rule.onNodeWithTag("adv-infinite").performScrollTo().performClick()
        assertEquals(true, config.infiniteScroll)
    }

    @Test fun swipeChipsSaveTheAction() {
        show()
        rule.onNodeWithTag("adv-swipe-up-SEARCH").performScrollTo().performClick()
        rule.onNodeWithTag("adv-swipe-down-NOTIFICATIONS").performScrollTo().performClick()
        assertEquals(GestureAction.SEARCH, config.swipeUp)
        assertEquals(GestureAction.NOTIFICATIONS, config.swipeDown)
    }

    @Test fun hiddenRowShowsTheCountAndOpens() {
        show(config.copy(hiddenApps = listOf(AppKey("p", "A", 0), AppKey("q", "B", 0))))
        rule.onNodeWithTag("adv-hidden").performScrollTo().assertTextContains("Hidden apps (2)", substring = true).performClick()
        assertEquals(1, hiddenOpened)
    }

    @Test fun noDrawerHintShowsWhenNeitherSwipeOpensIt() {
        show(config.copy(swipeUp = GestureAction.NOTHING, swipeDown = GestureAction.NOTIFICATIONS))
        rule.onNodeWithText("Neither swipe opens the drawer", substring = true).performScrollTo()
    }

    @Test fun previewShows() {
        show()
        rule.onNodeWithTag("adv-preview").performScrollTo()
    }
}

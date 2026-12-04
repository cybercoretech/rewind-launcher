package net.cybercoretech.rewind.theme.ui.badges

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.model.BadgeContent
import net.cybercoretech.rewind.model.BadgeLook
import net.cybercoretech.rewind.model.BadgeSettings
import net.cybercoretech.rewind.model.RetroLook
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.ui.RewindTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BadgeTest {
    @get:Rule val rule = createComposeRule()

    private fun show(count: Int, settings: BadgeSettings = BadgeSettings()) = rule.setContent {
        RewindTheme(BuiltInPacks.PLAIN, plainFont = false, reducedMotion = false) {
            Badge(count, resolveBadgeStyle(settings, BuiltInPacks.PLAIN, count, reducedMotion = false), height = 20.dp)
        }
    }

    @Test fun aDotHasNoText() {
        show(1)
        rule.onNodeWithTag("badge").assertExists()
        rule.onNodeWithTag("badge-red-pill").assertExists()
        rule.onAllNodesWithText("1").assertCountEquals(0)
    }

    @Test fun aNumberShowsItsText() {
        show(7)
        rule.onNodeWithText("7", useUnmergedTree = true).assertExists()
    }

    @Test fun bigCountsShow99Plus() {
        show(128, BadgeSettings(content = BadgeContent.NUMBER))
        rule.onNodeWithText("99+", useUnmergedTree = true).assertExists()
    }

    @Test fun ledDigitsDrawWithoutAFont() {
        show(7, BadgeSettings(look = BadgeLook.RETRO, retro = RetroLook.LED))
        rule.onNodeWithTag("badge-led", useUnmergedTree = true).assertExists()
        rule.onAllNodesWithText("7", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun pixelDigitsDrawWithoutAFont() {
        show(7, BadgeSettings(look = BadgeLook.RETRO, retro = RetroLook.PIXEL))
        rule.onNodeWithTag("badge-pixel", useUnmergedTree = true).assertExists()
        rule.onAllNodesWithText("7", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun theBracketWrapsTheCount() {
        show(7, BadgeSettings(look = BadgeLook.RETRO, retro = RetroLook.BRACKET))
        rule.onNodeWithText("[7]", useUnmergedTree = true).assertExists()
    }
}

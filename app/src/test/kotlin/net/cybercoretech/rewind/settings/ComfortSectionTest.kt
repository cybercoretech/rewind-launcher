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
import androidx.compose.ui.test.performTouchInput
import net.cybercoretech.rewind.model.ComfortSettings
import net.cybercoretech.rewind.model.HoldTime
import net.cybercoretech.rewind.model.Wobble
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

/** Settings → Comfort: hold time, wobble allowance, larger touch areas, reduce motion and plain font. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h900dp")
class ComfortSectionTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val base = RewindConfig(pages = listOf(Page("l", ListContent(emptyList()))), homePageId = "l")
    private var config by mutableStateOf(base)

    private fun show(start: RewindConfig = base) {
        config = start
        rule.setContent {
            SettingsHost(config = config, onApply = { op -> config = op(config) }, onClose = {}, access = SettingsAccess(), initial = SettingsRoute.Section(SettingsSection.COMFORT))
        }
        rule.waitForIdle()
    }

    @Test fun holdChoiceSavesLong() {
        show()
        rule.onNodeWithTag("comfort-hold-long").performScrollTo().performClick()
        assertEquals(HoldTime.LONG, config.comfort.holdTime)
        rule.onNodeWithTag("comfort-hold-long").assertIsSelected()
    }

    @Test fun normalHoldShowsTheRealSystemValue() {
        show()
        val ms = android.view.ViewConfiguration.getLongPressTimeout()
        rule.onNodeWithTag("comfort-hold-normal").assertTextContains(String.format(java.util.Locale.getDefault(), "%.1f s", ms / 1000f), substring = true)
        rule.onNodeWithTag("comfort-hold-short").assertTextContains("0.35 s", substring = true)
        rule.onNodeWithTag("comfort-hold-long").assertTextContains("0.8 s", substring = true)
    }

    @Test fun wobbleChoiceSavesBig() {
        show()
        rule.onNodeWithTag("comfort-wobble-big").performScrollTo().performClick()
        assertEquals(Wobble.BIG, config.comfort.wobble)
    }

    @Test fun largeTouchSwitchSaves() {
        show()
        rule.onNodeWithTag("comfort-large-touch").performScrollTo()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)).assertIsOff().performClick()
        assertTrue(config.comfort.largeTouch)
        rule.onNodeWithTag("comfort-large-touch").assertIsOn()
    }

    @Test fun reduceMotionAndPlainFontLiveHere() {
        show()
        rule.onNodeWithTag("settings-reduce-motion").performScrollTo().performClick()
        rule.onNodeWithTag("settings-plain-font").performScrollTo().performClick()
        assertTrue(config.reducedMotion)
        assertTrue(config.plainFont)
    }

    @Test fun resetAsksThenRestoresComfortMotionAndFont() {
        show(base.copy(comfort = ComfortSettings(HoldTime.LONG, Wobble.BIG, true), reducedMotion = true, plainFont = true, packId = "vhs"))
        rule.onNodeWithTag("settings-reset").performScrollTo().performClick()
        rule.waitForIdle()
        for (s in listOf("Hold time", "Wobble allowance", "Larger touch areas", "Reduce motion", "Plain font")) rule.onNodeWithText("•  $s", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("settings-reset-yes").performClick()
        rule.waitForIdle()
        assertEquals(ComfortSettings(), config.comfort)
        assertFalse(config.reducedMotion)
        assertFalse(config.plainFont)
        assertEquals("vhs", config.packId)
    }

    // ---- Try it pad ----

    private fun showPad(comfort: ComfortSettings = ComfortSettings()) {
        config = base.copy(comfort = comfort)
        rule.setContent {
            net.cybercoretech.rewind.theme.ui.ComfortProvider(config.comfort) {
                SettingsHost(config = config, onApply = { op -> config = op(config) }, onClose = {}, access = SettingsAccess(), initial = SettingsRoute.Section(SettingsSection.COMFORT))
            }
        }
        rule.onNodeWithTag("comfort-try-pad").performScrollTo()
        rule.waitForIdle()
    }

    private fun result() = rule.onNodeWithTag("comfort-try-result", useUnmergedTree = true)

    @Test fun holdingStillSaysHold() {
        showPad()
        rule.onNodeWithTag("comfort-try-pad").performTouchInput { down(center); advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100); up() }
        rule.waitForIdle()
        result().assertTextEquals("Hold")
    }

    @Test fun movingAfterTheHoldSaysDrag() {
        showPad()
        rule.onNodeWithTag("comfort-try-pad").performTouchInput {
            down(center); advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveBy(androidx.compose.ui.geometry.Offset(viewConfiguration.touchSlop * 2, 0f)); up()
        }
        rule.waitForIdle()
        result().assertTextEquals("Drag")
    }

    @Test fun liftingEarlySaysTooShort() {
        showPad()
        rule.onNodeWithTag("comfort-try-pad").performTouchInput { down(center); advanceEventTime(100); up() }
        rule.waitForIdle()
        result().assertTextEquals("Too short — keep holding")
    }

    @Test fun longHoldTimeIsHonoured() {
        showPad(ComfortSettings(holdTime = HoldTime.LONG))
        rule.onNodeWithTag("comfort-try-pad").performTouchInput { down(center); advanceEventTime(600); up() }
        rule.waitForIdle()
        result().assertTextEquals("Too short — keep holding")
        rule.onNodeWithTag("comfort-try-pad").performTouchInput { down(center); advanceEventTime(900); up() }
        rule.waitForIdle()
        result().assertTextEquals("Hold")
    }

    @Test fun driftingBeforeTheHoldSaysMovedTooSoon() {
        showPad()
        rule.onNodeWithTag("comfort-try-pad").performTouchInput {
            down(center); advanceEventTime(100)
            moveBy(androidx.compose.ui.geometry.Offset(viewConfiguration.touchSlop * 2, 0f))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100); up()
        }
        rule.waitForIdle()
        result().assertTextEquals("Moved too soon — hold still, or choose a bigger wobble allowance")
    }
}

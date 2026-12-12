package net.cybercoretech.rewind.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import net.cybercoretech.rewind.model.FOLDER_PALETTE
import net.cybercoretech.rewind.model.hexToHsv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class ColourChooserSheetTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val used = mutableListOf<String>()
    private var closed = 0

    private fun show(initial: String = "#5ee0ff") = rule.setContent {
        ColourChooserSheet(initial = initial, preview = {}, onUse = { used += it }, onClose = { closed++ })
    }

    private fun click(tag: String) {
        rule.onNodeWithTag(tag).performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun hex() = rule.onNodeWithTag("cc-hex").fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    @Test fun opensOnPaletteAndUsesTappedColour() {
        show()
        click("cc-cell-5")
        click("cc-use")
        assertEquals(listOf(FOLDER_PALETTE[5]), used)
    }

    @Test fun typedHexIsUsed() {
        show()
        rule.onNodeWithTag("cc-hex").performTextReplacement("#123abc")
        click("cc-use")
        assertEquals(listOf("#123abc"), used)
    }

    @Test fun invalidHexDisablesUse() {
        show()
        for (bad in listOf("#12345", "zzz")) {
            rule.onNodeWithTag("cc-hex").performTextReplacement(bad)
            rule.onNodeWithTag("cc-use").performScrollTo().assertIsNotEnabled()
        }
        rule.onNodeWithTag("cc-hex").performTextReplacement("#123abc")
        rule.onNodeWithTag("cc-use").performScrollTo().assertIsEnabled()
        assertTrue(used.isEmpty())
    }

    @Test fun cancelChangesNothing() {
        show()
        click("cc-cell-3")
        click("cc-cancel")
        assertTrue(used.isEmpty())
        assertEquals(1, closed)
    }

    @Test fun squareTabSetsColour() {
        show("#808080")
        click("cc-tab-square")
        rule.onNodeWithTag("cc-square").performTouchInput { this.click(topRight) }
        rule.waitForIdle()
        click("cc-use")
        val hsv = hexToHsv(used.single())!!
        assertTrue("$hsv", hsv.s > 0.9f && hsv.v > 0.9f)
    }

    @Test fun hueDragKeepsSaturationAndBrightness() {
        show("#808080")
        click("cc-tab-square")
        rule.onNodeWithTag("cc-square").performTouchInput { this.click(topRight) }
        rule.waitForIdle()
        rule.onNodeWithTag("cc-hue").performTouchInput { swipe(topCenter, center, durationMillis = 300) }
        rule.waitForIdle()
        val hsv = hexToHsv(hex())!!
        assertTrue("dragged to mid-bar: $hsv", hsv.h in 150f..210f)
        assertTrue("$hsv", hsv.s > 0.9f && hsv.v > 0.9f)
    }

    @Test fun hueIsAdjustableWithoutDrag() {
        show("#ff0000")
        click("cc-tab-square")
        val node = rule.onNodeWithTag("cc-hue").fetchSemanticsNode()
        assertTrue(node.config.contains(SemanticsProperties.ProgressBarRangeInfo))
        rule.runOnIdle { node.config[SemanticsActions.SetProgress].action!!.invoke(240f) }
        rule.waitForIdle()
        val h = hexToHsv(hex())!!.h
        assertTrue("hue $h", h in 235f..245f)
    }
}

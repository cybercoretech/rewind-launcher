package net.cybercoretech.rewind.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import net.cybercoretech.rewind.testing.Capturer
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.FrameShape
import net.cybercoretech.rewind.theme.PackFont
import net.cybercoretech.rewind.theme.ThemePack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-mdpi")
class ThemeEditorTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val capturer = Capturer(rule)

    private val start = BuiltInPacks.PLAIN.copy(id = "my-0000000a", name = "Plain copy")
    private val saved = mutableListOf<ThemePack>()
    private var closed = 0

    private fun show(initial: ThemePack = start) = capturer.setContent {
        ThemeEditor(
            initial = initial, isNew = true, plainFont = false, reducedMotion = true,
            onSave = { saved += it }, onClose = { closed++ },
        )
    }

    private fun setColour(field: String, hex: String) {
        rule.onNodeWithTag("colour-$field").performScrollTo().performClick()
        rule.onNodeWithTag("cc-hex").performTextReplacement(hex)
        rule.onNodeWithTag("cc-use").performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun centre(tag: String): Color {
        val px = capturer.capture(rule.onNodeWithTag(tag, useUnmergedTree = true))
        return px[px.width / 2, px.height / 2]
    }

    private fun back() = rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }

    @Test fun changingAccentUpdatesPreview() {
        show()
        setColour("accent", "#ff2bd6")
        assertEquals(Color(0xFFFF2BD6), centre("preview-accent"))
    }

    @Test fun failingDraftStillDrawsDraft() {
        show()
        setColour("background", "#203040")
        setColour("text", "#203040")
        assertEquals("the draft's own text colour, not Plain's white", Color(0xFF203040), centre("preview-text"))
    }

    @Test fun saveDisabledWithProblemLine() {
        show()
        rule.onNodeWithTag("editor-save").assertIsEnabled()
        setColour("text", "#000000")
        rule.onNodeWithTag("editor-save").assertIsNotEnabled()
        rule.onNodeWithTag("editor-problem").assertExists()
        rule.onNodeWithText("Text is hard to read on this background").assertExists()
        setColour("surfaceText", "#0b0b10")
        setColour("text", "#ffffff")
        rule.onNodeWithText("Panel text is hard to read on panels").assertExists()
    }

    @Test fun saveCallsOnSaveWithDraft() {
        show()
        rule.onNodeWithTag("editor-name").performTextReplacement("Dusk")
        rule.onNodeWithTag("frame-circle").performScrollTo().performClick()
        rule.onNodeWithTag("font-display-vt323").performScrollTo().performClick()
        rule.onNodeWithTag("editor-save").performClick()
        val out = saved.single()
        assertEquals("Dusk", out.name)
        assertEquals(FrameShape.CIRCLE, out.icons.frame)
        assertEquals(PackFont.VT323, out.fonts.display)
        assertEquals("my-0000000a", out.id)
    }

    @Test fun backWithChangesAsksDiscard() {
        show()
        rule.onNodeWithTag("frame-circle").performScrollTo().performClick()
        rule.waitForIdle()
        back()
        rule.waitForIdle()
        rule.onNodeWithText("Discard changes?").assertExists()
        rule.onNodeWithTag("discard-keep").performClick()
        rule.waitForIdle()
        assertEquals(0, closed)
        back()
        rule.waitForIdle()
        rule.onNodeWithTag("discard-confirm").performClick()
        rule.waitForIdle()
        assertEquals(1, closed)
        assertTrue(saved.isEmpty())
    }

    @Test fun backWithoutChangesCloses() {
        show()
        back()
        rule.waitForIdle()
        assertEquals(1, closed)
    }

    @Test fun everyControlAtLeast48dp() {
        show()
        assertTrue(rule.onNodeWithTag("editor-save").fetchSemanticsNode().size.height >= 48)
        for (tag in listOf("colour-accent", "font-display-vt323", "frame-circle", "border-switch", "scanlines-switch", "cursor-switch", "glyph-stops-3", "indicator-led", "effect-scanlines")) {
            val node = rule.onNodeWithTag(tag).performScrollTo().fetchSemanticsNode()
            assertTrue("$tag is ${node.size.height}px", node.size.height >= 48)
        }
    }

    @Test fun partialHexNeverReachesDraft() {
        show()
        rule.onNodeWithTag("colour-accent").performScrollTo().performClick()
        rule.onNodeWithTag("cc-hex").performTextReplacement("#12")
        rule.onNodeWithTag("cc-use").performScrollTo().performClick()
        rule.waitForIdle()
        // Use is refused for a half-typed colour: the chooser stays open, and Cancel leaves the draft as it was.
        rule.onNodeWithTag("colour-chooser").assertExists()
        rule.onNodeWithTag("cc-cancel").performScrollTo().performClick()
        rule.onNodeWithTag("editor-save").performClick()
        assertEquals(start, saved.single())
    }

    @Test fun nothingWrittenBeforeSave() {
        show()
        rule.onNodeWithTag("frame-circle").performScrollTo().performClick()
        setColour("accent", "#ff2bd6")
        rule.onNodeWithTag("scanlines-switch").performScrollTo().performClick()
        assertTrue(saved.isEmpty())
        assertEquals(0, closed)
    }

    @Test fun glyphStopsToggle2And3() {
        show()
        rule.onNodeWithTag("glyph-stops-3").performScrollTo().performClick()
        rule.onNodeWithTag("colour-glyph2").assertDoesNotExist()
        rule.onNodeWithTag("glyph-stops-3").performScrollTo().performClick()
        rule.onNodeWithTag("colour-glyph2").assertExists()
        rule.onNodeWithTag("editor-save").performClick()
        assertEquals(listOf(start.icons.glyph[0], start.icons.glyph[1], start.palette.accentAlt), saved.single().icons.glyph)
    }

    @Test fun borderSwitchClearsAndRestores() {
        show()
        rule.onNodeWithTag("colour-border").assertDoesNotExist()
        rule.onNodeWithTag("border-switch").performScrollTo().performClick()
        rule.onNodeWithTag("colour-border").assertExists()
        rule.onNodeWithTag("editor-save").performClick()
        assertEquals(start.palette.accent, saved.single().icons.border)
    }

    @Test fun needsFixingThemeOpensWithProblemShown() {
        show(start.copy(palette = start.palette.copy(text = "#000000")))
        rule.onNodeWithText("Text is hard to read on this background").assertExists()
        rule.onNodeWithTag("editor-save").assertIsNotEnabled()
    }

    /** Review: every control is labelled for TalkBack, the opacity slider included. */
    @Test fun tileOpacitySliderIsLabelled() {
        show()
        val desc = rule.onNodeWithTag("tile-alpha").performScrollTo().fetchSemanticsNode()
            .config[SemanticsProperties.ContentDescription]
        assertEquals(listOf("Tile opacity"), desc)
    }

    /** Themes batch 1: the two pattern effects are named in the editor, not shown under another option's name. */
    @Test fun patternEffectsAreNamed() {
        show()
        rule.onNodeWithTag("effect-memphis").performScrollTo().assertTextEquals("Memphis shapes")
        rule.onNodeWithTag("effect-confetti").performScrollTo().assertTextEquals("Confetti")
        rule.onNodeWithTag("effect-tracking").performScrollTo().assertTextEquals("Tape tracking")
        rule.onNodeWithTag("effect-lcd").performScrollTo().assertTextEquals("LCD pixels")
        rule.onNodeWithTag("effect-starfield").performScrollTo().assertTextEquals("Starfield")
        rule.onNodeWithTag("effect-bubbles").performScrollTo().assertTextEquals("Bubbles")
    }
}

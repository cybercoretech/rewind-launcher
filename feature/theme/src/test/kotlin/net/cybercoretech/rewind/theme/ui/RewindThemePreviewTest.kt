package net.cybercoretech.rewind.theme.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import net.cybercoretech.rewind.theme.BuiltInPacks
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RewindThemePreviewTest {
    @get:Rule val rule = createComposeRule()

    private val draft = BuiltInPacks.PLAIN.copy(
        id = "my-00000001",
        palette = BuiltInPacks.PLAIN.palette.copy(background = "#203040", text = "#203040"),
    )

    @Test fun invalidPackDrawsAsPlainByDefault() {
        lateinit var state: RewindThemeState
        rule.setContent { RewindTheme(draft, plainFont = false, reducedMotion = false) { state = RewindTheme.current } }
        rule.waitForIdle()
        assertEquals(BuiltInPacks.PLAIN, state.pack)
    }

    @Test fun allowInvalidKeepsTheDraftColours() {
        lateinit var state: RewindThemeState
        rule.setContent {
            RewindTheme(draft, plainFont = false, reducedMotion = false, allowInvalid = true) { state = RewindTheme.current }
        }
        rule.waitForIdle()
        assertEquals(draft, state.pack)
        assertEquals(Color(0xFF203040), state.tokens.background)
        assertEquals(0.95f, state.tokens.scrimAlpha, 0.0001f)
    }

    @Test fun allowInvalidStillRefusesMalformedColours() {
        lateinit var state: RewindThemeState
        val broken = draft.copy(palette = draft.palette.copy(accent = "#12"))
        rule.setContent {
            RewindTheme(broken, plainFont = false, reducedMotion = false, allowInvalid = true) { state = RewindTheme.current }
        }
        rule.waitForIdle()
        assertEquals(BuiltInPacks.PLAIN, state.pack)
    }
}

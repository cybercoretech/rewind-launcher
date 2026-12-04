package net.cybercoretech.rewind.theme.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.font.FontFamily
import java.io.File
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.ThemePack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

internal fun bundledPack(id: String): ThemePack {
    val read = { path: String -> File("src/main/assets/$path").takeIf { it.isFile }?.readText() }
    return (PackCatalog(read).load(id) as PackLoad.Ok).pack
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RewindThemeTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun defaultIsPlainWithoutProvider() {
        lateinit var state: RewindThemeState
        rule.setContent { state = RewindTheme.current }
        rule.waitForIdle()
        assertEquals(BuiltInPacks.PLAIN, state.pack)
        assertEquals(0.63f, state.tokens.scrimAlpha, 0.0001f)
    }

    @Test
    fun plainFontSwapsBothFamilies() {
        lateinit var plain: RewindThemeState
        lateinit var themed: RewindThemeState
        rule.setContent {
            RewindTheme(bundledPack("phosphor"), plainFont = true, reducedMotion = false) { plain = RewindTheme.current }
            RewindTheme(bundledPack("phosphor"), plainFont = false, reducedMotion = false) { themed = RewindTheme.current }
        }
        rule.waitForIdle()
        assertEquals(FontFamily.Default, plain.display)
        assertEquals(FontFamily.Default, plain.body)
        assertNotEquals(FontFamily.Default, themed.display)
        assertNotEquals(FontFamily.Default, themed.body)
    }

    @Test
    fun materialSchemeFollowsPack() {
        var surface = Color.Unspecified
        var onSurface = Color.Unspecified
        var primary = Color.Unspecified
        var inverse = emptyList<Color>()
        rule.setContent {
            RewindTheme(bundledPack("beveled"), plainFont = false, reducedMotion = false) {
                surface = MaterialTheme.colorScheme.surface
                onSurface = MaterialTheme.colorScheme.onSurface
                primary = MaterialTheme.colorScheme.primary
                inverse = listOf(
                    MaterialTheme.colorScheme.inverseSurface,
                    MaterialTheme.colorScheme.inverseOnSurface,
                    MaterialTheme.colorScheme.inversePrimary,
                )
            }
        }
        rule.waitForIdle()
        assertEquals(Color(0xFFC0C0C0), surface)
        assertEquals(Color(0xFF000000), onSurface)
        // Yellow is 1.2:1 on the grey panel, so the primary is accentAlt (navy).
        assertEquals(Color(0xFF000080), primary)
        // Snackbars use the inverse roles: panel surface, panel text, the visible accent for the action.
        assertEquals(listOf(Color(0xFFC0C0C0), Color(0xFF000000), Color(0xFF000080)), inverse)
    }

    @Test
    fun beveledMenusAndDialogsUseThePanelGreyNotMaterialLavender() {
        var containers = emptyList<Color>()
        var secondary = Color.Unspecified
        rule.setContent {
            RewindTheme(bundledPack("beveled"), plainFont = false, reducedMotion = false) {
                val c = MaterialTheme.colorScheme
                containers = listOf(
                    c.surfaceContainerLowest, c.surfaceContainerLow, c.surfaceContainer,
                    c.surfaceContainerHigh, c.surfaceContainerHighest, c.surfaceVariant, c.surfaceBright, c.surfaceDim,
                )
                secondary = c.secondaryContainer
            }
        }
        rule.waitForIdle()
        // Menus (surfaceContainer), dialogs (surfaceContainerHigh) and sheets all sit on the grey panel.
        containers.forEach { assertEquals(Color(0xFFC0C0C0), it) }
        // Selected chips and switches: the visible control colour, faded onto the panel, never lavender.
        assertEquals(Color(0xFF000080).copy(alpha = 0.2f).compositeOver(Color(0xFFC0C0C0)), secondary)
    }

    @Test
    fun tokensAndScrimComeFromThePack() {
        lateinit var state: RewindThemeState
        rule.setContent {
            RewindTheme(bundledPack("beveled"), plainFont = false, reducedMotion = false) { state = RewindTheme.current }
        }
        rule.waitForIdle()
        assertEquals(0.82f, state.tokens.scrimAlpha, 0.0001f)
        assertEquals(Color(0xFF004C4C), state.tokens.background)
        assertEquals(Color(0xFF000080), state.tokens.accentAlt)
    }

    @Test
    fun invalidPackFallsBackToPlainTokens() {
        val broken = bundledPack("phosphor").let { it.copy(palette = it.palette.copy(text = "#020a04")) }
        lateinit var state: RewindThemeState
        rule.setContent { RewindTheme(broken, plainFont = false, reducedMotion = false) { state = RewindTheme.current } }
        rule.waitForIdle()
        assertEquals(BuiltInPacks.PLAIN, state.pack)
    }
}

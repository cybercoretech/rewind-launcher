package net.cybercoretech.rewind.theme.ui

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.createFontFamilyResolver
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.Contrast
import net.cybercoretech.rewind.theme.PackFont
import net.cybercoretech.rewind.theme.PageTransition
import net.cybercoretech.rewind.theme.ScrollerStyle
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.isDrawable
import net.cybercoretech.rewind.theme.scrimAlpha
import net.cybercoretech.rewind.theme.scrimAlphaOrMax
import net.cybercoretech.rewind.theme.PatternLayer
import net.cybercoretech.rewind.theme.SurfaceEffect
import net.cybercoretech.rewind.theme.patternLayer
import net.cybercoretech.rewind.theme.validationError

/** Resolved colours of a pack. [scrimAlpha] is the lowest valid scrim for [background]. */
data class RewindTokens(
    val background: Color,
    val scrimAlpha: Float,
    val surface: Color,
    val surfaceText: Color,
    val text: Color,
    val textMuted: Color,
    val accent: Color,
    val accentAlt: Color,
    val glow: Color,
    /** Scrim and opacity for a pattern effect (Memphis shapes, confetti, tape tracking, LCD pixels, starfield, bubbles); null for the rest. */
    val pattern: PatternLayer? = null,
)

data class RewindThemeState(
    val pack: ThemePack,
    val tokens: RewindTokens,
    val display: FontFamily,
    val body: FontFamily,
    val reducedMotion: Boolean,
)

private fun hex(s: String): Color = Color(0xFF000000L or s.substring(1).toLong(16))

/** The tokens of [this] pack for drawing outside a composition (exported widgets); Plain's when the pack is invalid. */
fun ThemePack.widgetTokens(): RewindTokens = tokensOf(if (validationError() == null) this else BuiltInPacks.PLAIN)

private fun tokensOf(pack: ThemePack, scrimAlpha: Float = pack.scrimAlpha()): RewindTokens = pack.palette.let {
    RewindTokens(
        background = hex(it.background),
        scrimAlpha = scrimAlpha,
        surface = hex(it.surface),
        surfaceText = hex(it.surfaceText),
        text = hex(it.text),
        textMuted = hex(it.textMuted),
        accent = hex(it.accent),
        accentAlt = hex(it.accentAlt),
        glow = hex(it.glow),
        pattern = if (pack.surface.effect in PATTERN_EFFECTS) pack.patternLayer() else null,
    )
}

private val PATTERN_EFFECTS = setOf(
    SurfaceEffect.MEMPHIS, SurfaceEffect.CONFETTI, SurfaceEffect.TRACKING, SurfaceEffect.LCD, SurfaceEffect.STARFIELD,
    SurfaceEffect.BUBBLES,
)

private val plainState = RewindThemeState(
    pack = BuiltInPacks.PLAIN,
    tokens = tokensOf(BuiltInPacks.PLAIN),
    display = FontFamily.Default,
    body = FontFamily.Default,
    reducedMotion = false,
)

/** Defaults to Plain, so composables used without a provider (and M1 tests) render Plain. */
val LocalRewindTheme = staticCompositionLocalOf { plainState }

object RewindTheme {
    val current: RewindThemeState
        @Composable @ReadOnlyComposable get() = LocalRewindTheme.current
}

private val variableWeights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

// Vendored from Ghostdeck 34bb178:app/src/main/kotlin/net/cybercoretech/ghostdeck/ui/theme/Fonts.kt
// Adapted: kept only the variable-font helper (one named weight instance per weight).
@OptIn(ExperimentalTextApi::class)
private fun variable(res: Int): FontFamily = FontFamily(
    variableWeights.map { w ->
        Font(res, w, variationSettings = FontVariation.Settings(FontVariation.weight(w.weight)))
    },
)

private val vt323 by lazy { FontFamily(Font(R.font.vt323)) }
private val plexMono by lazy {
    FontFamily(
        Font(R.font.ibm_plex_mono_regular, FontWeight.Normal),
        Font(R.font.ibm_plex_mono_bold, FontWeight.Bold),
    )
}
private val orbitron by lazy { variable(R.font.orbitron) }
private val exo2 by lazy { variable(R.font.exo2) }
private val silkscreen by lazy { FontFamily(Font(R.font.silkscreen)) }

fun PackFont.family(): FontFamily = when (this) {
    PackFont.SYSTEM -> FontFamily.Default
    PackFont.VT323 -> vt323
    PackFont.IBM_PLEX_MONO -> plexMono
    PackFont.ORBITRON -> orbitron
    PackFont.EXO2 -> exo2
    PackFont.SILKSCREEN -> silkscreen
}

/**
 * Loads every bundled pack font into Compose's shared typeface cache. Resource fonts otherwise load on the main
 * thread the first time text uses them; call this off the main thread early in start-up so the first frame (and a
 * later pack switch) finds them ready. Returns the fonts that loaded.
 */
suspend fun preloadPackFonts(context: Context): List<PackFont> {
    val resolver = createFontFamilyResolver(context.applicationContext)
    return PackFont.entries.filter { it != PackFont.SYSTEM }.filter { font ->
        runCatching { resolver.preload(font.family()) }.isSuccess
    }
}

private const val CONTROL_MIN_RATIO = 3.0

private fun Color.rgb(): Int = (toArgb() and 0xFFFFFF)

/** The accent colour that reaches 3:1 (WCAG 1.4.11) on the surface: accent, else accentAlt, else the surface text. */
fun RewindTokens.controlColor(): Color =
    listOf(accent, accentAlt, surfaceText).firstOrNull { Contrast.ratio(it.rgb(), surface.rgb()) >= CONTROL_MIN_RATIO } ?: surfaceText

/** Material colour scheme for [pack]: light roles on a light surface, with control colours that stay visible on it. */
fun rewindColorScheme(pack: ThemePack): ColorScheme = rewindColorScheme(tokensOf(pack))

private fun rewindColorScheme(t: RewindTokens): ColorScheme {
    val control = t.controlColor()
    val lightSurface = Contrast.ratio(t.surface.rgb(), 0x000000) > Contrast.ratio(t.surface.rgb(), 0xFFFFFF)
    return if (lightSurface) {
        lightColorScheme(
            background = t.background,
            onBackground = t.text,
            surface = t.surface,
            onSurface = t.surfaceText,
            onSurfaceVariant = t.surfaceText.copy(alpha = 0.75f),
            outline = t.surfaceText.copy(alpha = 0.6f),
            primary = control,
            onPrimary = t.surface,
            // Menus, dialogs and sheets draw on the container roles: keep them on the panel, not M3 lavender.
            surfaceVariant = t.surface,
            surfaceBright = t.surface,
            surfaceDim = t.surface,
            surfaceContainerLowest = t.surface,
            surfaceContainerLow = t.surface,
            surfaceContainer = t.surface,
            surfaceContainerHigh = t.surface,
            surfaceContainerHighest = t.surface,
            secondaryContainer = control.copy(alpha = 0.2f).compositeOver(t.surface),
            onSecondaryContainer = t.surfaceText,
            outlineVariant = t.surfaceText.copy(alpha = 0.3f),
            // Snackbars draw with the inverse roles.
            inverseSurface = t.surface,
            inverseOnSurface = t.surfaceText,
            inversePrimary = control,
        )
    } else {
        darkColorScheme(
            background = t.background,
            onBackground = t.text,
            surface = t.surface,
            onSurface = t.surfaceText,
            primary = control,
            inverseSurface = t.surface,
            inverseOnSurface = t.surfaceText,
            inversePrimary = control,
        )
    }
}

/**
 * Provides [pack] to [content]. An invalid pack (only possible in tests; the catalog guarantees validity)
 * is replaced by Plain rather than applied partly. With [allowInvalid] (the theme editor's preview) a well-formed
 * but unreadable pack is drawn as it is, over the strongest scrim; a malformed one still falls back to Plain.
 */
@Composable
fun RewindTheme(
    pack: ThemePack,
    plainFont: Boolean,
    reducedMotion: Boolean,
    allowInvalid: Boolean = false,
    content: @Composable () -> Unit,
) {
    val state = remember(pack, plainFont, reducedMotion, allowInvalid) {
        val draft = allowInvalid && pack.isDrawable()
        val usable = if (draft || pack.validationError() == null) pack else BuiltInPacks.PLAIN
        RewindThemeState(
            pack = usable,
            tokens = if (draft) tokensOf(usable, usable.scrimAlphaOrMax()) else tokensOf(usable),
            display = if (plainFont) FontFamily.Default else usable.fonts.display.family(),
            body = if (plainFont) FontFamily.Default else usable.fonts.body.family(),
            reducedMotion = reducedMotion,
        )
    }
    val t = state.tokens
    val scheme = remember(t) { rewindColorScheme(t) }
    CompositionLocalProvider(LocalRewindTheme provides state) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

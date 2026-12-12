package net.cybercoretech.rewind.theme.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import net.cybercoretech.rewind.theme.Contrast
import net.cybercoretech.rewind.theme.SurfaceEffect

private const val SCANLINE_PERIOD_DP = 3f
private const val GRID_FRACTION = 0.35f
private const val GRID_ROWS = 8
private const val GRID_COLUMNS = 11
private const val GRID_GAP_RATIO = 1.35f

/** The drawer's see-through: the pack surface at this opacity lets the wallpaper show a little. */
const val DRAWER_SURFACE_ALPHA = 0.85f

/** The Modules drawer's big faint letter: the pack accent at this opacity, low enough that names over it stay 4.5:1. */
const val WATERMARK_ALPHA = 0.08f

/**
 * Draws the pack scrim, then its static backdrop effect. Nothing here animates. A pattern effect draws over its own,
 * possibly stronger, scrim ([RewindTokens.pattern]); its shapes are laid out once per size.
 */
fun Modifier.packBackdrop(state: RewindThemeState): Modifier = drawWithCache {
    val tokens = state.tokens
    val effect = state.pack.surface.effect
    val pattern = tokens.pattern
    val shapes = if (pattern != null && pattern.alpha > 0f) patternShapes(effect, size.width, size.height, density) else emptyList()
    val colours = listOf(tokens.accent, tokens.accentAlt, tokens.glow)
    onDrawBehind {
        drawRect(tokens.background.copy(alpha = pattern?.scrim ?: tokens.scrimAlpha))
        when (effect) {
            SurfaceEffect.NONE -> Unit
            SurfaceEffect.SCANLINES -> drawScanlines()
            SurfaceEffect.HORIZON_GRID -> drawHorizonGrid(tokens.glow.copy(alpha = 0.25f))
            SurfaceEffect.MEMPHIS, SurfaceEffect.CONFETTI, SurfaceEffect.TRACKING, SurfaceEffect.STARFIELD,
            SurfaceEffect.BUBBLES ->
                drawPattern(shapes, colours, pattern?.alpha ?: 0f)
            SurfaceEffect.LCD -> drawLcdGrid(tokens.glow, pattern?.alpha ?: 0f)
        }
    }
}

/** 1 dp black lines at 18 % alpha, at y = 0, 3, 6 ... dp. */
internal fun DrawScope.drawScanlines() {
    val line = Color.Black.copy(alpha = 0.18f)
    val period = SCANLINE_PERIOD_DP * density
    val thickness = density
    var y = 0f
    while (y < size.height) {
        drawLine(line, Offset(0f, y + thickness / 2), Offset(size.width, y + thickness / 2), strokeWidth = thickness)
        y += period
    }
}

/** Perspective grid in the bottom 35 %: 8 rows (gaps x1.35, tightest at the horizon), 11 columns fanning from the horizon centre. */
private fun DrawScope.drawHorizonGrid(color: Color) {
    val stroke = density
    val horizon = size.height * (1f - GRID_FRACTION)
    // Row 0 sits on the horizon, row 7 fills the last pixel row (top at height - stroke); gap i = g0 * ratio^i.
    val span = size.height - stroke - horizon
    val g0 = span * (GRID_GAP_RATIO - 1f) / (Math.pow(GRID_GAP_RATIO.toDouble(), (GRID_ROWS - 1).toDouble()).toFloat() - 1f)
    var y = horizon
    var gap = g0
    for (row in 0 until GRID_ROWS) {
        drawLine(color, Offset(0f, y + stroke / 2), Offset(size.width, y + stroke / 2), strokeWidth = stroke)
        y += gap
        gap *= GRID_GAP_RATIO
    }
    val centre = Offset(size.width / 2f, horizon)
    for (col in 0 until GRID_COLUMNS) {
        val x = size.width * col / (GRID_COLUMNS - 1)
        drawLine(color, centre, Offset(x, size.height), strokeWidth = stroke)
    }
}

/**
 * Opacity for the drawer's [surface]: [DRAWER_SURFACE_ALPHA], or more when [text] would fall under 4.5:1 over a pure
 * white or pure black wallpaper (a third-party pack with weak colours). Fully opaque if even 95 % is not enough.
 */
fun drawerSurfaceAlpha(surface: Color, text: Color): Float {
    val needed = Contrast.glassAlpha(text.toArgb() and 0xFFFFFF, surface.toArgb() and 0xFFFFFF) ?: 1f
    return maxOf(DRAWER_SURFACE_ALPHA, needed)
}

/** The drawer background: the pack surface at [drawerSurfaceAlpha]. */
fun RewindTokens.drawerSurface(): Color = surface.copy(alpha = drawerSurfaceAlpha(surface, surfaceText))

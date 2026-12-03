package net.cybercoretech.rewind.theme.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import net.cybercoretech.rewind.theme.SurfaceEffect

private const val SCANLINE_PERIOD_DP = 3f
private const val GRID_FRACTION = 0.35f
private const val GRID_ROWS = 8
private const val GRID_COLUMNS = 11
private const val GRID_GAP_RATIO = 1.35f

/** Draws the pack scrim, then its static backdrop effect. Nothing here animates. */
fun Modifier.packBackdrop(state: RewindThemeState): Modifier = drawBehind {
    drawRect(state.tokens.background.copy(alpha = state.tokens.scrimAlpha))
    when (state.pack.surface.effect) {
        SurfaceEffect.NONE -> Unit
        SurfaceEffect.SCANLINES -> drawScanlines()
        SurfaceEffect.HORIZON_GRID -> drawHorizonGrid(state.tokens.glow.copy(alpha = 0.25f))
    }
}

/** 1 dp black lines at 18 % alpha, at y = 0, 3, 6 ... dp. */
private fun DrawScope.drawScanlines() {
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

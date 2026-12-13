package net.cybercoretech.rewind.pages.widgets.retro

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.pages.R
import net.cybercoretech.rewind.theme.ui.RewindTheme

/** The glyphs of the transport and pager buttons, drawn rather than taken from a font. */
internal enum class ControlGlyph { PREVIOUS, PLAY, PAUSE, NEXT, UP, DOWN }

/** A square button [size] across (48 dp where the tile allows), its [glyph] in the panel's text colour, dimmed when off. */
@Composable
internal fun RetroButton(glyph: ControlGlyph, label: String, enabled: Boolean, size: Dp, onClick: () -> Unit) {
    val ink = RewindTheme.current.tokens.surfaceText
    Box(
        Modifier.size(size)
            .clickable(enabled = enabled, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Button
                onClick { if (enabled) onClick(); enabled }
                if (!enabled) disabled()
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize(0.5f)) { drawGlyph(glyph, if (enabled) ink else ink.copy(alpha = 0.38f)) }
    }
}

private fun DrawScope.drawGlyph(g: ControlGlyph, c: Color) {
    val w = size.width
    val h = size.height
    fun tri(x0: Float, x1: Float) = Path().apply { moveTo(x0, 0f); lineTo(x1, h / 2); lineTo(x0, h); close() }
    when (g) {
        ControlGlyph.PLAY -> drawPath(Path().apply { moveTo(w * 0.15f, 0f); lineTo(w, h / 2); lineTo(w * 0.15f, h); close() }, c)
        ControlGlyph.PAUSE -> {
            drawRect(c, Offset(w * 0.12f, 0f), Size(w * 0.28f, h))
            drawRect(c, Offset(w * 0.6f, 0f), Size(w * 0.28f, h))
        }
        ControlGlyph.NEXT -> { drawPath(tri(0f, w * 0.8f), c); drawRect(c, Offset(w * 0.8f, 0f), Size(w * 0.2f, h)) }
        ControlGlyph.PREVIOUS -> { drawPath(tri(w, w * 0.2f), c); drawRect(c, Offset(0f, 0f), Size(w * 0.2f, h)) }
        ControlGlyph.UP -> drawPath(Path().apply { moveTo(0f, h * 0.8f); lineTo(w / 2, h * 0.15f); lineTo(w, h * 0.8f); close() }, c)
        ControlGlyph.DOWN -> drawPath(Path().apply { moveTo(0f, h * 0.2f); lineTo(w / 2, h * 0.85f); lineTo(w, h * 0.2f); close() }, c)
    }
}

/** "Allow notification access" in the widget's place; a tap opens the system's settings for it. */
@Composable
internal fun AccessNotice(interactive: Boolean, onOpen: () -> Unit) {
    val t = RewindTheme.current.tokens
    Box(
        Modifier.fillMaxSize().clickable(enabled = interactive, role = Role.Button, onClick = onOpen).padding(4.dp4),
        contentAlignment = Alignment.Center,
    ) {
        Text(stringResource(R.string.widget_allow_access), color = t.surfaceText, fontSize = 14.sp, textAlign = TextAlign.Center)
    }
}

private val Int.dp4: Dp get() = Dp(this.toFloat())

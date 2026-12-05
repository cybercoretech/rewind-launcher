package net.cybercoretech.rewind.theme.ui.badges

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.model.BadgeShape
import net.cybercoretech.rewind.model.badgeText
import net.cybercoretech.rewind.theme.ui.RewindTheme

private const val GLYPH = 0.62f
private const val PULSE_MS = 800 // half of the 1.6 s glow cycle

/**
 * One notification badge for [count] (at least 1) waiting, [height] tall. A dot when the settings say so, otherwise
 * the count in the style's look. Screen readers skip it: the icon it sits on announces the count.
 */
@Composable
fun Badge(count: Int, style: BadgeStyle, height: Dp, modifier: Modifier = Modifier) {
    val text = badgeText(count, style.settings.content)
    val shape = shapeOf(style, height)
    val glow = style.glow
    val elevation = if (glow == null) 0.dp else glowElevation(style.pulse, height)
    val dot = text == null
    val size = if (dot) height * GLYPH else height
    Box(
        modifier
            .testTag("badge")
            .semantics { hideFromAccessibility() }
            .then(if (dot) Modifier.size(size) else Modifier.height(size).defaultMinSize(minWidth = minWidth(style.shape, size)))
            .then(if (glow != null) Modifier.shadow(elevation, shape, clip = false, ambientColor = glow, spotColor = glow) else Modifier)
            .background(style.fill, shape)
            .then(style.border?.let { Modifier.border(1.dp, it, shape) } ?: Modifier)
            .then(if (style.skin == BadgeSkin.BEVEL) Modifier.bevelEdges(size) else Modifier)
            .padding(horizontal = if (dot) 0.dp else hPadding(style.shape, size)),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.testTag("badge-${style.skin.tag}")) {
            if (text != null) BadgeText(if (style.skin == BadgeSkin.BRACKET) "[$text]" else text, style, size * GLYPH)
        }
    }
}

/** Just the count of [count] in [style]'s lettering (font, LED or pixel digits), [glyph] tall; nothing for a dot. */
@Composable
fun BadgeLabel(count: Int, style: BadgeStyle, glyph: Dp) {
    val text = badgeText(count, style.settings.content) ?: return
    BadgeText(if (style.skin == BadgeSkin.BRACKET) "[$text]" else text, style, glyph)
}

@Composable
private fun BadgeText(text: String, style: BadgeStyle, glyph: Dp) {
    val px = with(LocalDensity.current) { glyph.toPx() }
    when (style.skin) {
        BadgeSkin.LED, BadgeSkin.PIXEL -> {
            val led = style.skin == BadgeSkin.LED
            val w = digitsWidth(text, px, if (led) LED_GLYPH_WIDTH else PIXEL_GLYPH_WIDTH)
            val wDp = with(LocalDensity.current) { w.toDp() }
            Canvas(Modifier.size(wDp, glyph)) {
                if (led) drawLed(text, Offset.Zero, size.height, style.text) else drawPixels(text, Offset.Zero, size.height, style.text)
            }
        }
        else -> {
            val mono = style.skin == BadgeSkin.TERMINAL || style.skin == BadgeSkin.BRACKET
            val fontSize = with(LocalDensity.current) { glyph.toSp() }
            BasicText(
                text,
                style = TextStyle(
                    color = style.text,
                    fontSize = fontSize,
                    lineHeight = fontSize,
                    fontWeight = FontWeight.Bold,
                    fontFamily = if (mono) RewindTheme.current.body else null,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun glowElevation(pulse: Boolean, height: Dp): Dp {
    if (!pulse) return height * 0.35f
    val t by rememberInfiniteTransition(label = "badge-pulse").animateFloat(
        initialValue = 0.25f, targetValue = 0.6f,
        animationSpec = infiniteRepeatable(tween(PULSE_MS), RepeatMode.Reverse), label = "badge-glow",
    )
    return height * t
}

private fun shapeOf(style: BadgeStyle, height: Dp): Shape = when (style.shape) {
    BadgeShape.CIRCLE -> RoundedCornerShape(50)
    BadgeShape.SQUARE -> if (style.skin == BadgeSkin.CUSTOM) RoundedCornerShape(22) else RectangleShape
    BadgeShape.HEXAGON -> GenericShape { s, _ ->
        val inset = s.height * 0.3f
        moveTo(inset, 0f); lineTo(s.width - inset, 0f); lineTo(s.width, s.height / 2)
        lineTo(s.width - inset, s.height); lineTo(inset, s.height); lineTo(0f, s.height / 2); close()
    }
    BadgeShape.DIAMOND -> GenericShape { s, _ ->
        moveTo(s.width / 2, 0f); lineTo(s.width, s.height / 2); lineTo(s.width / 2, s.height); lineTo(0f, s.height / 2); close()
    }
}

// Hexagons and diamonds lose their sides to the slant, so they need more room around the text.
private fun minWidth(shape: BadgeShape, h: Dp): Dp = when (shape) {
    BadgeShape.DIAMOND -> h * 1.3f
    BadgeShape.HEXAGON -> h * 1.15f
    else -> h
}

private fun hPadding(shape: BadgeShape, h: Dp): Dp = when (shape) {
    BadgeShape.DIAMOND -> h * 0.55f
    BadgeShape.HEXAGON -> h * 0.4f
    else -> h * 0.26f
}

private val BEVEL_LIGHT = Color.White
private val BEVEL_DARK = Color(0xFF404040)

/** Raised Windows-95 edges: light top and left, dark bottom and right. */
private fun Modifier.bevelEdges(height: Dp) = drawWithContent {
    drawContent()
    val w = (height * 0.1f).toPx().coerceAtLeast(1f)
    drawLine(BEVEL_LIGHT, Offset(0f, w / 2), Offset(size.width, w / 2), w)
    drawLine(BEVEL_LIGHT, Offset(w / 2, 0f), Offset(w / 2, size.height), w)
    drawLine(BEVEL_DARK, Offset(0f, size.height - w / 2), Offset(size.width, size.height - w / 2), w)
    drawLine(BEVEL_DARK, Offset(size.width - w / 2, 0f), Offset(size.width - w / 2, size.height), w)
}

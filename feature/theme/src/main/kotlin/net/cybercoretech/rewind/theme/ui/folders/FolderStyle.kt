package net.cybercoretech.rewind.theme.ui.folders

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.model.FolderColor
import net.cybercoretech.rewind.model.FolderEffect
import net.cybercoretech.rewind.model.FolderLook
import net.cybercoretech.rewind.model.FolderOutline
import net.cybercoretech.rewind.model.FolderShape
import net.cybercoretech.rewind.theme.ui.drawScanlines

/** What a folder's background is drawn with: a [FolderLook] resolved against the pack's colours. */
data class FolderStyle(
    val shape: FolderShape,
    val fill: Color,
    val outlineWidth: Dp,
    val outlineColor: Color,
    val effect: FolderEffect,
    val glowColor: Color,
)

/** THEME takes [text] for the fill, [accent] for the outline and [glow] for the glow; CUSTOM uses its colour for all three. */
fun resolveFolderStyle(look: FolderLook, text: Color, accent: Color, glow: Color): FolderStyle {
    val custom = if (look.color == FolderColor.CUSTOM) parseHex(look.customColor) else null
    val alpha = look.opacity / 100f
    return FolderStyle(
        shape = look.shape,
        fill = (custom ?: text).copy(alpha = alpha),
        outlineWidth = when (look.outline) {
            FolderOutline.NONE -> 0.dp
            FolderOutline.THIN -> 1.dp
            FolderOutline.THICK -> 2.5.dp
        },
        outlineColor = custom ?: accent,
        effect = look.effect,
        glowColor = custom ?: glow,
    )
}

/** The outline of a folder [size] across; ROUNDED keeps the 22 % corner folders always had. */
fun FolderShape.toShape(size: Dp): Shape = when (this) {
    FolderShape.ROUNDED -> RoundedCornerShape(size * 0.22f)
    FolderShape.CIRCLE -> CircleShape
    FolderShape.SQUIRCLE -> RoundedCornerShape(size * 0.36f)
    FolderShape.SQUARE -> RoundedCornerShape(size * 0.06f)
    else -> RoundedCornerShape(size * 0.22f) // drawn in Task 2
}

/** Draws the folder background: effect behind, fill, effect inside (clipped to the shape), outline. Static: nothing animates. */
fun Modifier.folderBackground(style: FolderStyle, size: Dp): Modifier {
    val shape = style.shape.toShape(size)
    val lifted = if (style.effect == FolderEffect.SHADOW) shadow(6.dp, shape, clip = false) else this
    return lifted.drawBehind {
        val outline = shape.createOutline(this.size, layoutDirection, this)
        if (style.effect == FolderEffect.GLOW) {
            for ((width, alpha) in GLOW_RINGS) drawOutline(outline, style.glowColor.copy(alpha = alpha), style = Stroke(width.toPx()))
        }
        drawOutline(outline, style.fill)
        val clip = Path().apply { addOutline(outline) }
        when (style.effect) {
            FolderEffect.SCANLINES -> clipPath(clip) { drawScanlines() }
            FolderEffect.BEVEL -> clipPath(clip) {
                val edge = BEVEL.toPx()
                // An outline shifted down-right shows only along the top-left edges once clipped, and the reverse.
                translate(edge / 2, edge / 2) { drawOutline(outline, Color.White.copy(alpha = 0.5f), style = Stroke(edge)) }
                translate(-edge / 2, -edge / 2) { drawOutline(outline, Color.Black.copy(alpha = 0.4f), style = Stroke(edge)) }
            }
            else -> Unit
        }
        if (style.outlineWidth > 0.dp) drawOutline(outline, style.outlineColor, style = Stroke(style.outlineWidth.toPx()))
    }
}

private val GLOW_RINGS = listOf(6.dp to 0.1f, 4.dp to 0.2f, 2.dp to 0.35f)
private val BEVEL = 2.dp

private fun parseHex(hex: String): Color? =
    hex.removePrefix("#").takeIf { it.length == 6 }?.toLongOrNull(16)?.let { Color(0xFF000000 or it) }

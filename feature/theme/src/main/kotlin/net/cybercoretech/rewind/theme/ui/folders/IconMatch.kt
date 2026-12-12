package net.cybercoretech.rewind.theme.ui.folders

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import net.cybercoretech.rewind.model.IconChoice
import net.cybercoretech.rewind.theme.FrameShape
import net.cybercoretech.rewind.theme.ui.RewindTheme

/** What Match icons follows: the icon style in use, and the phone's adaptive icon mask (100 × 100), when it could be read. */
data class IconMatch(val choice: IconChoice, val mask: android.graphics.Path?)

/** Provided by the app; the default matches the Rewind style with no mask. */
val LocalIconMatch = staticCompositionLocalOf { IconMatch(IconChoice.Rewind, null) }

/** Size of the space the system icon mask is drawn in. */
private const val MASK_SPACE = 100f

/**
 * The shape app icons are drawn in. Styles that draw icons in the pack's [frame] (Rewind, icon packs) take the frame;
 * System and the retro styles take the phone's mask, or Rounded when there is none. A bevel frame counts as Square.
 */
fun matchedFolderShape(match: IconMatch, frame: FrameShape): Shape = when (match.choice) {
    IconChoice.System, IconChoice.Retro80, IconChoice.Retro90 -> match.mask?.let(::maskShape) ?: RoundedCornerShape(22)
    IconChoice.Rewind, is IconChoice.External -> when (frame) {
        FrameShape.SQUIRCLE -> RoundedCornerShape(36)
        FrameShape.SQUARE, FrameShape.BEVEL -> RoundedCornerShape(6)
        FrameShape.CIRCLE -> CircleShape
    }
}

private fun maskShape(mask: android.graphics.Path): Shape {
    val copy = android.graphics.Path(mask)
    return CachedPathShape { size ->
        val scaled = android.graphics.Path(copy)
        scaled.transform(android.graphics.Matrix().apply { setScale(size.width / MASK_SPACE, size.height / MASK_SPACE) })
        addPath(scaled.asComposePath())
    }
}

/** The matched shape for the current icon style and pack, kept while they stay the same (so its outline cache lasts). */
@Composable
fun rememberMatchedFolderShape(): Shape {
    val match = LocalIconMatch.current
    val frame = RewindTheme.current.pack.icons.frame
    return remember(match, frame) { matchedFolderShape(match, frame) }
}

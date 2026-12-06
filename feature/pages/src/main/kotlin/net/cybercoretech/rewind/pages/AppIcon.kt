// Vendored from Ghostdeck 34bb178:app/src/main/kotlin/net/cybercoretech/ghostdeck/home/AppIcon.kt
// Adapted: Spectral/purpose styling, tokens, motion policy, badges, swipe-up actions, shortcuts and folders
// removed. A plain system icon (via IconLoader) in a rounded tile, a label, tap with launch bounds.
package net.cybercoretech.rewind.pages

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.badges.LocalBadges
import net.cybercoretech.rewind.theme.ui.badges.badgeDescription
import net.cybercoretech.rewind.theme.ui.badges.badgeState

private const val UNAVAILABLE_ALPHA = 0.4f

/** Colour of the soft dark halo behind light home text, so it reads on any wallpaper (as Launcher3 does). */
val HomeShadowColor = Color.Black.copy(alpha = 0.6f)

/** The soft shadow alone, for home text whose colour and size the caller sets. */
@Composable
fun homeShadow(): TextStyle {
    val density = LocalDensity.current.density
    return TextStyle(shadow = Shadow(HomeShadowColor, offset = Offset(0f, 1f * density), blurRadius = 4f * density))
}

/** Home label text; the shadow (1 dp down, 4 dp blur; [density] converts to the px Shadow wants) keeps it legible. */
fun homeLabelStyle(color: Color, density: Float = 1f, halo: Boolean = true): TextStyle = TextStyle(
    color = color, fontSize = 11.sp,
    shadow = if (halo) Shadow(HomeShadowColor, offset = Offset(0f, 1f * density), blurRadius = 4f * density) else null,
)

/** The tag a tile of [key] carries, for tests. */
fun AppKey.tileTag(): String = "item-$packageName/$className/$userSerial"

/** One app tile: icon in a rounded tile, optional label, tap that reports where it was for the launch animation. */
@Composable
fun AppIcon(
    key: AppKey,
    label: String,
    iconSize: Dp,
    showLabel: Boolean,
    available: Boolean,
    icons: IconLoader,
    onTap: (android.graphics.Rect?) -> Unit,
    modifier: Modifier = Modifier,
    /** A long press (the drawer's app menu); null leaves the tile with a plain tap. */
    onLongPress: (() -> Unit)? = null,
    /** The label colour; the active pack's home text unless the tile sits on a sheet or the drawer. */
    labelColor: Color = RewindTheme.current.tokens.text,
    /** True when the tile sits on a panel (sheet or drawer): its label uses the surface text and needs no halo. */
    onPanel: Boolean = false,
    /** False when a parent owns the tap and long press (the dock's reorder slot); the tile then handles neither. */
    interactive: Boolean = true,
    /** Notifications waiting for the badge; null reads the count from [LocalBadges]. */
    badgeCount: Int? = null,
) {
    // The coordinates are kept as a plain reference and turned into a Rect only when a tap needs it.
    val coords = remember { CoordsHolder() }
    val badges = LocalBadges.current
    val count = if (badges.settings.enabled) badgeCount ?: badges.countOf(key) else 0
    Box(
        modifier
            .testTag(key.tileTag())
            .alpha(if (available) 1f else UNAVAILABLE_ALPHA)
            .onGloballyPositioned { coords.layout = it }
            // Icon-only tiles (the dock) still need a name for screen readers; a labelled tile reads its label, and
            // a badge adds its count to either.
            .then(
                when {
                    !showLabel -> Modifier.semantics {
                        contentDescription = if (count > 0) badgeDescription(label, count, badges.settings.content) else label
                    }
                    count > 0 -> Modifier.semantics { stateDescription = badgeState(count, badges.settings.content) }
                    else -> Modifier
                },
            )
            .then(if (interactive) Modifier.combinedClickable(onLongClick = onLongPress) { onTap(coords.windowRect()) } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            BadgedImage(key, iconSize, icons, count)
            if (showLabel) {
                Text(
                    label,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp),
                    style = homeLabelStyle(color = labelColor, density = LocalDensity.current.density, halo = !onPanel)
                        .let { it.copy(fontSize = it.fontSize * LocalHomeScale.current.label) },
                    fontFamily = RewindTheme.current.body,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private class CoordsHolder {
    var layout: LayoutCoordinates? = null

    fun windowRect(): android.graphics.Rect? =
        layout?.takeIf { it.isAttached }?.boundsInWindow()?.let {
            android.graphics.Rect(it.left.toInt(), it.top.toInt(), it.right.toInt(), it.bottom.toInt())
        }
}

/** The system icon of [key] in a rounded tile. Loads off the main thread; the tile is empty until it lands. */
@Composable
fun AppImage(key: AppKey, size: Dp, icons: IconLoader) {
    val px = with(LocalDensity.current) { size.roundToPx() }
    val generation by icons.generation.collectAsState()
    val bitmap by produceState<ImageBitmap?>(null, key, px, generation) {
        value = withContext(Dispatchers.Default) { icons.load(key, px) }
    }
    // A framed icon draws its own tile; behind it the faint tile would show through the frame's transparent corners.
    val tile = if (icons.drawsOwnTile) Modifier else Modifier.background(RewindTheme.current.tokens.text.copy(alpha = 0.08f), RoundedCornerShape(size * 0.22f))
    Box(Modifier.size(size).then(tile)) {
        bitmap?.let { Image(it, contentDescription = null, modifier = Modifier.size(size)) }
    }
}

package net.cybercoretech.rewind.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.BadgeSettings
import net.cybercoretech.rewind.model.BadgeType
import net.cybercoretech.rewind.model.Corner
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.badges.Badge
import net.cybercoretech.rewind.theme.ui.badges.BadgeLabel
import net.cybercoretech.rewind.theme.ui.badges.BadgeStyle
import net.cybercoretech.rewind.theme.ui.badges.LocalBadges
import net.cybercoretech.rewind.theme.ui.badges.badgeHeight
import net.cybercoretech.rewind.theme.ui.badges.resolveBadgeStyle

/** How far a corner bubble sticks out past the tile, as a share of the badge height. */
private const val OVERHANG = 0.3f
private const val UNDERBAR_GAP = 0.15f
private const val UNDERBAR_THICKNESS = 0.18f
private const val TILE_CORNER = 0.22f

/** [AppImage] of [key] with its badge for [count] waiting (none at 0). */
@Composable
fun BadgedImage(key: AppKey, size: Dp, icons: IconLoader, count: Int) {
    BadgeFrame(count, size) { AppImage(key, size, icons) }
}

/**
 * A tile of [iconSize] drawn by [content], with the badge for [count] placed by the badge settings. When the
 * settings put anything below the tile, room for it is kept even at count 0, so labels never jump when a
 * notification arrives.
 */
@Composable
fun BadgeFrame(count: Int, iconSize: Dp, content: @Composable () -> Unit) {
    val settings = LocalBadges.current.settings
    val h = badgeHeight(iconSize, settings.size)
    val reserve = if (settings.enabled) bottomReserve(settings, h) else 0.dp
    Box(Modifier.padding(bottom = reserve)) {
        Box(Modifier.size(iconSize).testTag("badge-host")) {
            content()
            if (settings.enabled && count > 0) {
                val theme = RewindTheme.current
                val style = resolveBadgeStyle(settings, theme.pack, count, theme.reducedMotion)
                Placed(count, style, settings, iconSize, h)
            }
        }
    }
}

@Composable
private fun BoxScope.Placed(count: Int, style: BadgeStyle, settings: BadgeSettings, iconSize: Dp, h: Dp) {
    val tileShape = RoundedCornerShape(iconSize * TILE_CORNER)
    when (settings.type) {
        BadgeType.BUBBLE -> {
            val (x, y) = outward(settings.corner, h * OVERHANG)
            Badge(count, style, h, Modifier.align(alignmentOf(settings.corner)).offset(x, y))
        }
        BadgeType.RING -> {
            Box(Modifier.matchParentSize().testTag("badge-ring").semantics { hideFromAccessibility() }.border(2.dp, style.accent, tileShape))
            Badge(count, style, h, Modifier.align(Alignment.BottomCenter).offset(y = h / 2))
        }
        BadgeType.RIBBON -> Box(Modifier.matchParentSize().clip(tileShape)) {
            // A band across the corner, centred a quarter of the tile in from it.
            val angle = if (settings.corner == Corner.TOP_RIGHT || settings.corner == Corner.BOTTOM_LEFT) 45f else -45f
            Box(Modifier.align(alignmentOf(settings.corner)).size(iconSize / 2)) {
                Box(
                    Modifier.align(Alignment.Center).requiredSize(iconSize * 0.9f, h)
                        .graphicsLayer { rotationZ = angle }
                        .testTag("badge").semantics { hideFromAccessibility() }
                        .background(style.fill),
                    contentAlignment = Alignment.Center,
                ) { BadgeLabel(count, style, h * 0.62f) }
            }
        }
        BadgeType.UNDERBAR -> {
            val thick = maxOf(h * UNDERBAR_THICKNESS, 3.dp)
            Box(
                Modifier.align(Alignment.BottomCenter).offset(y = h * UNDERBAR_GAP + thick)
                    .size(iconSize * 0.7f, thick)
                    .testTag("badge").semantics { hideFromAccessibility() }
                    .background(style.accent, RoundedCornerShape(50)),
            )
        }
    }
}

/** Space below the tile that the badge can reach, for a badge [h] tall. */
private fun bottomReserve(s: BadgeSettings, h: Dp): Dp = when (s.type) {
    BadgeType.BUBBLE -> if (s.corner == Corner.BOTTOM_LEFT || s.corner == Corner.BOTTOM_RIGHT) h * OVERHANG else 0.dp
    BadgeType.RING -> h / 2
    BadgeType.UNDERBAR -> h * UNDERBAR_GAP + maxOf(h * UNDERBAR_THICKNESS, 3.dp)
    BadgeType.RIBBON -> 0.dp
}

private fun alignmentOf(c: Corner): Alignment = when (c) {
    Corner.TOP_LEFT -> Alignment.TopStart
    Corner.TOP_RIGHT -> Alignment.TopEnd
    Corner.BOTTOM_LEFT -> Alignment.BottomStart
    Corner.BOTTOM_RIGHT -> Alignment.BottomEnd
}

/** The offset that pushes a badge [d] outward past corner [c]. */
private fun outward(c: Corner, d: Dp): Pair<Dp, Dp> = when (c) {
    Corner.TOP_LEFT -> -d to -d
    Corner.TOP_RIGHT -> d to -d
    Corner.BOTTOM_LEFT -> -d to d
    Corner.BOTTOM_RIGHT -> d to d
}

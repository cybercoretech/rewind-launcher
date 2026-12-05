// Adapted from Ghostdeck 34bb178:app/src/main/kotlin/net/cybercoretech/ghostdeck/home/PageGrid.kt
// (folder handling) with the rest of the folder UI written fresh: Ghostdeck's folder sheet is tied to its
// Spectral tokens and edit mode, so only the idea (tile previews up to four icons, sheet lists the apps) is kept.
package net.cybercoretech.rewind.pages.grid

import net.cybercoretech.rewind.pages.swallowHorizontalDrags
import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import net.cybercoretech.rewind.pages.BadgeFrame
import net.cybercoretech.rewind.theme.ui.badges.LocalBadges
import net.cybercoretech.rewind.theme.ui.badges.badgeState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.pages.R
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.pages.AppIcon
import net.cybercoretech.rewind.pages.AppImage
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.consumeNestedScrollLeftovers
import net.cybercoretech.rewind.pages.grid.edit.consumingLongPress
import net.cybercoretech.rewind.pages.homeLabelStyle
import net.cybercoretech.rewind.pages.PanelTitle
import net.cybercoretech.rewind.theme.ui.PackPanel
import net.cybercoretech.rewind.theme.ui.RewindTheme

/** A folder on the grid: a 2x2 preview of up to four of its [visible] apps and, optionally, its title. */
@Composable
internal fun FolderTile(
    folder: FolderItem,
    visible: List<AppEntry>,
    iconSize: Dp,
    showLabel: Boolean,
    icons: IconLoader,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.grid_folder_description, folder.title, pluralStringResource(R.plurals.grid_apps, visible.size, visible.size))
    val badges = LocalBadges.current
    // The folder's badge is the total of its apps', capped like one app's.
    val count = if (badges.settings.enabled) visible.sumOf { badges.countOf(it.key).toLong() }.coerceAtMost(999L).toInt() else 0
    Box(
        modifier.testTag("folder-${folder.id}")
            .semantics {
                role = Role.Button
                contentDescription = description
                if (count > 0) stateDescription = badgeState(count, badges.settings.content)
            }
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            val mini = iconSize * 0.42f
            BadgeFrame(count, iconSize) {
                Column(
                    Modifier.size(iconSize).background(RewindTheme.current.tokens.text.copy(alpha = 0.12f), RoundedCornerShape(iconSize * 0.22f)),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    visible.take(4).chunked(2).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            row.forEach { Box(Modifier.testTag("folder-preview-icon")) { AppImage(it.key, mini, icons) } }
                        }
                    }
                }
            }
            if (showLabel) {
                Text(
                    folder.title,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp),
                    style = homeLabelStyle(color = RewindTheme.current.tokens.text, density = LocalDensity.current.density),
                    fontFamily = RewindTheme.current.body,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * The open folder: its [title] and its [apps] (the caller passes only the visible ones) over a scrim. A tap on an
 * app launches it with its bounds; Back or a tap on the scrim calls [onDismiss].
 */
@Composable
internal fun FolderSheet(
    title: String,
    apps: List<AppEntry>,
    icons: IconLoader,
    onLaunch: (AppKey, Rect?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    /** A long press on an app (it does not also launch it); the page offers moves and "Remove from folder". */
    onAppLongPress: (AppKey) -> Unit = {},
    /** Put the first app where the second one is (a move left, right, or a drag). */
    onMove: (AppKey, AppKey) -> Unit = { _, _ -> },
    /** TalkBack's "Remove from folder". */
    onRemove: (AppKey) -> Unit = {},
) {
    val moveLeft = stringResource(R.string.grid_menu_move_left)
    val moveRight = stringResource(R.string.grid_menu_move_right)
    val removeLabel = stringResource(R.string.grid_menu_remove_from_folder)
    BackHandler(onBack = onDismiss)
    val closeLabel = stringResource(R.string.grid_close_folder)
    val tokens = RewindTheme.current.tokens
    Box(modifier.fillMaxSize().consumeNestedScrollLeftovers(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxSize().testTag("folder-scrim").background(tokens.background.copy(alpha = 0.55f))
                .semantics { role = Role.Button; contentDescription = closeLabel }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                .swallowHorizontalDrags(),
        )
        PackPanel(Modifier.testTag("folder-sheet").padding(24.dp).fillMaxWidth(), title = title) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PanelTitle(title, size = 16.sp)
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(88.dp),
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(apps, key = { _, it -> it.key.toString() }) { i, app ->
                        val actions = buildList {
                            if (i > 0) add(CustomAccessibilityAction(moveLeft) { onMove(app.key, apps[i - 1].key); true })
                            if (i < apps.lastIndex) add(CustomAccessibilityAction(moveRight) { onMove(app.key, apps[i + 1].key); true })
                            add(CustomAccessibilityAction(removeLabel) { onRemove(app.key); true })
                        }
                        AppIcon(
                            key = app.key, label = app.label, iconSize = 48.dp, showLabel = true, available = true,
                            icons = icons, onTap = { onLaunch(app.key, it) },
                            labelColor = tokens.surfaceText,
                            onPanel = true,
                            modifier = Modifier.size(width = 88.dp, height = 80.dp)
                                .consumingLongPress { onAppLongPress(app.key) }
                                .semantics { role = Role.Button; contentDescription = app.label; customActions = actions },
                        )
                    }
                }
            }
        }
    }
}

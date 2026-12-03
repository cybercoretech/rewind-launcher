// Adapted from Ghostdeck 34bb178:app/src/main/kotlin/net/cybercoretech/ghostdeck/home/PageGrid.kt
// Adapted: whole-cell placement became half-cell Cell(x, y, w, h); Spectral/purpose styling, tile environment,
// geometry registry, cell-outline debug aid and all edit code removed. Folder state is owned here.
package net.cybercoretech.rewind.pages.grid

import android.graphics.Rect
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.pages.AppIcon
import net.cybercoretech.rewind.pages.IconLoader

private val MaxIcon = 56.dp
private val MinTarget = 48.dp
private const val IconFraction = 0.6f

/**
 * The grid page: free-placed icons and folders on a half-cell grid (a [GridContent.columns] x [GridContent.rows]
 * grid has twice that many half-cells). A tap launches an app with its bounds or opens a folder.
 *
 * An [AppItem] whose key is not in [apps] (paused or locked profile) draws nothing but keeps its cell, so
 * neighbours never reflow. [editing] is accepted for the editing gestures and is ignored for now. The page owns
 * which folder is open; opening one also reports it through [onOpenFolder]. The only edit event emitted so far is
 * [GridEditEvent.LongPressEmpty]. The folder closes when [active] turns false (the page was left) or when
 * [closeFolderSignal] changes (Home pressed). Each tile's touch layer is at least 48 dp. Drags are never consumed, so the surrounding pager still swipes over icons.
 */
@Composable
fun GridPage(
    content: GridContent,
    apps: Map<AppKey, AppEntry>,
    editing: Boolean,
    onLaunch: (AppKey, Rect?) -> Unit,
    onOpenFolder: (String) -> Unit,
    onEditEvent: (GridEditEvent) -> Unit,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true,
    icons: IconLoader = IconLoader.None,
    active: Boolean = true,
    closeFolderSignal: Int = 0,
) {
    var openFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    val openFolder = content.items.filterIsInstance<FolderItem>().firstOrNull { it.id == openFolderId }
    // A folder that left the content must not pop open again if its id comes back.
    LaunchedEffect(openFolder == null) { if (openFolder == null) openFolderId = null }
    // Leaving the page closes the folder.
    LaunchedEffect(active) { if (!active) openFolderId = null }
    // Any change of the signal (Home pressed) closes it; the first value is just the starting point.
    var seenSignal by remember { mutableIntStateOf(closeFolderSignal) }
    LaunchedEffect(closeFolderSignal) {
        if (closeFolderSignal != seenSignal) {
            seenSignal = closeFolderSignal
            openFolderId = null
        }
    }
    val currentOnEditEvent by rememberUpdatedState(onEditEvent)
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxSize()) {
        // One half-cell in px; a Cell(x, y, w, h) covers x*subW, y*subH, w*subW, h*subH.
        val subW = constraints.maxWidth.toFloat() / (content.columns * 2)
        val subH = constraints.maxHeight.toFloat() / (content.rows * 2)
        val rects = content.items.map { it.id to it.cell.rect(subW, subH) }
        val currentRects by rememberUpdatedState(rects)
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxSize().testTag("page-grid").pointerInput(Unit) {
                detectTapGestures(onLongPress = { at ->
                    if (currentRects.none { (_, r) -> r.contains(at) }) currentOnEditEvent(GridEditEvent.LongPressEmpty)
                })
            },
        ) {
            content.items.forEach { item ->
                // Keyed by item id: a tile's state moves with the item, not with the slot.
                key(item.id) {
                    val r = rects.first { it.first == item.id }.second
                    val w = with(density) { r.width.toDp() }
                    val h = with(density) { r.height.toDp() }
                    // The touch layer is at least 48 dp: it grows around the tile, the drawn bounds stay r.
                    val minPx = with(density) { MinTarget.toPx() }
                    val padX = maxOf(0f, (minPx - r.width) / 2)
                    val padY = maxOf(0f, (minPx - r.height) / 2)
                    val tile = Modifier
                        .offset { IntOffset((r.left - padX).roundToInt(), (r.top - padY).roundToInt()) }
                        .minimumInteractiveComponentSize()
                        .size(w, h)
                    val iconSize = minOf(w * IconFraction, h * IconFraction, MaxIcon)
                    when (item) {
                        is AppItem -> apps[item.key]?.let { app ->
                            AppIcon(
                                key = app.key, label = app.label, iconSize = iconSize, showLabel = showLabels,
                                available = true, icons = icons, onTap = { onLaunch(app.key, it) },
                                modifier = tile.semantics {
                                    role = Role.Button
                                    if (showLabels) contentDescription = app.label
                                },
                            )
                        }
                        is FolderItem -> {
                            val visible = item.apps.mapNotNull { apps[it] }
                            FolderTile(
                                folder = item, visible = visible, iconSize = iconSize, showLabel = showLabels,
                                icons = icons, modifier = tile,
                                onTap = {
                                    openFolderId = item.id
                                    onOpenFolder(item.id)
                                },
                            )
                        }
                    }
                }
            }
        }
        openFolder?.let { folder ->
            FolderSheet(
                title = folder.title,
                apps = folder.apps.mapNotNull { apps[it] },
                icons = icons,
                onLaunch = { key, bounds ->
                    openFolderId = null
                    onLaunch(key, bounds)
                },
                onDismiss = { openFolderId = null },
            )
        }
    }
}

private fun net.cybercoretech.rewind.model.Cell.rect(subW: Float, subH: Float) =
    androidx.compose.ui.geometry.Rect(x * subW, y * subH, (x + w) * subW, (y + h) * subH)

private fun androidx.compose.ui.geometry.Rect.contains(p: Offset) = p.x in left..right && p.y in top..bottom

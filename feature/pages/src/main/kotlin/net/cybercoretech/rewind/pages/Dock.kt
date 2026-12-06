// Vendored from Ghostdeck 34bb178:app/src/main/kotlin/net/cybercoretech/ghostdeck/home/Dock.kt
// Adapted: glass surface, TileEnv, edit-mode drop geometry and the Ghostdeck Dock model removed; takes plain keys.
package net.cybercoretech.rewind.pages

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.pages.reorder.rememberReorderState
import net.cybercoretech.rewind.pages.reorder.reorderable

private val DOCK_ICON = 48.dp

/**
 * Whole-slot dock. Draws nothing for an empty dock. A long press lifts an icon to drag it along the dock
 * ([onMove] reports its index before and after); released without a drag it opens [onOptions]. TalkBack gets the
 * same through Options and Move left / Move right actions.
 */
@Composable
fun Dock(
    keys: List<AppKey>,
    apps: Map<AppKey, AppEntry>,
    icons: IconLoader,
    onLaunch: (AppKey, android.graphics.Rect?) -> Unit,
    modifier: Modifier = Modifier,
    onMove: (from: Int, to: Int) -> Unit = { _, _ -> },
    onOptions: (AppKey) -> Unit = {},
) {
    if (keys.isEmpty()) return
    val reorderState = rememberReorderState()
    val optionsLabel = stringResource(R.string.list_row_options)
    val moveLeftLabel = stringResource(R.string.move_left)
    val moveRightLabel = stringResource(R.string.move_right)
    Row(modifier.testTag("dock").fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).height(68.dp)) {
        keys.forEachIndexed { index, key ->
            // Keyed by app, so a slot's remembered state (its icon, its measured width) moves with it on reorder.
            key(key) {
                var extentPx by remember { mutableFloatStateOf(0f) }
                val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
                Box(
                    Modifier.weight(1f).fillMaxSize()
                        // The slot is the merged node, so it carries the tile's tag.
                        .testTag(key.tileTag())
                        .onGloballyPositioned { coords[0] = it }
                        .onSizeChanged { extentPx = it.width.toFloat() }
                        .semantics {
                            // The click handler's long click is a no-op that only serves the pointer path (the options
                            // open on release); this outer action wins for TalkBack's long click and opens them at once.
                            onLongClick(label = optionsLabel) { onOptions(key); true }
                            customActions = buildList {
                                add(CustomAccessibilityAction(optionsLabel) { onOptions(key); true })
                                if (index > 0) add(CustomAccessibilityAction(moveLeftLabel) { onMove(index, index - 1); true })
                                if (index < keys.size - 1) add(CustomAccessibilityAction(moveRightLabel) { onMove(index, index + 1); true })
                            }
                        }
                        // The long press belongs to the reorder gesture below, so the click handler claims it with a
                        // no-op: otherwise releasing would count as a tap and launch the app.
                        .combinedClickable(role = Role.Button, onLongClick = {}) {
                            val bounds = coords[0]?.takeIf { it.isAttached }?.boundsInWindow()?.let {
                                android.graphics.Rect(it.left.toInt(), it.top.toInt(), it.right.toInt(), it.bottom.toInt())
                            }
                            onLaunch(key, bounds)
                        }
                        .reorderable(
                            index, keys.size, Orientation.Horizontal, extentPx, reorderState,
                            onMove = onMove,
                            onLongPressNoMove = { onOptions(key) },
                        ),
                ) {
                    AppIcon(
                        key = key,
                        label = apps[key]?.label ?: key.packageName.substringAfterLast('.'),
                        iconSize = DOCK_ICON * LocalHomeScale.current.icon,
                        showLabel = false,
                        // Before the first catalog snapshot nothing is known, so nothing is dimmed.
                        available = apps.isEmpty() || key in apps,
                        icons = icons,
                        onTap = {},
                        interactive = false,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

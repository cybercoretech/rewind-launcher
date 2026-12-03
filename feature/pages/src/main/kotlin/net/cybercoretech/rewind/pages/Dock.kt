// Vendored from Ghostdeck 34bb178:app/src/main/kotlin/net/cybercoretech/ghostdeck/home/Dock.kt
// Adapted: glass surface, TileEnv, edit-mode drop geometry and the Ghostdeck Dock model removed; takes plain keys.
package net.cybercoretech.rewind.pages

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.model.AppKey

private val DOCK_ICON = 48.dp

/** Whole-slot dock. Draws nothing for an empty dock. */
@Composable
fun Dock(
    keys: List<AppKey>,
    apps: Map<AppKey, AppEntry>,
    icons: IconLoader,
    onLaunch: (AppKey, android.graphics.Rect?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (keys.isEmpty()) return
    Row(modifier.testTag("dock").fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).height(68.dp)) {
        keys.forEach { key ->
            Box(Modifier.weight(1f).fillMaxSize()) {
                AppIcon(
                    key = key,
                    label = apps[key]?.label ?: key.packageName.substringAfterLast('.'),
                    iconSize = DOCK_ICON,
                    showLabel = false,
                    // Before the first catalog snapshot nothing is known, so nothing is dimmed.
                    available = apps.isEmpty() || key in apps,
                    icons = icons,
                    onTap = { onLaunch(key, it) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

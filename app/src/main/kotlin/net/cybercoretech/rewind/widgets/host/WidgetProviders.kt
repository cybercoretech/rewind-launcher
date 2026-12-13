// Vendored from Ghostdeck app/src/main/kotlin/net/cybercoretech/ghostdeck/widgets/host/WidgetProviders.kt @ 9f5b23f (branch feat/m2-widgets).
package net.cybercoretech.rewind.widgets.host

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.os.UserHandle
import android.os.UserManager
import androidx.core.graphics.drawable.toBitmap
import kotlin.math.ceil

data class ProviderEntry(
    val provider: ComponentName,
    val user: UserHandle,
    val label: String,
    /** The app the provider belongs to: the group header in the picker. */
    val appLabel: String,
    val userSerial: Long,
    /** The provider's minimum size, in dp. */
    val minWidthDp: Int,
    val minHeightDp: Int,
)

/** The provider's minimum size in whole cells of [cellWidthDp] x [cellHeightDp] (at least 1x1). Returns (columns, rows). */
fun ProviderEntry.cells(cellWidthDp: Float, cellHeightDp: Float): Pair<Int, Int> =
    ceil(minWidthDp / cellWidthDp).toInt().coerceAtLeast(1) to ceil(minHeightDp / cellHeightDp).toInt().coerceAtLeast(1)

/**
 * Providers of locked or paused profiles can't be bound, so they aren't offered. Rewind's own exported widgets
 * ([ownPackage]) aren't either: inside Rewind the same kinds are in the Rewind group.
 */
fun pickableProviders(all: List<ProviderEntry>, unavailableUsers: Set<Long>, ownPackage: String? = null): List<ProviderEntry> =
    all.filter { it.userSerial !in unavailableUsers && it.provider.packageName != ownPackage }

/** What the picker needs from the system's providers; faked in tests. */
interface WidgetProviderSource {
    fun list(): List<ProviderEntry>

    /** The provider's own preview, or null when it ships none. Reads from disk: call off the main thread. */
    fun preview(entry: ProviderEntry, sizePx: Int): Bitmap?
}

/** Installed providers across every profile the launcher can see. */
class WidgetProviders(private val context: Context) : WidgetProviderSource {
    private val infos = HashMap<Pair<ComponentName, UserHandle>, AppWidgetProviderInfo>()

    override fun list(): List<ProviderEntry> {
        val manager = AppWidgetManager.getInstance(context)
        val users = context.getSystemService(UserManager::class.java)
        val pm = context.packageManager
        val apps = context.getSystemService(LauncherApps::class.java)
        val found = users.userProfiles.flatMap { user ->
            val serial = users.getSerialNumberForUser(user)
            manager.getInstalledProvidersForProfile(user).map { info ->
                synchronized(infos) { infos[info.provider to user] = info }
                ProviderEntry(
                    provider = info.provider,
                    user = user,
                    label = info.loadLabel(pm),
                    appLabel = runCatching { apps.getApplicationInfo(info.provider.packageName, 0, user).loadLabel(pm).toString() }.getOrDefault(info.provider.packageName),
                    userSerial = serial,
                    minWidthDp = info.minWidth.pxToDp(),
                    minHeightDp = info.minHeight.pxToDp(),
                )
            }
        }
        return found.sortedBy { it.label.lowercase() }
    }

    override fun preview(entry: ProviderEntry, sizePx: Int): Bitmap? {
        val info = synchronized(infos) { infos[entry.provider to entry.user] } ?: return null
        return runCatching {
            val d = info.loadPreviewImage(context, 0) ?: return@runCatching null
            val w = d.intrinsicWidth.coerceAtLeast(1)
            val h = d.intrinsicHeight.coerceAtLeast(1)
            val scale = sizePx.toFloat() / maxOf(w, h)
            d.toBitmap((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
        }.getOrNull()
    }

    /** [android.appwidget.AppWidgetProviderInfo.minWidth] is in pixels. */
    private fun Int.pxToDp(): Int = ceil(this / context.resources.displayMetrics.density).toInt()
}

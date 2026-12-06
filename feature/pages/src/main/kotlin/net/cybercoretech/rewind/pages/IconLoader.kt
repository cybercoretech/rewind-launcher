package net.cybercoretech.rewind.pages

import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.UserManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import net.cybercoretech.rewind.model.AppKey

/** Loads the system icon of an app; called off the main thread. Null when the app or its icon is unknown. */
fun interface IconLoader {
    fun load(key: AppKey, sizePx: Int): ImageBitmap?

    /** Bumps whenever previously loaded icons are stale (pack or choice changed, package updated); on-screen icons then ask again. */
    val generation: StateFlow<Int> get() = NEVER_CHANGES

    /** True when the loaded bitmaps carry their own tile (a pack frame), so [AppImage] must not draw its faint one behind them. */
    val drawsOwnTile: Boolean get() = false

    /** A loader that draws icons in [choice] without switching to it (the icon chooser's previews); none by default. */
    fun preview(choice: net.cybercoretech.rewind.model.IconChoice): IconLoader = None

    /** A loader that draws an app with the custom icon [o] (the Change icon picker); this loader by default. */
    fun withOverride(o: net.cybercoretech.rewind.model.IconOverride): IconLoader = this

    /** A folder's chosen [icon] at [sizePx], drawn without a frame; null (the folder shows its previews) by default or when missing. */
    fun folderIcon(icon: net.cybercoretech.rewind.model.FolderIcon, sizePx: Int): ImageBitmap? = null

    /** Lets go of whatever [preview] loaders kept; called when the icon chooser closes. */
    fun endPreviews() {}

    /**
     * A loader for bare icons, without the pack's frame or a retro tile (the List page's favourites). By default this
     * loader's own icons; either way no faint tile is drawn behind them.
     */
    fun bare(): IconLoader {
        val inner = this
        return object : IconLoader {
            override fun load(key: AppKey, sizePx: Int): ImageBitmap? = inner.load(key, sizePx)
            override val generation: StateFlow<Int> get() = inner.generation
            override val drawsOwnTile: Boolean get() = true
        }
    }

    companion object {
        /** Draws nothing: the tile shows its empty rounded background. */
        val None = IconLoader { _, _ -> null }
    }
}

private val NEVER_CHANGES: StateFlow<Int> = MutableStateFlow(0)

/** Icons from [LauncherApps], so work-profile apps get their badged icon. Not cached. */
class AndroidIconLoader(context: Context) : IconLoader {
    private val appContext = context.applicationContext
    private val launcherApps = appContext.getSystemService(LauncherApps::class.java)
    private val userManager = appContext.getSystemService(UserManager::class.java)

    override fun load(key: AppKey, sizePx: Int): ImageBitmap? = try {
        val user = userManager.getUserForSerialNumber(key.userSerial)
        val info = user?.let { launcherApps.getActivityList(key.packageName, it) }
            ?.firstOrNull { it.componentName.className == key.className }
        info?.getIcon(0)?.let { drawable ->
            val size = sizePx.coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(Canvas(bitmap))
            bitmap.asImageBitmap()
        }
    } catch (_: SecurityException) {
        null
    } catch (_: IllegalStateException) {
        null
    }
}

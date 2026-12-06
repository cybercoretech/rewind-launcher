package net.cybercoretech.rewind

import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.drawable.Drawable
import android.os.UserManager
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.flow.StateFlow
import net.cybercoretech.rewind.apps.AndroidAppCategories
import net.cybercoretech.rewind.apps.icons.AndroidRoleApps
import net.cybercoretech.rewind.apps.icons.AppFilterParser
import net.cybercoretech.rewind.apps.icons.IconPackRepository
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.IconChoice
import net.cybercoretech.rewind.model.IconOverride
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.ui.R as ThemeR
import net.cybercoretech.rewind.theme.ui.icons.RetroIcons
import net.cybercoretech.rewind.theme.ui.icons.ThemedIcons

private const val GLYPH_PREFIX = "rw_glyph_"

/** Builds the app's [ThemedIcons]: system icons from [LauncherApps], the glyph pack from `:feature:theme`, role apps and icon packs. */
fun themedIconsFor(context: Context): ThemedIcons {
    val app = context.applicationContext
    val launcherApps = app.getSystemService(LauncherApps::class.java)
    val userManager = app.getSystemService(UserManager::class.java)
    val resources = app.resources
    // Parsed by the first icon that needs it (icons load off the main thread), not during onCreate.
    val roleApps = AndroidRoleApps(app)
    val filter = lazy { resources.getXml(ThemeR.xml.rewind_appfilter).use { AppFilterParser.parse(it) } }
    return ThemedIcons(
        // LauncherApps hands out a new drawable per call (and badges work-profile apps).
        system = { key, _ -> systemIcon(launcherApps, userManager, key) },
        glyphDrawable = { name -> glyph(app, name) },
        filter = filter,
        roles = roleApps::resolve,
        external = IconPackRepository(app),
        retro = RetroIcons { path -> runCatching { app.assets.open(path).bufferedReader().use { it.readText() } }.getOrNull() },
        anyRole = roleApps::resolveAll,
        category = AndroidAppCategories(app)::of,
    )
}

private fun systemIcon(launcherApps: LauncherApps, userManager: UserManager, key: AppKey): Drawable? = try {
    val user = userManager.getUserForSerialNumber(key.userSerial)
    user?.let { launcherApps.getActivityList(key.packageName, it) }
        ?.firstOrNull { it.componentName.className == key.className }
        ?.getIcon(0)
} catch (_: SecurityException) {
    null
} catch (_: IllegalStateException) {
    null
}

/** `rw_glyph_<name>`, looked up by name (kept from resource shrinking by `res/raw/rewind_keep.xml`); a new drawable per call. */
@Suppress("DiscouragedApi") // glyphs are looked up by name by design
private fun glyph(context: Context, name: String): Drawable? {
    val id = context.resources.getIdentifier(GLYPH_PREFIX + name, "drawable", context.packageName)
    return if (id == 0) null else context.getDrawable(id)
}

/**
 * [IconLoader] over [ThemedIcons]. [select] records the choice before it selects, so a recomposition triggered by the
 * generation bump already sees whether frames carry their own tile.
 */
class ThemedIconLoader(private val icons: ThemedIcons) : IconLoader {
    @Volatile private var choice: IconChoice = IconChoice.Rewind

    fun select(pack: ThemePack, choice: IconChoice, overrides: Map<AppKey, IconOverride> = emptyMap()) {
        this.choice = choice
        icons.select(pack, choice, overrides)
    }

    override fun load(key: AppKey, sizePx: Int): ImageBitmap? = icons.icon(key, sizePx)
    override val generation: StateFlow<Int> get() = icons.generation
    // System shows the app's own icon unframed on the M1 faint tile; Rewind and icon packs draw their own framed tile.
    override val drawsOwnTile: Boolean get() = choice != IconChoice.System

    override fun endPreviews() = icons.endPreviews()

    override fun withOverride(o: IconOverride): IconLoader = object : IconLoader {
        override fun load(key: AppKey, sizePx: Int): ImageBitmap? = icons.custom(o, key, sizePx)
        override val generation: StateFlow<Int> get() = icons.generation
        override val drawsOwnTile: Boolean get() = choice != IconChoice.System
    }

    override fun folderIcon(icon: net.cybercoretech.rewind.model.FolderIcon, sizePx: Int): ImageBitmap? = icons.chosen(icon.source, icon.name, sizePx)

    override fun bare(): IconLoader = object : IconLoader {
        override fun load(key: AppKey, sizePx: Int): ImageBitmap? = icons.icon(key, sizePx, bare = true)
        override val generation: StateFlow<Int> get() = icons.generation
        override val drawsOwnTile: Boolean get() = true
    }

    override fun preview(choice: IconChoice): IconLoader = object : IconLoader {
        override fun load(key: AppKey, sizePx: Int): ImageBitmap? = icons.preview(choice, key, sizePx)
        override val generation: StateFlow<Int> get() = icons.generation
        override val drawsOwnTile: Boolean get() = choice != IconChoice.System
    }
}

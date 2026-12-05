// Vendored from Ghostdeck 34bb178:app/src/main/kotlin/net/cybercoretech/ghostdeck/icons/IconProvider.kt
// Adapted: also draws on IconPackIconProvider.kt (same commit). Keeps the byte-budget LruCache keyed by (AppKey, size), the
// generation counter and the CatalogEvent -> invalidate mapping; replaces the pass-through/monochrome logic with the Rewind
// glyph pack, pack frames and ADW/Nova icon packs. No monochrome-layer fallback: an unmatched app shows its own icon.
package net.cybercoretech.rewind.theme.ui.icons

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import net.cybercoretech.rewind.apps.icons.IconPackRepository
import net.cybercoretech.rewind.catalog.CatalogEvent
import net.cybercoretech.rewind.icons.matchDrawable
import net.cybercoretech.rewind.icons.matchGlyph
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.IconChoice
import net.cybercoretech.rewind.model.ICON_OWN
import net.cybercoretech.rewind.model.ICON_REWIND
import net.cybercoretech.rewind.model.IconOverride
import net.cybercoretech.rewind.model.ICON_RETRO80
import net.cybercoretech.rewind.model.ICON_RETRO90
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.ThemePack

/** The cache holds at most this many bitmap bytes (about 16 MB), however many icons that is. */
private const val CACHE_BYTES = 16 * 1024 * 1024

/**
 * Themed launcher icons for the active pack and icon choice, cached by (key, size).
 *
 * - `Rewind`: the app's glyph (exact component, same package, or role app) tinted by the pack inside the pack frame; an app
 *   without a glyph shows its own icon at 72 % inside the frame.
 * - `System`: the app's own icon, full size, no frame.
 * - `External(pkg)`: the icon pack's drawable at 72 % inside the frame; when the pack is gone, empty, or has nothing for the
 *   app, the Rewind rule applies.
 *
 * A null system drawable (locked profile, app mid-update) gives null for every choice and is never cached.
 *
 * @param system the app's own icon for a key; the second argument is the requested size in px. Called on render threads.
 * @param glyphDrawable the `rw_glyph_<name>` vector for a glyph name, or null. Must hand out a drawable that is safe to
 *   draw (a fresh instance per call, as `Resources.getDrawable` does).
 * @param filter the Rewind appfilter: (package, class) -> `rw_glyph_<name>`, in file order.
 * @param roles glyph -> package of the app that plays that role; called lazily, once per [select].
 * @param external reads installed icon packs; null renders `External` as Rewind.
 */
class ThemedIcons(
    private val system: (AppKey, Int) -> Drawable?,
    private val glyphDrawable: (String) -> Drawable?,
    /** Read when the first icon needs it (off the main thread), not when the launcher starts. */
    private val filter: Lazy<Map<Pair<String, String>, String>>,
    private val roles: () -> Map<String, String>,
    private val external: IconPackRepository?,
    maxBytes: Int = CACHE_BYTES,
    /** Draws the Retro 80s and 90s styles; null draws them as Rewind. */
    private val retro: RetroIcons? = null,
) {
    constructor(
        system: (AppKey, Int) -> Drawable?,
        glyphDrawable: (String) -> Drawable?,
        filter: Map<Pair<String, String>, String>,
        roles: () -> Map<String, String>,
        external: IconPackRepository?,
        maxBytes: Int = CACHE_BYTES,
        retro: RetroIcons? = null,
    ) : this(system, glyphDrawable, lazyOf(filter), roles, external, maxBytes, retro)

    private class Selection(
        val pack: ThemePack,
        val choice: IconChoice,
        val roles: Lazy<Map<String, String>>,
        val packFilter: Lazy<Map<Pair<String, String>, String>>,
        val overrides: Map<AppKey, IconOverride> = emptyMap(),
    ) {
        val glyphColors: List<Int> by lazy { pack.icons.glyph.map(Color::parseColor) }
    }

    private val cache = object : LruCache<Pair<AppKey, Int>, ImageBitmap>(maxBytes) {
        override fun sizeOf(key: Pair<AppKey, Int>, value: ImageBitmap) = value.width * value.height * 4
    }
    private val _generation = MutableStateFlow(0)

    /** Bumps on every invalidation and every change of pack or choice, so on-screen icons know to ask again. */
    val generation: StateFlow<Int> = _generation

    /** Bumped under the cache lock by anything that makes cached icons stale; a render that straddles a bump is not cached. */
    private val version = AtomicInteger()

    @Volatile private var selected = false
    @Volatile private var selection = newSelection(BuiltInPacks.PLAIN, IconChoice.Rewind)

    private fun resolveRoles(): Map<String, String> = runCatching { roles() }.getOrDefault(emptyMap())

    private fun newSelection(pack: ThemePack, choice: IconChoice, overrides: Map<AppKey, IconOverride> = emptyMap()) = Selection(
        pack,
        choice,
        lazy { resolveRoles() },
        lazy {
            val repo = external
            if (choice is IconChoice.External && repo != null) runCatching { repo.load(choice.packageName) }.getOrDefault(emptyMap())
            else emptyMap()
        },
        overrides,
    )

    /**
     * Applies [pack], [choice] and the apps' custom icons ([overrides], drawn first under every choice). A change evicts
     * every cached icon and bumps [generation]; repeating the current values does nothing.
     */
    fun select(pack: ThemePack, choice: IconChoice, overrides: Map<AppKey, IconOverride> = emptyMap()) {
        synchronized(cache) {
            val now = selection
            if (selected && now.pack == pack && now.choice == choice && now.overrides == overrides) return
            selection = if (selected && now.pack == pack && now.choice == choice) {
                Selection(now.pack, now.choice, now.roles, now.packFilter, overrides) // keep the pack index already read
            } else {
                newSelection(pack, choice, overrides)
            }
            selected = true
            cache.evictAll()
            version.incrementAndGet()
        }
        _generation.update { it + 1 }
    }

    /**
     * Resolves the default apps (dialer, browser ...) again. Android sends no event when the user changes one, so the
     * caller asks on resume and after package changes; call it off the main thread. When the answer differs from
     * what icons were drawn with, every cached icon is dropped and [generation] bumps. Returns whether it changed.
     */
    fun refreshRoles(): Boolean {
        val fresh = resolveRoles()
        synchronized(cache) {
            val now = selection
            if (!now.roles.isInitialized()) {
                selection = Selection(now.pack, now.choice, lazyOf(fresh), now.packFilter, now.overrides)
                return false
            }
            if (now.roles.value == fresh) return false
            selection = Selection(now.pack, now.choice, lazyOf(fresh), now.packFilter, now.overrides)
            cache.evictAll()
            version.incrementAndGet()
        }
        _generation.update { it + 1 }
        return true
    }

    /** Pack indexes read for previews, by choice, so a chooser row reads its pack once; dropped by [endPreviews] or a theme pack change. */
    private val previewSelections = java.util.concurrent.ConcurrentHashMap<IconChoice, Selection>()

    /**
     * [key] drawn in [choice] with the current theme pack, for the icon chooser's previews: nothing is read from or
     * written to the cache, and the selection and [generation] stay as they are. Null when the app's icon can't be resolved.
     */
    fun preview(choice: IconChoice, key: AppKey, sizePx: Int): ImageBitmap? {
        val size = sizePx.coerceAtLeast(1)
        val now = selection
        val sel = if (choice == now.choice) now else {
            val memo = previewSelections[choice]?.takeIf { it.pack == now.pack }
            val base = memo ?: Selection(now.pack, choice, now.roles, newSelection(now.pack, choice).packFilter).also { previewSelections[choice] = it }
            Selection(base.pack, base.choice, base.roles, base.packFilter, now.overrides)
        }
        val drawable = system(key, size) ?: return null
        return render(sel, key, drawable, size).asImageBitmap()
    }

    /** [key] drawn with the custom icon [o] in the current pack and choice, for the Change icon picker; nothing is cached. */
    fun custom(o: IconOverride, key: AppKey, sizePx: Int): ImageBitmap? {
        val size = sizePx.coerceAtLeast(1)
        val now = selection
        val sel = Selection(now.pack, now.choice, now.roles, now.packFilter, now.overrides + (key to o))
        val drawable = system(key, size) ?: return null
        return render(sel, key, drawable, size).asImageBitmap()
    }

    /** Forgets the pack indexes [preview] read; the icon chooser calls it when it closes, so nothing is kept. */
    fun endPreviews() = previewSelections.clear()

    /** The themed icon for [key] at [sizePx], or null when the app's own icon can't be resolved right now. */
    fun icon(key: AppKey, sizePx: Int): ImageBitmap? {
        val size = sizePx.coerceAtLeast(1)
        val cacheKey = key to size
        synchronized(cache) { cache.get(cacheKey) }?.let { return it }
        val seen = version.get()
        val sel = selection
        val drawable = system(key, size) ?: return null
        val image = render(sel, key, drawable, size).asImageBitmap()
        synchronized(cache) { if (version.get() == seen) cache.put(cacheKey, image) }
        return image
    }

    /** Forgets cached icons of [packageName] for [userSerial], or of every package of that user when null. */
    fun invalidate(userSerial: Long, packageName: String? = null) {
        synchronized(cache) {
            cache.snapshot().keys
                .filter { (k, _) -> k.userSerial == userSerial && (packageName == null || k.packageName == packageName) }
                .forEach { cache.remove(it) }
            version.incrementAndGet()
        }
        _generation.update { it + 1 }
    }

    /** Evicts what a catalog event makes stale: an updated or unmounted package, or a whole profile on unlock or re-read. */
    fun invalidateFor(event: CatalogEvent) {
        when (event) {
            is CatalogEvent.PackageUpserted -> invalidate(event.userSerial, event.packageName)
            is CatalogEvent.PackageRemoved -> invalidate(event.userSerial, event.packageName)
            is CatalogEvent.PackagesUnavailable -> event.packageNames.forEach { invalidate(event.userSerial, it) }
            is CatalogEvent.ProfileAvailability -> if (event.available) invalidate(event.userSerial)
            is CatalogEvent.Snapshot -> invalidate(event.userSerial)
        }
    }

    private fun render(sel: Selection, key: AppKey, systemIcon: Drawable, size: Int): Bitmap {
        sel.overrides[key]?.let { o -> renderOverride(sel, o, systemIcon, size)?.let { return it } }
        return renderChoice(sel, key, systemIcon, size)
    }

    /** A custom icon: framed like pack icons, unframed under System; null (normal rule) when its glyph or pack drawable is gone. */
    private fun renderOverride(sel: Selection, o: IconOverride, systemIcon: Drawable, size: Int): Bitmap? {
        eraOf(o.source)?.let { era -> return retro?.art(era, o.name, size) }
        // Under a retro style a custom icon gets the era's treatment too.
        eraOf(sel.choice)?.let { era -> retro?.let { r -> return retroOverride(r, era, o, systemIcon, size) } }
        val unframed = sel.choice == IconChoice.System
        return when (o.source) {
            ICON_OWN -> if (unframed) drawn(systemIcon, size) else framed(sel, systemIcon, size)
            ICON_REWIND -> {
                val glyph = glyphDrawable(o.name) ?: return null
                if (unframed) {
                    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                    val inset = (size * (1 - GLYPH_INNER) / 2).toInt()
                    drawGlyph(Canvas(bitmap), Rect(inset, inset, size - inset, size - inset), glyph, sel.glyphColors, sel.pack.icons.scanlines)
                    bitmap
                } else {
                    renderFramed(sel.pack.icons, size, GLYPH_INNER) { canvas, rect -> drawGlyph(canvas, rect, glyph, sel.glyphColors, sel.pack.icons.scanlines) }
                }
            }
            else -> {
                val packed = external?.let { repo -> runCatching { repo.drawable(o.source, o.name) }.getOrNull() } ?: return null
                if (unframed) drawn(packed, size) else framed(sel, packed, size)
            }
        }
    }

    private fun retroOverride(r: RetroIcons, era: RetroEra, o: IconOverride, systemIcon: Drawable, size: Int): Bitmap? = when (o.source) {
        ICON_OWN -> r.treated(era, systemIcon, size)
        ICON_REWIND -> r.art(era, o.name, size)
        else -> external?.let { repo -> runCatching { repo.drawable(o.source, o.name) }.getOrNull() }?.let { r.treated(era, it, size) }
    }

    private fun renderChoice(sel: Selection, key: AppKey, systemIcon: Drawable, size: Int): Bitmap = when (val choice = sel.choice) {
        IconChoice.System -> drawn(systemIcon, size)
        is IconChoice.External -> renderExternal(sel, choice, key, size) ?: renderRewind(sel, key, systemIcon, size)
        IconChoice.Rewind -> renderRewind(sel, key, systemIcon, size)
        IconChoice.Retro80, IconChoice.Retro90 -> renderRetro(sel, eraOf(choice)!!, key, systemIcon, size)
    }

    /** A retro style: the era's drawing for an app matched like Rewind's glyphs, else the app's own icon in the era's style. */
    private fun renderRetro(sel: Selection, era: RetroEra, key: AppKey, systemIcon: Drawable, size: Int): Bitmap {
        val r = retro ?: return renderRewind(sel, key, systemIcon, size)
        val glyph = matchGlyph(key.packageName, key.className, filter.value, sel.roles.value)
        return glyph?.let { r.art(era, it, size) } ?: r.treated(era, systemIcon, size)
    }

    private fun renderRewind(sel: Selection, key: AppKey, systemIcon: Drawable, size: Int): Bitmap {
        val glyph = matchGlyph(key.packageName, key.className, filter.value, sel.roles.value)?.let(glyphDrawable)
        return if (glyph != null) {
            renderFramed(sel.pack.icons, size, GLYPH_INNER) { canvas, rect ->
                drawGlyph(canvas, rect, glyph, sel.glyphColors, sel.pack.icons.scanlines)
            }
        } else {
            framed(sel, systemIcon, size)
        }
    }

    private fun renderExternal(sel: Selection, choice: IconChoice.External, key: AppKey, size: Int): Bitmap? {
        val repo = external ?: return null
        val packFilter = sel.packFilter.value
        if (packFilter.isEmpty()) return null
        val name = matchDrawable(key.packageName, key.className, packFilter) ?: return null
        val packed = runCatching { repo.drawable(choice.packageName, name) }.getOrNull() ?: return null
        return framed(sel, packed, size)
    }

    private fun framed(sel: Selection, content: Drawable, size: Int): Bitmap =
        renderFramed(sel.pack.icons, size, SYSTEM_INNER) { canvas, rect -> drawInto(canvas, content, rect) }

    private fun drawn(content: Drawable, size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        drawInto(Canvas(bitmap), content, Rect(0, 0, size, size))
        return bitmap
    }

    private fun drawInto(canvas: Canvas, content: Drawable, rect: Rect) {
        val saved = Rect(content.bounds)
        content.setBounds(rect.left, rect.top, rect.right, rect.bottom)
        content.draw(canvas)
        content.bounds = saved
    }
}

private fun eraOf(source: String): RetroEra? = when (source) {
    ICON_RETRO80 -> RetroEra.EIGHTIES
    ICON_RETRO90 -> RetroEra.NINETIES
    else -> null
}

private fun eraOf(choice: IconChoice): RetroEra? = when (choice) {
    IconChoice.Retro80 -> RetroEra.EIGHTIES
    IconChoice.Retro90 -> RetroEra.NINETIES
    else -> null
}

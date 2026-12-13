// Vendored from Ghostdeck 34bb178:app/src/main/kotlin/net/cybercoretech/ghostdeck/icons/IconProvider.kt
// Adapted: also draws on IconPackIconProvider.kt (same commit). Keeps the byte-budget LruCache keyed by (AppKey, size), the
// generation counter and the CatalogEvent -> invalidate mapping; replaces the pass-through/monochrome logic with the Rewind
// glyph pack, pack frames and ADW/Nova icon packs. No monochrome-layer fallback: an unmatched app shows its own icon.
package net.cybercoretech.rewind.theme.ui.icons

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import net.cybercoretech.rewind.apps.icons.IconPackRepository
import net.cybercoretech.rewind.catalog.AppCategory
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
import net.cybercoretech.rewind.theme.bareBackdrops
import net.cybercoretech.rewind.theme.bareGlyphColors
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
    /** Every app that can play each role (glyph -> packages); asked lazily, like [roles]. */
    private val anyRole: () -> Map<String, Set<String>> = { emptyMap() },
    /** An app's Android category, for category glyphs; null when unknown. */
    private val category: (AppKey) -> AppCategory? = { null },
) {
    constructor(
        system: (AppKey, Int) -> Drawable?,
        glyphDrawable: (String) -> Drawable?,
        filter: Map<Pair<String, String>, String>,
        roles: () -> Map<String, String>,
        external: IconPackRepository?,
        maxBytes: Int = CACHE_BYTES,
        retro: RetroIcons? = null,
        anyRole: () -> Map<String, Set<String>> = { emptyMap() },
        category: (AppKey) -> AppCategory? = { null },
    ) : this(system, glyphDrawable, lazyOf(filter), roles, external, maxBytes, retro, anyRole, category)

    private class Selection(
        val pack: ThemePack,
        val choice: IconChoice,
        val roles: Lazy<Map<String, String>>,
        val packFilter: Lazy<Map<Pair<String, String>, String>>,
        val overrides: Map<AppKey, IconOverride>,
        val anyRole: Lazy<Map<String, Set<String>>>,
    ) {
        val glyphColors: List<Int> by lazy { pack.icons.glyph.map(Color::parseColor) }

        /** The glyph colours for bare icons: the pack's own unless they'd be hard to read without a tile. */
        val bareGlyphColors: List<Int> by lazy { pack.bareGlyphColors().map(Color::parseColor) }

        /** The darkest backdrop a bare icon can sit on, and the halo that keeps a dark picture readable there. */
        val darkBackdrop: Int by lazy { pack.bareBackdrops().second }
        val haloColour: Int by lazy { Color.parseColor(pack.palette.text) }

        fun glyphColors(bare: Boolean): List<Int> = if (bare) bareGlyphColors else glyphColors
    }

    private val cache = object : LruCache<CacheKey, ImageBitmap>(maxBytes) {
        override fun sizeOf(key: CacheKey, value: ImageBitmap) = value.width * value.height * 4
    }
    private val _generation = MutableStateFlow(0)

    /** Bumps on every invalidation and every change of pack or choice, so on-screen icons know to ask again. */
    val generation: StateFlow<Int> = _generation

    /** Bumped under the cache lock by anything that makes cached icons stale; a render that straddles a bump is not cached. */
    private val version = AtomicInteger()

    @Volatile private var selected = false
    @Volatile private var selection = newSelection(BuiltInPacks.PLAIN, IconChoice.Rewind)

    private fun resolveRoles(): Map<String, String> = runCatching { roles() }.getOrDefault(emptyMap())
    private fun resolveAnyRole(): Map<String, Set<String>> = runCatching { anyRole() }.getOrDefault(emptyMap())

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
        lazy { resolveAnyRole() },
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
                Selection(now.pack, now.choice, now.roles, now.packFilter, overrides, now.anyRole) // keep the pack index already read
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
        val freshAny = resolveAnyRole()
        synchronized(cache) {
            val now = selection
            if (!now.roles.isInitialized() && !now.anyRole.isInitialized()) {
                selection = Selection(now.pack, now.choice, lazyOf(fresh), now.packFilter, now.overrides, lazyOf(freshAny))
                return false
            }
            val sameRoles = !now.roles.isInitialized() || now.roles.value == fresh
            val sameAny = !now.anyRole.isInitialized() || now.anyRole.value == freshAny
            if (sameRoles && sameAny) return false
            selection = Selection(now.pack, now.choice, lazyOf(fresh), now.packFilter, now.overrides, lazyOf(freshAny))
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
            val base = memo ?: Selection(now.pack, choice, now.roles, newSelection(now.pack, choice).packFilter, emptyMap(), now.anyRole).also { previewSelections[choice] = it }
            Selection(base.pack, base.choice, base.roles, base.packFilter, now.overrides, now.anyRole)
        }
        val drawable = system(key, size) ?: return null
        return render(sel, key, drawable, size).asImageBitmap()
    }

    /** [key] drawn with the custom icon [o] in the current pack and choice, for the Change icon picker; nothing is cached. */
    fun custom(o: IconOverride, key: AppKey, sizePx: Int): ImageBitmap? {
        val size = sizePx.coerceAtLeast(1)
        val now = selection
        val sel = Selection(now.pack, now.choice, now.roles, now.packFilter, now.overrides + (key to o), now.anyRole)
        val drawable = system(key, size) ?: return null
        return render(sel, key, drawable, size).asImageBitmap()
    }

    /** Forgets the pack indexes [preview] read; the icon chooser calls it when it closes, so nothing is kept. */
    fun endPreviews() = previewSelections.clear()

    /**
     * The themed icon for [key] at [sizePx], or null when the app's own icon can't be resolved right now. [bare] draws it
     * without the pack's frame or a retro tile (the List page's favourites); bare and framed icons are cached apart.
     */
    fun icon(key: AppKey, sizePx: Int, bare: Boolean = false): ImageBitmap? {
        val size = sizePx.coerceAtLeast(1)
        val cacheKey = CacheKey(key, size, bare)
        synchronized(cache) { cache.get(cacheKey) }?.let { return it }
        val seen = version.get()
        val sel = selection
        val drawable = system(key, size) ?: return null
        val rendered = render(sel, key, drawable, size, bare)
        val image = (if (bare) readable(sel, rendered) else rendered).asImageBitmap()
        synchronized(cache) { if (version.get() == seen) cache.put(cacheKey, image) }
        return image
    }

    /**
     * A chosen icon (a folder's): Rewind's glyph [name] when [source] is [ICON_REWIND], bare in the pack's colours (the
     * era's bare drawing under a retro style), or icon pack [source]'s drawable [name] as it is. Null when it's missing.
     * Not cached: folders are few.
     */
    fun chosen(source: String, name: String, sizePx: Int): ImageBitmap? {
        val size = sizePx.coerceAtLeast(1)
        val sel = selection
        val bitmap = if (source == ICON_REWIND) {
            eraOf(sel.choice)?.let { era -> retro?.art(era, name, size, bare = true) }
                ?: glyphDrawable(name)?.let { glyph ->
                    boxed(sel, size, GLYPH_INNER, bare = true) { canvas, rect -> drawGlyph(canvas, rect, glyph, sel.glyphColors, sel.pack.icons.scanlines) }
                }
        } else {
            external?.let { repo -> runCatching { repo.drawable(source, name) }.getOrNull() }?.let { drawn(it, size) }
        }
        return bitmap?.asImageBitmap()
    }

    /** Forgets cached icons of [packageName] for [userSerial], or of every package of that user when null. */
    fun invalidate(userSerial: Long, packageName: String? = null) {
        synchronized(cache) {
            cache.snapshot().keys
                .filter { (k, _, _) -> k.userSerial == userSerial && (packageName == null || k.packageName == packageName) }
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

    private fun render(sel: Selection, key: AppKey, systemIcon: Drawable, size: Int, bare: Boolean = false): Bitmap {
        sel.overrides[key]?.let { o -> renderOverride(sel, o, systemIcon, size, bare)?.let { return it } }
        return renderChoice(sel, key, systemIcon, size, bare)
    }

    /** A custom icon: framed like pack icons, unframed under System; null (normal rule) when its glyph or pack drawable is gone. */
    private fun renderOverride(sel: Selection, o: IconOverride, systemIcon: Drawable, size: Int, bare: Boolean): Bitmap? {
        eraOf(o.source)?.let { era -> return retro?.art(era, o.name, size, bare) }
        // Under a retro style a custom icon gets the era's treatment too.
        eraOf(sel.choice)?.let { era -> retro?.let { r -> return retroOverride(r, era, o, systemIcon, size, bare) } }
        val unframed = sel.choice == IconChoice.System
        return when (o.source) {
            ICON_OWN -> if (unframed || bare) drawn(systemIcon, size) else framed(sel, systemIcon, size)
            ICON_REWIND -> {
                val glyph = glyphDrawable(o.name) ?: return null
                if (bare) {
                    boxed(sel, size, GLYPH_INNER, bare = true) { canvas, rect -> drawGlyph(canvas, rect, glyph, sel.bareGlyphColors, sel.pack.icons.scanlines) }
                } else if (unframed) {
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
                if (unframed || bare) drawn(packed, size) else framed(sel, packed, size)
            }
        }
    }

    private fun retroOverride(r: RetroIcons, era: RetroEra, o: IconOverride, systemIcon: Drawable, size: Int, bare: Boolean): Bitmap? = when (o.source) {
        ICON_OWN -> r.treated(era, systemIcon, size, bare)
        ICON_REWIND -> r.art(era, o.name, size, bare)
        else -> external?.let { repo -> runCatching { repo.drawable(o.source, o.name) }.getOrNull() }?.let { r.treated(era, it, size, bare) }
    }

    private fun renderChoice(sel: Selection, key: AppKey, systemIcon: Drawable, size: Int, bare: Boolean): Bitmap = when (val choice = sel.choice) {
        IconChoice.System -> drawn(systemIcon, size)
        is IconChoice.External -> renderExternal(sel, choice, key, size, bare) ?: renderRewind(sel, key, systemIcon, size, bare)
        IconChoice.Rewind -> renderRewind(sel, key, systemIcon, size, bare)
        IconChoice.Retro80, IconChoice.Retro90 -> renderRetro(sel, eraOf(choice)!!, key, systemIcon, size, bare)
    }

    /** A retro style: the era's drawing for an app matched like Rewind's glyphs, else the app's own icon in the era's style. */
    private fun renderRetro(sel: Selection, era: RetroEra, key: AppKey, systemIcon: Drawable, size: Int, bare: Boolean): Bitmap {
        val r = retro ?: return renderRewind(sel, key, systemIcon, size, bare)
        val glyph = glyphFor(sel, key)
        return glyph?.let { r.art(era, it, size, bare) } ?: r.treated(era, systemIcon, size, bare)
    }

    private fun renderRewind(sel: Selection, key: AppKey, systemIcon: Drawable, size: Int, bare: Boolean): Bitmap {
        val glyph = glyphFor(sel, key)?.let(glyphDrawable)
        return if (glyph != null) {
            boxed(sel, size, GLYPH_INNER, bare) { canvas, rect ->
                drawGlyph(canvas, rect, glyph, sel.glyphColors(bare), sel.pack.icons.scanlines)
            }
        } else {
            fallbackA(sel, systemIcon, size, bare)
        }
    }

    /** The app list, default role, any role, then category; a lookup that throws counts as no answer. */
    private fun glyphFor(sel: Selection, key: AppKey): String? = matchGlyph(
        key.packageName,
        key.className,
        filter.value,
        sel.roles.value,
        sel.anyRole.value,
        runCatching { category(key) }.getOrNull(),
    )

    /**
     * An app with no glyph, in the pack's style: its monochrome layer drawn as a glyph (Android 13+, when the layer
     * draws anything), else a two-tone version of its icon (an adaptive icon's foreground only, so its background
     * doesn't become a solid block).
     */
    private fun fallbackA(sel: Selection, systemIcon: Drawable, size: Int, bare: Boolean): Bitmap {
        val adaptive = systemIcon as? AdaptiveIconDrawable
        val mono = if (adaptive != null && Build.VERSION.SDK_INT >= 33) adaptive.monochrome else null
        if (mono != null && drawsSomething(mono)) {
            return boxed(sel, size, GLYPH_INNER, bare) { canvas, rect ->
                drawGlyph(canvas, rect, SafeZone(mono), sel.glyphColors(bare), sel.pack.icons.scanlines)
            }
        }
        val content: Drawable = adaptive?.foreground?.let(::SafeZone) ?: systemIcon
        return boxed(sel, size, GLYPH_INNER, bare) { canvas, rect ->
            if (rect.width() <= 0 || rect.height() <= 0) return@boxed
            val src = Bitmap.createBitmap(rect.width(), rect.height(), Bitmap.Config.ARGB_8888)
            drawInto(Canvas(src), content, Rect(0, 0, rect.width(), rect.height()))
            val colours = sel.glyphColors(bare)
            canvas.drawBitmap(duotone(src, colours.first(), colours.last()), rect.left.toFloat(), rect.top.toFloat(), null)
        }
    }

    private fun drawsSomething(d: Drawable): Boolean {
        val probe = Bitmap.createBitmap(PROBE, PROBE, Bitmap.Config.ARGB_8888)
        drawInto(Canvas(probe), SafeZone(d), Rect(0, 0, PROBE, PROBE))
        val px = IntArray(PROBE * PROBE)
        probe.getPixels(px, 0, PROBE, 0, 0, PROBE, PROBE)
        return px.any { Color.alpha(it) > 0 }
    }

    private fun renderExternal(sel: Selection, choice: IconChoice.External, key: AppKey, size: Int, bare: Boolean): Bitmap? {
        val repo = external ?: return null
        val packFilter = sel.packFilter.value
        if (packFilter.isEmpty()) return null
        val name = matchDrawable(key.packageName, key.className, packFilter) ?: return null
        val packed = runCatching { repo.drawable(choice.packageName, name) }.getOrNull() ?: return null
        return if (bare) drawn(packed, size) else framed(sel, packed, size)
    }

    private fun framed(sel: Selection, content: Drawable, size: Int): Bitmap =
        renderFramed(sel.pack.icons, size, SYSTEM_INNER) { canvas, rect -> drawInto(canvas, content, rect) }

    /** In the pack's frame at [inner], or when [bare] on a clear square with [draw] given [BARE_INNER] of it. */
    private fun boxed(sel: Selection, size: Int, inner: Float, bare: Boolean, draw: (Canvas, Rect) -> Unit): Bitmap {
        if (!bare) return renderFramed(sel.pack.icons, size, inner, draw)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val inset = (size * (1 - BARE_INNER) / 2).toInt()
        draw(Canvas(bitmap), Rect(inset, inset, size - inset, size - inset))
        return bitmap
    }

    /**
     * A bare icon as it will be shown: as drawn, or, when it's too dark for the List page ([needsHalo]), shrunk to
     * [BARE_INNER] and ringed with the pack's text colour so it reads on any wallpaper.
     */
    private fun readable(sel: Selection, bitmap: Bitmap): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val px = IntArray(w * h).also { bitmap.getPixels(it, 0, w, 0, 0, w, h) }
        if (!needsHalo(px, sel.darkBackdrop)) return bitmap
        val shrunk = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val inset = (w * (1 - BARE_INNER) / 2).toInt()
        val dst = android.graphics.RectF(inset.toFloat(), inset.toFloat(), (w - inset).toFloat(), (h - inset).toFloat())
        Canvas(shrunk).drawBitmap(bitmap, null, dst, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
        val shrunkPx = IntArray(w * h).also { shrunk.getPixels(it, 0, w, 0, 0, w, h) }
        val ringed = withHalo(shrunkPx, w, h, sel.haloColour, radius = maxOf(1, w / HALO_DIVISOR))
        shrunk.setPixels(ringed, 0, w, 0, 0, w, h)
        return shrunk
    }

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

private const val PROBE = 24

/** A bare glyph fills this much of its square: no frame around it, so it can be bigger than [GLYPH_INNER]. */
private const val BARE_INNER = 0.9f

/** A halo is the icon's size / this wide (2 px at 64 px), at least 1 px. */
private const val HALO_DIVISOR = 32

private data class CacheKey(val key: AppKey, val size: Int, val bare: Boolean)

/** Draws an adaptive-icon layer so its 72/108 safe zone fills the bounds (the outer ring is cut off). */
private class SafeZone(private val layer: Drawable) : Drawable() {
    override fun draw(canvas: Canvas) {
        val b = bounds
        val dx = b.width() / 4
        val dy = b.height() / 4
        val saved = Rect(layer.bounds)
        canvas.save()
        canvas.clipRect(b)
        layer.setBounds(b.left - dx, b.top - dy, b.right + dx, b.bottom + dy)
        layer.draw(canvas)
        layer.bounds = saved
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) = layer.setAlpha(alpha)
    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) = layer.setColorFilter(colorFilter)
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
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

package net.cybercoretech.rewind.theme.ui.icons

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.apps.icons.IconPackRepository
import net.cybercoretech.rewind.model.ICON_OWN
import net.cybercoretech.rewind.model.ICON_REWIND
import net.cybercoretech.rewind.model.IconOverride
import net.cybercoretech.rewind.catalog.CatalogEvent
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.IconChoice
import net.cybercoretech.rewind.theme.bareBackdrops
import net.cybercoretech.rewind.theme.ui.bundledPack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val SENTINEL = 0xFF00AA00.toInt()

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "mdpi")
class ThemedIconsTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val neon = bundledPack("neon-grid")
    private val phosphor = bundledPack("phosphor")
    private val pKey = AppKey("p", "p.Main", 0L)
    private val qKey = AppKey("q", "q.Main", 0L)

    private var systemCalls = 0
    private var systemResult: () -> Drawable? = { ColorDrawable(SENTINEL) }

    private fun icons(
        roles: Map<String, String> = mapOf("phone" to "p"),
        external: IconPackRepository? = null,
        filter: Map<Pair<String, String>, String> = emptyMap(),
    ) = ThemedIcons(
        system = { _, _ -> systemCalls++; systemResult() },
        glyphDrawable = { ColorDrawable(Color.WHITE) },
        filter = filter,
        roles = { roles },
        external = external,
    )

    private fun ImageBitmap.px(x: Int, y: Int) = asAndroidBitmap().getPixel(x, y)

    @Test
    fun rewindChoiceUsesGlyphForRoleApp() {
        val t = icons().apply { select(neon, IconChoice.Rewind) }
        val glyph = t.icon(pKey, 96)!!
        val unmatched = t.icon(qKey, 96)!!
        assertTrue("glyph icon must not show the system colour", glyph.px(48, 48) != SENTINEL && glyph.px(40, 40) != SENTINEL)
        assertTrue("an app without a glyph is drawn in the pack's style, not raw", unmatched.px(48, 48) != SENTINEL)
        assertTrue("and is not the glyph", unmatched.px(48, 48) != glyph.px(48, 48))
        assertEquals("the frame is transparent at the corner", 0, Color.alpha(unmatched.px(0, 0)))
    }

    @Test
    fun filterMatchesAlsoUseTheGlyph() {
        val t = icons(roles = emptyMap(), filter = mapOf(("q" to "q.Main") to "rw_glyph_store"))
            .apply { select(neon, IconChoice.Rewind) }
        assertTrue(t.icon(qKey, 96)!!.px(48, 48) != SENTINEL)
    }

    @Test
    fun systemChoiceIsUnframed() {
        val t = icons().apply { select(neon, IconChoice.System) }
        assertEquals(SENTINEL, t.icon(pKey, 96)!!.px(0, 0))
        assertEquals(SENTINEL, t.icon(qKey, 96)!!.px(95, 95))
    }

    @Test
    fun missingExternalPackRendersRewind() {
        val gone = object : IconPackRepository(ctx) {
            override fun load(pack: String) = emptyMap<Pair<String, String>, String>()
        }
        val t = icons(external = gone)
        t.select(neon, IconChoice.External("gone"))
        val external = t.icon(pKey, 96)!!
        t.select(neon, IconChoice.Rewind)
        val rewind = t.icon(pKey, 96)!!
        assertTrue(external.asAndroidBitmap().sameAs(rewind.asAndroidBitmap()))
    }

    @Test
    fun nullExternalRepositoryRendersRewind() {
        val t = icons(external = null)
        t.select(neon, IconChoice.External("anything"))
        val external = t.icon(pKey, 96)!!
        t.select(neon, IconChoice.Rewind)
        assertTrue(external.asAndroidBitmap().sameAs(t.icon(pKey, 96)!!.asAndroidBitmap()))
    }

    @Test
    fun externalPackDrawableIsDrawnIn72PercentOfTheFrame() {
        val packIcon = ColorDrawable(Color.MAGENTA)
        val repo = object : IconPackRepository(ctx) {
            override fun load(pack: String) = mapOf(("p" to "p.Main") to "pack_phone")
            override fun drawable(pack: String, name: String): Drawable? = packIcon.takeIf { name == "pack_phone" }
        }
        val t = icons(external = repo).apply { select(neon, IconChoice.External("pack")) }
        val bmp = t.icon(pKey, 96)!!
        assertEquals(Color.MAGENTA, bmp.px(48, 48))
        assertEquals(Color.MAGENTA, bmp.px(14, 48)) // 72 % of 96 = 69 px wide, from x = 13
        assertTrue(bmp.px(8, 48) != Color.MAGENTA)
        // An app the pack does not cover renders the Rewind way (fallback A, never raw).
        assertFalse(t.icon(qKey, 96)!!.hasPixel(SENTINEL))
    }

    @Test
    fun catalogEventEvictsPackage() {
        val t = icons().apply { select(neon, IconChoice.Rewind) }
        t.icon(pKey, 96)
        t.icon(pKey, 96)
        assertEquals(1, systemCalls)
        val before = t.generation.value
        t.invalidateFor(CatalogEvent.PackageUpserted(0L, "p", emptyList()))
        assertEquals(before + 1, t.generation.value)
        t.icon(pKey, 96)
        assertEquals(2, systemCalls)
    }

    @Test
    fun invalidationOnlyTouchesThatPackageAndUser() {
        val t = icons().apply { select(neon, IconChoice.Rewind) }
        t.icon(pKey, 96)
        t.icon(qKey, 96)
        t.icon(AppKey("p", "p.Main", 10L), 96)
        assertEquals(3, systemCalls)
        t.invalidate(0L, "p")
        t.icon(qKey, 96)
        t.icon(AppKey("p", "p.Main", 10L), 96)
        assertEquals("other package and other user stay cached", 3, systemCalls)
        t.icon(pKey, 96)
        assertEquals(4, systemCalls)
        t.invalidate(0L, null)
        t.icon(qKey, 96)
        assertEquals(5, systemCalls)
    }

    @Test
    fun eventMappingMatchesGhostdeck() {
        val t = icons().apply { select(neon, IconChoice.Rewind) }
        val g0 = t.generation.value
        t.invalidateFor(CatalogEvent.PackageRemoved(0L, "p"))
        t.invalidateFor(CatalogEvent.PackagesUnavailable(0L, listOf("p", "q")))
        assertEquals(g0 + 3, t.generation.value)
        t.invalidateFor(CatalogEvent.ProfileAvailability(0L, available = false))
        assertEquals("a profile going away changes nothing", g0 + 3, t.generation.value)
        t.invalidateFor(CatalogEvent.ProfileAvailability(0L, available = true))
        t.invalidateFor(CatalogEvent.Snapshot(0L, net.cybercoretech.rewind.catalog.ProfileKind.PERSONAL, emptyList()))
        assertEquals(g0 + 5, t.generation.value)
    }

    @Test
    fun selectingNewPackEvictsAll() {
        val t = icons()
        t.select(neon, IconChoice.Rewind)
        t.icon(pKey, 96)
        val g = t.generation.value
        t.select(phosphor, IconChoice.Rewind)
        assertEquals(g + 1, t.generation.value)
        t.icon(pKey, 96)
        assertEquals("re-rendered after the pack changed", 2, systemCalls)
    }

    @Test
    fun selectingTheSameThingChangesNothing() {
        val t = icons()
        t.select(neon, IconChoice.Rewind)
        t.icon(pKey, 96)
        val g = t.generation.value
        t.select(neon, IconChoice.Rewind)
        assertEquals(g, t.generation.value)
        t.icon(pKey, 96)
        assertEquals(1, systemCalls)
    }

    @Test
    fun changingTheChoiceAloneEvictsAll() {
        val t = icons()
        t.select(neon, IconChoice.Rewind)
        t.icon(pKey, 96)
        t.select(neon, IconChoice.System)
        assertEquals(SENTINEL, t.icon(pKey, 96)!!.px(0, 0))
    }

    @Test
    fun rolesAreResolvedOncePerSelection() {
        var calls = 0
        val t = ThemedIcons({ _, _ -> ColorDrawable(SENTINEL) }, { ColorDrawable(Color.WHITE) }, emptyMap(), { calls++; emptyMap() }, null)
        t.select(neon, IconChoice.Rewind)
        assertEquals("lazy: not before the first icon", 0, calls)
        t.icon(pKey, 48); t.icon(qKey, 48); t.icon(pKey, 64)
        assertEquals(1, calls)
        t.select(phosphor, IconChoice.Rewind)
        t.icon(pKey, 48)
        assertEquals("refreshed after a pack switch", 2, calls)
    }

    @Test
    fun nullSystemDrawableNotCached() {
        val t = icons().apply { select(neon, IconChoice.Rewind) }
        systemResult = { null }
        assertNull(t.icon(pKey, 96))
        systemResult = { ColorDrawable(SENTINEL) }
        assertNotNull(t.icon(pKey, 96))
        assertEquals(2, systemCalls)
    }

    @Test
    fun nullSystemDrawableAlsoMeansNullForEveryChoice() {
        systemResult = { null }
        val t = icons()
        for (choice in listOf(IconChoice.Rewind, IconChoice.System, IconChoice.External("x"))) {
            t.select(neon, choice)
            assertNull("$choice", t.icon(pKey, 96))
        }
    }

    @Test
    fun cacheHandsBackTheSameBitmap() {
        val t = icons().apply { select(neon, IconChoice.Rewind) }
        assertSame(t.icon(pKey, 96), t.icon(pKey, 96))
    }

    @Test
    fun byteBudgetEvictsTheLeastRecentlyUsed() {
        val t = ThemedIcons({ _, _ -> systemCalls++; ColorDrawable(SENTINEL) }, { null }, emptyMap(), { emptyMap() }, null, maxBytes = 2 * 32 * 32 * 4)
        t.select(neon, IconChoice.System)
        t.icon(AppKey("a", "A", 0L), 32); t.icon(AppKey("b", "B", 0L), 32); t.icon(AppKey("c", "C", 0L), 32)
        assertEquals(3, systemCalls)
        t.icon(AppKey("a", "A", 0L), 32) // evicted by c
        assertEquals(4, systemCalls)
    }

    @Test
    fun refreshRolesSwapsTheGlyphWhenTheDefaultAppChanges() {
        var roles = mapOf("phone" to "p")
        val t = ThemedIcons({ _, _ -> ColorDrawable(SENTINEL) }, { ColorDrawable(Color.WHITE) }, emptyMap(), { roles }, null)
        t.select(neon, IconChoice.Rewind)
        val phoneGlyph = t.icon(pKey, 96)!!.px(48, 48)
        assertTrue("q is not the dialer yet", t.icon(qKey, 96)!!.px(48, 48) != phoneGlyph)
        val before = t.generation.value

        roles = mapOf("phone" to "q")
        assertTrue(t.refreshRoles())

        assertTrue("on-screen icons are told to reload", t.generation.value > before)
        assertEquals("q now gets the phone glyph", phoneGlyph, t.icon(qKey, 96)!!.px(48, 48))
        assertTrue("p lost it", t.icon(pKey, 96)!!.px(48, 48) != phoneGlyph)
    }

    @Test
    fun refreshRolesWithNoChangeKeepsTheCache() {
        val t = icons().apply { select(neon, IconChoice.Rewind) }
        val first = t.icon(pKey, 96)
        val before = t.generation.value
        assertFalse(t.refreshRoles())
        assertEquals(before, t.generation.value)
        assertSame(first, t.icon(pKey, 96))
    }

    @Test
    fun theFilterIsReadOnlyWhenTheFirstIconNeedsIt() {
        var reads = 0
        val t = ThemedIcons(
            system = { _, _ -> ColorDrawable(SENTINEL) },
            glyphDrawable = { ColorDrawable(Color.WHITE) },
            filter = lazy { reads++; mapOf(("q" to "q.Main") to "rw_glyph_store") },
            roles = { emptyMap() },
            external = null,
        )
        t.select(neon, IconChoice.Rewind)
        assertEquals("not at start-up", 0, reads)
        assertTrue(t.icon(qKey, 96)!!.px(48, 48) != SENTINEL)
        t.icon(pKey, 96)
        assertEquals(1, reads)
    }

    @Test
    fun aRenderThatStraddlesAnInvalidationIsNotCached() {
        lateinit var t: ThemedIcons
        var invalidateDuringRender = true
        t = ThemedIcons(
            { _, _ ->
                systemCalls++
                // Another thread drops the cache while this icon is being drawn.
                if (invalidateDuringRender) t.invalidate(0L, "p")
                ColorDrawable(SENTINEL)
            },
            { null }, emptyMap(), { emptyMap() }, null,
        )
        t.select(neon, IconChoice.System)
        assertNotNull("the caller still gets its icon", t.icon(pKey, 32))
        invalidateDuringRender = false
        t.icon(pKey, 32)
        assertEquals("the straddling render was not kept, so it is drawn again", 2, systemCalls)
    }

    // ---- previews (icon chooser) ----

    @Test
    fun previewRendersTheGivenChoice() {
        val packIcon = ColorDrawable(Color.MAGENTA)
        val repo = object : IconPackRepository(ctx) {
            override fun load(pack: String) = mapOf(("p" to "p.Main") to "pack_phone")
            override fun drawable(pack: String, name: String): Drawable? = packIcon.takeIf { name == "pack_phone" }
        }
        val t = icons(external = repo).apply { select(neon, IconChoice.Rewind) }
        val preview = t.preview(IconChoice.External("pack"), pKey, 96)!!
        assertEquals(Color.MAGENTA, preview.px(48, 48))
        val system = t.preview(IconChoice.System, pKey, 96)!!
        t.select(neon, IconChoice.System)
        assertTrue(system.asAndroidBitmap().sameAs(t.icon(pKey, 96)!!.asAndroidBitmap()))
    }

    @Test
    fun previewLeavesCacheAndSelectionAlone() {
        val t = icons().apply { select(neon, IconChoice.Rewind) }
        val first = t.icon(pKey, 96)
        val generation = t.generation.value
        t.preview(IconChoice.System, pKey, 96)
        assertEquals(generation, t.generation.value)
        assertTrue("the cached home icon is still served", first === t.icon(pKey, 96))
    }

    @Test
    fun previewOfABrokenPackFallsBack() {
        val broken = object : IconPackRepository(ctx) {
            override fun load(pack: String): Map<Pair<String, String>, String> = throw IllegalStateException("no such pack")
        }
        val t = icons(external = broken).apply { select(neon, IconChoice.Rewind) }
        val preview = t.preview(IconChoice.External("missing.pack"), pKey, 96)!!
        assertTrue(preview.asAndroidBitmap().sameAs(t.icon(pKey, 96)!!.asAndroidBitmap()))
    }

    @Test
    fun endPreviewsDropsPackIndexes() {
        var loads = 0
        val repo = object : IconPackRepository(ctx) {
            override fun load(pack: String): Map<Pair<String, String>, String> { loads++; return mapOf(("p" to "p.Main") to "x") }
            override fun drawable(pack: String, name: String): Drawable? = ColorDrawable(Color.MAGENTA)
        }
        val t = icons(external = repo).apply { select(neon, IconChoice.Rewind) }
        t.preview(IconChoice.External("pack"), pKey, 32)
        t.preview(IconChoice.External("pack"), qKey, 32)
        assertEquals("a row reads its pack once", 1, loads)
        t.endPreviews()
        t.preview(IconChoice.External("pack"), pKey, 32)
        assertEquals("nothing kept after the chooser closes", 2, loads)
    }

    // ---- custom icons (Change icon) ----

    private fun magentaPack(name: String = "x") = object : IconPackRepository(ctx) {
        override fun load(pack: String) = emptyMap<Pair<String, String>, String>()
        override fun drawable(pack: String, name: String): Drawable? = ColorDrawable(Color.MAGENTA).takeIf { pack == "com.pack" && name == "x" }
    }

    @Test
    fun overrideFromAPackIsDrawn() {
        val t = icons(external = magentaPack())
        t.select(neon, IconChoice.Rewind, mapOf(pKey to IconOverride(pKey, "com.pack", "x")))
        assertEquals(Color.MAGENTA, t.icon(pKey, 96)!!.px(48, 48))
        assertTrue("other apps are untouched", t.icon(qKey, 96)!!.px(48, 48) != Color.MAGENTA)
    }

    @Test
    fun overrideOutlastsASourceChange() {
        val t = icons(external = magentaPack())
        val o = mapOf(pKey to IconOverride(pKey, "com.pack", "x"))
        t.select(neon, IconChoice.System, o)
        val bmp = t.icon(pKey, 96)!!
        assertEquals(Color.MAGENTA, bmp.px(48, 48))
        assertEquals("unframed under System: the icon fills the square", Color.MAGENTA, bmp.px(2, 48))
    }

    @Test
    fun ownOverrideShowsTheAppsIconUnderAPack() {
        val packIcon = ColorDrawable(Color.MAGENTA)
        val repo = object : IconPackRepository(ctx) {
            override fun load(pack: String) = mapOf(("p" to "p.Main") to "pack_phone")
            override fun drawable(pack: String, name: String): Drawable? = packIcon
        }
        val t = icons(external = repo)
        t.select(neon, IconChoice.External("com.pack"), mapOf(pKey to IconOverride(pKey, ICON_OWN)))
        assertEquals(SENTINEL, t.icon(pKey, 96)!!.px(48, 48))
    }

    @Test
    fun glyphOverrideUsesThatGlyph() {
        val asked = mutableListOf<String>()
        val t = ThemedIcons({ _, _ -> ColorDrawable(SENTINEL) }, { asked += it; ColorDrawable(Color.WHITE) }, emptyMap(), { emptyMap() }, null)
        t.select(neon, IconChoice.Rewind, mapOf(qKey to IconOverride(qKey, ICON_REWIND, "camera")))
        t.icon(qKey, 96)
        assertEquals(listOf("camera"), asked)
    }

    @Test
    fun overrideFromAMissingPackFallsBack() {
        val t = icons(external = magentaPack())
        t.select(neon, IconChoice.Rewind)
        val plain = t.icon(pKey, 96)!!
        t.select(neon, IconChoice.Rewind, mapOf(pKey to IconOverride(pKey, "com.gone", "x")))
        assertTrue(plain.asAndroidBitmap().sameAs(t.icon(pKey, 96)!!.asAndroidBitmap()))
    }

    @Test
    fun changingOverridesRedrawsTheApp() {
        val t = icons(external = magentaPack()).apply { select(neon, IconChoice.Rewind) }
        t.icon(pKey, 96)
        val before = t.generation.value
        t.select(neon, IconChoice.Rewind, mapOf(pKey to IconOverride(pKey, "com.pack", "x")))
        assertTrue(t.generation.value > before)
        assertEquals(Color.MAGENTA, t.icon(pKey, 96)!!.px(48, 48))
    }

    @Test
    fun customDrawsACandidateWithoutSaving() {
        val t = icons(external = magentaPack()).apply { select(neon, IconChoice.Rewind) }
        val cached = t.icon(pKey, 96)
        assertEquals(Color.MAGENTA, t.custom(IconOverride(pKey, "com.pack", "x"), pKey, 96)!!.px(48, 48))
        assertTrue(cached === t.icon(pKey, 96))
    }

    // ---- retro packs ----

    private fun solid(cells: Int, ch: Char) = List(cells) { ch.toString().repeat(cells) }.joinToString("\n")
    private val retro = RetroIcons { path -> if (path == "retro/80s/phone.txt") solid(16, '4') else if (path == "retro/90s/phone.txt") solid(32, '9') else null }

    private fun retroIcons(external: IconPackRepository? = null) = ThemedIcons(
        system = { _, _ -> ColorDrawable(SENTINEL) },
        glyphDrawable = { ColorDrawable(Color.WHITE) },
        filter = emptyMap(),
        roles = { mapOf("phone" to "p") },
        external = external,
        retro = retro,
    )

    @Test
    fun retroChoiceDrawsArtForMatchedApps() {
        val t = retroIcons().apply { select(neon, IconChoice.Retro80) }
        val bmp = t.icon(pKey, 72)!!
        assertEquals(RETRO80_PALETTE.getValue('4'), bmp.px(36, 36))
        assertEquals(RETRO80_BORDER, bmp.px(0, 0))
    }

    @Test
    fun retroChoiceTreatsOtherApps() {
        val t = retroIcons().apply { select(neon, IconChoice.Retro80) }
        val bmp = t.icon(qKey, 72)!!
        assertEquals(RETRO80_PALETTE.getValue('7'), bmp.px(36, 36))
        assertEquals(RETRO80_BORDER, bmp.px(0, 0))
    }

    @Test
    fun retroOverrideUnderRewind() {
        val t = retroIcons()
        t.select(neon, IconChoice.Rewind, mapOf(qKey to IconOverride(qKey, net.cybercoretech.rewind.model.ICON_RETRO90, "phone")))
        val bmp = t.icon(qKey, 72)!!
        assertEquals(RETRO90_LIGHT, bmp.px(0, 0))
        assertEquals(RETRO90_PALETTE.getValue('9'), bmp.px(36, 36))
    }

    @Test
    fun packOverrideUnderRetroIsTreated() {
        val t = retroIcons(external = magentaPack())
        t.select(neon, IconChoice.Retro80, mapOf(pKey to IconOverride(pKey, "com.pack", "x")))
        val bmp = t.icon(pKey, 72)!!
        assertEquals(RETRO80_PALETTE.getValue('c'), bmp.px(36, 36))
        assertEquals(RETRO80_BORDER, bmp.px(0, 0))
    }

    private fun ImageBitmap.hasPixel(c: Int): Boolean {
        val b = asAndroidBitmap()
        for (y in 0 until b.height) for (x in 0 until b.width) if (b.getPixel(x, y) == c) return true
        return false
    }

    private fun ImageBitmap.opaqueAt(x: Int, y: Int) = Color.alpha(px(x, y)) > 0

    @Test
    fun unmatchedAppIsNoLongerItsOwnColours() {
        val t = icons(roles = emptyMap()).apply { select(neon, IconChoice.Rewind) }
        val icon = t.icon(qKey, 96)!!
        assertFalse("raw system colour must not show", icon.hasPixel(SENTINEL))
        assertTrue(icon.opaqueAt(48, 48))
    }

    @Test
    fun monochromeLayerDrawsAsAGlyph() {
        systemResult = { android.graphics.drawable.AdaptiveIconDrawable(ColorDrawable(Color.RED), ColorDrawable(Color.RED), ColorDrawable(Color.WHITE)) }
        val t = icons().apply { select(neon, IconChoice.Rewind) }
        val glyph = t.icon(pKey, 96)!!
        val mono = t.icon(qKey, 96)!!
        assertFalse(mono.hasPixel(Color.RED))
        assertEquals("a full monochrome layer draws like a full glyph", glyph.px(48, 48), mono.px(48, 48))
    }

    @Test
    fun blankMonochromeFallsToDuotone() {
        systemResult = { android.graphics.drawable.AdaptiveIconDrawable(ColorDrawable(Color.RED), ColorDrawable(Color.RED), ColorDrawable(Color.TRANSPARENT)) }
        val t = icons(roles = emptyMap()).apply { select(neon, IconChoice.Rewind) }
        val icon = t.icon(qKey, 96)!!
        assertTrue("not a blank tile", icon.opaqueAt(48, 48))
        assertFalse(icon.hasPixel(Color.RED))
    }

    @Test
    fun anyRoleAppGetsTheRoleGlyph() {
        val t = ThemedIcons(
            system = { _, _ -> ColorDrawable(SENTINEL) },
            glyphDrawable = { ColorDrawable(Color.WHITE) },
            filter = emptyMap(),
            roles = { mapOf("gallery" to "p") },
            external = null,
            anyRole = { mapOf("gallery" to setOf("p", "q")) },
        ).apply { select(neon, IconChoice.Rewind) }
        assertEquals(t.icon(pKey, 96)!!.px(48, 48), t.icon(qKey, 96)!!.px(48, 48))
        assertEquals(t.icon(pKey, 96)!!.px(30, 30), t.icon(qKey, 96)!!.px(30, 30))
    }

    @Test
    fun categoryAppGetsTheCategoryGlyph() {
        val asked = mutableListOf<String>()
        val t = ThemedIcons(
            system = { _, _ -> ColorDrawable(SENTINEL) },
            glyphDrawable = { asked += it; ColorDrawable(Color.WHITE) },
            filter = emptyMap(),
            roles = { emptyMap() },
            external = null,
            category = { net.cybercoretech.rewind.catalog.AppCategory.MAPS },
        ).apply { select(neon, IconChoice.Rewind) }
        assertNotNull(t.icon(qKey, 96))
        assertEquals(listOf("maps"), asked)
    }

    @Test
    fun failingLookupsStillDraw() {
        val t = ThemedIcons(
            system = { _, _ -> ColorDrawable(SENTINEL) },
            glyphDrawable = { ColorDrawable(Color.WHITE) },
            filter = emptyMap(),
            roles = { emptyMap() },
            external = null,
            anyRole = { error("gone") },
            category = { error("gone") },
        ).apply { select(neon, IconChoice.Rewind) }
        assertNotNull(t.icon(qKey, 96))
    }

    @Test
    fun externalPackMissForAppUsesFallbackA() {
        val repo = object : IconPackRepository(ctx) {
            override fun load(pack: String) = mapOf(("other" to "other.Main") to "x")
            override fun drawable(pack: String, name: String): Drawable? = ColorDrawable(Color.BLUE)
        }
        val t = icons(roles = emptyMap(), external = repo).apply { select(neon, IconChoice.External("some.pack")) }
        assertFalse(t.icon(qKey, 96)!!.hasPixel(SENTINEL))
    }

    // ---- Bare icons (Favourites icons on the List page): no frame or tile ----

    /** Something drawn in the middle 16 px (a single pixel can fall in a scanline gap). */
    private fun ImageBitmap.drawsNearCentre(): Boolean = (40 until 56).any { y -> (40 until 56).any { x -> Color.alpha(px(x, y)) > 0 } }

    @Test
    fun bareRewindIconHasNoFrame() {
        val t = icons().apply { select(neon, IconChoice.Rewind) }
        val framed = t.icon(pKey, 96)!!
        val bare = t.icon(pKey, 96, bare = true)!!
        assertFalse(framed.asAndroidBitmap().sameAs(bare.asAndroidBitmap()))
        assertEquals("nothing drawn near the edge", 0, Color.alpha(bare.px(2, 48)))
        assertTrue("the glyph is drawn", bare.drawsNearCentre())
    }

    @Test
    fun bareUnmatchedAppHasNoFrame() {
        val t = icons().apply { select(neon, IconChoice.Rewind) }
        val bare = t.icon(qKey, 96, bare = true)!!
        assertEquals(0, Color.alpha(bare.px(2, 48)))
        assertTrue(bare.drawsNearCentre())
        assertFalse("still drawn in the pack's style, not raw", bare.hasPixel(SENTINEL))
    }

    @Test
    fun bareAndFramedAreCachedApart() {
        val t = icons().apply { select(neon, IconChoice.Rewind) }
        val framed = t.icon(pKey, 96)!!
        val bare = t.icon(pKey, 96, bare = true)!!
        assertTrue(t.icon(pKey, 96)!!.asAndroidBitmap().sameAs(framed.asAndroidBitmap()))
        assertTrue(t.icon(pKey, 96, bare = true)!!.asAndroidBitmap().sameAs(bare.asAndroidBitmap()))
        assertEquals("each drawn once, then served from the cache", 2, systemCalls)
    }

    private fun ImageBitmap.pixels(): IntArray =
        IntArray(width * height).also { asAndroidBitmap().getPixels(it, 0, width, 0, 0, width, height) }

    @Test
    fun bareGlyphOnBeveledTakesReadableColours() {
        val beveled = bundledPack("beveled")
        val t = icons().apply { select(beveled, IconChoice.Rewind) }
        val bare = t.icon(pKey, 96, bare = true)!!
        val dark = beveled.bareBackdrops().second
        assertFalse("the glyph reads on the dark side without a halo", needsHalo(bare.pixels(), dark))
        assertEquals("no halo ring either: the edge stays clear", 0, Color.alpha(bare.px(2, 48)))
    }

    @Test
    fun bareDarkPictureGetsAHaloInTheTextColour() {
        systemResult = { ColorDrawable(0xFF000080.toInt()) }
        val t = icons().apply { select(neon, IconChoice.System) }
        val bare = t.icon(pKey, 96, bare = true)!!
        assertEquals("the picture is still drawn", 0xFF000080.toInt(), bare.px(48, 48))
        val edge = bare.px(3, 48)
        assertEquals("a ring in the pack's text colour", 0xF4ECFF, edge and 0xFFFFFF)
        assertTrue(Color.alpha(edge) >= 0xC0)
    }

    @Test
    fun bareLightPictureGetsNoHalo() {
        systemResult = { ColorDrawable(Color.WHITE) }
        val t = icons().apply { select(neon, IconChoice.System) }
        assertEquals(Color.WHITE, t.icon(pKey, 96, bare = true)!!.px(0, 0))
    }

    @Test
    fun bareSystemChoiceDrawsTheIconAsIs() {
        val t = icons().apply { select(neon, IconChoice.System) }
        assertEquals(SENTINEL, t.icon(pKey, 96, bare = true)!!.px(0, 0))
    }

    @Test
    fun bareExternalPackIconFillsTheSquare() {
        val repo = object : IconPackRepository(ctx) {
            override fun load(pack: String) = mapOf(("p" to "p.Main") to "pack_phone")
            override fun drawable(pack: String, name: String): Drawable? = ColorDrawable(Color.MAGENTA).takeIf { name == "pack_phone" }
        }
        val t = icons(external = repo).apply { select(neon, IconChoice.External("pack")) }
        assertEquals(Color.MAGENTA, t.icon(pKey, 96, bare = true)!!.px(1, 1))
    }

    @Test
    fun bareCustomRewindGlyphHasNoFrame() {
        val t = icons()
        t.select(neon, IconChoice.Rewind, mapOf(qKey to IconOverride(qKey, ICON_REWIND, "phone")))
        val bare = t.icon(qKey, 96, bare = true)!!
        assertEquals(0, Color.alpha(bare.px(2, 48)))
        assertTrue(bare.drawsNearCentre())
    }

    @Test
    fun selectDropsBareIconsAndBumpsGeneration() {
        val t = icons().apply { select(neon, IconChoice.Rewind) }
        t.icon(pKey, 96, bare = true)
        val before = t.generation.value
        t.select(phosphor, IconChoice.Rewind)
        assertTrue(t.generation.value > before)
        t.icon(pKey, 96, bare = true)
        assertEquals(2, systemCalls)
    }

    @Test
    fun invalidateAlsoDropsBareIcons() {
        val t = icons().apply { select(neon, IconChoice.Rewind) }
        t.icon(pKey, 96, bare = true)
        t.invalidate(0L, "p")
        t.icon(pKey, 96, bare = true)
        assertEquals(2, systemCalls)
    }

    // ---- A folder's chosen icon ----

    @Test
    fun chosenGlyphIsBareInThePacksColours() {
        val t = icons().apply { select(neon, IconChoice.Rewind) }
        val icon = t.chosen(ICON_REWIND, "games", 96)!!
        assertEquals(0, Color.alpha(icon.px(2, 48)))
        assertTrue(icon.drawsNearCentre())
        assertFalse(icon.hasPixel(Color.WHITE))
    }

    @Test
    fun chosenGlyphUsesTheEraDrawingUnderRetro() {
        val grid = List(16) { "4".repeat(16) }.joinToString("\n")
        val t = ThemedIcons(
            system = { _, _ -> ColorDrawable(SENTINEL) }, glyphDrawable = { ColorDrawable(Color.WHITE) }, filter = emptyMap(),
            roles = { emptyMap() }, external = null, retro = RetroIcons { grid },
        ).apply { select(neon, IconChoice.Retro80) }
        val icon = t.chosen(ICON_REWIND, "games", 72)!!
        assertEquals(RETRO80_PALETTE.getValue('4'), icon.px(36, 36))
        assertEquals("bare: no tile", 0, Color.alpha(icon.px(0, 0)))
    }

    @Test
    fun chosenPackIconIsDrawnAsIs() {
        val repo = object : IconPackRepository(ctx) {
            override fun drawable(pack: String, name: String): Drawable? = ColorDrawable(Color.MAGENTA).takeIf { name == "games_icon" }
        }
        val t = icons(external = repo).apply { select(neon, IconChoice.Rewind) }
        assertEquals(Color.MAGENTA, t.chosen("com.pack", "games_icon", 96)!!.px(1, 1))
        assertNull("a drawable the pack doesn't have", t.chosen("com.pack", "gone", 96))
    }

    @Test
    fun missingGlyphGivesNull() {
        val t = ThemedIcons(
            system = { _, _ -> ColorDrawable(SENTINEL) }, glyphDrawable = { null }, filter = emptyMap(), roles = { emptyMap() }, external = null,
        ).apply { select(neon, IconChoice.Rewind) }
        assertNull(t.chosen(ICON_REWIND, "nope", 96))
    }
}

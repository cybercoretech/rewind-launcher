package net.cybercoretech.rewind.screenshots

import net.cybercoretech.rewind.apps.icons.IconPackRepository
import net.cybercoretech.rewind.model.ICON_REWIND
import net.cybercoretech.rewind.model.FolderOptions
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.model.FolderLabel
import net.cybercoretech.rewind.model.FolderIcon
import net.cybercoretech.rewind.theme.ui.icons.RetroIcons
import org.junit.Assume
import net.cybercoretech.rewind.pages.modules.ModulesPage
import net.cybercoretech.rewind.model.ModuleFolder
import android.content.Context
import android.graphics.Color as AColor
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextStyle
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.RoborazziOptions.CompareOptions
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.StateFlow
import net.cybercoretech.rewind.ThemedIconLoader
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.home.PageEditSheet
import net.cybercoretech.rewind.settings.SettingsAccess
import net.cybercoretech.rewind.settings.SettingsHost
import net.cybercoretech.rewind.settings.SettingsRoute
import net.cybercoretech.rewind.settings.SettingsSection
import net.cybercoretech.rewind.model.ModulesContent
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.DrawerStyle
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithTag
import net.cybercoretech.rewind.model.AppModuleRow
import net.cybercoretech.rewind.model.ModuleCategory
import net.cybercoretech.rewind.model.ModulesConfig
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.IconChoice
import net.cybercoretech.rewind.model.IconScale
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.pages.HomeUiState
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.PageHost
import net.cybercoretech.rewind.pages.drawer.AppDrawer
import net.cybercoretech.rewind.pages.grid.GridPage
import net.cybercoretech.rewind.pages.list.ListPage
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.ui.PackLoad
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.icons.ThemedIcons
import net.cybercoretech.rewind.theme.ui.packBackdrop
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Every built-in pack x {list page, grid page, drawer, page sheet, Modules page}, plus the Modules page's first-run and
 * empty states and the List page with Retro 90s icons and with Favourites icons off in Neon Grid: 24 goldens under `src/test/screenshots`
 * (`<pack>-<screen>.png`), compared with a 1 % pixel threshold (`roborazzi.test.verify=true`; record with
 * `./gradlew :app:recordRoborazziDebug`).
 *
 * The pages are built directly from PageHost, ListPage and GridPage (not HomeScreen) because HomeScreen has no clock
 * hook, so a real clock would make the goldens drift. HomeScreen's wiring is covered by ThemedHomeScreenTest, not by
 * these images.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PackScreenshotTest(private val packId: String) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun packs(): List<String> = listOf("plain", "phosphor", "neon-grid", "beveled", "memphis", "mall-rat", "vhs", "lcd-pocket", "arcade", "y2k-chrome")

        private val OPTIONS by lazy { RoborazziOptions(compareOptions = CompareOptions(changeThreshold = 0.01F)) }
        private const val ICON_WAIT_MS = 10_000L
        private val CLOCK = ZonedDateTime.of(2026, 12, 3, 10, 42, 0, 0, ZoneOffset.UTC)
        private val LABELS = listOf(
            "Phone", "Camera", "Browser", "Messages", "Maps", "Music",
            "Calendar", "Notes", "Weather", "Files", "Radio", "A very long application name",
        )
        private val COLOURS = listOf(
            0xFFE53935, 0xFF8E24AA, 0xFF3949AB, 0xFF039BE5, 0xFF00897B, 0xFF7CB342,
            0xFFFDD835, 0xFFFB8C00, 0xFF6D4C41, 0xFF546E7A, 0xFFD81B60, 0xFF00ACC1,
        ).map { it.toInt() }
    }

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    private val keys = LABELS.indices.map { AppKey("com.fake.app$it", "Main", 0) }
    private val dockKeys = keys.subList(0, 4).toSet()
    private val entries = keys.mapIndexed { i, k -> AppEntry(k, LABELS[i], ProfileKind.PERSONAL) }
    private val apps = entries.associateBy { it.key }

    private val list = Page("l", ListContent(keys.take(5)))
    private val grid = Page(
        "g",
        GridContent(
            columns = 4, rows = 5,
            items = (0 until 8).map { AppItem("i$it", Cell((it % 4) * 2, (it / 4) * 2), keys[it]) },
        ),
    )

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 0f)
    }

    private fun pack(): ThemePack {
        val read = { path: String ->
            val file = File("../feature/theme/src/main/assets/$path")
            check(file.isFile) { "pack asset missing: ${file.absolutePath} (tests must run with :app as the working directory)" }
            file.readText()
        }
        return when (val load = PackCatalog(read).load(packId)) {
            is PackLoad.Ok -> load.pack
            else -> error("pack $packId did not load: $load")
        }
    }

    private fun config(home: String) = RewindConfig(
        pages = listOf(list, grid), homePageId = home, dock = keys.subList(0, 4),
        onboarded = true, packId = packId,
    )

    private fun ui(config: RewindConfig, pack: ThemePack) = HomeUiState(config, apps, entries, notice = null, pack = pack)

    /** Solid-colour system icons; Phone, Camera and Browser are the role apps, so they get glyphs under Rewind icons. */
    private fun fakeIcons(pack: ThemePack, choice: IconChoice = IconChoice.Rewind, external: IconPackRepository? = null): IconLoader {
        val themed = ThemedIcons(
            system = { key, _ -> ColorDrawable(COLOURS[keys.indexOf(key).coerceAtLeast(0)]) as Drawable },
            glyphDrawable = { name ->
                @Suppress("DiscouragedApi")
                val id = ctx.resources.getIdentifier("rw_glyph_$name", "drawable", ctx.packageName)
                if (id == 0) null else ctx.getDrawable(id)
            },
            filter = emptyMap(),
            roles = { mapOf("phone" to keys[0].packageName, "camera" to keys[1].packageName, "browser" to keys[2].packageName) },
            external = external,
            retro = RetroIcons { path -> File("../feature/theme/src/main/assets/$path").takeIf { it.isFile }?.readText() },
        )
        val loader = ThemedIconLoader(themed)
        loader.select(pack, choice)
        return Counting(loader)
    }

    /** Records which apps got a bitmap, so the test can wait for the icons that AppImage loads off the main thread. */
    private class Counting(private val inner: IconLoader) : IconLoader {
        val loaded: MutableSet<AppKey> = java.util.concurrent.ConcurrentHashMap.newKeySet()
        override fun load(key: AppKey, sizePx: Int): ImageBitmap? = inner.load(key, sizePx).also { if (it != null) loaded += key }
        override val generation: StateFlow<Int> get() = inner.generation
        override val drawsOwnTile: Boolean get() = inner.drawsOwnTile
        override fun folderIcon(icon: FolderIcon, sizePx: Int): ImageBitmap? = inner.folderIcon(icon, sizePx)
        override fun bare(): IconLoader {
            val b = inner.bare()
            return object : IconLoader {
                override fun load(key: AppKey, sizePx: Int): ImageBitmap? = b.load(key, sizePx).also { if (it != null) loaded += key }
                override val generation: StateFlow<Int> get() = b.generation
                override val drawsOwnTile: Boolean get() = true
            }
        }
    }

    @Composable private fun Themed(pack: ThemePack, content: @Composable () -> Unit) {
        RewindTheme(pack, plainFont = false, reducedMotion = true) {
            ProvideTextStyle(LocalTextStyle.current.merge(TextStyle(fontFamily = RewindTheme.current.body))) {
                Box(Modifier.fillMaxSize().packBackdrop(RewindTheme.current)) { content() }
            }
        }
    }

    private fun shoot(
        screen: String,
        icons: IconLoader,
        expected: Set<AppKey>,
        before: () -> Unit = {},
        content: @Composable (ThemePack) -> Unit,
    ) {
        val pack = pack()
        rule.setContent { Themed(pack) { content(pack) } }
        rule.waitForIdle()
        before()
        rule.waitForIdle()
        // Icons load on Dispatchers.Default: wait until every expected app has its bitmap, or fail.
        val loaded = (icons as Counting).loaded
        val deadline = System.nanoTime() + ICON_WAIT_MS * 1_000_000
        while (!loaded.containsAll(expected)) {
            check(System.nanoTime() < deadline) { "$packId-$screen: icons not loaded after ${ICON_WAIT_MS} ms, missing ${expected - loaded}" }
            Thread.sleep(50)
            rule.waitForIdle()
        }
        // A bitmap is recorded in load() before it reaches composition: let the posted value land first.
        repeat(3) {
            Thread.sleep(50)
            rule.waitForIdle()
        }
        rule.onRoot().captureRoboImage("src/test/screenshots/$packId-$screen.png", roborazziOptions = OPTIONS)
    }

    @Composable private fun HomePages(
        home: String,
        icons: IconLoader,
        pack: ThemePack,
        listIcons: Boolean = true,
        iconScale: IconScale = IconScale.M,
    ) {
        val config = config(home).copy(iconScale = iconScale)
        PageHost(state = ui(config, pack), icons = icons) { page ->
            when (val c = page.content) {
                is ListContent -> ListPage(
                    content = c, apps = apps, visible = entries, previews = emptyMap(), onLaunch = { _, _ -> },
                    onSwipeAction = { _, _ -> }, clock = { CLOCK }, is24Hour = true, icons = icons, showIcons = listIcons,
                )
                is GridContent -> GridPage(
                    content = c, apps = apps, editing = false, onLaunch = { _, _ -> }, onOpenFolder = {},
                    onEditEvent = {}, icons = icons, pickerApps = entries,
                )
                ModulesContent -> Unit // this test's configs hold no Modules page
            }
        }
    }

    @Test fun listPage() {
        val pack = pack()
        val icons = fakeIcons(pack)
        shoot("list", icons, dockKeys + keys.take(5)) { HomePages("l", icons, it) }
    }

    @Test fun listPageRetro90() {
        Assume.assumeTrue(packId == "neon-grid")
        val pack = pack()
        val icons = fakeIcons(pack, IconChoice.Retro90)
        shoot("list-retro90", icons, dockKeys + keys.take(5)) { HomePages("l", icons, it) }
    }

    @Test fun listPageNoIcons() {
        Assume.assumeTrue(packId == "neon-grid")
        val pack = pack()
        val icons = fakeIcons(pack)
        shoot("list-no-icons", icons, dockKeys) { HomePages("l", icons, it, listIcons = false) }
    }

    @Test fun gridPage() {
        val pack = pack()
        val icons = fakeIcons(pack)
        shoot("grid", icons, dockKeys + keys.take(8)) { HomePages("g", icons, it) }
    }

    @Test fun gridPageXL() {
        val pack = pack()
        val icons = fakeIcons(pack)
        shoot("grid-xl", icons, dockKeys + keys.take(8)) { HomePages("g", icons, it, iconScale = IconScale.XL) }
    }

    @Test fun homeScreenSettings() {
        val pack = pack()
        val icons = fakeIcons(pack)
        shoot("settings-home", icons, emptySet()) {
            SettingsHost(
                config = config("l"),
                onApply = {},
                onClose = {},
                access = SettingsAccess(),
                initial = SettingsRoute.Section(SettingsSection.HOME),
            )
        }
    }

    @Test fun drawer() {
        val pack = pack()
        val icons = fakeIcons(pack)
        shoot("drawer", icons, emptySet()) {
            AppDrawer(visible = entries, style = DrawerStyle.LIST, onLaunch = { _, _ -> }, onLongPress = {}, icons = icons)
        }
    }

    @Test fun modulesDrawer() {
        val pack = pack()
        val icons = fakeIcons(pack)
        val ai = keys.subList(4, 7)
        val modules = ModulesConfig(
            setUp = true,
            categories = listOf(
                ModuleCategory("ai", "AI", rows = ai.mapIndexed { i, k -> AppModuleRow("ai$i", k) }),
                ModuleCategory("music", "Music", glyph = "music", rows = listOf(AppModuleRow("m0", keys[7]))),
            ),
        )
        shoot("modules-drawer", icons, ai.toSet(), before = { rule.onNodeWithTag("modules-category-ai").performClick() }) {
            AppDrawer(
                visible = entries, style = DrawerStyle.MODULES, onLaunch = { _, _ -> }, onLongPress = {}, icons = icons,
                modules = modules,
            )
        }
    }

    @Test fun pageSheet() {
        val pack = pack()
        val icons = fakeIcons(pack)
        shoot("sheet", icons, dockKeys) {
            HomePages("l", icons, it)
            PageEditSheet(
                config = config("l"), pageId = "l", onApply = {}, onAddApp = {}, onWallpaper = {}, onSettings = {},
                onDismiss = {}, onTheme = {},
            )
        }
    }

    private val modulesSet = ModulesConfig(
        setUp = true,
        categories = listOf(
            ModuleCategory("ai", "AI", glyph = "ai", rows = keys.subList(4, 8).mapIndexed { i, k -> AppModuleRow("r$i", k) },
                folders = listOf(ModuleFolder("f1", "Tools", rows = listOf(AppModuleRow("r8", keys[8]), AppModuleRow("r9", keys[9]))))),
            ModuleCategory("music", "Music", glyph = "music"),
            ModuleCategory("games", "Games", glyph = "games"),
        ),
    )

    /** The Modules page on its own config (List + Modules), so the List and Grid goldens keep their two page dots. */
    @Composable private fun ModulesHome(modules: ModulesConfig, icons: IconLoader, pack: ThemePack) {
        val config = RewindConfig(
            pages = listOf(list, Page("m", ModulesContent)), homePageId = "m", dock = keys.subList(0, 4),
            onboarded = true, packId = packId, modules = modules,
        )
        PageHost(state = ui(config, pack), icons = icons) { page ->
            if (page.content is ModulesContent) ModulesPage(
                modules = modules, visible = entries, icons = icons, onLaunch = { _, _ -> }, onEdit = {}, onChangeIcon = {},
                onLongPressEmpty = {}, onOverlayChange = {}, selected = "ai", onSelect = {},
            )
        }
    }

    @Test fun modulesPage() {
        val pack = pack()
        val icons = fakeIcons(pack)
        shoot("modules", icons, dockKeys + keys.subList(4, 10)) { ModulesHome(modulesSet, icons, it) }
    }

    @Test fun modulesPageFirstRun() {
        Assume.assumeTrue(packId == "neon-grid")
        val icons = fakeIcons(pack())
        shoot("modules-first-run", icons, dockKeys) { ModulesHome(ModulesConfig(), icons, it) }
    }

    @Test fun modulesPageEmpty() {
        Assume.assumeTrue(packId == "neon-grid")
        val icons = fakeIcons(pack())
        shoot("modules-empty", icons, dockKeys) { ModulesHome(ModulesConfig(setUp = true), icons, it) }
    }

    /** A grid with a renamed app, a renamed app in a folder, and a folder with a chosen [icon]. */
    @Composable private fun NamedGrid(icons: IconLoader, pack: ThemePack, icon: FolderIcon) {
        val named = Page(
            "n",
            GridContent(
                columns = 4, rows = 5,
                items = listOf(
                    AppItem("i0", Cell(0, 0), keys[4], label = "Directions"),
                    AppItem("i1", Cell(2, 0), keys[5]),
                    FolderItem("f1", Cell(4, 0), "Games", listOf(keys[6], keys[7]), FolderOptions(icon = icon)),
                    FolderItem("f2", Cell(6, 0), "Tools", listOf(keys[8], keys[9]), labels = listOf(FolderLabel(keys[9], "My files"))),
                ),
            ),
        )
        val config = RewindConfig(pages = listOf(named), homePageId = "n", dock = keys.subList(0, 4), onboarded = true, packId = packId)
        PageHost(state = ui(config, pack), icons = icons) { page ->
            val c = page.content as GridContent
            GridPage(content = c, apps = apps, editing = false, onLaunch = { _, _ -> }, onOpenFolder = {}, onEditEvent = {}, icons = icons, pickerApps = entries)
        }
    }

    @Test fun gridNamed() {
        val pack = pack()
        val icons = fakeIcons(pack)
        shoot("grid-named", icons, dockKeys + keys.subList(4, 6) + keys.subList(8, 10)) { NamedGrid(icons, it, FolderIcon(ICON_REWIND, "games")) }
    }

    @Test fun gridPackFolderIcon() {
        Assume.assumeTrue(packId == "neon-grid")
        val pack = pack()
        val repo = object : IconPackRepository(ctx) {
            override fun drawable(pack: String, name: String): Drawable? = ColorDrawable(0xFFFFB300.toInt()).takeIf { name == "joystick" }
        }
        val icons = fakeIcons(pack, external = repo)
        shoot("grid-pack-folder-icon", icons, dockKeys + keys.subList(4, 6) + keys.subList(8, 10)) { NamedGrid(icons, it, FolderIcon("com.fake.pack", "joystick")) }
    }
}

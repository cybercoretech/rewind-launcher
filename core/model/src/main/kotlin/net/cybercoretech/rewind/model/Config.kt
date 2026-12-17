package net.cybercoretech.rewind.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
enum class DrawerStyle {
    @SerialName("list") LIST,
    @SerialName("grid") GRID,
    @SerialName("modules") MODULES,
}

/** Which screen edge the letter scroller sits on. */
@Serializable
enum class Side {
    @SerialName("left") LEFT,
    @SerialName("right") RIGHT,
}

@Serializable
data class RewindConfig(
    val schema: Int = 1,
    val pages: List<Page>,
    val homePageId: String,
    val dock: List<AppKey> = emptyList(),
    val drawerStyle: DrawerStyle = DrawerStyle.LIST,
    val favouritesLimit: Int = 12,
    val scrollerSide: Side = Side.RIGHT,
    val showGridLabels: Boolean = true,
    /** Each favourite on the List page shows its bare icon before its name (Settings → Layout → Favourites icons). */
    val listIcons: Boolean = true,
    /** False until first-run onboarding is finished or skipped; old files without the field decode as false. */
    val onboarded: Boolean = false,
    val packId: String = "neon-grid",
    /** Encoded [IconChoice]: "rewind", "system" or "pack:<packageName>". */
    val iconChoice: String = "rewind",
    val reducedMotion: Boolean = false,
    val plainFont: Boolean = false,
    val badges: BadgeSettings = BadgeSettings(),
    val modules: ModulesConfig = ModulesConfig(),
    /** The size of every Grid page (Settings → Layout); new Grid pages use it. */
    val gridColumns: Int = 5,
    val gridRows: Int = 6,
    /** Columns of the Grid drawer style. */
    val drawerColumns: Int = 5,
    /** How many dock apps show; [dock] may remember up to [DOCK_MAX]. */
    val dockSize: Int = DOCK_SIZE,
    /** How every folder looks (Settings → Folders). */
    val folders: FolderLook = FolderLook(),
    /** Apps' custom icons (long-press → Change icon); left out of the saved file while empty. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val iconOverrides: List<IconOverride> = emptyList(),
    /** True once the one-time upgrade has added the Modules page; it is never added again after that. */
    val modulesPageAdded: Boolean = false,
    /** The module the Modules page shows, kept across restarts; left out of the saved file while unset. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val modulesPageSelected: String? = null,
    /** Advanced options → Layout lock: nothing on the home screen can be moved, removed or edited. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val layoutLocked: Boolean = false,
    /** Advanced options → Icon size. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val iconScale: IconScale = IconScale.M,
    /** Advanced options → Label size. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val labelScale: LabelScale = LabelScale.M,
    /** Advanced options → Infinite scroll: swiping past the last page goes to the first. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val infiniteScroll: Boolean = false,
    /** Advanced options → Hidden apps: left out of the drawer, search and pickers (placed apps stay). */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val hiddenApps: List<AppKey> = emptyList(),
    /** Settings → Comfort: hold time, wobble allowance and larger touch areas; left out of the saved file while default. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val comfort: ComfortSettings = ComfortSettings(),
    /** A Hidden apps row at the end of the drawer. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val showHiddenRow: Boolean = false,
    /** Advanced options → Gestures: swipe up on the home pages. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val swipeUp: GestureAction = GestureAction.DRAWER,
    /** Advanced options → Gestures: swipe down on the home pages. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val swipeDown: GestureAction = GestureAction.SEARCH,
    /** The owner's own themes, kept as raw JSON and decoded one at a time (see `customEntries()`); left out while empty. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val customPacks: List<kotlinx.serialization.json.JsonElement> = emptyList(),
)

sealed interface IconChoice {
    data object Rewind : IconChoice
    data object System : IconChoice
    /** Rewind's built-in Retro 80s (pixel) and Retro 90s (beveled) icons, in their own fixed colours. */
    data object Retro80 : IconChoice
    data object Retro90 : IconChoice
    data class External(val packageName: String) : IconChoice

    fun encode(): String = when (this) {
        Rewind -> "rewind"
        System -> "system"
        Retro80 -> "retro80"
        Retro90 -> "retro90"
        is External -> "pack:$packageName"
    }

    companion object {
        fun parse(s: String): IconChoice? = when {
            s == "rewind" -> Rewind
            s == "system" -> System
            s == "retro80" -> Retro80
            s == "retro90" -> Retro90
            s.startsWith("pack:") && s.length > 5 -> External(s.removePrefix("pack:"))
            else -> null
        }
    }
}

val RewindJson: Json = Json {
    ignoreUnknownKeys = false
    classDiscriminator = "type"
    encodeDefaults = true
}

private const val SUPPORTED_SCHEMA = 1
/** The favourites limit [RewindConfig.validationError] accepts; the settings stepper stays inside it. */
val FAVOURITES_RANGE = 1..30
private val GRID_SIZE_RANGE = 1..12
/** The Layout settings' ranges; the steppers stay inside them. */
val GRID_COLUMNS_RANGE = 3..8
val GRID_ROWS_RANGE = 3..10
val DRAWER_COLUMNS_RANGE = 3..7
val DOCK_SIZE_RANGE = 3..7

/** The first problem found, as a short human-readable string, or null when the config is valid. */
fun RewindConfig.validationError(): String? {
    if (schema != SUPPORTED_SCHEMA) return "schema $schema is not supported"
    if (pages.isEmpty()) return "no pages"
    if (favouritesLimit !in FAVOURITES_RANGE) return "favouritesLimit $favouritesLimit is outside 1..30"
    if (gridColumns !in GRID_COLUMNS_RANGE || gridRows !in GRID_ROWS_RANGE) return "grid size ${gridColumns}x$gridRows is outside 3..8 x 3..10"
    if (drawerColumns !in DRAWER_COLUMNS_RANGE) return "drawerColumns $drawerColumns is outside 3..7"
    if (dockSize !in DOCK_SIZE_RANGE) return "dockSize $dockSize is outside 3..7"
    if (dock.size > DOCK_MAX) return "dock holds ${dock.size} apps, more than $DOCK_MAX"
    val ids = pages.map { it.id }
    ids.groupBy { it }.entries.firstOrNull { it.value.size > 1 }?.let { return "duplicate page id '${it.key}'" }
    if (IconChoice.parse(iconChoice) == null) return "iconChoice '$iconChoice' is not rewind, system or pack:<package>"
    if (!isHexColor(badges.customColor)) return "badges.customColor '${badges.customColor}' is not #rrggbb"
    modules.modulesError()?.let { return it }
    folders.folderLookError()?.let { return it }
    iconOverrides.iconOverridesError()?.let { return it }
    if (homePageId !in ids) return "homePageId '$homePageId' is not a page"
    if (pages.count { it.content is ModulesContent } > 1) return "more than one Modules page"
    widgetsError(this)?.let { return it }
    for (page in pages) {
        val grid = page.content as? GridContent ?: continue
        gridError(page.id, grid)?.let { return it }
    }
    return null
}

private fun gridError(pageId: String, grid: GridContent): String? {
    if (grid.columns !in GRID_SIZE_RANGE || grid.rows !in GRID_SIZE_RANGE) {
        return "page '$pageId' grid ${grid.columns}x${grid.rows} is outside 1..12"
    }
    val maxX = grid.columns * 2
    val maxY = grid.rows * 2
    for (item in grid.items) {
        val c = item.cell
        if (c.w < 1 || c.h < 1) return "page '$pageId' item '${item.id}' has an empty cell"
        if (c.x < 0 || c.y < 0 || c.x > maxX - c.w || c.y > maxY - c.h) {
            return "page '$pageId' item '${item.id}' is outside the grid"
        }
        if (item is FolderItem && item.apps.size < 2) return "page '$pageId' folder '${item.id}' has fewer than 2 apps"
        if (item is FolderItem) item.options.folderOptionsError(pageId, item.id)?.let { return it }
        if (item is AppItem && item.label != null && item.label.isBlank()) return "page '$pageId' item '${item.id}' has a blank name"
        if (item is FolderItem) {
            if (item.labels.any { it.label.isBlank() }) return "page '$pageId' folder '${item.id}' has a blank app name"
            if (item.labels.any { it.key !in item.apps }) return "page '$pageId' folder '${item.id}' names an app it doesn't hold"
            if (item.labels.map { it.key }.toSet().size != item.labels.size) return "page '$pageId' folder '${item.id}' names an app twice"
        }
    }
    for (i in grid.items.indices) {
        for (j in i + 1 until grid.items.size) {
            if (grid.items[i].cell.overlaps(grid.items[j].cell)) {
                return "page '$pageId' items '${grid.items[i].id}' and '${grid.items[j].id}' overlap"
            }
        }
    }
    return null
}

private fun Cell.overlaps(o: Cell): Boolean = x < o.x + o.w && o.x < x + w && y < o.y + o.h && o.y < y + h

package net.cybercoretech.rewind.model

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Page(
    val id: String,
    val content: PageContent,
    val showDock: Boolean = true,
    /** The widget strip of a List or Modules page (Grid pages hold widgets as items); left out of the file while empty. */
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val widgets: List<StripWidget> = emptyList(),
)

@Serializable
sealed interface PageContent

@Serializable
@SerialName("list")
data class ListContent(val favourites: List<AppKey>) : PageContent

/** The Modules page: no content of its own, it shows [RewindConfig.modules]. A config holds at most one. */
@Serializable
@SerialName("modules")
data object ModulesContent : PageContent

@Serializable
@SerialName("grid")
data class GridContent(val columns: Int = 5, val rows: Int = 6, val items: List<GridItem>) : PageContent

/** Position and size in half-cells: a grid of [GridContent.columns] x [GridContent.rows] spans twice that. */
@Serializable
data class Cell(val x: Int, val y: Int, val w: Int = 2, val h: Int = 2)

@Serializable
sealed interface GridItem {
    val id: String
    val cell: Cell
}

@Serializable
@SerialName("app")
data class AppItem(
    override val id: String,
    override val cell: Cell,
    val key: AppKey,
    /** This tile's own name (long-press → Rename); null shows the app's name. Left out of the file while unset. */
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val label: String? = null,
) : GridItem

/** A folder app's own name inside that folder. */
@Serializable
data class FolderLabel(val key: AppKey, val label: String)

@Serializable
@SerialName("folder")
data class FolderItem(
    override val id: String,
    override val cell: Cell,
    val title: String,
    val apps: List<AppKey>,
    /** This folder's own options; left out of the saved file while default, so untouched folders save as before. */
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val options: FolderOptions = FolderOptions(),
    /** Names given to apps inside this folder (one per app at most); left out of the file while empty. */
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val labels: List<FolderLabel> = emptyList(),
) : GridItem {
    /** [key]'s name in this folder, or null for the app's own. */
    fun labelOf(key: AppKey): String? = labels.firstOrNull { it.key == key }?.label
}

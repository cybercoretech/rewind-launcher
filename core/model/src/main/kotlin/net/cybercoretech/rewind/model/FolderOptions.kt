package net.cybercoretech.rewind.model

import kotlinx.serialization.Serializable

/** The colour value meaning "match the theme" in [FolderOptions.color]. */
const val FOLDER_COLOR_THEME = "theme"

/**
 * One folder's own options (long-press → Folder options). A null [shape] or [color] means "same as all folders".
 * [color] is [FOLDER_COLOR_THEME] or `#rrggbb`. [cover]: a tap opens the first app, a swipe up opens the folder.
 */
@Serializable
data class FolderOptions(
    val shape: FolderShape? = null,
    val color: String? = null,
    val hideLabel: Boolean = false,
    val sortAz: Boolean = false,
    val cover: Boolean = false,
    /** A chosen icon drawn instead of the previews (long-press → Change icon); left out of the file while unset. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val icon: FolderIcon? = null,
)

/** A folder's chosen icon: [source] is [ICON_REWIND] (a glyph named [name]) or an icon pack's package (its drawable). */
@Serializable
data class FolderIcon(val source: String, val name: String)

/** The global look with this folder's shape and colour put in place, where set. */
fun FolderLook.withOptions(o: FolderOptions): FolderLook {
    var look = if (o.shape != null) copy(shape = o.shape) else this
    look = when (val c = o.color) {
        null -> look
        FOLDER_COLOR_THEME -> look.copy(color = FolderColor.THEME)
        else -> look.copy(color = FolderColor.CUSTOM, customColor = c)
    }
    return look
}

/** The problem with these options, naming [pageId] and [folderId], or null. */
internal fun FolderOptions.folderOptionsError(pageId: String, folderId: String): String? {
    val c = color ?: return null
    return if (c == FOLDER_COLOR_THEME || isHexColor(c)) null
    else "page '$pageId' folder '$folderId' color '$c' is not theme or #rrggbb"
}

package net.cybercoretech.rewind.pages.grid

import net.cybercoretech.rewind.model.setFolderIcon
import net.cybercoretech.rewind.model.renameInFolder
import net.cybercoretech.rewind.model.renameApp
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.resetIcon
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.addFolder
import net.cybercoretech.rewind.model.makeFolder
import net.cybercoretech.rewind.model.moveInFolder
import net.cybercoretech.rewind.model.moveItem
import net.cybercoretech.rewind.model.placeApps
import net.cybercoretech.rewind.model.placeApp
import net.cybercoretech.rewind.model.removeFromFolder
import net.cybercoretech.rewind.model.removeItem
import net.cybercoretech.rewind.model.renameFolder
import net.cybercoretech.rewind.model.setFolderOrder

/** What the grid page asks its owner to change or do. Most map to one `GridOps` call, see [toOp]. */
sealed interface GridEditEvent {
    data class Move(val itemId: String, val cell: Cell) : GridEditEvent
    data class Remove(val itemId: String) : GridEditEvent
    data class MakeFolder(val dragId: String, val targetId: String) : GridEditEvent
    data object LongPressEmpty : GridEditEvent

    /** The app picker chose [key]; [cell] is the free cell the page found for it. */
    data class AddApp(val key: AppKey, val cell: Cell) : GridEditEvent

    /** The folder sheet's "Remove from folder"; the page has already checked there is room. */
    data class RemoveFromFolder(val folderId: String, val key: AppKey) : GridEditEvent

    /** The item menu's "App info". */
    data class AppInfo(val key: AppKey) : GridEditEvent

    /** The picker's "Add (n)": [keys] in tick order; the ones that don't fit are left out. */
    data class AddApps(val keys: List<AppKey>) : GridEditEvent

    /** "Add folder": a new folder named [title] holding [keys]. */
    data class AddFolder(val title: String, val keys: List<AppKey>) : GridEditEvent

    data class RenameFolder(val folderId: String, val title: String) : GridEditEvent

    /** [key] moves to position [toIndex] in the folder's full app order (hidden apps included). */
    data class MoveInFolder(val folderId: String, val key: AppKey, val toIndex: Int) : GridEditEvent

    /** The item menu's "Folder options": the caller opens the options sheet for [folderId]. */
    data class OpenFolderOptions(val folderId: String) : GridEditEvent

    /** A move inside an A–Z folder: [apps] is the whole new order (hidden apps included); sorting turns off. */
    data class ReorderFolder(val folderId: String, val apps: List<AppKey>) : GridEditEvent

    /** Long-press menu → Change icon: the caller opens the picker for [key]. */
    data class ChangeIcon(val key: AppKey) : GridEditEvent

    /** Long-press menu → Reset icon: [key] goes back to its normal icon. */
    data class ResetIcon(val key: AppKey) : GridEditEvent

    /** Rename (or Reset name, [label] null) for app tile [itemId]. */
    data class RenameApp(val itemId: String, val label: String?) : GridEditEvent

    /** Rename (or Reset name, [label] null) for [key] inside folder [folderId]. */
    data class RenameInFolder(val folderId: String, val key: AppKey, val label: String?) : GridEditEvent

    /** A folder's menu → Change icon: the caller opens the folder icon picker. */
    data class ChangeFolderIcon(val folderId: String) : GridEditEvent

    /** A folder's menu → Reset icon: back to its previews. */
    data class ResetFolderIcon(val folderId: String) : GridEditEvent

    /** TalkBack's "Move to page N": put [source] on page [pageId] (first free spot, or the end of its favourites). */
    data class MoveToPage(val source: net.cybercoretech.rewind.model.DragSource, val pageId: String) : GridEditEvent
}

/** The config change for this event on grid page [pageId], or null for events that change nothing ([LongPressEmpty], [AppInfo]). */
fun GridEditEvent.toOp(pageId: String): ((RewindConfig) -> RewindConfig)? = when (this) {
    is GridEditEvent.Move -> { c -> c.moveItem(pageId, itemId, cell) }
    is GridEditEvent.Remove -> { c -> c.removeItem(pageId, itemId) }
    is GridEditEvent.MakeFolder -> { c -> c.makeFolder(pageId, dragId, targetId) }
    is GridEditEvent.AddApp -> { c -> c.placeApp(pageId, key, cell) }
    is GridEditEvent.RemoveFromFolder -> { c -> c.removeFromFolder(pageId, folderId, key) }
    is GridEditEvent.AddApps -> { c -> c.placeApps(pageId, keys) }
    is GridEditEvent.AddFolder -> { c -> c.addFolder(pageId, title, keys) }
    is GridEditEvent.RenameFolder -> { c -> c.renameFolder(pageId, folderId, title) }
    is GridEditEvent.MoveInFolder -> { c -> c.moveInFolder(pageId, folderId, key, toIndex) }
    is GridEditEvent.ReorderFolder -> { c -> c.setFolderOrder(pageId, folderId, apps) }
    is GridEditEvent.ResetIcon -> { c -> c.resetIcon(key) }
    is GridEditEvent.RenameApp -> { c -> c.renameApp(pageId, itemId, label) }
    is GridEditEvent.RenameInFolder -> { c -> c.renameInFolder(pageId, folderId, key, label) }
    is GridEditEvent.ResetFolderIcon -> { c -> c.setFolderIcon(pageId, folderId, null) }
    GridEditEvent.LongPressEmpty, is GridEditEvent.AppInfo, is GridEditEvent.OpenFolderOptions, is GridEditEvent.ChangeIcon,
    is GridEditEvent.ChangeFolderIcon, is GridEditEvent.MoveToPage -> null
}

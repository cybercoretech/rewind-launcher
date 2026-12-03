package net.cybercoretech.rewind.pages.grid

import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.makeFolder
import net.cybercoretech.rewind.model.moveItem
import net.cybercoretech.rewind.model.placeApp
import net.cybercoretech.rewind.model.removeFromFolder
import net.cybercoretech.rewind.model.removeItem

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
}

/** The config change for this event on grid page [pageId], or null for events that change nothing ([LongPressEmpty], [AppInfo]). */
fun GridEditEvent.toOp(pageId: String): ((RewindConfig) -> RewindConfig)? = when (this) {
    is GridEditEvent.Move -> { c -> c.moveItem(pageId, itemId, cell) }
    is GridEditEvent.Remove -> { c -> c.removeItem(pageId, itemId) }
    is GridEditEvent.MakeFolder -> { c -> c.makeFolder(pageId, dragId, targetId) }
    is GridEditEvent.AddApp -> { c -> c.placeApp(pageId, key, cell) }
    is GridEditEvent.RemoveFromFolder -> { c -> c.removeFromFolder(pageId, folderId, key) }
    GridEditEvent.LongPressEmpty, is GridEditEvent.AppInfo -> null
}

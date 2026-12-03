package net.cybercoretech.rewind.pages.grid

import net.cybercoretech.rewind.model.Cell

/**
 * What the grid page asks its owner to change. Task 10 emits only [LongPressEmpty]; the others are defined here
 * so the page's signature is stable and are emitted by the editing gestures that follow.
 */
sealed interface GridEditEvent {
    data class Move(val itemId: String, val cell: Cell) : GridEditEvent
    data class Remove(val itemId: String) : GridEditEvent
    data class MakeFolder(val dragId: String, val targetId: String) : GridEditEvent
    data object LongPressEmpty : GridEditEvent
}

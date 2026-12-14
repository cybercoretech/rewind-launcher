package net.cybercoretech.rewind.modules

import net.cybercoretech.rewind.model.ModulesEdit

/** Where a dragged app would land: in [containerId] (a category or sub-folder), before [beforeRowId] or at the end. */
data class DropSpot(val containerId: String, val beforeRowId: String?)

/** What is under the finger while an app is dragged on the Modules page. */
sealed interface DragHit {
    /** An app tile; [after] is true in its right half. */
    data class Tile(val rowId: String, val after: Boolean) : DragHit

    /** A sub-folder heading; [upper] is true in its top half. */
    data class Heading(val folderId: String, val upper: Boolean) : DragHit

    data object None : DragHit
}

private fun PageSection.container(categoryId: String) = folderId ?: categoryId

/** The first app of [apps] from [from] on that is not [dragged], as a spot in [container]. */
private fun spotFrom(apps: List<PageApp>, from: Int, dragged: String, container: String) =
    DropSpot(container, apps.drop(from).firstOrNull { it.rowId != dragged }?.rowId)

/** The spot [hit] means for the app [draggedRowId], or null when it means nothing (over itself, or over nothing). */
fun dropSpot(sections: List<PageSection>, categoryId: String, draggedRowId: String, hit: DragHit): DropSpot? = when (hit) {
    is DragHit.Tile -> {
        if (hit.rowId == draggedRowId) null
        else sections.firstNotNullOfOrNull { s ->
            val i = s.apps.indexOfFirst { it.rowId == hit.rowId }
            if (i < 0) null else spotFrom(s.apps, if (hit.after) i + 1 else i, draggedRowId, s.container(categoryId))
        }
    }
    is DragHit.Heading -> {
        val i = sections.indexOfFirst { it.folderId == hit.folderId }
        when {
            i < 0 -> null
            hit.upper -> sections.getOrNull(i - 1)?.let { DropSpot(it.container(categoryId), null) }
            else -> spotFrom(sections[i].apps, 0, draggedRowId, sections[i].container(categoryId))
        }
    }
    DragHit.None -> null
}

/** [sections] with the app [draggedRowId] drawn at [spot], for the live preview. A null spot changes nothing. */
fun previewSections(sections: List<PageSection>, categoryId: String, draggedRowId: String, spot: DropSpot?): List<PageSection> {
    if (spot == null) return sections
    val dragged = sections.firstNotNullOfOrNull { s -> s.apps.firstOrNull { it.rowId == draggedRowId } } ?: return sections
    return sections.map { s ->
        val apps = s.apps.filter { it.rowId != draggedRowId }
        if (s.container(categoryId) != spot.containerId) return@map s.copy(apps = apps)
        val moved = dragged.copy(parentId = spot.containerId)
        val at = spot.beforeRowId?.let { b -> apps.indexOfFirst { it.rowId == b } }?.takeIf { it >= 0 } ?: apps.size
        s.copy(apps = apps.take(at) + moved + apps.drop(at))
    }
}

/** The spot one visible place earlier ([delta] -1) or later (+1) within the row's own section, or null at the ends. */
fun stepSpot(sections: List<PageSection>, categoryId: String, rowId: String, delta: Int): DropSpot? {
    val s = sections.firstOrNull { sec -> sec.apps.any { it.rowId == rowId } } ?: return null
    val i = s.apps.indexOfFirst { it.rowId == rowId }
    val c = s.container(categoryId)
    return when {
        delta < 0 -> if (i == 0) null else DropSpot(c, s.apps[i - 1].rowId)
        delta > 0 -> if (i == s.apps.lastIndex) null else DropSpot(c, s.apps.getOrNull(i + 2)?.rowId)
        else -> null
    }
}

/** The edit that puts [rowId] at [spot], or null when it is already there. */
fun placeEdit(sections: List<PageSection>, categoryId: String, rowId: String, spot: DropSpot): ModulesEdit.Place? {
    if (spot.beforeRowId == rowId) return null
    val s = sections.firstOrNull { sec -> sec.apps.any { it.rowId == rowId } }
    if (s != null && s.container(categoryId) == spot.containerId) {
        val i = s.apps.indexOfFirst { it.rowId == rowId }
        if (s.apps.getOrNull(i + 1)?.rowId == spot.beforeRowId) return null
    }
    return ModulesEdit.Place(rowId, spot.containerId, spot.beforeRowId)
}

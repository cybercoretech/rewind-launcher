package net.cybercoretech.rewind.widgets

import android.appwidget.AppWidgetManager
import android.os.Bundle
import androidx.compose.ui.unit.DpSize
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.WidgetRef
import net.cybercoretech.rewind.model.addGridWidget
import net.cybercoretech.rewind.model.addStripWidget
import net.cybercoretech.rewind.model.canAddStripWidget
import net.cybercoretech.rewind.model.stripHeightRange
import net.cybercoretech.rewind.model.rebindWidget
import net.cybercoretech.rewind.model.widgetRef
import net.cybercoretech.rewind.widgets.host.ProviderEntry
import net.cybercoretech.rewind.widgets.host.WidgetHostOps
import net.cybercoretech.rewind.widgets.host.WidgetTarget
import net.cybercoretech.rewind.widgets.host.cells
import kotlin.math.ceil

/** The size of a home page in dp (the screen less the system bars and dock, roughly). */
data class PageSizeDp(val width: Float, val height: Float)

/** One grid cell of a [columns] x [rows] page, in dp: (width, height). */
fun PageSizeDp.cellDp(columns: Int, rows: Int): Pair<Float, Float> = width / columns to height / rows

/**
 * The config with [ref] placed for [target]: setting one up again swaps the ref of that item (null if the item is
 * gone); a Grid page takes it at the provider's minimum size in cells, at the first free spot (null when none fits);
 * a List or Modules page appends it to its strip at the provider's minimum height, rounded up to whole cells.
 */
fun RewindConfig.placeWidget(ref: WidgetRef, entry: ProviderEntry, target: WidgetTarget, page: PageSizeDp): RewindConfig? {
    target.rebindItemId?.let { item ->
        if (widgetRef(target.pageId, item) == null) return null
        return rebindWidget(target.pageId, item, ref)
    }
    val p = pages.firstOrNull { it.id == target.pageId } ?: return null
    return when (val c = p.content) {
        is GridContent -> {
            val (cw, ch) = page.cellDp(c.columns, c.rows)
            val (w, h) = entry.cells(cw, ch)
            addGridWidget(target.pageId, ref, w * 2, h * 2)
        }
        else -> {
            val half = page.height / (gridRows * 2)
            // Whole cells (an even number of half-cells), as the resize sheet steps in cells.
            val halves = ceil(entry.minHeightDp / half).toInt()
            val height = ((halves + 1) / 2 * 2).coerceAtLeast(2).coerceAtMost(stripHeightRange(gridRows).last)
            if (!canAddStripWidget(target.pageId, height)) return null
            addStripWidget(target.pageId, ref, height)
        }
    }
}

/**
 * The coordinator's save step: places the widget in [current] through [apply], or says [noRoom] and reports false
 * (the coordinator then gives the id back).
 */
fun widgetAdder(
    current: () -> RewindConfig?,
    apply: (RewindConfig) -> Unit,
    page: () -> PageSizeDp,
    say: (String) -> Unit,
    noRoom: String,
): (WidgetRef, ProviderEntry, WidgetTarget, (Boolean) -> Unit) -> Unit = { ref, entry, target, done ->
    val next = current()?.placeWidget(ref, entry, target, page())
    if (next == null) {
        if (target.rebindItemId == null) say(noRoom)
        done(false)
    } else {
        apply(next)
        done(true)
    }
}

/**
 * Deletes host ids nothing uses. [inUse] null means the config isn't known (not loaded, or the file was unreadable):
 * then nothing is deleted, so widgets survive until the real config is back. Returns the deleted ids.
 *
 * Safe off the main thread while a bind runs: the host's ids are read first, then [inFlight], then [inUse]. A bind
 * allocates before it is in flight and is saved before it stops being in flight, so no id it holds is missed.
 */
fun cleanupWidgets(host: WidgetHostOps, inUse: () -> Set<Int>?, inFlight: () -> Int?): List<Int> {
    val allocated = host.allocatedIds()
    val busy = inFlight()
    val live = inUse() ?: return emptyList()
    return allocated.filter { it !in live && it != busy }.onEach(host::delete)
}

/** The size options a provider reads (min = max: the cell is exactly this big), in dp. */
// Vendored from Ghostdeck app/src/main/kotlin/net/cybercoretech/ghostdeck/widgets/host/AppWidgetRenderer.kt @ 9f5b23f (branch feat/m2-widgets).
fun appWidgetSizeOptions(size: DpSize): Bundle = Bundle().apply {
    val w = size.width.value.toInt()
    val h = size.height.value.toInt()
    putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, w)
    putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, h)
    putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, w)
    putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, h)
}

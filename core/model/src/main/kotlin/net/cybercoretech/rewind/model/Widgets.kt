package net.cybercoretech.rewind.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A ref whose host id was lost (restored from a backup): the widget asks to be set up again. */
const val WIDGET_UNBOUND = -1

/** Another app's widget: its host id on this phone, its provider (a flattened ComponentName) and profile. */
@Serializable
data class WidgetRef(val appWidgetId: Int, val provider: String, val userSerial: Long) {
    val bound: Boolean get() = appWidgetId != WIDGET_UNBOUND
}

/** A widget placed on a Grid page, in half-cells like apps and folders. */
@Serializable
@SerialName("widget")
data class WidgetItem(
    override val id: String,
    override val cell: Cell,
    val widget: WidgetRef,
) : GridItem

/**
 * A widget in a List or Modules page's strip, full width. [height] is in half-cells of the configured grid row
 * height ([RewindConfig.gridRows]), so converting a page to a grid keeps it the same height.
 */
@Serializable
data class StripWidget(val id: String, val widget: WidgetRef, val height: Int)


/** The most half-cells a page's whole strip may take: the page less a row for the header and one for its own content. */
fun stripRoom(gridRows: Int): Int = (gridRows * 2 - 4).coerceAtLeast(2)

/** The strip heights a widget may take on a config with [gridRows] rows. */
fun stripHeightRange(gridRows: Int): IntRange = 1..gridRows * 2

/** Problems with the widgets of [config], or null. */
internal fun widgetsError(config: RewindConfig): String? {
    val bound = mutableListOf<Int>()
    for (page in config.pages) {
        val grid = (page.content as? GridContent)?.items.orEmpty().filterIsInstance<WidgetItem>().map { it.id to it.widget }
        for ((id, ref) in grid + page.widgets.map { it.id to it.widget }) {
            if (ref.provider.isBlank()) return "page '${page.id}' widget '$id' has no provider"
            if (ref.bound) bound += ref.appWidgetId
        }
        page.widgets.firstOrNull { it.height !in stripHeightRange(config.gridRows) }?.let {
            return "page '${page.id}' widget '${it.id}' height ${it.height} is outside ${stripHeightRange(config.gridRows)}"
        }
    }
    bound.groupBy { it }.entries.firstOrNull { it.value.size > 1 }?.let { return "widget id ${it.key} is used twice" }
    return null
}

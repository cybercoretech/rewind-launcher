package net.cybercoretech.rewind.pages.widgets

import android.content.Context
import android.view.View
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.DpSize

/** What pages need from the app's widget host: whether a widget's provider still exists, a view for it, and its size. */
interface WidgetViews {
    fun hasProvider(id: Int): Boolean

    /** A new view for widget [id]; may throw for a broken provider. */
    fun createView(context: Context, id: Int): View

    /** Tells the provider the widget is exactly [size]. */
    fun setSize(view: View, size: DpSize)
}

/** The app's widget host, provided once by the activity; null (tests, previews) draws widgets as unavailable. */
val LocalWidgetViews = staticCompositionLocalOf<WidgetViews?> { null }

/** What the person did to a widget on page [pageId]; the home screen turns it into a config change or a bind. */
sealed interface WidgetEvent {
    val pageId: String
    val itemId: String

    /** Set a restored (unbound) widget up again. */
    data class SetUp(override val pageId: String, override val itemId: String) : WidgetEvent
    data class Remove(override val pageId: String, override val itemId: String) : WidgetEvent

    /** A grid widget's new size, in half-cells. */
    data class ResizeGrid(override val pageId: String, override val itemId: String, val w: Int, val h: Int) : WidgetEvent

    /** A strip widget's new height, in half-cells. */
    data class ResizeStrip(override val pageId: String, override val itemId: String, val height: Int) : WidgetEvent

    /** A strip widget moved up (-1) or down (+1). */
    data class Move(override val pageId: String, override val itemId: String, val delta: Int) : WidgetEvent
}

package net.cybercoretech.rewind.widgets

import android.appwidget.AppWidgetHostView
import android.content.Context
import android.view.View
import androidx.compose.ui.unit.DpSize
import net.cybercoretech.rewind.pages.widgets.WidgetViews
import net.cybercoretech.rewind.widgets.host.PendingBind
import net.cybercoretech.rewind.widgets.host.RewindWidgetHost
import net.cybercoretech.rewind.widgets.host.WidgetBindFlow
import net.cybercoretech.rewind.widgets.host.WidgetProviders

/**
 * The widget host and its bind flow, kept for the whole process (on [net.cybercoretech.rewind.RewindApp]) so a bind
 * that started before the activity was recreated finishes in the new one.
 */
class WidgetRuntime(context: Context) {
    val host = RewindWidgetHost(context)
    val flow = WidgetBindFlow(host, host.managerOps())
    val providers = WidgetProviders(context)

    /** The widget being bound and the page size it was asked for, across activity recreation. */
    var pending: PendingBind? = null
    var pageSize: PageSizeDp = PageSizeDp(0f, 0f)

    /** What the pages draw widgets with. */
    val views: WidgetViews = object : WidgetViews {
        override fun hasProvider(id: Int): Boolean = host.hasProvider(id)
        override fun createView(context: Context, id: Int): View = host.createView(context, id)
        override fun setSize(view: View, size: DpSize) {
            (view as? AppWidgetHostView)?.updateAppWidgetOptions(appWidgetSizeOptions(size))
        }
    }
}

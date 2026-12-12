package net.cybercoretech.rewind.pages.widgets

import android.content.Context
import android.view.View
import androidx.compose.ui.unit.DpSize

/** Draws each widget as a plain view tagged with its id; [present] says which providers exist. */
class FakeWidgetViews(
    var present: (Int) -> Boolean = { true },
    var throwOnCreate: Boolean = false,
) : WidgetViews {
    val views = mutableMapOf<Int, View>()
    val sizes = mutableListOf<Pair<Int, DpSize>>()
    val clicks = mutableListOf<Int>()

    override fun hasProvider(id: Int): Boolean = present(id)

    override fun createView(context: Context, id: Int): View {
        if (throwOnCreate) throw IllegalStateException("provider broke")
        return View(context).apply {
            tag = "fake-widget-$id"
            isClickable = true
            setOnClickListener { clicks += id }
        }.also { views[id] = it }
    }

    override fun setSize(view: View, size: DpSize) {
        sizes += (views.entries.firstOrNull { it.value === view }?.key ?: -1) to size
    }
}

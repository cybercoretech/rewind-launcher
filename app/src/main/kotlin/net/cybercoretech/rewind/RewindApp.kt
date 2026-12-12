package net.cybercoretech.rewind

import android.app.Application
import net.cybercoretech.rewind.widgets.WidgetRuntime

class RewindApp : Application() {
    /** The widget host for the whole process; created on first use. */
    val widgets: WidgetRuntime by lazy { WidgetRuntime(this) }
}

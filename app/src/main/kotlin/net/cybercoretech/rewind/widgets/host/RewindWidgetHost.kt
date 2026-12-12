// Vendored from Ghostdeck app/src/main/kotlin/net/cybercoretech/ghostdeck/widgets/host/GhostdeckWidgetHost.kt @ 9f5b23f (branch feat/m2-widgets).
package net.cybercoretech.rewind.widgets.host

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.UserHandle
import android.os.UserManager

/** Owns the [AppWidgetHost] ([REWIND_HOST_ID]). Call [start] from onStart and [stop] from onStop. */
class RewindWidgetHost(context: Context) : WidgetHostOps {
    private val appContext = context.applicationContext
    val host: AppWidgetHost = AppWidgetHost(appContext, REWIND_HOST_ID)
    val manager: AppWidgetManager = AppWidgetManager.getInstance(appContext)

    override fun allocate(): Int = host.allocateAppWidgetId()
    override fun delete(id: Int) = host.deleteAppWidgetId(id)
    override fun allocatedIds(): Set<Int> = host.appWidgetIds.toSet()

    fun start() = host.startListening()
    fun stop() = host.stopListening()

    /** See the contract on the top-level [deleteOrphans]. */
    fun deleteOrphans(liveIds: Set<Int>, inFlight: Set<Int>, dryRun: Boolean = false): List<Int> =
        deleteOrphans(this, liveIds, inFlight, dryRun)

    fun hasProvider(id: Int): Boolean = manager.getAppWidgetInfo(id) != null

    fun createView(context: Context, id: Int): AppWidgetHostView {
        val info = manager.getAppWidgetInfo(id)
        return host.createView(context, id, info)
    }

    fun managerOps(): WidgetManagerOps = object : WidgetManagerOps {
        private val users = appContext.getSystemService(UserManager::class.java)

        override fun bindIfAllowed(id: Int, user: UserHandle, provider: ComponentName): Boolean =
            manager.bindAppWidgetIdIfAllowed(id, user, provider, null)

        override fun needsConfigure(id: Int): Boolean {
            val info = manager.getAppWidgetInfo(id) ?: return false
            return info.configure != null &&
                info.configureOptional().not()
        }

        override fun userSerial(user: UserHandle): Long = users.getSerialNumberForUser(user)
    }

    private fun AppWidgetProviderInfo.configureOptional(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL != 0

    companion object {
        const val REWIND_HOST_ID = 2048
    }
}

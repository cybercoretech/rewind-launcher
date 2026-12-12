// Vendored from Ghostdeck app/src/main/kotlin/net/cybercoretech/ghostdeck/widgets/host/WidgetBindCoordinator.kt @ 9f5b23f (branch feat/m2-widgets).
package net.cybercoretech.rewind.widgets.host

import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import net.cybercoretech.rewind.model.WidgetRef

/** Where a widget being bound goes: a page, and the widget item it replaces when setting one up again. */
data class WidgetTarget(val pageId: String, val rebindItemId: String?)

/** The provider and target of the widget being bound; kept across activity recreation with [WidgetBindCoordinator.restore]. */
data class PendingBind(val entry: ProviderEntry, val target: WidgetTarget)

/**
 * Drives [WidgetBindFlow] from the activity's result callbacks: bind permission, then configure, then the config
 * save. A bind never starts while another is in flight ([busy]), and the id stays protected until the save is done.
 * The flow itself lives for the whole process, so a recreated activity picks up where the old one stopped.
 */
class WidgetBindCoordinator(
    private val flow: WidgetBindFlow,
    private val launchBind: (Intent) -> Unit,
    private val launchConfigure: (appWidgetId: Int) -> Unit,
    /** Saves [ref] for [target]; calls back on the main thread once saved (true) or not (false). */
    private val addWidget: (ref: WidgetRef, entry: ProviderEntry, target: WidgetTarget, onCommitted: (Boolean) -> Unit) -> Unit,
    private val onFailed: (String) -> Unit = {},
) {
    /** True from [start] until the widget is saved or the flow gives up; the picker disables its rows. */
    var busy by mutableStateOf(flow.inFlightId != null)
        private set

    /** The widget being bound. Keep it across activity recreation. */
    var pending: PendingBind? = null
        private set

    fun restore(saved: PendingBind?) {
        pending = saved
        busy = flow.inFlightId != null
    }

    fun start(entry: ProviderEntry, target: WidgetTarget) {
        if (busy || flow.inFlightId != null) return
        pending = PendingBind(entry, target)
        handle(flow.start(entry.provider, entry.user))
    }

    fun onBindResult(ok: Boolean) = handle(flow.onBindResult(ok))

    fun onConfigureResult(ok: Boolean) = handle(flow.onConfigureResult(ok))

    private fun handle(step: BindStep) {
        when (step) {
            is BindStep.NeedBindPermission -> launching { launchBind(step.intent) }
            is BindStep.NeedConfigure -> launching { launchConfigure(step.id) }
            is BindStep.Done -> {
                val id = step.ref.appWidgetId
                val p = pending
                if (p == null) flow.cancel()
                else addWidget(step.ref, p.entry, p.target) { committed ->
                    if (committed) flow.placed(id) else flow.cancel()
                    busy = flow.inFlightId != null
                }
            }
            // A denied dialog or a cancelled configure is the user's answer: nothing to say. A result with no flow behind it
            // (the process died in between) has an id of null, and the orphan cleanup already took care of the host id.
            is BindStep.Failed -> Unit
        }
        busy = flow.inFlightId != null
    }

    private inline fun launching(launch: () -> Unit) {
        try {
            launch()
        } catch (e: RuntimeException) {
            flow.cancel()
            onFailed("Couldn't add that widget. Its app didn't open.")
        }
    }
}

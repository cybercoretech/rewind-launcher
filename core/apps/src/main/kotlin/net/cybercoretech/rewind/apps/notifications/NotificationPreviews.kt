// Adapted from Ghostdeck 34bb178:app/src/main/kotlin/net/cybercoretech/ghostdeck/badges/BadgeCounts.kt
package net.cybercoretech.rewind.apps.notifications

import java.lang.ref.WeakReference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** What a preview needs from one notification. Kept in memory only, never persisted or sent anywhere. */
data class PreviewSource(
    val sbnKey: String,
    val packageName: String,
    val userSerial: Long,
    val title: String,
    val text: String,
    val postedAt: Long,
    val isOngoing: Boolean,
    val isGroupSummary: Boolean,
    val canShowBadge: Boolean,
    /** `Notification.number`: how many items the app says this notification stands for; 0 when it doesn't say. */
    val number: Int = 0,
)

/**
 * The newest eligible notification of one app, plus how many eligible ones the app has ([count], for the preview's
 * `+N`) and the number its badge shows ([badgeCount]: each notification's own number, or one, summed and capped at
 * [MAX_BADGE_COUNT]).
 */
data class NotificationPreview(
    val sbnKey: String,
    val title: String,
    val text: String,
    val count: Int,
    val badgeCount: Int = count,
    /** The app the notification came from, and its profile: the Pager names the app and leaves out hidden ones. */
    val packageName: String = "",
    val userSerial: Long = 0,
    /** When the newest one was posted (ms since the epoch): the Pager lists apps newest first. */
    val postedAt: Long = 0,
)

const val MAX_BADGE_COUNT = 999

/** Latest-notification previews keyed by [key]. Empty until the user grants notification access. */
object NotificationPreviews {
    private val _previews = MutableStateFlow<Map<String, NotificationPreview>>(emptyMap())
    val previews: StateFlow<Map<String, NotificationPreview>> = _previews

    @Volatile private var service: WeakReference<PreviewListenerService>? = null

    fun key(pkg: String, userSerial: Long): String = "$pkg|$userSerial"

    fun recompute(active: List<PreviewSource>) {
        _previews.value = active
            .filter { it.canShowBadge && !it.isOngoing && !it.isGroupSummary }
            .groupBy { key(it.packageName, it.userSerial) }
            .mapValues { (_, list) ->
                val latest = list.maxBy { it.postedAt }
                // Summed as Long so an app posting huge numbers cannot overflow.
                val badge = list.sumOf { maxOf(it.number, 1).toLong() }.coerceAtMost(MAX_BADGE_COUNT.toLong()).toInt()
                NotificationPreview(latest.sbnKey, latest.title, latest.text, list.size, badge, latest.packageName, latest.userSerial, latest.postedAt)
            }
    }

    /** Sends the notification's content intent. Does nothing if the listener is not connected or the key is gone. */
    fun open(sbnKey: String) {
        service?.get()?.openNotification(sbnKey)
    }

    /** Dismisses the notification. Does nothing if the listener is not connected. */
    fun dismiss(sbnKey: String) {
        service?.get()?.dismissNotification(sbnKey)
    }

    internal fun attach(s: PreviewListenerService) { service = WeakReference(s) }

    /** Forgets [s], but only if it is still the attached one: a late disconnect of an old instance must not unplug the new. */
    internal fun detach(s: PreviewListenerService) { if (service?.get() === s) service = null }

    internal fun isAttached(s: PreviewListenerService): Boolean = service?.get() === s

    internal fun detachAll() { service = null }
}

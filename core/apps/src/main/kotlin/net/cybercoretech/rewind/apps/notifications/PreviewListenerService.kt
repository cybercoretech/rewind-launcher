// Adapted from Ghostdeck 34bb178:app/src/main/kotlin/net/cybercoretech/ghostdeck/badges/BadgeListenerService.kt
package net.cybercoretech.rewind.apps.notifications

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.UserHandle
import android.os.UserManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.concurrent.ConcurrentHashMap

/**
 * Feeds [NotificationPreviews]. Bound by the system only once the user grants notification access in system settings.
 *
 * Privacy: title and text stay in memory for the on-screen preview. Nothing is stored or sent anywhere.
 */
open class PreviewListenerService : NotificationListenerService() {
    private val serials = ConcurrentHashMap<UserHandle, Long>()

    override fun onListenerConnected() {
        NotificationPreviews.attach(this)
        refresh()
    }

    override fun onListenerDisconnected() {
        NotificationPreviews.detach(this)
        NotificationPreviews.recompute(emptyList())
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) = refresh()
    override fun onNotificationRemoved(sbn: StatusBarNotification) = refresh()
    override fun onNotificationRankingUpdate(rankingMap: RankingMap?) = refresh()

    /** The active notifications; empty if the listener is not bound right now. */
    internal open fun activeSbns(): List<StatusBarNotification> =
        runCatching { activeNotifications }.getOrNull()?.toList().orEmpty()

    /** Whether the notification's channel and app allow a badge. A notification the ranking does not know counts as allowed. */
    internal open fun canShowBadge(key: String): Boolean {
        val ranking = Ranking()
        return !currentRanking.getRanking(key, ranking) || (ranking.canShowBadge() && (ranking.channel?.canShowBadge() ?: true))
    }

    internal open fun lookupSerial(user: UserHandle): Long =
        (getSystemService(Context.USER_SERVICE) as UserManager).getSerialNumberForUser(user)

    /** The serial number of [user]; a binder call, so asked once per user. */
    private fun serialOf(user: UserHandle): Long = serials.getOrPut(user) { lookupSerial(user) }

    internal fun toSource(sbn: StatusBarNotification): PreviewSource {
        val n = sbn.notification
        val extras = n.extras
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)
            ?: extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: n.tickerText
        return PreviewSource(
            sbnKey = sbn.key,
            packageName = sbn.packageName,
            userSerial = serialOf(sbn.user),
            title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty(),
            text = text?.toString().orEmpty(),
            postedAt = sbn.postTime,
            isOngoing = n.flags and (Notification.FLAG_ONGOING_EVENT or Notification.FLAG_FOREGROUND_SERVICE) != 0,
            isGroupSummary = n.flags and Notification.FLAG_GROUP_SUMMARY != 0,
            canShowBadge = canShowBadge(sbn.key),
            number = n.number,
        )
    }

    private fun refresh() {
        NotificationPreviews.recompute(activeSbns().map(::toSource))
    }

    internal fun openNotification(key: String) {
        val sbn = activeSbns().firstOrNull { it.key == key } ?: return
        val n = sbn.notification
        val intent = n.contentIntent ?: return
        val options: Bundle? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                .toBundle()
        } else {
            null
        }
        try {
            intent.send(this, 0, null, null, null, null, options)
        } catch (_: PendingIntent.CanceledException) {
            return
        }
        if (n.flags and Notification.FLAG_AUTO_CANCEL != 0) dismissNotification(key)
    }

    internal fun dismissNotification(key: String) {
        runCatching { cancelNotification(key) }
    }
}

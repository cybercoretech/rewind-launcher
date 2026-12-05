// Adapted from Ghostdeck 34bb178:app/src/test/kotlin/net/cybercoretech/ghostdeck/badges/BadgeListenerServiceTest.kt
package net.cybercoretech.rewind.apps.notifications

import android.app.Notification
import android.os.Process
import android.service.notification.StatusBarNotification
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PreviewListenerServiceTest {
    internal class TestService : PreviewListenerService() {
        var active = listOf<StatusBarNotification>()
        val badgeAllowed = HashMap<String, Boolean>()
        override fun activeSbns() = active
        override fun canShowBadge(key: String) = badgeAllowed[key] ?: true
        override fun lookupSerial(user: android.os.UserHandle): Long = 0
    }

    @Before fun reset() = NotificationPreviews.recompute(emptyList())
    @After fun restore() { NotificationPreviews.detachAll(); NotificationPreviews.recompute(emptyList()) }

    private fun sbn(id: Int, flags: Int = 0, title: CharSequence? = "T", text: CharSequence? = "body", at: Long = 100) =
        StatusBarNotification(
            "com.a", "com.a", id, null, 1, 1, 0,
            Notification().apply {
                this.flags = flags
                extras.putCharSequence(Notification.EXTRA_TITLE, title)
                extras.putCharSequence(Notification.EXTRA_TEXT, text)
            },
            Process.myUserHandle(), at,
        )

    @Test fun mapsStatusBarNotificationToSource() {
        val s = Robolectric.setupService(TestService::class.java)
        val n = sbn(1, flags = Notification.FLAG_FOREGROUND_SERVICE)
        val src = s.toSource(n)
        assertEquals(PreviewSource(n.key, "com.a", 0, "T", "body", 100, true, false, true), src)
        assertTrue(s.toSource(sbn(2, Notification.FLAG_ONGOING_EVENT)).isOngoing)
        assertTrue(s.toSource(sbn(3, Notification.FLAG_GROUP_SUMMARY)).isGroupSummary)
        val empty = s.toSource(sbn(4, title = null, text = null))
        assertEquals("", empty.title)
        assertEquals("", empty.text)
        s.badgeAllowed[n.key] = false
        assertFalse(s.toSource(n).canShowBadge)
    }

    @Test fun theNotificationNumberReachesTheSource() {
        val s = Robolectric.setupService(TestService::class.java)
        val n = sbn(5).apply { notification.number = 4 }
        assertEquals(4, s.toSource(n).number)
    }

    @Test fun rankingUpdateRecomputesAndDisconnectClears() {
        val s = Robolectric.setupService(TestService::class.java)
        s.active = listOf(sbn(1), sbn(2, at = 200))
        s.onNotificationRankingUpdate(null)
        assertEquals(2, NotificationPreviews.previews.value["com.a|0"]?.count)
        s.onListenerDisconnected()
        assertTrue(NotificationPreviews.previews.value.isEmpty())
    }

    @Test fun openingAGoneKeyDoesNotCrash() {
        val s = Robolectric.setupService(TestService::class.java)
        s.onListenerConnected()
        NotificationPreviews.open("missing")
        NotificationPreviews.dismiss("missing")
        assertTrue(ApplicationProvider.getApplicationContext<android.content.Context>() != null)
    }
}

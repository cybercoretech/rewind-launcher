// Adapted from Ghostdeck 34bb178:app/src/test/kotlin/net/cybercoretech/ghostdeck/badges/BadgeCountsTest.kt
package net.cybercoretech.rewind.apps.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NotificationPreviewsTest {
    @Before fun reset() = NotificationPreviews.recompute(emptyList())

    private fun n(
        key: String, pkg: String = "com.a", user: Long = 0, at: Long = 0, title: String = "t", text: String = "x",
        ongoing: Boolean = false, summary: Boolean = false, canShow: Boolean = true, number: Int = 0,
    ) = PreviewSource(key, pkg, user, title, text, at, ongoing, summary, canShow, number)

    private fun only() = NotificationPreviews.previews.value[NotificationPreviews.key("com.a", 0)]

    @Test fun previewsCarryAppAndTime() {
        NotificationPreviews.recompute(listOf(n("k1", at = 5), n("k2", at = 9, title = "Ann", text = "hi"), n("k3", pkg = "com.b", user = 10, at = 7)))
        val a = only()!!
        assertEquals("com.a", a.packageName)
        assertEquals(0L, a.userSerial)
        assertEquals(9L, a.postedAt)
        val b = NotificationPreviews.previews.value[NotificationPreviews.key("com.b", 10)]!!
        assertEquals("com.b", b.packageName)
        assertEquals(10L, b.userSerial)
    }

    @Test fun badgeCountUsesTheAppsOwnNumber() {
        NotificationPreviews.recompute(listOf(n("k", number = 3)))
        assertEquals(3, only()?.badgeCount)
        assertEquals(1, only()?.count)
    }

    @Test fun badgeCountCountsOnePerNotificationWithoutANumber() {
        NotificationPreviews.recompute(listOf(n("a"), n("b")))
        assertEquals(2, only()?.badgeCount)
        assertEquals(2, only()?.count)
    }

    @Test fun badgeCountAddsNumbersAcrossNotifications() {
        NotificationPreviews.recompute(listOf(n("a", number = 3), n("b", number = 2)))
        assertEquals(5, only()?.badgeCount)
    }

    @Test fun aHugeNumberIsCappedAt999() {
        NotificationPreviews.recompute(listOf(n("a", number = Int.MAX_VALUE), n("b", number = Int.MAX_VALUE)))
        assertEquals(999, only()?.badgeCount)
    }

    @Test fun filteredNotificationsAddNothing() {
        NotificationPreviews.recompute(
            listOf(n("o", ongoing = true, number = 5), n("s", summary = true, number = 5), n("h", canShow = false, number = 5)),
        )
        assertEquals(null, only())
    }

    @Test fun latestNonOngoingWins() {
        NotificationPreviews.recompute(
            listOf(
                n("old", at = 1, title = "old"),
                n("new", at = 5, title = "new", text = "hello"),
                n("ongoing", at = 9, ongoing = true),
                n("summary", at = 10, summary = true),
                n("other", pkg = "com.b", at = 2),
                n("otherUser", user = 10, at = 3),
            ),
        )
        val p = NotificationPreviews.previews.value
        assertEquals(NotificationPreview("new", "new", "hello", 2, packageName = "com.a", userSerial = 0, postedAt = 5), p[NotificationPreviews.key("com.a", 0)])
        assertEquals(1, p[NotificationPreviews.key("com.b", 0)]?.count)
        assertEquals("otherUser", p[NotificationPreviews.key("com.a", 10)]?.sbnKey)
        assertEquals("com.a|0", NotificationPreviews.key("com.a", 0))
        assertEquals(3, p.size)
    }

    @Test fun respectsCanShowBadge() {
        NotificationPreviews.recompute(listOf(n("hidden", canShow = false, at = 9), n("shown", at = 1)))
        val p = NotificationPreviews.previews.value[NotificationPreviews.key("com.a", 0)]
        assertEquals("shown", p?.sbnKey)
        assertEquals(1, p?.count)
    }

    @Test fun emptyWhenListenerDisconnected() {
        NotificationPreviews.recompute(listOf(n("k")))
        assertEquals(1, NotificationPreviews.previews.value.size)
        NotificationPreviews.recompute(emptyList())
        assertTrue(NotificationPreviews.previews.value.isEmpty())
    }

    @Test fun openAndDismissWithoutListenerDoNothing() {
        NotificationPreviews.open("gone")
        NotificationPreviews.dismiss("gone")
    }

    @Test fun detachOfAnOldServiceKeepsTheNewOne() {
        val old = PreviewListenerService()
        val fresh = PreviewListenerService()
        NotificationPreviews.attach(old)
        NotificationPreviews.attach(fresh)
        NotificationPreviews.detach(old) // the system disconnects the old instance after the new one connected
        assertTrue(NotificationPreviews.isAttached(fresh))
        NotificationPreviews.detach(fresh)
        assertTrue(!NotificationPreviews.isAttached(fresh))
    }
}

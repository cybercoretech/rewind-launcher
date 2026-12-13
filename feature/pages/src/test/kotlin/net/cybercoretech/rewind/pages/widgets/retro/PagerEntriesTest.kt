package net.cybercoretech.rewind.pages.widgets.retro

import net.cybercoretech.rewind.apps.notifications.NotificationPreview
import org.junit.Assert.assertEquals
import org.junit.Test

class PagerEntriesTest {
    private fun p(key: String, pkg: String, at: Long, user: Long = 0, title: String = "Ann", text: String = "hi") =
        "$pkg|$user" to NotificationPreview(key, title, text, 1, 1, packageName = pkg, userSerial = user, postedAt = at)

    private fun host(hidden: Set<String> = emptySet(), privateSerials: Set<Long> = emptySet()) = RetroHost(
        notificationAccess = true,
        label = { pkg, _ -> pkg.removePrefix("com.").replaceFirstChar { it.uppercase() } },
        shown = { pkg, serial -> pkg !in hidden && serial !in privateSerials },
        openNotification = {},
        openAccessSettings = {},
    )

    @Test fun pagerNewestFirstOnePerApp() {
        val out = pagerEntries(mapOf(p("k1", "com.mail", 5), p("k2", "com.chat", 9), p("k3", "com.sms", 7)), host())
        assertEquals(listOf("k2", "k3", "k1"), out.map { it.sbnKey })
    }

    @Test fun pagerLeavesOutHiddenAndPrivate() {
        val out = pagerEntries(
            mapOf(p("k1", "com.mail", 5), p("k2", "com.secret", 9), p("k3", "com.sms", 7, user = 11)),
            host(hidden = setOf("com.secret"), privateSerials = setOf(11L)),
        )
        assertEquals(listOf("k1"), out.map { it.sbnKey })
    }

    @Test fun pagerUsesHostLabel() {
        val e = pagerEntries(mapOf(p("k1", "com.mail", 5, title = "Bob", text = "lunch?")), host()).single()
        assertEquals(PagerEntry("k1", "Mail", "Bob", "lunch?", 5), e)
    }
}

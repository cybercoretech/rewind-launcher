package net.cybercoretech.rewind.pages.widgets.retro

import net.cybercoretech.rewind.apps.notifications.NotificationPreview

/** One line of the Pager: the newest notification of one app. */
data class PagerEntry(val sbnKey: String, val app: String, val sender: String, val text: String, val postedAt: Long)

/**
 * The Pager's list: one entry per app (the same previews the List rows show), newest first, leaving out apps the
 * [host] says not to show (hidden from the drawer, or in Private Space).
 */
fun pagerEntries(previews: Map<String, NotificationPreview>, host: RetroHost): List<PagerEntry> =
    previews.values
        .filter { it.packageName.isNotEmpty() && host.shown(it.packageName, it.userSerial) }
        .sortedByDescending { it.postedAt }
        .map { PagerEntry(it.sbnKey, host.label(it.packageName, it.userSerial), it.title, it.text, it.postedAt) }

package net.cybercoretech.rewind.home

import android.content.Context

object NotificationShade {
    fun open(context: Context): Boolean = runCatching {
        val statusBar = context.getSystemService(Context.STATUS_BAR_SERVICE) ?: return false
        statusBar.javaClass.getMethod("expandNotificationsPanel").invoke(statusBar)
        true
    }.getOrDefault(false)
}

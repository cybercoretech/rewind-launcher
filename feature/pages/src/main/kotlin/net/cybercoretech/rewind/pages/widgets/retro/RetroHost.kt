package net.cybercoretech.rewind.pages.widgets.retro

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * What the Cassette player and Pager need from the app: whether notification access is on, an app's name, whether
 * an app may be shown on the home screen (not hidden, not in Private Space), opening a notification by its key, and
 * opening the notification access settings. The default (no app around it, as in previews of tests) has access off.
 */
data class RetroHost(
    val notificationAccess: Boolean,
    val label: (packageName: String, userSerial: Long) -> String,
    val shown: (packageName: String, userSerial: Long) -> Boolean,
    val openNotification: (sbnKey: String) -> Unit,
    val openAccessSettings: () -> Unit,
)

val LocalRetroHost = staticCompositionLocalOf {
    RetroHost(notificationAccess = false, label = { pkg, _ -> pkg }, shown = { _, _ -> true }, openNotification = {}, openAccessSettings = {})
}

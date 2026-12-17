package net.cybercoretech.rewind.onboarding

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.core.app.NotificationManagerCompat
import net.cybercoretech.rewind.apps.notifications.PreviewListenerService

/**
 * What onboarding and settings need from the platform, behind lambdas so tests need neither the real home role
 * nor the real notification listener.
 *
 * [requestHomeRole] starts the role prompt and calls its argument when the user has answered (at once when
 * nothing was asked). [openListenerSettings] opens the system page where notification access is granted.
 */
class PlatformAccess(
    val isHomeRoleHeld: () -> Boolean,
    val isListenerEnabled: () -> Boolean,
    val requestHomeRole: (onResult: () -> Unit) -> Unit,
    val openListenerSettings: () -> Unit,
    /** Opens the system's default apps page (Settings → Default home app, while Rewind is home). */
    val openDefaultApps: () -> Unit = {},
)

/** True when the user has granted this app notification access in system settings. */
fun isPreviewListenerEnabled(context: Context): Boolean =
    context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)

/**
 * Opens this app's notification access page, or the general list when the device has no per-app page.
 * [start] is the activity's startActivity; it throws [ActivityNotFoundException] when nothing can handle the intent.
 */
fun openPreviewListenerSettings(context: Context, start: (Intent) -> Unit) {
    val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
        .putExtra(
            Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
            ComponentName(context, PreviewListenerService::class.java).flattenToString(),
        )
    try {
        start(detail)
    } catch (_: ActivityNotFoundException) {
        start(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }
}

/** [check]'s answer, re-read every time the screen returns to the foreground (e.g. back from system settings). */
@Composable
fun rememberOnResume(check: () -> Boolean): MutableState<Boolean> {
    val latest = rememberUpdatedState(check)
    val state = remember { mutableStateOf(check()) }
    LifecycleResumeEffect(Unit) {
        state.value = latest.value()
        onPauseOrDispose { }
    }
    return state
}

/**
 * Opens the system's default apps page, or its home app page when there is none.
 * [start] is the activity's startActivity; it throws [ActivityNotFoundException] when nothing can handle the intent.
 */
fun openDefaultAppsSettings(start: (Intent) -> Unit) {
    try {
        start(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
    } catch (_: ActivityNotFoundException) {
        try {
            start(Intent(Settings.ACTION_HOME_SETTINGS))
        } catch (_: ActivityNotFoundException) {
            // Nothing to open on this device.
        }
    }
}

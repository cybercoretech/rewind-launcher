package net.cybercoretech.rewind.apps

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.UserHandle
import android.os.UserManager

/** Whether a package is installed for a user; used to tell "removed while we were away" from "not listed yet". */
fun interface InstalledCheck {
    fun isInstalled(packageName: String, userSerial: Long): Boolean
}

/**
 * False only when [LauncherApps] reports [PackageManager.NameNotFoundException]. An unknown user serial or a
 * refused call, a quiet-mode or locked profile answers true, so a layout item is kept whenever the answer is in doubt.
 */
class AndroidInstalledCheck internal constructor(
    private val userManager: UserManager,
    /** Throws [PackageManager.NameNotFoundException] for an unknown package; injectable so tests can force other failures. */
    private val lookup: (packageName: String, user: UserHandle) -> Unit,
) : InstalledCheck {
    constructor(context: Context) : this(
        context.applicationContext.getSystemService(UserManager::class.java),
        context.applicationContext.getSystemService(LauncherApps::class.java).let { launcherApps ->
            { pkg, user -> launcherApps.getApplicationInfo(pkg, 0, user) }
        },
    )

    override fun isInstalled(packageName: String, userSerial: Long): Boolean {
        val user = userManager.getUserForSerialNumber(userSerial) ?: return true
        // A paused work profile or locked Private Space may not list its packages even though they are installed.
        if (userManager.isQuietModeEnabled(user) || !userManager.isUserUnlocked(user)) return true
        return try {
            lookup(packageName, user)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: SecurityException) {
            true
        } catch (_: IllegalStateException) {
            true
        }
    }
}

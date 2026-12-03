package net.cybercoretech.rewind.apps

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.UserManager

/** Whether a package is installed for a user; used to tell "removed while we were away" from "not listed yet". */
fun interface InstalledCheck {
    fun isInstalled(packageName: String, userSerial: Long): Boolean
}

/**
 * False only when [LauncherApps] reports [PackageManager.NameNotFoundException]. An unknown user serial or a
 * refused call answers true, so a layout item is kept whenever the answer is in doubt.
 */
class AndroidInstalledCheck(context: Context) : InstalledCheck {
    private val appContext = context.applicationContext
    private val launcherApps = appContext.getSystemService(LauncherApps::class.java)
    private val userManager = appContext.getSystemService(UserManager::class.java)

    override fun isInstalled(packageName: String, userSerial: Long): Boolean {
        val user = userManager.getUserForSerialNumber(userSerial) ?: return true
        return try {
            launcherApps.getApplicationInfo(packageName, 0, user)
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

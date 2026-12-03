package net.cybercoretech.rewind.apps

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.Process
import android.os.UserManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowUserManager

private const val FLAG_MANAGED_PROFILE = 0x20 // UserInfo.FLAG_MANAGED_PROFILE is hidden API

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class InstalledCheckTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val me = ctx.getSystemService(UserManager::class.java).getSerialNumberForUser(Process.myUserHandle())
    private val check = AndroidInstalledCheck(ctx)

    @Before fun unlocked() {
        shadowOf(ctx.getSystemService(UserManager::class.java))
            .setUserState(Process.myUserHandle(), ShadowUserManager.UserState.STATE_RUNNING_UNLOCKED)
    }

    @Test fun installedPackageIsInstalled() {
        shadowOf(ctx.getSystemService(LauncherApps::class.java))
            .addApplicationInfo(Process.myUserHandle(), "some.app", ApplicationInfo())
        assertTrue(check.isInstalled("some.app", me))
    }

    @Test fun unknownPackageIsNotInstalled() = assertFalse(check.isInstalled("no.such.package", me))

    @Test fun unknownUserSerialIsKept() = assertTrue(check.isInstalled("no.such.package", 9999))

    private val userManager = ctx.getSystemService(UserManager::class.java)

    private fun failing(e: Exception) = AndroidInstalledCheck(userManager) { _, _ -> throw e }

    @Test fun securityExceptionKeeps() = assertTrue(failing(SecurityException("no")).isInstalled("p", me))

    @Test fun illegalStateKeeps() = assertTrue(failing(IllegalStateException("no")).isInstalled("p", me))

    @Test fun nameNotFoundIsGone() =
        assertFalse(failing(PackageManager.NameNotFoundException("p")).isInstalled("p", me))

    @Test fun quietProfileKeeps() {
        val work = shadowOf(userManager).addUser(10, "Work", FLAG_MANAGED_PROFILE)
        shadowOf(userManager).addProfile(0, 10, "Work", FLAG_MANAGED_PROFILE)
        shadowOf(userManager).setUserState(work, ShadowUserManager.UserState.STATE_RUNNING_UNLOCKED)
        val serial = userManager.getSerialNumberForUser(work)
        val gone = AndroidInstalledCheck(userManager) { _, _ -> throw PackageManager.NameNotFoundException() }
        assertFalse(gone.isInstalled("p", serial))
        userManager.requestQuietModeEnabled(true, work)
        assertTrue(gone.isInstalled("p", serial))
    }

    @Test fun lockedProfileKeeps() {
        shadowOf(userManager).setUserState(Process.myUserHandle(), ShadowUserManager.UserState.STATE_RUNNING_LOCKED)
        assertTrue(failing(PackageManager.NameNotFoundException()).isInstalled("p", me))
    }
}

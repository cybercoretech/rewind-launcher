package net.cybercoretech.rewind.apps

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.os.Process
import android.os.UserManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35]) // Robolectric's SDK ceiling
class InstalledCheckTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val me = ctx.getSystemService(UserManager::class.java).getSerialNumberForUser(Process.myUserHandle())
    private val check = AndroidInstalledCheck(ctx)

    @Test fun installedPackageIsInstalled() {
        shadowOf(ctx.getSystemService(LauncherApps::class.java))
            .addApplicationInfo(Process.myUserHandle(), "some.app", ApplicationInfo())
        assertTrue(check.isInstalled("some.app", me))
    }

    @Test fun unknownPackageIsNotInstalled() = assertFalse(check.isInstalled("no.such.package", me))

    @Test fun unknownUserSerialIsKept() = assertTrue(check.isInstalled("no.such.package", 9999))
}

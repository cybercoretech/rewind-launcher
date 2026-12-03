package net.cybercoretech.rewind

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LauncherIconTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Test fun adaptiveIconHasMonochromeLayer() {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/res/mipmap-anydpi-v26/ic_launcher.xml"))
        val layers = doc.documentElement.childNodes
        val names = (0 until layers.length).map { layers.item(it).nodeName }
        assertTrue("background in $names", "background" in names)
        assertTrue("foreground in $names", "foreground" in names)
        assertTrue("monochrome in $names", "monochrome" in names)
    }

    @Test fun manifestHasNoInternet() {
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, PackageManager.GET_PERMISSIONS)
        assertFalse(info.requestedPermissions.orEmpty().contains(Manifest.permission.INTERNET))
    }
}

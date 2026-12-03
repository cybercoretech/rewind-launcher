package net.cybercoretech.rewind.home

import android.content.ActivityNotFoundException
import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35]) // Robolectric's SDK ceiling
class WallpaperTest {
    @Test fun launchesAChooserAroundSetWallpaper() {
        var started: Intent? = null
        assertTrue(openWallpaperChooser("Wallpaper") { started = it })
        assertEquals(Intent.ACTION_CHOOSER, started?.action)
        val inner = started?.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        assertEquals(Intent.ACTION_SET_WALLPAPER, inner?.action)
    }

    @Test fun noHandlerReturnsFalseInsteadOfThrowing() {
        assertFalse(openWallpaperChooser("Wallpaper") { throw ActivityNotFoundException() })
    }
}

package net.cybercoretech.rewind.theme.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import net.cybercoretech.rewind.theme.PackFont
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PackFontsPreloadTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun everyBundledPackFontIsWarmedUp() = runTest {
        val warmed = preloadPackFonts(ctx)
        assertEquals(PackFont.entries.filter { it != PackFont.SYSTEM }.toSet(), warmed.toSet())
    }
}

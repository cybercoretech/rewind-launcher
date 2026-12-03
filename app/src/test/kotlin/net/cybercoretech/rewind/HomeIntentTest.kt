package net.cybercoretech.rewind

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35]) // 35 is the highest SDK this Robolectric release supports; compileSdk is 36
class HomeIntentTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Test fun homeIntentResolvesToMainActivity() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(ctx.packageName)
        val resolved = ctx.packageManager.resolveActivity(intent, 0)!!
        assertEquals(MainActivity::class.java.name, resolved.activityInfo.name)
    }
}

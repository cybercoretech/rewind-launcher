package net.cybercoretech.rewind.apps.icons

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RoleAppsTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    private fun register(pkg: String, cls: String, intent: Intent) {
        val info = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = pkg
                name = cls
                applicationInfo = ApplicationInfo().apply { packageName = pkg }
            }
        }
        shadowOf(ctx.packageManager).addResolveInfoForIntent(intent, info)
    }

    @Test
    fun resolvesDialerAndSkipsAndroid() {
        register("com.example.dialer", "com.example.dialer.Dial", Intent(Intent.ACTION_DIAL))
        register("android", "com.android.internal.app.ResolverActivity", Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_GALLERY))

        val roles = AndroidRoleApps(ctx).resolve()

        assertEquals("com.example.dialer", roles["phone"])
        assertFalse("android must never be a role app", roles.containsKey("gallery"))
        assertFalse(roles.values.contains("android"))
    }

    @Test
    fun fallsBackPastTheChooserToTheFirstRealApp() {
        val camera = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
        register("android", "com.android.internal.app.ResolverActivity", camera)
        register("com.example.cam", "com.example.cam.Shoot", camera)

        assertEquals("com.example.cam", AndroidRoleApps(ctx).resolve()["camera"])
    }

    @Test
    fun coversAllThirteenRoleGlyphs() {
        assertEquals(
            listOf("phone", "messages", "contacts", "camera", "gallery", "browser", "settings", "clock", "calendar", "mail", "maps", "music", "files"),
            ROLE_INTENTS.map { it.first },
        )
    }

    @Test
    fun resolveAllListsEveryRoleApp() {
        val gallery = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_GALLERY)
        register("com.example.gallery", "com.example.gallery.Main", gallery)
        register("com.example.photos", "com.example.photos.Main", gallery)
        register("android", "com.android.internal.app.ResolverActivity", gallery)

        val apps = AndroidRoleApps(ctx)
        assertEquals(setOf("com.example.gallery", "com.example.photos"), apps.resolveAll()["gallery"])
        assertEquals(apps.resolve()["gallery"], "com.example.gallery")
    }

    @Test
    fun defaultResolveAllWrapsResolve() {
        val fixed = RoleApps { mapOf("phone" to "com.d") }
        assertEquals(mapOf("phone" to setOf("com.d")), fixed.resolveAll())
    }

    @Test
    fun categoriesReadTheAppTag() {
        val pm = shadowOf(ctx.packageManager)
        pm.installPackage(android.content.pm.PackageInfo().apply {
            packageName = "com.example.game"
            applicationInfo = ApplicationInfo().apply { packageName = "com.example.game"; category = ApplicationInfo.CATEGORY_GAME }
        })
        val cats = net.cybercoretech.rewind.apps.AndroidAppCategories(ctx)
        assertEquals(net.cybercoretech.rewind.catalog.AppCategory.GAME, cats.of(net.cybercoretech.rewind.model.AppKey("com.example.game", "M", 0)))
        assertEquals(null, cats.of(net.cybercoretech.rewind.model.AppKey("com.gone", "M", 0)))
    }
}

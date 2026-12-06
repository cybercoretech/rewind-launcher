package net.cybercoretech.rewind.apps.icons

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore

/** Which installed app plays each Rewind glyph role (phone, camera, ...): glyph name -> package name. */
fun interface RoleApps {
    fun resolve(): Map<String, String>

    /** Every app that can play each role: glyph name -> packages. By default only the [resolve] app. */
    fun resolveAll(): Map<String, Set<String>> = resolve().mapValues { setOf(it.value) }
}

// CATEGORY_APP_FILES only exists as a constant on newer SDKs; the string is the same on every release.
private const val CATEGORY_APP_FILES = "android.intent.category.APP_FILES"
private const val ACTION_SHOW_ALARMS = "android.intent.action.SHOW_ALARMS"
private const val ACTION_SETTINGS = "android.settings.SETTINGS"

private fun main(category: String) = Intent(Intent.ACTION_MAIN).addCategory(category)

/** The intent each glyph role resolves through. Mirrored by the `<queries>` in this module's manifest. */
internal val ROLE_INTENTS: List<Pair<String, Intent>> = listOf(
    "phone" to Intent(Intent.ACTION_DIAL),
    "messages" to Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
    "contacts" to main(Intent.CATEGORY_APP_CONTACTS),
    "camera" to Intent(MediaStore.ACTION_IMAGE_CAPTURE),
    "gallery" to main(Intent.CATEGORY_APP_GALLERY),
    "browser" to Intent(Intent.ACTION_VIEW, Uri.parse("http://")).addCategory(Intent.CATEGORY_BROWSABLE),
    "settings" to Intent(ACTION_SETTINGS),
    "clock" to Intent(ACTION_SHOW_ALARMS),
    "calendar" to main(Intent.CATEGORY_APP_CALENDAR),
    "mail" to main(Intent.CATEGORY_APP_EMAIL),
    "maps" to main(Intent.CATEGORY_APP_MAPS),
    "music" to main(Intent.CATEGORY_APP_MUSIC),
    "files" to main(CATEGORY_APP_FILES),
)

/**
 * Resolves each role through [PackageManager.resolveActivity]; when the answer is the system chooser (package `android`)
 * or nothing, the first non-`android` match of [PackageManager.queryIntentActivities] stands in. A role with no app is absent.
 */
class AndroidRoleApps(context: Context) : RoleApps {
    private val pm: PackageManager = context.applicationContext.packageManager

    override fun resolve(): Map<String, String> = buildMap {
        for ((glyph, intent) in ROLE_INTENTS) {
            val pkg = runCatching { packageFor(intent) }.getOrNull() ?: continue
            put(glyph, pkg)
        }
    }

    /** Every non-`android` app matching each role intent, in [ROLE_INTENTS] order; a role with none is absent. */
    override fun resolveAll(): Map<String, Set<String>> {
        val out = LinkedHashMap<String, Set<String>>()
        for ((glyph, intent) in ROLE_INTENTS) {
            val pkgs = runCatching { pm.queryIntentActivities(intent, 0).map { it.activityInfo.packageName } }.getOrDefault(emptyList())
                .filter { it != "android" }.toCollection(LinkedHashSet())
            if (pkgs.isNotEmpty()) out[glyph] = pkgs
        }
        return out
    }

    private fun packageFor(intent: Intent): String? {
        val direct = pm.resolveActivity(intent, 0)?.activityInfo?.packageName
        if (direct != null && direct != "android") return direct
        return pm.queryIntentActivities(intent, 0)
            .map { it.activityInfo.packageName }
            .firstOrNull { it != "android" }
    }
}

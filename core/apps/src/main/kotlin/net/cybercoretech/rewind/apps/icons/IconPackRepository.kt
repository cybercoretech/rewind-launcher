// Vendored from Ghostdeck 34bb178:app/src/main/kotlin/net/cybercoretech/ghostdeck/icons/IconPackRepository.kt
// Adapted: package renamed; load() returns (package, class) pairs; added drawable() so ThemedIcons can read a pack's drawable by name.
package net.cybercoretech.rewind.apps.icons

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

data class IconPack(val packageName: String, val label: String)

/** Finds installed ADW/Nova icon packs and parses their appfilter locally. No network involved. */
open class IconPackRepository(private val context: Context) {
    private val pm: PackageManager = context.packageManager

    fun installed(): List<IconPack> = ACTIONS
        .flatMap { pm.queryIntentActivities(Intent(it), 0) }
        .map { it.activityInfo.packageName }
        .distinct()
        .map { IconPack(it, runCatching { pm.getApplicationInfo(it, 0).loadLabel(pm).toString() }.getOrDefault(it)) }
        .sortedBy { it.label.lowercase() }

    /** `res/xml/appfilter`, else `assets/appfilter.xml`; empty if the pack is gone or unreadable. */
    @Suppress("DiscouragedApi") // appfilter is looked up by name by design
    open fun load(pack: String): Map<Pair<String, String>, String> = runCatching {
        val res = pm.getResourcesForApplication(pack)
        val id = res.getIdentifier("appfilter", "xml", pack)
        if (id != 0) res.getXml(id).use { AppFilterParser.parse(it) } else fromAssets(res)
    }.getOrDefault(emptyMap())

    /** Every icon name [pack] maps an app to, without repeats, sorted (the Change icon picker's list). */
    open fun iconNames(pack: String): List<String> = load(pack).values.distinct().sorted()

    /** The pack's drawable called [name], or null if the pack is gone or has no such drawable. */
    @Suppress("DiscouragedApi") // pack drawables are looked up by name by design
    open fun drawable(pack: String, name: String): Drawable? = runCatching {
        val res = pm.getResourcesForApplication(pack)
        val id = res.getIdentifier(name, "drawable", pack)
        if (id == 0) null else res.getDrawable(id, null)
    }.getOrNull()

    private fun fromAssets(res: Resources): Map<Pair<String, String>, String> =
        res.assets.open("appfilter.xml").use { stream ->
            val parser: XmlPullParser = XmlPullParserFactory.newInstance().newPullParser()
            parser.setInput(stream, null)
            AppFilterParser.parse(parser)
        }

    private companion object {
        val ACTIONS = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME")
    }
}

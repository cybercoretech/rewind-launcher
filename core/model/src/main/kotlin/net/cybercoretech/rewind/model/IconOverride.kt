package net.cybercoretech.rewind.model

import kotlinx.serialization.Serializable

/** [IconOverride.source] for the app's own icon. */
const val ICON_OWN = "own"

/** [IconOverride.source] for one of Rewind's glyphs, named in [IconOverride.name]. */
const val ICON_REWIND = "rewind"

/** [IconOverride.source]s for the Retro 80s and 90s drawings, named in [IconOverride.name] like the glyphs. */
const val ICON_RETRO80 = "retro80"
const val ICON_RETRO90 = "retro90"

/** Rewind's glyph names (drawables `rw_glyph_<name>`). */
val REWIND_GLYPHS: List<String> = listOf(
    "browser", "calculator", "calendar", "camera", "clock", "contacts", "devices", "files", "gallery", "health",
    "mail", "maps", "messages", "music", "notes", "phone", "recorder", "settings", "store", "wallet",
)

/**
 * One app's custom icon (long-press → Change icon). [source] is [ICON_OWN], [ICON_REWIND] or an icon pack's package
 * name; [name] is the glyph name or the pack's drawable name. It outlasts a change of icon source.
 */
@Serializable
data class IconOverride(val app: AppKey, val source: String, val name: String = "")

/** [app]'s custom icon, if it has one. */
fun RewindConfig.iconOverrideFor(app: AppKey): IconOverride? = iconOverrides.firstOrNull { it.app == app }

/** Gives [o]'s app the icon [o], replacing any it had. */
fun RewindConfig.setIconOverride(o: IconOverride): RewindConfig =
    copy(iconOverrides = iconOverrides.filterNot { it.app == o.app } + o)

/** Takes [app]'s custom icon away; the same config when it had none. */
fun RewindConfig.resetIcon(app: AppKey): RewindConfig =
    if (iconOverrides.none { it.app == app }) this else copy(iconOverrides = iconOverrides.filterNot { it.app == app })

private val GLYPH_SOURCES = setOf(ICON_REWIND, ICON_RETRO80, ICON_RETRO90)

internal fun List<IconOverride>.iconOverridesError(): String? {
    groupBy { it.app }.entries.firstOrNull { it.value.size > 1 }?.let { return "icon override for '${it.key.packageName}' is listed twice" }
    for (o in this) {
        if (o.source == ICON_OWN) continue
        if (o.name.isBlank()) return "icon override for '${o.app.packageName}' needs a name"
        if (o.source in GLYPH_SOURCES && o.name !in REWIND_GLYPHS) return "icon override for '${o.app.packageName}' glyph '${o.name}' is not a Rewind glyph"
    }
    return null
}

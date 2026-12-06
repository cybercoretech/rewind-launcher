package net.cybercoretech.rewind.model

import kotlinx.serialization.Serializable

/** [IconOverride.source] for the app's own icon. */
const val ICON_OWN = "own"

/** [IconOverride.source] for one of Rewind's glyphs, named in [IconOverride.name]. */
const val ICON_REWIND = "rewind"

/** [IconOverride.source]s for the Retro 80s and 90s drawings, named in [IconOverride.name] like the glyphs. */
const val ICON_RETRO80 = "retro80"
const val ICON_RETRO90 = "retro90"

/** A heading in the Change icon picker and the glyphs under it, in order. */
data class GlyphGroup(val id: String, val glyphs: List<String>)

/** Rewind's glyphs by group (drawables `rw_glyph_<name>`, retro drawings `retro/<era>/<name>.txt`). */
val REWIND_GLYPH_GROUPS: List<GlyphGroup> = listOf(
    GlyphGroup("people", listOf("phone", "messages", "contacts", "mail", "forum", "social", "private_chat", "news", "voicemail")),
    GlyphGroup("office", listOf("calculator", "calendar", "notes", "files", "document", "spreadsheet", "slides", "pdf", "editor", "tasks")),
    GlyphGroup("ai", listOf("ai", "search", "translate", "scan")),
    GlyphGroup("safety", listOf("cloud", "vpn", "security", "passwords", "authenticator")),
    GlyphGroup("dev", listOf("terminal", "code", "server", "network", "wifi", "speed", "battery", "device_info")),
    GlyphGroup("automation", listOf("automation", "notifications")),
    GlyphGroup("media", listOf("music", "recorder", "video", "tv", "movies", "video_call", "radio", "headphones", "sound")),
    GlyphGroup("money", listOf("wallet", "shopping", "food", "delivery", "bank", "money", "card", "charts", "coffee", "utility", "carrier", "id", "heart")),
    GlyphGroup("tools", listOf("browser", "clock", "settings", "store", "devices", "keyboard", "games", "launcher", "theme", "help", "find", "transfer", "downloads", "private_browser")),
    GlyphGroup("creative", listOf("camera", "gallery", "drawing", "adjust")),
    GlyphGroup("life", listOf("health", "maps", "weather", "books", "travel", "car", "learning")),
)

/** Rewind's glyph names, in picker order. */
val REWIND_GLYPHS: List<String> = REWIND_GLYPH_GROUPS.flatMap { it.glyphs }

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

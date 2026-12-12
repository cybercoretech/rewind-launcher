package net.cybercoretech.rewind.theme

internal const val PACK_SCHEMA = 1
private const val MIN_TEXT = 4.5
private const val MIN_ACCENT = 3.0
private val ID_RE = Regex("^[a-z0-9-]{1,32}$")
private val HEX_RE = Regex("^#[0-9a-fA-F]{6}$")

private fun hex(s: String): Int = s.substring(1).toInt(16)

/** The first problem found, as a short human-readable string, or null when the pack is valid. */
fun ThemePack.validationError(): String? {
    if (schema != PACK_SCHEMA) return "pack schema $schema is not supported"
    if (!ID_RE.matches(id)) return "pack id '$id' must match [a-z0-9-]{1,32}"
    if (name.isBlank()) return "pack name is blank"
    val colours = listOf(
        "palette.background" to palette.background,
        "palette.surface" to palette.surface,
        "palette.surfaceText" to palette.surfaceText,
        "palette.text" to palette.text,
        "palette.textMuted" to palette.textMuted,
        "palette.accent" to palette.accent,
        "palette.accentAlt" to palette.accentAlt,
        "palette.glow" to palette.glow,
        "icons.tile" to icons.tile,
    ) + listOfNotNull(icons.border?.let { "icons.border" to it }) +
        icons.glyph.mapIndexed { i, g -> "icons.glyph[$i]" to g }
    colours.firstOrNull { !HEX_RE.matches(it.second) }?.let { return "${it.first} '${it.second}' is not #rrggbb" }
    if (icons.glyph.size !in 2..3) return "icons.glyph has ${icons.glyph.size} stops, expected 2..3"
    if (!(icons.tileAlpha in 0f..1f)) return "icons.tileAlpha ${icons.tileAlpha} is outside 0..1"

    val bg = hex(palette.background)
    val checks = listOf(
        Triple("text", hex(palette.text), MIN_TEXT),
        Triple("textMuted", hex(palette.textMuted), MIN_TEXT),
        Triple("accent", hex(palette.accent), MIN_ACCENT),
    )
    if (Contrast.scrimAlpha(bg, checks.map { it.second to it.third }) == null) {
        val failing = checks.firstOrNull { Contrast.scrimAlpha(bg, listOf(it.second to it.third)) == null }
        return "${failing?.first ?: "text"} fails contrast over white or black even at the maximum scrim"
    }
    val surface = hex(palette.surface)
    val surfaceText = hex(palette.surfaceText)
    if (Contrast.ratio(surfaceText, surface) < MIN_TEXT) return "surfaceText is below 4.5:1 on surface"
    if (Contrast.ratio(Contrast.composite(surfaceText, 0.75f, surface), surface) < MIN_TEXT) {
        return "surfaceText at 75% is below 4.5:1 on surface"
    }
    if (this.surface.panel == PanelStyle.BEVEL && Contrast.ratio(hex(palette.text), hex(palette.accentAlt)) < MIN_TEXT) {
        return "text on the bevel title bar (accentAlt) is below 4.5:1"
    }
    return null
}

/** Scrim alpha for a pack that passed [validationError]; calling it on an invalid pack throws. */
fun ThemePack.scrimAlpha(): Float =
    requireNotNull(
        Contrast.scrimAlpha(
            hex(palette.background),
            listOf(hex(palette.text) to MIN_TEXT, hex(palette.textMuted) to MIN_TEXT, hex(palette.accent) to MIN_ACCENT),
        ),
    ) { "pack '$id' has no valid scrim" }

/** Scrim alpha for any well-formed pack: the lowest valid scrim, or the strongest when none is valid. Never throws. */
fun ThemePack.scrimAlphaOrMax(): Float =
    Contrast.scrimAlpha(
        hex(palette.background),
        listOf(hex(palette.text) to MIN_TEXT, hex(palette.textMuted) to MIN_TEXT, hex(palette.accent) to MIN_ACCENT),
    ) ?: MAX_SCRIM

private const val MAX_SCRIM = 0.95f

/** True when every colour is #rrggbb, the glyph has 2..3 stops and the tile opacity is in 0..1: it can be drawn. */
fun ThemePack.isDrawable(): Boolean {
    val colours = listOf(
        palette.background, palette.surface, palette.surfaceText, palette.text, palette.textMuted,
        palette.accent, palette.accentAlt, palette.glow, icons.tile,
    ) + listOfNotNull(icons.border) + icons.glyph
    return colours.all { HEX_RE.matches(it) } && icons.glyph.size in 2..3 && icons.tileAlpha in 0f..1f
}

/** Which readability rule a pack breaks, for the editor's one-line hint. */
enum class ReadabilityProblem { TEXT, MUTED_TEXT, ACCENT, PANEL_TEXT, BEVEL_TITLE, OTHER }

/** The first rule [validationError] would report, as a [ReadabilityProblem]; null when the pack is valid. */
fun ThemePack.readabilityProblem(): ReadabilityProblem? {
    if (validationError() == null) return null
    if (!isDrawable() || schema != PACK_SCHEMA || !ID_RE.matches(id) || name.isBlank()) return ReadabilityProblem.OTHER
    val bg = hex(palette.background)
    val checks = listOf(
        ReadabilityProblem.TEXT to (hex(palette.text) to MIN_TEXT),
        ReadabilityProblem.MUTED_TEXT to (hex(palette.textMuted) to MIN_TEXT),
        ReadabilityProblem.ACCENT to (hex(palette.accent) to MIN_ACCENT),
    )
    if (Contrast.scrimAlpha(bg, checks.map { it.second }) == null) {
        return checks.firstOrNull { Contrast.scrimAlpha(bg, listOf(it.second)) == null }?.first ?: ReadabilityProblem.TEXT
    }
    val surface = hex(palette.surface)
    val surfaceText = hex(palette.surfaceText)
    if (Contrast.ratio(surfaceText, surface) < MIN_TEXT ||
        Contrast.ratio(Contrast.composite(surfaceText, 0.75f, surface), surface) < MIN_TEXT
    ) return ReadabilityProblem.PANEL_TEXT
    if (this.surface.panel == PanelStyle.BEVEL && Contrast.ratio(hex(palette.text), hex(palette.accentAlt)) < MIN_TEXT) {
        return ReadabilityProblem.BEVEL_TITLE
    }
    return ReadabilityProblem.OTHER
}

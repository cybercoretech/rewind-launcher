package net.cybercoretech.rewind.theme

/** A bare glyph reads when its colours average at least this against the worse backdrop ([bareBackdrops])... */
const val BARE_MIN_MEAN = 3.0

/** ...and none of them falls below this (nearly invisible). */
const val BARE_MIN_STOP = 1.5

private fun hex(s: String): Int = s.substring(1).toInt(16)

/**
 * What a List page's bare icon can sit on, worst case: the pack background at its scrim over a pure white and over a
 * pure black wallpaper (the same model as the text contrast check). First the light one, then the dark one.
 */
fun ThemePack.bareBackdrops(): Pair<Int, Int> {
    val bg = hex(palette.background)
    val alpha = scrimAlphaOrMax()
    return Contrast.composite(bg, alpha, 0xFFFFFF) to Contrast.composite(bg, alpha, 0x000000)
}

/** [rgb]'s contrast against the worse of [backdrops]. */
fun bareContrast(rgb: Int, backdrops: Pair<Int, Int>): Double =
    minOf(Contrast.ratio(rgb, backdrops.first), Contrast.ratio(rgb, backdrops.second))

/**
 * The glyph colours for a bare icon (no tile behind it). The pack's own stops when, together, they read
 * ([BARE_MIN_MEAN], [BARE_MIN_STOP]); otherwise the weakest stops, one at a time, become the pack's text, accent,
 * accentAlt or textMuted (the first that reads at 3:1 on its own and isn't used yet; text as the last resort) until
 * they do. Readable packs keep their look; the same rule covers My themes.
 */
fun ThemePack.bareGlyphColors(): List<String> {
    val backdrops = bareBackdrops()
    fun ratio(c: String) = bareContrast(hex(c), backdrops)
    fun reads(stops: List<String>) = stops.map(::ratio).let { it.average() >= BARE_MIN_MEAN && it.min() >= BARE_MIN_STOP }

    val stops = icons.glyph.map { it.lowercase() }.toMutableList()
    val replaced = BooleanArray(stops.size)
    val candidates = listOf(palette.text, palette.accent, palette.accentAlt, palette.textMuted).map { it.lowercase() }
    while (!reads(stops)) {
        val weakest = stops.indices.filter { !replaced[it] }.minByOrNull { ratio(stops[it]) } ?: break
        stops[weakest] = candidates.firstOrNull { it !in stops && ratio(it) >= BARE_MIN_MEAN } ?: palette.text.lowercase()
        replaced[weakest] = true
    }
    return stops
}

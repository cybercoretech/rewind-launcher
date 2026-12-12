package net.cybercoretech.rewind.theme

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import net.cybercoretech.rewind.model.RewindJson

/** A theme pack: pure data, validated before it is ever applied. Colours are `#rrggbb` strings. */
@Serializable
data class ThemePack(
    val schema: Int,
    val id: String,
    val name: String,
    val palette: Palette,
    val fonts: PackFonts,
    val icons: PackIcons,
    val surface: PackSurface,
    val motion: PackMotion,
    val indicator: IndicatorStyle,
)

@Serializable
data class Palette(
    val background: String,
    val surface: String,
    val surfaceText: String,
    val text: String,
    val textMuted: String,
    val accent: String,
    val accentAlt: String,
    val glow: String,
)

@Serializable
enum class PackFont {
    @SerialName("system") SYSTEM,
    @SerialName("vt323") VT323,
    @SerialName("ibm-plex-mono") IBM_PLEX_MONO,
    @SerialName("orbitron") ORBITRON,
    @SerialName("exo-2") EXO2,
    @SerialName("silkscreen") SILKSCREEN,
}

@Serializable
data class PackFonts(val display: PackFont, val body: PackFont)

@Serializable
enum class FrameShape {
    @SerialName("squircle") SQUIRCLE,
    @SerialName("square") SQUARE,
    @SerialName("circle") CIRCLE,
    @SerialName("bevel") BEVEL,
}

@Serializable
data class PackIcons(
    val frame: FrameShape,
    val tile: String,
    val tileAlpha: Float,
    val border: String? = null,
    val glyph: List<String>,
    val scanlines: Boolean,
)

@Serializable
enum class SurfaceEffect {
    @SerialName("none") NONE,
    @SerialName("scanlines") SCANLINES,
    @SerialName("horizon-grid") HORIZON_GRID,
    @SerialName("memphis") MEMPHIS,
    @SerialName("confetti") CONFETTI,
    @SerialName("tracking") TRACKING,
    @SerialName("lcd") LCD,
    @SerialName("starfield") STARFIELD,
    @SerialName("bubbles") BUBBLES,
}

@Serializable
enum class PanelStyle {
    @SerialName("flat") FLAT,
    @SerialName("glow") GLOW,
    @SerialName("bevel") BEVEL,
}

@Serializable
data class PackSurface(val effect: SurfaceEffect, val panel: PanelStyle)

@Serializable
enum class PageTransition {
    @SerialName("slide") SLIDE,
    @SerialName("fade") FADE,
    @SerialName("flicker") FLICKER,
}

@Serializable
enum class ScrollerStyle {
    @SerialName("wave") WAVE,
    @SerialName("block") BLOCK,
}

@Serializable
data class PackMotion(val page: PageTransition, val scroller: ScrollerStyle, val cursor: Boolean)

@Serializable
enum class IndicatorStyle {
    @SerialName("dots") DOTS,
    @SerialName("led") LED,
    @SerialName("counter") COUNTER,
}

/** Strict parse: unknown keys and malformed JSON fail. Does not check [validationError]. */
fun parsePack(json: String): Result<ThemePack> =
    runCatching { RewindJson.decodeFromString(ThemePack.serializer(), json) }

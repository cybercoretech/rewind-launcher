package net.cybercoretech.rewind.model

import kotlin.math.abs
import kotlin.math.roundToInt

/** The colour chooser's palette: retro and neon colours by hue, every swatch included, then white, greys and black. */
val FOLDER_PALETTE: List<String> = listOf(
    "#ff3b30", "#ff6b35", "#ff9f1c", "#ffcc00", "#f4e04d", "#c6ff00", "#39ff6a", "#00c853",
    "#00ffb3", "#2ec4b6", "#5ee0ff", "#00b4d8", "#3a86ff", "#4361ee", "#3f37c9", "#7b2cbf",
    "#9b5cff", "#c77dff", "#e040fb", "#ff4fb8", "#ff006e", "#f72585", "#b5179e", "#8d5524",
    "#d4a373", "#ffd6a5", "#ffffff", "#c0c0c0", "#808080", "#4a4a4a", "#1e1e1e", "#000000",
)

/** A colour as hue (0..360), saturation and value (0..1), for the chooser's square and hue bar. */
data class Hsv(val h: Float, val s: Float, val v: Float)

/** `#rrggbb` (lower case) for [hsv]. */
fun hsvToHex(hsv: Hsv): String {
    val h = ((hsv.h % 360f) + 360f) % 360f
    val s = hsv.s.coerceIn(0f, 1f)
    val v = hsv.v.coerceIn(0f, 1f)
    val c = v * s
    val x = c * (1 - abs((h / 60f) % 2 - 1))
    val m = v - c
    val (r, g, b) = when {
        h < 60 -> Triple(c, x, 0f)
        h < 120 -> Triple(x, c, 0f)
        h < 180 -> Triple(0f, c, x)
        h < 240 -> Triple(0f, x, c)
        h < 300 -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    fun byte(f: Float) = ((f + m) * 255f).roundToInt().coerceIn(0, 255)
    return "#%02x%02x%02x".format(byte(r), byte(g), byte(b))
}

/** [hex] (`#rrggbb`) as HSV, or null when it is not a colour. */
fun hexToHsv(hex: String): Hsv? {
    if (!isHexColor(hex)) return null
    val n = hex.substring(1).toInt(16)
    val r = (n shr 16 and 0xff) / 255f
    val g = (n shr 8 and 0xff) / 255f
    val b = (n and 0xff) / 255f
    val max = maxOf(r, g, b)
    val d = max - minOf(r, g, b)
    val h = when {
        d == 0f -> 0f
        max == r -> 60f * (((g - b) / d) % 6f)
        max == g -> 60f * ((b - r) / d + 2f)
        else -> 60f * ((r - g) / d + 4f)
    }
    return Hsv((h + 360f) % 360f, if (max == 0f) 0f else d / max, max)
}

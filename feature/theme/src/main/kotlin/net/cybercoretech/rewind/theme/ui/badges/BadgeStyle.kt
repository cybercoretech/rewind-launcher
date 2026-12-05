package net.cybercoretech.rewind.theme.ui.badges

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import net.cybercoretech.rewind.model.BadgeContent
import net.cybercoretech.rewind.model.BadgeLook
import net.cybercoretech.rewind.model.BadgeSettings
import net.cybercoretech.rewind.model.BadgeShape
import net.cybercoretech.rewind.model.BadgeSize
import net.cybercoretech.rewind.model.RetroLook
import net.cybercoretech.rewind.model.badgeText
import net.cybercoretech.rewind.model.heatLevel
import net.cybercoretech.rewind.model.isHexColor
import net.cybercoretech.rewind.theme.Contrast
import net.cybercoretech.rewind.theme.PanelStyle
import net.cybercoretech.rewind.theme.SurfaceEffect
import net.cybercoretech.rewind.theme.ThemePack

/** How a badge is painted. The first four come from the theme pack, the rest from the badge settings. */
enum class BadgeSkin(val tag: String) {
    RED_PILL("red-pill"),
    TERMINAL("terminal"),
    NEON("neon"),
    BEVEL("bevel"),
    HEAT("heat"),
    CUSTOM("custom"),
    LED("led"),
    BRACKET("bracket"),
    PIXEL("pixel"),
}

/** Everything needed to draw one badge. [text] always meets 4.5:1 on [fill]. */
data class BadgeStyle(
    val settings: BadgeSettings,
    val skin: BadgeSkin,
    val shape: BadgeShape,
    val fill: Color,
    val text: Color,
    val border: Color?,
    val glow: Color?,
    val pulse: Boolean,
) {
    /** The colour that stands out on any wallpaper: rings and under-bars use it. */
    val accent: Color get() = border ?: if (skin == BadgeSkin.LED || skin == BadgeSkin.BRACKET) text else fill
}

private val RED = Color(0xFFD32F2F)
private val HEAT = listOf(Color(0xFF3B82F6), Color(0xFFA855F7), Color(0xFFFF3D7F))
private val LED_FILL = Color(0xFF0B0B0B)
private val LED_DIGIT = Color(0xFFFF3B30)
private val BRACKET_FILL = Color(0xFF05080C)
private val BRACKET_TEXT = Color(0xFF5EE0FF)
private val PIXEL_FILL = Color(0xFFFFCC00)
private val PIXEL_TEXT = Color(0xFF1A1000)

private fun hex(s: String): Color = Color(0xFF000000L or s.substring(1).toLong(16))

private fun Color.rgb() = toArgb() and 0xFFFFFF

/** Black or white, whichever reads better on [fill] (the better of the two is always at least 4.5:1). */
private fun readableOn(fill: Color): Color =
    if (Contrast.ratio(0xFFFFFF, fill.rgb()) >= Contrast.ratio(0x000000, fill.rgb())) Color.White else Color.Black

/** The pack's own badge look, read from what the pack already has: scanlines, bevels, glow, or none of these. */
private fun packSkin(pack: ThemePack): BadgeSkin = when {
    pack.surface.effect == SurfaceEffect.SCANLINES -> BadgeSkin.TERMINAL
    pack.surface.panel == PanelStyle.BEVEL -> BadgeSkin.BEVEL
    pack.surface.panel == PanelStyle.GLOW || pack.surface.effect == SurfaceEffect.HORIZON_GRID -> BadgeSkin.NEON
    else -> BadgeSkin.RED_PILL
}

/** Resolves [settings] against the active [pack] for a badge showing [count]. */
fun resolveBadgeStyle(settings: BadgeSettings, pack: ThemePack, count: Int, reducedMotion: Boolean): BadgeStyle {
    val p = pack.palette
    val skin = when (settings.look) {
        BadgeLook.PACK -> packSkin(pack)
        BadgeLook.HEAT -> BadgeSkin.HEAT
        BadgeLook.CUSTOM -> BadgeSkin.CUSTOM
        BadgeLook.RETRO -> when (settings.retro) {
            RetroLook.LED -> BadgeSkin.LED
            RetroLook.BRACKET -> BadgeSkin.BRACKET
            RetroLook.PIXEL -> BadgeSkin.PIXEL
        }
    }
    fun of(shape: BadgeShape, fill: Color, text: Color, border: Color? = null, glow: Color? = null, pulse: Boolean = false) =
        BadgeStyle(settings, skin, shape, fill, text, border, glow, pulse)
    return when (skin) {
        BadgeSkin.RED_PILL -> of(BadgeShape.CIRCLE, RED, Color.White)
        BadgeSkin.TERMINAL -> hex(p.background).let { of(BadgeShape.SQUARE, it, hex(p.accent), border = hex(p.accent)) }
        BadgeSkin.NEON -> of(BadgeShape.CIRCLE, hex(p.background), hex(p.text), border = hex(p.accentAlt), glow = hex(p.accentAlt))
        BadgeSkin.BEVEL -> hex(p.surface).let { of(BadgeShape.SQUARE, it, readableOn(it)) }
        BadgeSkin.HEAT -> {
            val level = heatLevel(count)
            val fill = HEAT[level - 1]
            val hot = level == 3
            of(BadgeShape.CIRCLE, fill, readableOn(fill), glow = fill.takeIf { hot }, pulse = hot && !reducedMotion)
        }
        BadgeSkin.CUSTOM -> {
            val fill = if (isHexColor(settings.customColor)) hex(settings.customColor) else RED
            of(settings.customShape, fill, readableOn(fill))
        }
        BadgeSkin.LED -> of(BadgeShape.SQUARE, LED_FILL, LED_DIGIT)
        BadgeSkin.BRACKET -> of(BadgeShape.SQUARE, BRACKET_FILL, BRACKET_TEXT)
        BadgeSkin.PIXEL -> of(BadgeShape.SQUARE, PIXEL_FILL, PIXEL_TEXT)
    }
}

/** Badge height as a share of the icon it sits on, so dock and grid badges scale with their icons. */
fun badgeHeight(iconSize: Dp, size: BadgeSize): Dp = iconSize * when (size) {
    BadgeSize.SMALL -> 0.24f
    BadgeSize.MEDIUM -> 0.32f
    BadgeSize.LARGE -> 0.42f
}

/** What a screen reader says about [count] waiting: "7 notifications", or "new notifications" when the badge is a dot. */
fun badgeState(count: Int, content: BadgeContent): String =
    when {
        badgeText(count, content) == null -> "new notifications"
        count == 1 -> "1 notification"
        else -> "$count notifications"
    }

/** What a screen reader says for an icon labelled [label] with [count] waiting. */
fun badgeDescription(label: String, count: Int, content: BadgeContent): String = "$label, ${badgeState(count, content)}"

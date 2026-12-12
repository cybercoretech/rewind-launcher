package net.cybercoretech.rewind.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** What a badge shows: always a dot, always the number, or a dot for one and the number from two. */
@Serializable
enum class BadgeContent {
    @SerialName("dot") DOT,
    @SerialName("number") NUMBER,
    @SerialName("grows") GROWS,
}

/** Where a badge's colours come from: the active pack, the count (heat), the owner's pick, or a retro look. */
@Serializable
enum class BadgeLook {
    @SerialName("pack") PACK,
    @SerialName("heat") HEAT,
    @SerialName("custom") CUSTOM,
    @SerialName("retro") RETRO,
}

@Serializable
enum class BadgeShape {
    @SerialName("circle") CIRCLE,
    @SerialName("square") SQUARE,
    @SerialName("hexagon") HEXAGON,
    @SerialName("diamond") DIAMOND,
}

@Serializable
enum class RetroLook {
    @SerialName("led") LED,
    @SerialName("bracket") BRACKET,
    @SerialName("pixel") PIXEL,
}

/** A corner bubble, a ring around the icon, a corner ribbon, or a bar under the icon. */
@Serializable
enum class BadgeType {
    @SerialName("bubble") BUBBLE,
    @SerialName("ring") RING,
    @SerialName("ribbon") RIBBON,
    @SerialName("under-bar") UNDERBAR,
}

@Serializable
enum class BadgeSize {
    @SerialName("small") SMALL,
    @SerialName("medium") MEDIUM,
    @SerialName("large") LARGE,
}

@Serializable
enum class Corner {
    @SerialName("top-left") TOP_LEFT,
    @SerialName("top-right") TOP_RIGHT,
    @SerialName("bottom-left") BOTTOM_LEFT,
    @SerialName("bottom-right") BOTTOM_RIGHT,
}

/** Notification badge settings. Every field has a default, so layout files written before badges decode unchanged. */
@Serializable
data class BadgeSettings(
    val enabled: Boolean = true,
    val content: BadgeContent = BadgeContent.GROWS,
    val look: BadgeLook = BadgeLook.PACK,
    /** `#rrggbb`, used by [BadgeLook.CUSTOM]. */
    val customColor: String = "#ff4fb8",
    val customShape: BadgeShape = BadgeShape.CIRCLE,
    val retro: RetroLook = RetroLook.LED,
    val type: BadgeType = BadgeType.BUBBLE,
    val size: BadgeSize = BadgeSize.MEDIUM,
    /** Used by [BadgeType.BUBBLE] and [BadgeType.RIBBON]; the ring and under-bar ignore it. */
    val corner: Corner = Corner.TOP_RIGHT,
)

/** The colours offered for [BadgeLook.CUSTOM], in settings order. */
val BADGE_COLORS: List<String> = listOf("#ff4fb8", "#5ee0ff", "#9b5cff", "#39ff6a", "#ffcc00", "#ff3b30", "#ffffff")

private const val MAX_SHOWN = 99

/** The text of a badge for [count] waiting, or null to draw a dot. [count] is at least 1. */
fun badgeText(count: Int, content: BadgeContent): String? = when {
    content == BadgeContent.DOT -> null
    content == BadgeContent.GROWS && count <= 1 -> null
    count > MAX_SHOWN -> "$MAX_SHOWN+"
    else -> count.toString()
}

/** How hot a [BadgeLook.HEAT] badge is: 1 for 1–9 waiting, 2 for 10–49, 3 for 50 and more. */
fun heatLevel(count: Int): Int = when {
    count >= 50 -> 3
    count >= 10 -> 2
    else -> 1
}

private val HEX_COLOR = Regex("^#[0-9a-fA-F]{6}$")

fun isHexColor(s: String): Boolean = HEX_COLOR.matches(s)

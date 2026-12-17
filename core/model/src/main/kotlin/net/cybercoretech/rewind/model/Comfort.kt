package net.cybercoretech.rewind.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** How long a finger must stay down before it counts as a hold (Settings → Comfort). */
@Serializable
enum class HoldTime {
    @SerialName("short") SHORT,
    @SerialName("normal") NORMAL,
    @SerialName("long") LONG,
}

/** How far a held finger may drift before it counts as a drag or a scroll. */
@Serializable
enum class Wobble {
    @SerialName("small") SMALL,
    @SerialName("normal") NORMAL,
    @SerialName("big") BIG,
}

/** Settings → Comfort; the defaults are the phone's own behaviour. */
@Serializable
data class ComfortSettings(
    val holdTime: HoldTime = HoldTime.NORMAL,
    val wobble: Wobble = Wobble.NORMAL,
    /** Settings, menus and sheets get 56 dp touch targets instead of 48; home pages are unchanged. */
    val largeTouch: Boolean = false,
)

/**
 * The long-press timeout for this choice; Normal is [system] (the phone's own value). Short is never longer and Long
 * never shorter than the phone's own, so a phone already set to a long Touch and hold delay never gets a shorter one.
 */
fun HoldTime.timeoutMillis(system: Long): Long = when (this) {
    HoldTime.SHORT -> minOf(350L, system)
    HoldTime.NORMAL -> system
    HoldTime.LONG -> maxOf(800L, system)
}

/** The touch slop for this choice, as a multiple of [system]. */
fun Wobble.slop(system: Float): Float = system * when (this) {
    Wobble.SMALL -> 0.75f
    Wobble.NORMAL -> 1f
    Wobble.BIG -> 2f
}

/** The minimum touch target, in dp, for Settings, menus and sheets. */
val ComfortSettings.minTouchDp: Int get() = if (largeTouch) 56 else 48

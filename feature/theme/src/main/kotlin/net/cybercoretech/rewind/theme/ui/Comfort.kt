package net.cybercoretech.rewind.theme.ui

import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.model.ComfortSettings
import net.cybercoretech.rewind.model.minTouchDp
import net.cybercoretech.rewind.model.slop
import net.cybercoretech.rewind.model.timeoutMillis

/** The minimum touch target of Settings, menus and sheets (Settings → Comfort → Larger touch areas). */
val LocalComfortTarget: ProvidableCompositionLocal<Dp> = compositionLocalOf { 48.dp }

/** Shorthand for [LocalComfortTarget]'s value. */
val comfortTarget: Dp @Composable get() = LocalComfortTarget.current

/** The platform's configuration with Comfort's hold time and touch slop; everything else is the platform's own. */
private class ComfortViewConfiguration(private val base: ViewConfiguration, comfort: ComfortSettings) : ViewConfiguration by base {
    override val longPressTimeoutMillis: Long = comfort.holdTime.timeoutMillis(base.longPressTimeoutMillis)
    override val touchSlop: Float = comfort.wobble.slop(base.touchSlop)
}

/**
 * Applies Comfort to everything inside: every Compose gesture reads its hold time and touch slop from
 * [LocalViewConfiguration], and Settings, menus and sheets read [comfortTarget]. Android views (app widgets) are
 * untouched and keep the system's values.
 */
@Composable
fun ComfortProvider(comfort: ComfortSettings, content: @Composable () -> Unit) {
    val base = LocalViewConfiguration.current
    val config = remember(base, comfort) { ComfortViewConfiguration(base, comfort) }
    val target = comfort.minTouchDp.dp
    CompositionLocalProvider(
        LocalViewConfiguration provides config,
        LocalComfortTarget provides target,
        LocalMinimumInteractiveComponentSize provides target,
        content = content,
    )
}

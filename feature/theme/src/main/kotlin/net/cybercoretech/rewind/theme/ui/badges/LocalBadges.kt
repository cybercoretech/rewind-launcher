package net.cybercoretech.rewind.theme.ui.badges

import androidx.compose.runtime.staticCompositionLocalOf
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.BadgeSettings

/** The badge settings and each app's waiting count, provided once by the home screen. */
data class BadgeEnv(val settings: BadgeSettings, val countOf: (AppKey) -> Int)

/** Badges are off unless the home screen provides them, so previews and tests outside it draw none. */
val LocalBadges = staticCompositionLocalOf { BadgeEnv(BadgeSettings(enabled = false)) { 0 } }

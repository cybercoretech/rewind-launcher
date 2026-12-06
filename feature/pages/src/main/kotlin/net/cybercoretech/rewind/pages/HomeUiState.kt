package net.cybercoretech.rewind.pages

import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.ThemePack

/**
 * What the home screen draws. Lives in `:feature:pages` (not `:app`) because [PageHost] consumes it and the
 * feature module cannot depend on the app.
 */
data class HomeUiState(
    val config: RewindConfig,
    /** Every launchable app of an available profile, by key. */
    val apps: Map<AppKey, AppEntry>,
    /** [apps] sorted by label in the device locale: the drawer's source. */
    val visible: List<AppEntry>,
    /** Installed apps hidden from the drawer, search and pickers, sorted like [visible]. */
    val hidden: List<AppEntry> = emptyList(),
    /** A one-line message for the top of the home page (e.g. the layout file was unreadable), or null. */
    val notice: String?,
    /** The theme pack in force (already loaded and valid); Plain until a pack is applied. */
    val pack: ThemePack = BuiltInPacks.PLAIN,
)

package net.cybercoretech.rewind.settings

import androidx.annotation.StringRes
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.model.settingMatches

/** The sections of Settings, in list order, each with its title and the Rewind glyph drawn on its row. */
enum class SettingsSection(@param:StringRes val title: Int, val glyph: String) {
    HOME(R.string.settings_section_home, "launcher"),
    DRAWER(R.string.settings_section_drawer, "devices"),
    FOLDERS(R.string.settings_folders, "files"),
    LOOK(R.string.settings_section_look, "theme"),
    GESTURES(R.string.advanced_gestures, "adjust"),
    COMFORT(R.string.settings_section_comfort, "heart"),
    BADGES(R.string.settings_section_badges, "notifications"),
    BACKUP(R.string.settings_backup, "transfer"),
    DEFAULT_HOME(R.string.settings_section_default_home, "settings"),
    ABOUT(R.string.about_title, "help"),
}

/** One searchable setting; its row on its screen carries the test tag `setting-<id>`. */
data class SettingEntry(
    val id: String,
    @param:StringRes val label: Int,
    @param:StringRes val hint: Int?,
    val section: SettingsSection,
) {
    val tag: String get() = "setting-$id"
}

private fun home(id: String, label: Int, hint: Int? = null) = SettingEntry(id, label, hint, SettingsSection.HOME)
private fun drawer(id: String, label: Int, hint: Int? = null) = SettingEntry(id, label, hint, SettingsSection.DRAWER)
private fun look(id: String, label: Int, hint: Int? = null) = SettingEntry(id, label, hint, SettingsSection.LOOK)
private fun comfort(id: String, label: Int, hint: Int? = null) = SettingEntry(id, label, hint, SettingsSection.COMFORT)
private fun folders(id: String, label: Int) = SettingEntry(id, label, null, SettingsSection.FOLDERS)
private fun badges(id: String, label: Int, hint: Int? = null) = SettingEntry(id, label, hint, SettingsSection.BADGES)

/**
 * Every setting search can find, in screen order. Badge rows that only show for some looks (colour, shape, retro
 * style, corner) are left out, so a result never opens a screen without its row; a test checks every entry's row.
 */
val SETTINGS_INDEX: List<SettingEntry> = listOf(
    home("grid", R.string.settings_desktop_grid, R.string.settings_grid_hint),
    home("dock", R.string.settings_dock_apps),
    home("icon-size", R.string.advanced_icon_size),
    home("label-size", R.string.advanced_label_size),
    home("grid-labels", R.string.settings_grid_labels),
    home("pages", R.string.settings_pages, R.string.settings_pages_hint),
    home("favourites-limit", R.string.settings_favourites_limit),
    home("favourites-icons", R.string.settings_list_icons),
    home("infinite-scroll", R.string.advanced_infinite, R.string.advanced_infinite_hint),
    home("layout-lock", R.string.advanced_lock, R.string.advanced_lock_hint),
    drawer("drawer-style", R.string.settings_drawer_style, R.string.settings_drawer_style_hint),
    drawer("drawer-columns", R.string.settings_drawer_columns),
    drawer("scroller-side", R.string.settings_scroller_side),
    drawer("hidden-apps", R.string.settings_hidden_apps),
    look("theme", R.string.settings_theme),
    look("icons", R.string.settings_icons),
    look("wallpaper", R.string.sheet_wallpaper),
    SettingEntry("swipe-up", R.string.advanced_swipe_up, null, SettingsSection.GESTURES),
    SettingEntry("swipe-down", R.string.advanced_swipe_down, null, SettingsSection.GESTURES),
    comfort("hold-time", R.string.comfort_hold_time),
    comfort("wobble", R.string.comfort_wobble, R.string.comfort_wobble_hint),
    comfort("try-it", R.string.comfort_try_it, R.string.comfort_try_hint),
    comfort("large-touch", R.string.comfort_large_touch, R.string.comfort_large_touch_hint),
    comfort("reduce-motion", R.string.settings_reduce_motion),
    comfort("plain-font", R.string.settings_plain_font),
    folders("folder-shape", R.string.folders_shape),
    folders("folder-colour", R.string.folders_color),
    folders("folder-opacity", R.string.folders_opacity),
    folders("folder-outline", R.string.folders_outline),
    folders("folder-effect", R.string.folders_effect),
    folders("folder-preview", R.string.folders_preview),
    folders("folder-open", R.string.folders_open),
    folders("folder-blur", R.string.folders_blur),
    badges("badges-show", R.string.badges_show),
    badges("badges-content", R.string.badges_content),
    badges("badges-look", R.string.badges_look),
    badges("badges-type", R.string.badges_type),
    badges("badges-size", R.string.badges_size),
    badges("previews", R.string.settings_previews),
    SettingEntry("backup", R.string.settings_backup, null, SettingsSection.BACKUP),
    SettingEntry("default-home", R.string.settings_section_default_home, null, SettingsSection.DEFAULT_HOME),
    SettingEntry("about", R.string.about_title, null, SettingsSection.ABOUT),
)

/** The settings whose label, hint or section title match [query], in index order; [text] resolves a string id. */
fun searchSettings(query: String, text: (Int) -> String): List<SettingEntry> =
    SETTINGS_INDEX.filter { e -> settingMatches(query, listOfNotNull(text(e.label), e.hint?.let(text), text(e.section.title))) }

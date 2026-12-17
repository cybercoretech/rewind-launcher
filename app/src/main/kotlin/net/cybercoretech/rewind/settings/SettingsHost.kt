package net.cybercoretech.rewind.settings

import net.cybercoretech.rewind.theme.ui.comfortTarget
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.Icon
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Box
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.home.PageChange
import net.cybercoretech.rewind.apps.icons.IconPack
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.onboarding.rememberOnResume
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.drawer.modules.GlyphTile
import net.cybercoretech.rewind.theme.ui.RewindTheme

/** Where Settings is: the section list, or one of the section screens Settings draws itself (search may [highlight] a row). */
sealed interface SettingsRoute {
    data object Home : SettingsRoute
    data class Section(val section: SettingsSection, val highlight: String? = null) : SettingsRoute
    /** Home screen → Pages: the pages manager. */
    data object Pages : SettingsRoute
}

/** The section's key in test tags: `settings-section-<key>`, `settings-page-<key>`. */
val SettingsSection.key: String get() = name.lowercase().replace('_', '-')

/**
 * What Settings needs from the home screen: the screens it opens over itself (Theme, Icons, Folders, Badges, Backup,
 * About, Hidden apps, the wallpaper chooser), the notification-access check, the home role, and data for its rows.
 * Folders and Badges are opened at a setting id (search) or null.
 */
class SettingsAccess(
    val openTheme: () -> Unit = {},
    val openIcons: () -> Unit = {},
    val openFolders: (highlight: String?) -> Unit = {},
    val openBadges: (highlight: String?) -> Unit = {},
    val openBackup: () -> Unit = {},
    val openAbout: () -> Unit = {},
    val openHiddenApps: () -> Unit = {},
    val openWallpaper: () -> Unit = {},
    val isListenerEnabled: (() -> Boolean)? = null,
    val onOpenListenerSettings: (() -> Unit)? = null,
    val isHomeRoleHeld: () -> Boolean = { true },
    val requestHomeRole: () -> Unit = {},
    val openDefaultApps: () -> Unit = {},
    /** The installed icon packs, to name the chosen one; null until read (the Icons row shows no value then). */
    val installedIconPacks: List<IconPack>? = null,
    val icons: IconLoader = IconLoader.None,
    val version: String = "",
    /**
     * Called just before the Pages manager removes or converts a page: the home screen offers Undo (and keeps that
     * page's widgets bound while it does), exactly as for the page menu.
     */
    val offerPageUndo: (PageChange) -> Unit = {},
)

/**
 * Settings: the list of sections, and the section screens it opens, with its own back stack. Back (system or the
 * chevron) goes up one level and closes from the list; Close closes from anywhere. Stateless about the config: every
 * change is an op handed to [onApply]. A [SettingsRoute.Section] [initial] route sits on top of the list.
 */
@Composable
fun SettingsHost(
    config: RewindConfig,
    onApply: ((RewindConfig) -> RewindConfig) -> Unit,
    onClose: () -> Unit,
    access: SettingsAccess,
    modifier: Modifier = Modifier,
    initial: SettingsRoute = SettingsRoute.Home,
) {
    var stack by remember(initial) {
        mutableStateOf(if (initial == SettingsRoute.Home) listOf(initial) else listOf(SettingsRoute.Home, initial))
    }
    // The search query while searching (from the list only); null otherwise.
    var query by remember(initial) { mutableStateOf<String?>(null) }
    val pop = { if (stack.size > 1) stack = stack.dropLast(1) else onClose() }
    BackHandler { if (query != null) query = null else pop() }
    val route = stack.last()
    val tokens = RewindTheme.current.tokens
    Column(
        modifier.fillMaxSize().testTag("settings-screen").background(tokens.surface)
            // Settle touches here so nothing underneath reacts.
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding().navigationBarsPadding(),
    ) {
        val searching = query
        if (searching != null) {
            SearchBar(searching, onChange = { query = it }, onBack = { query = null })
            SearchResults(searching, config, access) { hit ->
                query = null
                when (hit.section) {
                    SettingsSection.HOME, SettingsSection.DRAWER, SettingsSection.LOOK, SettingsSection.GESTURES, SettingsSection.COMFORT ->
                        stack = stack + SettingsRoute.Section(hit.section, highlight = hit.id)
                    SettingsSection.FOLDERS -> access.openFolders(hit.id)
                    SettingsSection.BADGES -> access.openBadges(hit.id)
                    SettingsSection.BACKUP -> access.openBackup()
                    SettingsSection.ABOUT -> access.openAbout()
                    SettingsSection.DEFAULT_HOME -> if (access.isHomeRoleHeld()) access.openDefaultApps() else access.requestHomeRole()
                }
            }
            return@Column
        }
        Header(
            title = when (route) {
                is SettingsRoute.Section -> stringResource(route.section.title)
                SettingsRoute.Pages -> stringResource(R.string.settings_pages)
                SettingsRoute.Home -> stringResource(R.string.settings_title)
            },
            onBack = if (route != SettingsRoute.Home) pop else null,
            onClose = onClose,
            onSearch = if (route == SettingsRoute.Home) ({ query = "" }) else null,
        )
        // Each screen keeps its own scroll from the top.
        // Pages keeps its own scroll (dragging a page scrolls it).
        if (route == SettingsRoute.Pages) {
            key(stack.size, route) {
                PagesManager(config, onApply, access, Modifier.weight(1f).fillMaxWidth().testTag("settings-page-pages"))
            }
            return@Column
        }
        key(stack.size, route) {
            Column(
                Modifier.weight(1f).fillMaxWidth()
                    .testTag(if (route is SettingsRoute.Section) "settings-page-${route.section.key}" else "settings-list")
                    .verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
            ) {
                when (route) {
                    SettingsRoute.Home -> SettingsList(config, access) { section -> stack = stack + SettingsRoute.Section(section) }
                    is SettingsRoute.Section -> when (route.section) {
                        SettingsSection.HOME -> HomeScreenSection(config, onApply, route.highlight, access.icons) { stack = stack + SettingsRoute.Pages }
                        SettingsSection.DRAWER -> DrawerSection(config, onApply, route.highlight, access.openHiddenApps)
                        SettingsSection.LOOK -> LookSection(config, onApply, route.highlight, access)
                        SettingsSection.GESTURES -> GesturesSection(config, onApply, route.highlight)
                        SettingsSection.COMFORT -> ComfortSection(config, onApply, route.highlight)
                        // The rest open their own screens over Settings and never become a route.
                        else -> Unit
                    }
                    SettingsRoute.Pages -> Unit
                }
            }
        }
    }
}

@Composable
private fun Header(title: String, onBack: (() -> Unit)?, onClose: () -> Unit, onSearch: (() -> Unit)?) {
    val theme = RewindTheme.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            val back = stringResource(R.string.settings_back)
            Text(
                "‹",
                Modifier.testTag("settings-back").heightIn(min = comfortTarget).widthIn(min = comfortTarget)
                    .semantics { contentDescription = back }
                    .clickable(role = Role.Button, onClick = onBack).padding(vertical = 4.dp),
                color = theme.tokens.accent, fontSize = 30.sp, textAlign = TextAlign.Center,
            )
        }
        Text(
            title,
            Modifier.weight(1f).padding(start = if (onBack == null) 8.dp else 0.dp).semantics { heading() },
            color = surfaceText, fontFamily = theme.display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp,
        )
        if (onSearch != null) {
            val context = LocalContext.current
            val glyph = remember { glyphResource(context, "search") }
            val label = stringResource(R.string.settings_search)
            Box(
                Modifier.testTag("settings-search").heightIn(min = comfortTarget).widthIn(min = comfortTarget)
                    .semantics { contentDescription = label }
                    .clickable(role = Role.Button, onClick = onSearch),
                contentAlignment = Alignment.Center,
            ) {
                if (glyph != 0) Icon(painterResource(glyph), contentDescription = null, tint = theme.tokens.accent, modifier = Modifier.size(24.dp))
                else Text("⌕", color = theme.tokens.accent, fontSize = 22.sp)
            }
        }
        val close = stringResource(R.string.settings_close)
        Text(
            stringResource(R.string.overlay_close),
            Modifier.testTag("settings-close").heightIn(min = comfortTarget)
                .semantics { contentDescription = close }
                .clickable(role = Role.Button, onClick = onClose).padding(horizontal = 8.dp, vertical = 12.dp),
            color = surfaceText, fontSize = 16.sp,
        )
    }
}

/** The top of Settings: the home-app banner, then every section with its glyph and a summary of its current values. */
@Composable
private fun SettingsList(config: RewindConfig, access: SettingsAccess, open: (SettingsSection) -> Unit) {
    val homeHeld by rememberOnResume(access.isHomeRoleHeld)
    if (!homeHeld) HomeBanner(access.requestHomeRole)
    Kicker(R.string.settings_kicker_setup)
    for (s in listOf(SettingsSection.HOME, SettingsSection.DRAWER, SettingsSection.FOLDERS, SettingsSection.LOOK, SettingsSection.GESTURES, SettingsSection.COMFORT, SettingsSection.BADGES)) {
        SectionRow(s, summary(s, config, access, homeHeld)) {
            when (s) {
                SettingsSection.FOLDERS -> access.openFolders(null)
                SettingsSection.BADGES -> access.openBadges(null)
                else -> open(s)
            }
        }
    }
    Kicker(R.string.settings_kicker_safe)
    SectionRow(SettingsSection.BACKUP, summary(SettingsSection.BACKUP, config, access, homeHeld), access.openBackup)
    SectionRow(SettingsSection.DEFAULT_HOME, summary(SettingsSection.DEFAULT_HOME, config, access, homeHeld)) {
        if (homeHeld) access.openDefaultApps() else access.requestHomeRole()
    }
    SectionRow(SettingsSection.ABOUT, summary(SettingsSection.ABOUT, config, access, homeHeld), access.openAbout)
}

@Composable
private fun HomeBanner(onClick: () -> Unit) {
    val tokens = RewindTheme.current.tokens
    val shape = RoundedCornerShape(10.dp)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).testTag("settings-home-banner")
            .border(1.dp, tokens.accentAlt, shape).background(tokens.accentAlt.copy(alpha = 0.12f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(stringResource(R.string.settings_banner_title), color = surfaceText, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Text(stringResource(R.string.settings_banner_body), color = tokens.accentAlt, fontSize = 14.sp)
    }
}

@Composable
private fun SectionRow(section: SettingsSection, summary: String, onClick: () -> Unit) {
    val title = stringResource(section.title)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).testTag("settings-section-${section.key}")
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        GlyphTile(title, section.glyph, 40.dp)
        Column(Modifier.weight(1f)) {
            Text(title, color = surfaceText, fontSize = 16.sp)
            if (summary.isNotEmpty()) Text(
                summary, Modifier.testTag("settings-section-${section.key}-summary"),
                color = surfaceText.copy(alpha = 0.7f), fontSize = 13.sp,
            )
        }
        Text("›", color = surfaceText.copy(alpha = 0.7f), fontSize = 20.sp)
    }
}

/** A section's live one-line summary of its current values. */
@Composable
private fun summary(section: SettingsSection, config: RewindConfig, access: SettingsAccess, homeHeld: Boolean): String = when (section) {
    SettingsSection.HOME -> stringResource(
        R.string.settings_home_summary, config.gridColumns, config.gridRows,
        pluralStringResource(R.plurals.settings_dock_apps_count, config.dockSize, config.dockSize),
        stringResource(if (config.layoutLocked) R.string.settings_state_on else R.string.settings_state_off),
        pluralStringResource(R.plurals.settings_pages_count, config.pages.size, config.pages.size),
    )
    SettingsSection.DRAWER -> stringResource(
        R.string.settings_drawer_summary,
        stringResource(
            when (config.drawerStyle) {
                net.cybercoretech.rewind.model.DrawerStyle.LIST -> R.string.settings_style_list
                net.cybercoretech.rewind.model.DrawerStyle.GRID -> R.string.settings_style_grid
                net.cybercoretech.rewind.model.DrawerStyle.MODULES -> R.string.settings_style_modules
            },
        ),
        pluralStringResource(R.plurals.settings_columns_count, config.drawerColumns, config.drawerColumns),
        stringResource(if (config.scrollerSide == net.cybercoretech.rewind.model.Side.LEFT) R.string.settings_side_left else R.string.settings_side_right).lowercase(),
    )
    SettingsSection.FOLDERS -> foldersSummary(config.folders)
    SettingsSection.LOOK -> {
        val icons = iconsLabel(config.iconChoice, access.installedIconPacks)
        val pack = RewindTheme.current.pack.name
        if (icons.isEmpty()) pack else stringResource(R.string.settings_look_summary, pack, icons)
    }
    SettingsSection.GESTURES -> stringResource(
        R.string.settings_gestures_summary,
        stringResource(gestureLabel(config.swipeUp)).lowercase(),
        stringResource(gestureLabel(config.swipeDown)).lowercase(),
    )
    SettingsSection.COMFORT -> comfortSummary(config)
    SettingsSection.BADGES -> {
        val badges = badgesSummary(config.badges)
        val listener = access.isListenerEnabled
        if (listener == null) badges else {
            val on by rememberOnResume(listener)
            badges + stringResource(R.string.settings_badges_previews, stringResource(if (on) R.string.settings_state_on else R.string.settings_state_off))
        }
    }
    SettingsSection.BACKUP -> stringResource(R.string.settings_backup_summary)
    SettingsSection.DEFAULT_HOME -> stringResource(if (homeHeld) R.string.settings_default_home_set else R.string.settings_default_home_unset)
    SettingsSection.ABOUT -> stringResource(R.string.settings_about_summary, access.version)
}

/** The search field, with a chevron that leaves search. */
@Composable
private fun SearchBar(query: String, onChange: (String) -> Unit, onBack: () -> Unit) {
    val theme = RewindTheme.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        val back = stringResource(R.string.settings_back)
        Text(
            "‹",
            Modifier.heightIn(min = comfortTarget).widthIn(min = comfortTarget).semantics { contentDescription = back }
                .clickable(role = Role.Button, onClick = onBack).padding(vertical = 4.dp),
            color = theme.tokens.accent, fontSize = 30.sp, textAlign = TextAlign.Center,
        )
        val hint = stringResource(R.string.settings_search)
        BasicTextField(
            value = query,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(color = surfaceText, fontSize = 18.sp, fontFamily = theme.body),
            cursorBrush = SolidColor(theme.tokens.accent),
            modifier = Modifier.weight(1f).heightIn(min = comfortTarget).testTag("settings-search-field").focusRequester(focus)
                .semantics { contentDescription = hint }
                .border(1.dp, theme.tokens.accent.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp, vertical = 12.dp),
            decorationBox = { inner ->
                if (query.isEmpty()) Text(hint, color = surfaceText.copy(alpha = 0.5f), fontSize = 18.sp)
                inner()
            },
        )
    }
}

/** Every setting that matches [query]: its section's glyph, its name, where it lives and its current value. */
@Composable
private fun ColumnScope.SearchResults(query: String, config: RewindConfig, access: SettingsAccess, onOpen: (SettingEntry) -> Unit) {
    val context = LocalContext.current
    val hits = remember(query) { searchSettings(query) { context.getString(it) } }
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
        if (query.isNotBlank() && hits.isEmpty()) Text(
            stringResource(R.string.settings_search_empty),
            Modifier.padding(16.dp).testTag("settings-search-empty"), color = surfaceText.copy(alpha = 0.75f), fontSize = 16.sp,
        )
        for (hit in hits) {
            val label = stringResource(hit.label)
            val where = stringResource(hit.section.title)
            val value = settingValue(hit.id, config, access)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("settings-hit-${hit.id}")
                    .clickable(role = Role.Button) { onOpen(hit) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                GlyphTile(where, hit.section.glyph, 36.dp)
                Column(Modifier.weight(1f)) {
                    Text(label, color = surfaceText, fontSize = 16.sp)
                    Text(
                        if (value.isEmpty()) where else stringResource(R.string.settings_hit_where, where, value),
                        color = surfaceText.copy(alpha = 0.7f), fontSize = 13.sp,
                    )
                }
            }
        }
    }
}

/** A setting's current value as search shows it; empty for settings that open a screen of their own. */
@Composable
private fun settingValue(id: String, config: RewindConfig, access: SettingsAccess): String {
    @Composable fun onOff(on: Boolean) = stringResource(if (on) R.string.settings_state_on else R.string.settings_state_off)
    return when (id) {
        "grid" -> "${config.gridColumns}×${config.gridRows}"
        "dock" -> config.dockSize.toString()
        "icon-size" -> config.iconScale.name
        "label-size" -> config.labelScale.name
        "grid-labels" -> onOff(config.showGridLabels)
        "favourites-limit" -> config.favouritesLimit.toString()
        "pages" -> config.pages.size.toString()
        "favourites-icons" -> onOff(config.listIcons)
        "infinite-scroll" -> onOff(config.infiniteScroll)
        "layout-lock" -> onOff(config.layoutLocked)
        "drawer-style" -> stringResource(
            when (config.drawerStyle) {
                net.cybercoretech.rewind.model.DrawerStyle.LIST -> R.string.settings_style_list
                net.cybercoretech.rewind.model.DrawerStyle.GRID -> R.string.settings_style_grid
                net.cybercoretech.rewind.model.DrawerStyle.MODULES -> R.string.settings_style_modules
            },
        )
        "drawer-columns" -> config.drawerColumns.toString()
        "scroller-side" -> stringResource(if (config.scrollerSide == net.cybercoretech.rewind.model.Side.LEFT) R.string.settings_side_left else R.string.settings_side_right)
        "hidden-apps" -> config.hiddenApps.size.toString()
        "theme" -> RewindTheme.current.pack.name
        "icons" -> iconsLabel(config.iconChoice, access.installedIconPacks)
        "reduce-motion" -> onOff(config.reducedMotion)
        "plain-font" -> onOff(config.plainFont)
        "swipe-up" -> stringResource(gestureLabel(config.swipeUp))
        "swipe-down" -> stringResource(gestureLabel(config.swipeDown))
        "hold-time" -> stringResource(holdWord(config.comfort.holdTime))
        "wobble" -> stringResource(wobbleWord(config.comfort.wobble))
        "large-touch" -> onOff(config.comfort.largeTouch)
        else -> ""
    }
}

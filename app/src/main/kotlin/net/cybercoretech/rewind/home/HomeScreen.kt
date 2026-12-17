package net.cybercoretech.rewind.home

import net.cybercoretech.rewind.model.allWidgetIds
import net.cybercoretech.rewind.widgets.host.WidgetTarget
import net.cybercoretech.rewind.widgets.host.ProviderEntry
import net.cybercoretech.rewind.widgets.placeWidget
import net.cybercoretech.rewind.widgets.openForRetroWidget
import net.cybercoretech.rewind.model.RetroWidget
import net.cybercoretech.rewind.model.addBuiltinWidget
import net.cybercoretech.rewind.pages.widgets.retro.LocalRetroWidgetTap
import net.cybercoretech.rewind.pages.widgets.retro.LocalRetroHost
import net.cybercoretech.rewind.pages.widgets.retro.RetroHost
import net.cybercoretech.rewind.onboarding.rememberOnResume
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.apps.notifications.NotificationPreviews
import net.cybercoretech.rewind.widgets.cellDp
import net.cybercoretech.rewind.widgets.WidgetPickerSheet
import net.cybercoretech.rewind.widgets.PageSizeDp
import net.cybercoretech.rewind.pages.widgets.WidgetEvent
import net.cybercoretech.rewind.model.widgetRef
import net.cybercoretech.rewind.model.resizeStripWidget
import net.cybercoretech.rewind.model.resizeGridWidget
import net.cybercoretech.rewind.model.removeWidget
import net.cybercoretech.rewind.model.moveStripWidget
import net.cybercoretech.rewind.model.WidgetRef
import net.cybercoretech.rewind.model.WIDGET_UNBOUND
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.ImageBitmap
import android.content.ComponentName
import net.cybercoretech.rewind.model.DragSource
import net.cybercoretech.rewind.model.DropTarget
import net.cybercoretech.rewind.model.FavouriteRefusal
import net.cybercoretech.rewind.model.dropItem
import net.cybercoretech.rewind.model.dragged
import net.cybercoretech.rewind.model.favouriteRefusal
import net.cybercoretech.rewind.model.firstFreeTarget
import net.cybercoretech.rewind.model.moveItem
import net.cybercoretech.rewind.model.makeFolder
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.pages.drag.DropRefusal
import net.cybercoretech.rewind.pages.drag.Hover
import net.cybercoretech.rewind.pages.LocalHomeScale
import net.cybercoretech.rewind.pages.HomeScale
import net.cybercoretech.rewind.settings.HiddenAppsLaunchSheet
import net.cybercoretech.rewind.settings.HiddenAppsSheet
import net.cybercoretech.rewind.settings.FolderIconSheet
import net.cybercoretech.rewind.model.setFolderIcon
import net.cybercoretech.rewind.model.setHidden
import net.cybercoretech.rewind.pages.modules.ModulesPage
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import net.cybercoretech.rewind.model.ModulesContent
import net.cybercoretech.rewind.model.BackupRead
import net.cybercoretech.rewind.model.BackupSummary
import net.cybercoretech.rewind.model.backupSummary
import net.cybercoretech.rewind.settings.AboutScreen
import net.cybercoretech.rewind.settings.BackupScreen
import net.cybercoretech.rewind.theme.ui.folders.LocalFolderLook
import net.cybercoretech.rewind.settings.FolderSettingsScreen
import net.cybercoretech.rewind.settings.FolderOptionsSheet
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.model.setFolderOptions
import android.graphics.Rect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import net.cybercoretech.rewind.theme.ui.badges.BadgeEnv
import net.cybercoretech.rewind.theme.ui.badges.LocalBadges
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.apps.notifications.NotificationPreview
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.DOCK_SIZE
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.Side
import net.cybercoretech.rewind.model.GestureAction
import net.cybercoretech.rewind.model.addFavourite
import net.cybercoretech.rewind.model.dockFull
import net.cybercoretech.rewind.model.firstFreeCell
import net.cybercoretech.rewind.model.removeFavourite
import net.cybercoretech.rewind.model.removeFromDock
import net.cybercoretech.rewind.model.addToDock
import net.cybercoretech.rewind.model.moveInDock
import net.cybercoretech.rewind.model.moveFavourite
import net.cybercoretech.rewind.model.placeApp
import net.cybercoretech.rewind.onboarding.OnboardingScreen
import net.cybercoretech.rewind.onboarding.PlatformAccess
import net.cybercoretech.rewind.pages.HomeUiState
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.PageHost
import net.cybercoretech.rewind.pages.animateToHome
import net.cybercoretech.rewind.pages.realPage
import net.cybercoretech.rewind.pages.realSettledPage
import net.cybercoretech.rewind.pages.drawer.AppDrawer
import net.cybercoretech.rewind.model.applyModules
import net.cybercoretech.rewind.pages.grid.GridEditEvent
import net.cybercoretech.rewind.pages.grid.GridPage
import net.cybercoretech.rewind.pages.grid.edit.ItemMenu
import net.cybercoretech.rewind.pages.grid.edit.MenuAction
import net.cybercoretech.rewind.pages.grid.toOp
import net.cybercoretech.rewind.pages.list.ListPage
import net.cybercoretech.rewind.pages.list.SwipeDir
import net.cybercoretech.rewind.pages.rememberPageHostState
import net.cybercoretech.rewind.settings.BadgeSettingsScreen
import net.cybercoretech.rewind.settings.IconChooser
import net.cybercoretech.rewind.settings.ChangeIconSheet
import net.cybercoretech.rewind.model.iconOverrideFor
import net.cybercoretech.rewind.model.setIconOverride
import net.cybercoretech.rewind.model.resetIcon
import net.cybercoretech.rewind.settings.previewApps
import net.cybercoretech.rewind.settings.SettingsAccess
import net.cybercoretech.rewind.settings.SettingsHost
import net.cybercoretech.rewind.settings.SettingsRoute
import net.cybercoretech.rewind.settings.SettingsSection
import net.cybercoretech.rewind.settings.ThemePicker
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.settings.ThemeEditor
import net.cybercoretech.rewind.theme.CUSTOM_THEME_LIMIT
import net.cybercoretech.rewind.theme.CustomEntry
import net.cybercoretech.rewind.theme.THEME_NAME_MAX
import net.cybercoretech.rewind.theme.saveTheme
import net.cybercoretech.rewind.theme.takenThemeIds
import net.cybercoretech.rewind.theme.undoDeleteTheme
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.customEntries
import net.cybercoretech.rewind.theme.deleteThemeAt
import net.cybercoretech.rewind.theme.newCustomThemeId
import net.cybercoretech.rewind.theme.renameTheme
import net.cybercoretech.rewind.apps.icons.IconPack
import net.cybercoretech.rewind.model.IconChoice
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.cybercoretech.rewind.theme.ui.ComfortProvider
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.packBackdrop
import net.cybercoretech.rewind.theme.ui.rememberReducedMotion

/** What the home screen asks of the app: the view model's operations and the activity's wallpaper launch. */
class HomeActions(
    val apply: ((RewindConfig) -> RewindConfig) -> Unit,
    val launch: (AppKey, Rect?) -> Unit,
    val appInfo: (AppKey) -> Unit,
    val dismissNotice: () -> Unit,
    val openPreview: (String) -> Unit,
    /** Dismisses the notification behind a swiped-away preview (by its key). */
    val dismissPreview: (String) -> Unit = {},
    /** Opens the system wallpaper chooser; false when nothing could handle it. */
    val openWallpaperChooser: () -> Boolean,
    /** The installed icon packs; blocking, so the screen calls it off the main thread. */
    val installedIconPacks: () -> List<IconPack> = { emptyList() },
    /** Every icon name of an icon pack (Change icon); blocking, called off the main thread. */
    val iconPackIcons: (String) -> List<String> = { emptyList() },
    /** The icon a pack gives an app, by name, or null (Change icon's Suggested); blocking, called off the main thread. */
    val iconPackMatch: (String, AppKey) -> String? = { _, _ -> null },
    /** The packs the theme picker lists (Plain first); blocking, called off the main thread. */
    val themePacks: () -> List<ThemePack> = { listOf(BuiltInPacks.PLAIN) },
    /** A fresh id for one of the owner's themes, not in the given set. */
    val newThemeId: (taken: Set<String>) -> String = { taken -> newCustomThemeId(taken) { kotlin.random.Random.nextInt() } },
    /** Opens the system Save screen and writes a backup there; the callback gets true (saved), false (failed) or null (cancelled). */
    val exportBackup: ((Boolean?) -> Unit) -> Unit = {},
    /** Opens the system Open screen; the callback gets the read file, or nothing if cancelled. */
    val pickBackup: ((BackupRead) -> Unit) -> Unit = {},
    /** Counts what a picked backup holds (apps not installed here). */
    val summarizeBackup: suspend (RewindConfig, String?) -> BackupSummary = { c, created -> c.backupSummary(created) { true } },
    /** Replaces the setup with a backup's; false if the current setup couldn't be kept (nothing changed). */
    val importBackup: suspend (RewindConfig) -> Boolean = { false },
    /** Puts back the setup from before the last import; false if none is kept. */
    val undoImport: suspend () -> Boolean = { false },
    /** Whether a setup from before an import is kept. */
    val canUndoImport: StateFlow<Boolean> = MutableStateFlow(false),
    /** Opens the system notification shade; returns false when the platform rejects the request. */
    val openShade: () -> Boolean = { false },
    /** The installed widgets the picker lists; blocking, called off the main thread. */
    val widgetProviders: () -> List<ProviderEntry> = { emptyList() },
    /** A widget's preview at a size in px, or null; blocking, called off the main thread. */
    val widgetPreview: (ProviderEntry, Int) -> ImageBitmap? = { _, _ -> null },
    /** Starts binding a widget for a page, or for an item being set up again; the page size sets its size. */
    val addWidget: (ProviderEntry, WidgetTarget, PageSizeDp) -> Unit = { _, _, _ -> },
    /** True while a widget bind is in flight (reads Compose state): the picker's rows are disabled. */
    val widgetBusy: () -> Boolean = { false },
    /** Messages from the widget bind, shown in the snackbar. */
    val widgetMessages: Flow<String> = emptyFlow(),
    /** Keeps widget ids from cleanup while an Undo could bring them back; returns the release. */
    val holdWidgetIds: (Set<Int>) -> (() -> Unit) = { {} },
    /** Starts an outside app for an intent (About's links: the browser, the mail app); false when nothing can. */
    val openExternal: (android.content.Intent) -> Boolean = { false },
    /** The installed version name, shown in About. */
    val appVersion: String = "",
)

/**
 * The whole home screen: the pages over the wallpaper, and on top of them, one at a time, the app drawer
 * (swipe up; swipe down focuses its search), the page edit sheet (long press on empty space), the settings
 * screen and the drawer's app menu. All state that is not the layout lives here. [homePressed] scrolls to the
 * home page and closes every overlay; [closeFolderSignal] closes an open grid folder. While [access] is given and
 * the config is not [RewindConfig.onboarded], onboarding covers everything: Home does not close it and the
 * drawer and sheet cannot open.
 */
@Composable
fun HomeScreen(
    ui: HomeUiState,
    previews: Map<String, NotificationPreview>,
    icons: IconLoader,
    actions: HomeActions,
    modifier: Modifier = Modifier,
    homePressed: Flow<Unit> = emptyFlow(),
    closeFolderSignal: Int = 0,
    access: PlatformAccess? = null,
) {
    val config = ui.config
    // Comfort's hold time, wobble and touch size reach every gesture and control inside.
    RewindTheme(ui.pack, config.plainFont, rememberReducedMotion(config.reducedMotion)) { ComfortProvider(config.comfort) {
        // The body font is the default for every Text; display-font spots set theirs explicitly.
        ProvideTextStyle(LocalTextStyle.current.merge(TextStyle(fontFamily = RewindTheme.current.body))) {
            // Every icon and List row reads its badge from here; no previews (no notification access) means no badges.
            val badges = remember(config.badges, previews) {
                BadgeEnv(config.badges) { key -> previews[NotificationPreviews.key(key.packageName, key.userSerial)]?.badgeCount ?: 0 }
            }
            CompositionLocalProvider(LocalBadges provides badges, LocalFolderLook provides config.folders) {
                HomeContent(ui, previews, icons, actions, modifier, homePressed, closeFolderSignal, access)
            }
        }
    } }
}

@Composable
private fun HomeContent(
    ui: HomeUiState,
    previews: Map<String, NotificationPreview>,
    icons: IconLoader,
    actions: HomeActions,
    modifier: Modifier,
    homePressed: Flow<Unit>,
    closeFolderSignal: Int,
    access: PlatformAccess?,
) {
    val config = ui.config
    val onboarding = access != null && !config.onboarded
    val pager = rememberPageHostState(config)
    val realPage = pager.realPage(config.pages.size)
    val realSettledPage = pager.realSettledPage(config.pages.size)
    val latestConfig by rememberUpdatedState(config)
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var drawerOpen by remember { mutableStateOf(false) }
    var drawerSearch by remember { mutableStateOf(false) }
    var drawerMenuKey by remember { mutableStateOf<AppKey?>(null) }
    var sheetPageId by remember { mutableStateOf<String?>(null) }
    var pickerPageId by remember { mutableStateOf<String?>(null) }
    var widgetPickerPageId by remember { mutableStateOf<String?>(null) }
    // The size one page is drawn at: new widgets get their size in cells from it.
    var pageSizeDp by remember { mutableStateOf(PageSizeDp(0f, 0f)) }
    val density = LocalDensity.current
    var folderAddPageId by remember { mutableStateOf<String?>(null) }
    // Settings, while open: where it opened (the list, or a section the page menu went straight to).
    var settingsRoute by remember { mutableStateOf<SettingsRoute?>(null) }
    var aboutOpen by remember { mutableStateOf(false) }
    var themeOpen by remember { mutableStateOf(false) }
    // The theme being edited (only while the picker is open): a stored theme, or a copy not saved yet.
    var editing by remember { mutableStateOf<ThemeEdit?>(null) }
    var iconsOpen by remember { mutableStateOf(false) }
    var badgesOpen by remember { mutableStateOf(false) }
    var foldersOpen by remember { mutableStateOf(false) }
    // The setting search opened Folders or Badges at, if any.
    var foldersHighlight by remember { mutableStateOf<String?>(null) }
    var badgesHighlight by remember { mutableStateOf<String?>(null) }
    var hiddenAppsOpen by remember { mutableStateOf(false) }
    var hiddenAppsLaunchOpen by remember { mutableStateOf(false) }
    var backupOpen by remember { mutableStateOf(false) }
    var backupPicked by remember { mutableStateOf<BackupRead?>(null) }
    var backupSummary by remember { mutableStateOf<BackupSummary?>(null) }
    var backupMessage by remember { mutableStateOf<String?>(null) }
    // Long-press a folder → Folder options: (page id, folder id) while its sheet is open.
    var folderOptions by remember { mutableStateOf<Pair<String, String>?>(null) }
    // Long-press an app → Change icon: the app whose picker is open.
    var changeIconFor by remember { mutableStateOf<AppKey?>(null) }
    var folderIconFor by remember { mutableStateOf<Pair<String, String>?>(null) }
    // Long-pressed favourite (page id to app): its Remove / App info menu.
    var favMenu by remember { mutableStateOf<Pair<String, AppKey>?>(null) }
    var dockMenu by remember { mutableStateOf<AppKey?>(null) }
    // Bumped on every open so a reopen during the exit animation gets a fresh drawer (empty query, own focus).
    var drawerGeneration by remember { mutableIntStateOf(0) }
    // Follows the drawer's enter/exit animation: the pages hide only once the drawer is fully open.
    val drawerShown = remember { MutableTransitionState(false) }
    drawerShown.targetState = drawerOpen
    // Pages that show an overlay of their own (folder, item menu, picker, pinned list): the swipes pause meanwhile.
    var overlayPages by remember { mutableStateOf(emptySet<String>()) }
    fun pageOverlay(id: String, open: Boolean) { overlayPages = if (open) overlayPages + id else overlayPages - id }

    // Anything on top of the pages: they neither page sideways nor open the drawer meanwhile.
    val overlayOpen = overlayPages.isNotEmpty() || pickerPageId != null || widgetPickerPageId != null || folderAddPageId != null || drawerOpen || onboarding ||
        sheetPageId != null || drawerMenuKey != null || favMenu != null || dockMenu != null || settingsRoute != null || themeOpen || iconsOpen || badgesOpen ||
        folderOptions != null || changeIconFor != null || folderIconFor != null || hiddenAppsOpen || hiddenAppsLaunchOpen ||
        aboutOpen
    // The bare home screen swallows Back (a launcher has nowhere to go back to); overlays register their own handlers.
    BackHandler(enabled = !overlayOpen) { }

    // A picker belongs to one page: once the pager has settled elsewhere it is stale.
    LaunchedEffect(realSettledPage) {
        val id = pickerPageId
        if (id != null && latestConfig.pages.indexOfFirst { it.id == id } != realSettledPage) pickerPageId = null
        val folderId = folderAddPageId
        if (folderId != null && latestConfig.pages.indexOfFirst { it.id == folderId } != realSettledPage) folderAddPageId = null
        val widgetId = widgetPickerPageId
        if (widgetId != null && latestConfig.pages.indexOfFirst { it.id == widgetId } != realSettledPage) widgetPickerPageId = null
    }

    // A page that went away (or is no longer a grid) takes its sheet and picker with it.
    LaunchedEffect(config) {
        if (pickerPageId?.let { id -> config.pages.firstOrNull { it.id == id }?.content !is GridContent } == true) pickerPageId = null
        if (folderAddPageId?.let { id -> config.pages.firstOrNull { it.id == id }?.content !is GridContent } == true) folderAddPageId = null
        if (sheetPageId?.let { id -> config.pages.none { it.id == id } } == true) sheetPageId = null
        if (widgetPickerPageId?.let { id -> config.pages.none { it.id == id } } == true) widgetPickerPageId = null
    }

    LaunchedEffect(Unit) {
        homePressed.collect {
            drawerOpen = false
            drawerMenuKey = null
            sheetPageId = null
            pickerPageId = null
            widgetPickerPageId = null
            folderAddPageId = null
            settingsRoute = null
            themeOpen = false
            editing = null
            iconsOpen = false
            badgesOpen = false
            backupOpen = false
            backupPicked = null
            backupSummary = null
            backupMessage = null
            pager.animateToHome(latestConfig)
        }
    }
    // Read off the main thread each time Settings or the chooser opens, so a pack installed meanwhile shows up.
    val iconPacksWanted = settingsRoute != null || iconsOpen || changeIconFor != null || folderIconFor != null
    val installedIconPacks by produceState<List<IconPack>?>(null, iconPacksWanted) {
        if (iconPacksWanted) value = withContext(Dispatchers.IO) { runCatching { actions.installedIconPacks() }.getOrDefault(emptyList()) }
    }
    // Built-in packs don't change while the launcher runs: read once at start, so the picker opens complete.
    val themePacks by produceState(listOf(BuiltInPacks.PLAIN)) {
        value = withContext(Dispatchers.IO) { runCatching { actions.themePacks() }.getOrDefault(listOf(BuiltInPacks.PLAIN)) }
    }
    fun say(text: String) { scope.launch { snackbar.showSnackbar(text) } }
    val pageFull = stringResource(R.string.page_full)
    val favouritesFull = stringResource(R.string.favourites_full)
    val dockFull = pluralStringResource(R.plurals.dock_full, DOCK_SIZE, DOCK_SIZE)
    val wallpaperFailed = stringResource(R.string.wallpaper_failed)
    val pageRemoved = stringResource(R.string.page_removed)
    val pageChanged = stringResource(R.string.page_changed)
    val undoLabel = stringResource(R.string.undo)
    val themeDeleted = stringResource(R.string.theme_deleted)
    val copyNameFormat = stringResource(R.string.theme_copy_name)
    fun copyName(name: String) = copyNameFormat.format(name)
    // Layout lock backstop: an edit from a sheet that was already open when the lock went on is dropped here.
    val lockedNow by rememberUpdatedState(config.layoutLocked)
    fun edit(op: (RewindConfig) -> RewindConfig) { if (!lockedNow) actions.apply(op) }
    LaunchedEffect(actions.widgetMessages) { actions.widgetMessages.collect { say(it) } }
    val widgetProviders by produceState<List<ProviderEntry>?>(null, widgetPickerPageId != null) {
        value = null
        if (widgetPickerPageId != null) value = withContext(Dispatchers.IO) { runCatching { actions.widgetProviders() }.getOrDefault(emptyList()) }
    }
    val noRoom = stringResource(R.string.widget_no_room)
    val widgetGone = stringResource(net.cybercoretech.rewind.pages.R.string.widget_unavailable)
    /** A picked widget: refused at once (no system prompts) when the page has no room for it. */
    fun pickWidget(pageId: String, entry: ProviderEntry) {
        widgetPickerPageId = null
        if (lockedNow) return
        val target = WidgetTarget(pageId, null)
        val probe = WidgetRef(WIDGET_UNBOUND, entry.provider.flattenToString(), entry.userSerial)
        if (latestConfig.placeWidget(probe, entry, target, pageSizeDp) == null) return say(noRoom)
        actions.addWidget(entry, target, pageSizeDp)
    }
    /** One of Rewind's own widgets: placed at once (nothing to bind), shrunk to fit, or refused when there is no room. */
    fun pickBuiltin(pageId: String, kind: RetroWidget) {
        widgetPickerPageId = null
        if (lockedNow) return
        if (latestConfig.addBuiltinWidget(pageId, kind) == null) return say(noRoom)
        actions.apply { it.addBuiltinWidget(pageId, kind) ?: it }
    }
    fun onWidgetEvent(e: WidgetEvent) {
        when (e) {
            // Setting a restored widget up again binds a new id for the same provider, if it is still installed.
            is WidgetEvent.SetUp -> {
                val ref = latestConfig.widgetRef(e.pageId, e.itemId) ?: return
                val wanted = ComponentName.unflattenFromString(ref.provider)
                scope.launch {
                    val all = withContext(Dispatchers.IO) { runCatching { actions.widgetProviders() }.getOrDefault(emptyList()) }
                    val entry = all.firstOrNull { it.provider == wanted && it.userSerial == ref.userSerial }
                    if (entry == null) say(widgetGone) else actions.addWidget(entry, WidgetTarget(e.pageId, e.itemId), pageSizeDp)
                }
            }
            is WidgetEvent.Remove -> edit { it.removeWidget(e.pageId, e.itemId) }
            is WidgetEvent.ResizeGrid -> edit { it.resizeGridWidget(e.pageId, e.itemId, e.w, e.h) }
            is WidgetEvent.ResizeStrip -> edit { it.resizeStripWidget(e.pageId, e.itemId, e.height) }
            is WidgetEvent.Move -> edit { it.moveStripWidget(e.pageId, e.itemId, e.delta) }
        }
    }
    val alreadyFavourite = stringResource(R.string.drop_already_favourite)
    val movedMessage = stringResource(R.string.drop_moved)
    /** A move across pages or out of a folder: one change, with an Undo that restores the layout before it. */
    fun moveWithUndo(source: DragSource, target: DropTarget) {
        if (lockedNow) return
        // The latest config, not this composition's: the drag hands back a callback that may be from an earlier
        // composition, and an old snapshot would refuse the move or make Undo take back later changes.
        val before = latestConfig
        if (before.dropItem(source, target) == null) return
        actions.apply { it.dropItem(source, target) ?: it }
        // Only the latest move offers Undo: an older one's snapshot would take later moves back with it.
        snackbar.currentSnackbarData?.dismiss()
        scope.launch {
            val result = snackbar.showSnackbar(movedMessage, actionLabel = undoLabel, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) actions.apply { before }
        }
    }
    fun refusalMessage(reason: DropRefusal) {
        if (reason == DropRefusal.NOT_HERE) return
        // Said at once, not queued behind an earlier move's Undo.
        snackbar.currentSnackbarData?.dismiss()
        say(if (reason == DropRefusal.FULL) favouritesFull else alreadyFavourite)
    }
    fun onDrop(source: DragSource, hover: Hover?) {
        when (hover) {
            is Hover.Accept -> {
                val t = hover.target
                // A tile moved within its own page keeps the plain edits (and no snackbar), as before.
                if (source is DragSource.Grid && t.pageId == source.pageId) when (t) {
                    is DropTarget.GridCell -> edit { it.moveItem(t.pageId, source.itemId, t.cell) }
                    is DropTarget.GridMerge -> edit { it.makeFolder(t.pageId, source.itemId, t.targetItemId) }
                    is DropTarget.ListFavourite -> moveWithUndo(source, t)
                } else moveWithUndo(source, t)
            }
            is Hover.Refuse -> refusalMessage(hover.reason)
            null -> Unit
        }
    }
    fun moveToPage(source: DragSource, pageId: String) {
        val config = latestConfig
        val target = config.firstFreeTarget(pageId, source)
        if (target != null) return moveWithUndo(source, target)
        val key = (config.dragged(source) as? AppItem)?.key
        when (config.pages.firstOrNull { it.id == pageId }?.content) {
            is ListContent -> when (key?.let { config.favouriteRefusal(pageId, it) }) {
                FavouriteRefusal.FULL -> say(favouritesFull)
                FavouriteRefusal.DUPLICATE -> say(alreadyFavourite)
                null -> Unit
            }
            is GridContent -> say(pageFull)
            else -> Unit
        }
    }
    val otherPagesOf: (String) -> List<Pair<String, Int>> = { id ->
        config.pages.mapIndexedNotNull { i, p -> if (p.id != id && p.content !is ModulesContent) p.id to i + 1 else null }
    }
    val unlockedMessage = stringResource(R.string.layout_unlocked)
    fun unlock() {
        actions.apply { it.copy(layoutLocked = false) }
        say(unlockedMessage)
    }

    fun openDrawer(search: Boolean) {
        drawerSearch = search
        drawerGeneration++
        drawerOpen = true
    }

    fun performSwipe(action: GestureAction) {
        when (action) {
            GestureAction.DRAWER -> openDrawer(search = false)
            GestureAction.SEARCH -> openDrawer(search = true)
            GestureAction.NOTIFICATIONS -> actions.openShade()
            GestureAction.NOTHING -> Unit
        }
    }

    val tapContext = LocalContext.current
    val retroTap = remember(tapContext) { { kind: RetroWidget -> openForRetroWidget(tapContext, kind) } }
    // The Cassette player and Pager: notification access (re-read on resume), names, and which apps may be shown
    // (not hidden, not in Private Space: the owner's call for the Pager).
    val notificationAccess by rememberOnResume { access?.isListenerEnabled?.invoke() ?: false }
    val retroHost = remember(ui.apps, ui.hidden, notificationAccess, access, tapContext) {
        val labels = ui.apps.values.groupBy { it.key.packageName to it.key.userSerial }
            .mapValues { (_, list) -> list.minOf { it.label } }
        val hidden = ui.hidden.map { it.key.packageName to it.key.userSerial }.toSet()
        val privateSerials = (ui.apps.values + ui.hidden).filter { it.profile == ProfileKind.PRIVATE }.map { it.key.userSerial }.toSet()
        RetroHost(
            notificationAccess = notificationAccess,
            label = { pkg, serial ->
                labels[pkg to serial]
                    ?: runCatching { tapContext.packageManager.run { getApplicationLabel(getApplicationInfo(pkg, 0)).toString() } }.getOrNull()
                    ?: pkg
            },
            shown = { pkg, serial -> (pkg to serial) !in hidden && serial !in privateSerials },
            openNotification = { NotificationPreviews.open(it) },
            openAccessSettings = { access?.openListenerSettings?.invoke() },
        )
    }
    CompositionLocalProvider(
        LocalHomeScale provides HomeScale(config.iconScale.factor, config.labelScale.factor),
        LocalRetroWidgetTap provides retroTap,
        LocalRetroHost provides retroHost,
    ) {
    Box(modifier.fillMaxSize().testTag("home-root").packBackdrop(RewindTheme.current)) {
        PageHost(
            state = ui,
            pagerState = pager,
            icons = icons,
            onLaunch = actions.launch,
            onDismissNotice = actions.dismissNotice,
            onSwipeUp = { performSwipe(config.swipeUp) },
            onSwipeDown = { performSwipe(config.swipeDown) },
            swipeEnabled = !overlayOpen,
            pagingEnabled = !overlayOpen,
            onMoveDock = { from, to -> edit { it.moveInDock(from, to) } },
            onDockOptions = { dockMenu = it },
            onDrop = ::onDrop,
            // The see-through drawer shows the wallpaper, not the pages: hidden (and silent to TalkBack) while it
            // is fully open, kept composed so pager and widget state survive, shown again as it starts to close.
            // The theme editor's preview is see-through for the same reason.
            modifier = if ((drawerShown.currentState && drawerShown.targetState) || editing != null) {
                Modifier.alpha(0f).clearAndSetSemantics { }
            } else Modifier,
        ) { page ->
            Box(Modifier.fillMaxSize().onSizeChanged { px ->
                with(density) { pageSizeDp = PageSizeDp(px.width.toDp().value, px.height.toDp().value) }
            }) {
            when (val content = page.content) {
                is ListContent -> ListPage(
                    content = content,
                    apps = ui.apps,
                    visible = ui.visible,
                    previews = previews,
                    onLaunch = actions.launch,
                    onSwipeAction = { key, dir ->
                        when (dir) {
                            SwipeDir.RIGHT -> actions.appInfo(key)
                            SwipeDir.LEFT -> Unit // no action until the swipe actions are configurable
                        }
                    },
                    onOpenPreview = actions.openPreview,
                    swipeDirs = setOf(SwipeDir.RIGHT), // LEFT has no action, so it stays with the pager
                    leftHanded = config.scrollerSide == Side.LEFT,
                    onLongPressEmpty = { sheetPageId = page.id },
                    onRowOptions = { favMenu = page.id to it },
                    onMoveFavourite = { from, to -> edit { it.moveFavourite(page.id, from, to) } },
                    onDismissPreview = actions.dismissPreview,
                    onOverlayChange = { pageOverlay(page.id, it) },
                    active = page.id == config.pages.getOrNull(realPage)?.id,
                    icons = icons,
                    showIcons = config.listIcons,
                    pageId = page.id,
                    refusal = { k ->
                        when (config.favouriteRefusal(page.id, k)) {
                            FavouriteRefusal.FULL -> DropRefusal.FULL
                            FavouriteRefusal.DUPLICATE -> DropRefusal.DUPLICATE
                            null -> null
                        }
                    },
                    draggedKey = { (config.dragged(it) as? AppItem)?.key },
                    widgets = page.widgets,
                    gridRows = config.gridRows,
                    locked = config.layoutLocked,
                    onUnlock = ::unlock,
                    onWidgetEvent = ::onWidgetEvent,
                )
                is GridContent -> GridPage(
                    content = content,
                    apps = ui.apps,
                    editing = false,
                    onLaunch = actions.launch,
                    onOpenFolder = {},
                    onEditEvent = { event ->
                        when (event) {
                            is GridEditEvent.AppInfo -> actions.appInfo(event.key)
                            is GridEditEvent.OpenFolderOptions -> folderOptions = page.id to event.folderId
                            is GridEditEvent.ChangeIcon -> changeIconFor = event.key
                            is GridEditEvent.ChangeFolderIcon -> folderIconFor = page.id to event.folderId
                            GridEditEvent.LongPressEmpty -> sheetPageId = page.id
                            is GridEditEvent.MoveToPage -> moveToPage(event.source, event.pageId)
                            else -> event.toOp(page.id)?.let(::edit)
                        }
                    },
                    showLabels = config.showGridLabels,
                    customIcons = config.iconOverrides.mapTo(HashSet()) { it.app },
                    locked = config.layoutLocked,
                    onUnlock = ::unlock,
                    icons = icons,
                    active = realSettledPage == config.pages.indexOfFirst { it.id == page.id },
                    closeFolderSignal = closeFolderSignal,
                    pickerApps = ui.visible,
                    pickerOpen = pickerPageId == page.id,
                    onPickerOpenChange = { open -> pickerPageId = if (open) page.id else null },
                    folderAddOpen = folderAddPageId == page.id,
                    onFolderAddOpenChange = { open -> folderAddPageId = if (open) page.id else null },
                    onOverlayChange = { pageOverlay(page.id, it) },
                    snackbarHost = remember(page.id) { SnackbarHostState() },
                    pageId = page.id,
                    draggedItem = { config.dragged(it) },
                    otherPages = otherPagesOf(page.id),
                    onWidgetEvent = ::onWidgetEvent,
                )
                ModulesContent -> ModulesPage(
                    modules = config.modules,
                    visible = ui.visible,
                    icons = icons,
                    onLaunch = actions.launch,
                    onEdit = { e -> edit { it.applyModules(e) } },
                    onChangeIcon = { changeIconFor = it },
                    onLongPressEmpty = { sheetPageId = page.id },
                    onOverlayChange = { pageOverlay(page.id, it) },
                    selected = config.modulesPageSelected,
                    onSelect = { id -> actions.apply { it.copy(modulesPageSelected = id) } },
                    showLabels = config.showGridLabels,
                    locked = config.layoutLocked,
                    onUnlock = ::unlock,
                    pageId = page.id,
                    widgets = page.widgets,
                    gridRows = config.gridRows,
                    active = page.id == config.pages.getOrNull(realPage)?.id,
                    onWidgetEvent = ::onWidgetEvent,
                )
            }
            }
        }

        AnimatedVisibility(
            visibleState = drawerShown,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 },
        ) {
            // The drawer covers the pages; its own taps are settled here so nothing underneath reacts.
            key(drawerGeneration) {
                Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
                    AppDrawer(
                        visible = ui.visible,
                        style = config.drawerStyle,
                        onLaunch = actions.launch,
                        onLongPress = { drawerMenuKey = it },
                        onClose = { drawerOpen = false },
                        icons = icons,
                        scrollerSide = config.scrollerSide,
                        focusSearch = drawerSearch,
                        modules = config.modules,
                        onModulesEdit = { edit -> actions.apply { it.applyModules(edit) } },
                        gridColumns = config.drawerColumns,
                        hiddenRow = if (config.showHiddenRow && ui.hidden.isNotEmpty()) {
                            {
                                drawerOpen = false
                                hiddenAppsLaunchOpen = true
                            }
                        } else null,
                    )
                }
            }
        }

        drawerMenuKey?.let { key ->
            val current = config.pages.getOrNull(realPage)
            val currentGrid = current?.takeIf { it.content is GridContent }
            // Favourites go to the page you are on if it is a list, else the home list, else the first list.
            val favouritePage = listOfNotNull(current, config.pages.firstOrNull { it.id == config.homePageId })
                .plus(config.pages).firstOrNull { it.content is ListContent }
            val closeAll = { drawerMenuKey = null; drawerOpen = false }
            val actionsList = buildList {
                if (favouritePage != null) add(MenuAction(stringResource(R.string.menu_add_favourite), "drawer-menu-favourite") {
                    val list = favouritePage.content as ListContent
                    if (key !in list.favourites && list.favourites.size >= config.favouritesLimit) say(favouritesFull)
                    else actions.apply { it.addFavourite(favouritePage.id, key) }
                    closeAll()
                })
                if (key !in config.dock) add(MenuAction(stringResource(R.string.menu_add_dock), "drawer-menu-dock") {
                    // The key is not in the dock here, so an unchanged config means it is full.
                    if (config.dockFull) say(dockFull) else actions.apply { it.addToDock(key) }
                    closeAll()
                })
                if (currentGrid != null) add(MenuAction(stringResource(R.string.menu_add_page), "drawer-menu-page") {
                    val cell = firstFreeCell(currentGrid.content as GridContent)
                    if (cell == null) say(pageFull) else actions.apply { it.placeApp(currentGrid.id, key, cell) }
                    closeAll()
                })
                add(MenuAction(stringResource(R.string.menu_change_icon), "drawer-menu-icon") {
                    changeIconFor = key
                    drawerMenuKey = null
                })
                if (config.iconOverrideFor(key) != null) add(MenuAction(stringResource(R.string.menu_reset_icon), "drawer-menu-reset-icon") {
                    actions.apply { it.resetIcon(key) }
                    drawerMenuKey = null
                })
                add(MenuAction(stringResource(R.string.menu_app_info), "drawer-menu-info") {
                    actions.appInfo(key)
                    closeAll()
                })
            }
            ItemMenu(
                title = ui.apps[key]?.label ?: "",
                actions = actionsList,
                onDismiss = { drawerMenuKey = null },
            )
        }

        favMenu?.let { (pageId, key) ->
            ItemMenu(
                title = ui.apps[key]?.label ?: "",
                actions = if (config.layoutLocked) listOf(
                    MenuAction(stringResource(R.string.menu_app_info), "fav-menu-info") {
                        actions.appInfo(key)
                        favMenu = null
                    },
                    MenuAction(stringResource(R.string.menu_unlock), "fav-menu-unlock") { favMenu = null; unlock() },
                ) else listOfNotNull(
                    MenuAction(stringResource(R.string.menu_remove_favourite), "fav-menu-remove") {
                        actions.apply { it.removeFavourite(pageId, key) }
                        favMenu = null
                    },
                    MenuAction(stringResource(R.string.menu_change_icon), "fav-menu-icon") {
                        changeIconFor = key
                        favMenu = null
                    },
                    if (config.iconOverrideFor(key) != null) MenuAction(stringResource(R.string.menu_reset_icon), "fav-menu-reset-icon") {
                        actions.apply { it.resetIcon(key) }
                        favMenu = null
                    } else null,
                    MenuAction(stringResource(R.string.menu_app_info), "fav-menu-info") {
                        actions.appInfo(key)
                        favMenu = null
                    },
                ),
                onDismiss = { favMenu = null },
            )
        }

        dockMenu?.let { key ->
            ItemMenu(
                title = ui.apps[key]?.label ?: "",
                actions = if (config.layoutLocked) listOf(
                    MenuAction(stringResource(R.string.menu_app_info), "dock-menu-info") {
                        actions.appInfo(key)
                        dockMenu = null
                    },
                    MenuAction(stringResource(R.string.menu_unlock), "dock-menu-unlock") { dockMenu = null; unlock() },
                ) else listOfNotNull(
                    MenuAction(stringResource(R.string.menu_remove_dock), "dock-menu-remove") {
                        actions.apply { it.removeFromDock(key) }
                        dockMenu = null
                    },
                    MenuAction(stringResource(R.string.menu_change_icon), "dock-menu-icon") {
                        changeIconFor = key
                        dockMenu = null
                    },
                    if (config.iconOverrideFor(key) != null) MenuAction(stringResource(R.string.menu_reset_icon), "dock-menu-reset-icon") {
                        actions.apply { it.resetIcon(key) }
                        dockMenu = null
                    } else null,
                    MenuAction(stringResource(R.string.menu_app_info), "dock-menu-info") {
                        actions.appInfo(key)
                        dockMenu = null
                    },
                ),
                onDismiss = { dockMenu = null },
            )
        }

        // Called just before a page is removed or converted (page menu or Settings → Pages): offers Undo.
        val offerPageUndo: (PageChange) -> Unit = { change ->
            // The latest config (a change made since this composition must not be undone with it), and only the
            // latest change offers Undo: an older snapshot would bring back pages removed since, or remove them again.
            val before = latestConfig
            snackbar.currentSnackbarData?.dismiss()
            // Its widgets stay bound while Undo is on offer, so Undo brings them back working.
            val release = actions.holdWidgetIds(before.allWidgetIds())
            scope.launch {
                try {
                    val result = snackbar.showSnackbar(
                        if (change == PageChange.REMOVED) pageRemoved else pageChanged,
                        actionLabel = undoLabel, duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) actions.apply { before }
                } finally {
                    release()
                }
            }
        }

        sheetPageId?.let { id ->
            PageEditSheet(
                config = config,
                pageId = id,
                onApply = actions.apply,
                onUndoable = offerPageUndo,
                onAddApp = { pickerPageId = id },
                onAddFolder = { folderAddPageId = id },
                onWallpaper = { if (!actions.openWallpaperChooser()) say(wallpaperFailed) },
                onSettings = { settingsRoute = SettingsRoute.Home },
                // Theme opens over Settings → Look & feel, so Back from the picker lands there.
                onTheme = {
                    settingsRoute = SettingsRoute.Section(SettingsSection.LOOK)
                    themeOpen = true
                },
                onOpenDrawer = { openDrawer(search = false) },
                onUnlocked = { say(unlockedMessage) },
                onDismiss = { sheetPageId = null },
                onAddWidget = { widgetPickerPageId = id },
                onAbout = { aboutOpen = true },
            )
        }

        widgetPickerPageId?.let { id ->
            val grid = config.pages.firstOrNull { it.id == id }?.content as? GridContent
            WidgetPickerSheet(
                providers = widgetProviders.orEmpty(),
                cellDp = pageSizeDp.cellDp(grid?.columns ?: config.gridColumns, grid?.rows ?: config.gridRows),
                preview = actions.widgetPreview,
                busy = actions.widgetBusy() || widgetProviders == null,
                onPick = { pickWidget(id, it) },
                onClose = { widgetPickerPageId = null },
                onPickBuiltin = { pickBuiltin(id, it) },
            )
        }

        settingsRoute?.let { route ->
            SettingsHost(
                config = config,
                onApply = actions.apply,
                onClose = { settingsRoute = null },
                access = SettingsAccess(
                    openTheme = { themeOpen = true },
                    openIcons = { iconsOpen = true },
                    openFolders = { foldersHighlight = it; foldersOpen = true },
                    openBadges = { badgesHighlight = it; badgesOpen = true },
                    openBackup = { backupOpen = true },
                    openAbout = { aboutOpen = true },
                    openHiddenApps = { hiddenAppsOpen = true },
                    openWallpaper = { if (!actions.openWallpaperChooser()) say(wallpaperFailed) },
                    isListenerEnabled = access?.isListenerEnabled,
                    onOpenListenerSettings = access?.openListenerSettings,
                    isHomeRoleHeld = access?.isHomeRoleHeld ?: { true },
                    // Android stops showing the prompt after repeated refusals: then the system's Default apps is the way.
                    requestHomeRole = { access?.let { a -> a.requestHomeRole { if (!a.isHomeRoleHeld()) a.openDefaultApps() } } },
                    openDefaultApps = { access?.openDefaultApps?.invoke() },
                    installedIconPacks = installedIconPacks,
                    icons = icons,
                    version = actions.appVersion,
                    offerPageUndo = offerPageUndo,
                ),
                initial = route,
                // Under the theme editor Settings is hidden too: the editor's preview shows the wallpaper through.
                modifier = if (editing != null) Modifier.alpha(0f).clearAndSetSemantics { } else Modifier,
            )
        }

        if (aboutOpen) AboutScreen(
            version = actions.appVersion,
            open = actions.openExternal,
            onClose = { aboutOpen = false },
        )

        if (themeOpen) ThemePicker(
            packs = themePacks,
            selectedId = config.packId,
            onPick = { id -> actions.apply { it.copy(packId = id) } },
            onClose = { themeOpen = false },
            // Under the editor the picker is hidden (kept composed, so its scroll survives): the preview shows the wallpaper.
            modifier = if (editing != null) Modifier.alpha(0f).clearAndSetSemantics { } else Modifier,
            custom = config.customEntries(),
            canDuplicate = config.customPacks.size < CUSTOM_THEME_LIMIT,
            onDuplicate = { pack ->
                // Held only in the editor until its first Save: backing out leaves nothing behind.
                val copy = pack.copy(id = actions.newThemeId(config.takenThemeIds()), name = copyName(pack.name).take(THEME_NAME_MAX))
                editing = ThemeEdit(copy, isNew = true, basedOn = pack.id)
            },
            onEdit = { id ->
                config.customEntries().firstNotNullOfOrNull { e ->
                    when (e) {
                        is CustomEntry.Usable -> e.custom.takeIf { it.pack.id == id }
                        is CustomEntry.NeedsFixing -> e.custom.takeIf { it.pack.id == id }
                        is CustomEntry.Unreadable -> null
                    }
                }?.let { editing = ThemeEdit(it.pack, isNew = false, basedOn = it.basedOn) }
            },
            onRename = { id, name ->
                val renamed = config.renameTheme(id, name)
                if (renamed != null) actions.apply { it.renameTheme(id, name) ?: it }
                renamed != null
            },
            onDelete = { index ->
                val before = config
                val removed = before.customPacks.getOrNull(index) ?: return@ThemePicker
                val after = before.deleteThemeAt(index)
                actions.apply { it.deleteThemeAt(index) }
                snackbar.currentSnackbarData?.dismiss()
                scope.launch {
                    val result = snackbar.showSnackbar(themeDeleted, actionLabel = undoLabel, duration = SnackbarDuration.Long)
                    // Only the deleted theme comes back (and the theme in use, if the delete changed it and nothing
                    // has since): themes saved, renamed or picked meanwhile survive.
                    if (result == SnackbarResult.ActionPerformed) {
                        actions.apply { it.undoDeleteTheme(removed, index, before.packId, after.packId) }
                    }
                }
            },
        )

        editing?.let { edit ->
            ThemeEditor(
                initial = edit.pack, isNew = edit.isNew, plainFont = config.plainFont, reducedMotion = RewindTheme.current.reducedMotion,
                onSave = { draft ->
                    actions.apply { c ->
                        // A new copy still respects the limit when it is saved.
                        if (edit.isNew && c.customPacks.size >= CUSTOM_THEME_LIMIT) c else c.saveTheme(draft, basedOn = edit.basedOn)
                    }
                    editing = null
                },
                onClose = { editing = null },
            )
        }

        if (iconsOpen) IconChooser(
            installed = installedIconPacks.orEmpty(),
            choice = IconChoice.parse(config.iconChoice) ?: IconChoice.Rewind,
            onPick = { choice -> actions.apply { it.copy(iconChoice = choice.encode()) } },
            onClose = { iconsOpen = false },
            previewApps = previewApps(config, ui.apps.keys),
            icons = icons,
        )

        if (badgesOpen) BadgeSettingsScreen(
            settings = config.badges,
            onApply = { change -> actions.apply { it.copy(badges = change(it.badges)) } },
            onClose = { badgesOpen = false },
            icons = icons,
            isListenerEnabled = access?.isListenerEnabled,
            onOpenListenerSettings = access?.openListenerSettings,
            highlight = badgesHighlight,
        )

        changeIconFor?.let { key ->
            val app = ui.apps[key]
            // The app was uninstalled (or its profile locked) while its picker was open.
            LaunchedEffect(app == null) { if (app == null) changeIconFor = null }
            if (app != null) ChangeIconSheet(
                app = app,
                current = config.iconOverrideFor(key),
                packs = installedIconPacks.orEmpty(),
                iconNames = actions.iconPackIcons,
                suggested = { pack -> actions.iconPackMatch(pack, key) },
                icons = icons,
                onPick = { o -> actions.apply { it.setIconOverride(o) } },
                onReset = { actions.apply { it.resetIcon(key) } },
                onClose = { changeIconFor = null },
            )
        }

        folderIconFor?.let { (pageId, folderId) ->
            val folder = (config.pages.firstOrNull { it.id == pageId }?.content as? GridContent)
                ?.items?.firstOrNull { it.id == folderId } as? FolderItem
            // The folder may be gone (removed, or collapsed to one app) while the picker is open.
            LaunchedEffect(folder == null) { if (folder == null) folderIconFor = null }
            if (folder != null) FolderIconSheet(
                folder = folder,
                packs = installedIconPacks.orEmpty(),
                iconNames = actions.iconPackIcons,
                icons = icons,
                onPick = { icon -> actions.apply { it.setFolderIcon(pageId, folderId, icon) } },
                onReset = { actions.apply { it.setFolderIcon(pageId, folderId, null) } },
                onClose = { folderIconFor = null },
            )
        }

        folderOptions?.let { (pageId, folderId) ->
            val folder = (config.pages.firstOrNull { it.id == pageId }?.content as? GridContent)
                ?.items?.firstOrNull { it.id == folderId } as? FolderItem
            // The folder may be gone (removed, or collapsed to one app) while the sheet is open.
            LaunchedEffect(folder == null) { if (folder == null) folderOptions = null }
            if (folder != null) FolderOptionsSheet(
                folder = folder,
                apps = ui.visible,
                icons = icons,
                onChange = { opts -> actions.apply { it.setFolderOptions(pageId, folderId, opts) } },
                onClose = { folderOptions = null },
            )
        }
        if (hiddenAppsOpen) HiddenAppsSheet(
            apps = (ui.visible + ui.hidden).sortedBy { it.label.lowercase() },
            hidden = config.hiddenApps,
            showRow = config.showHiddenRow,
            icons = icons,
            onSave = { keys -> actions.apply { it.setHidden(keys) } },
            onShowRow = { show -> actions.apply { it.copy(showHiddenRow = show) } },
            onClose = { hiddenAppsOpen = false },
        )
        if (hiddenAppsLaunchOpen) HiddenAppsLaunchSheet(
            apps = ui.hidden,
            icons = icons,
            onLaunch = { key, bounds ->
                hiddenAppsLaunchOpen = false
                actions.launch(key, bounds)
            },
            onClose = { hiddenAppsLaunchOpen = false },
        )
        if (foldersOpen) FolderSettingsScreen(
            look = config.folders,
            onApply = { change -> actions.apply { it.copy(folders = change(it.folders)) } },
            onClose = { foldersOpen = false },
            apps = ui.visible,
            icons = icons,
            highlight = foldersHighlight,
        )

        if (backupOpen) {
            val canUndo by actions.canUndoImport.collectAsState()
            val savedText = stringResource(R.string.backup_saved)
            val saveFailedText = stringResource(R.string.backup_save_failed)
            val restoredText = stringResource(R.string.backup_restored)
            val keepFailedText = stringResource(R.string.backup_keep_failed)
            val undoneText = stringResource(R.string.backup_undone)
            BackupScreen(
                canUndo = canUndo,
                picked = backupPicked,
                summary = backupSummary,
                message = backupMessage,
                onExport = {
                    backupMessage = null
                    actions.exportBackup { saved ->
                        if (saved != null) backupMessage = if (saved) savedText else saveFailedText
                    }
                },
                onPick = {
                    backupMessage = null
                    actions.pickBackup { read ->
                        backupPicked = read
                        backupSummary = null
                        if (read is BackupRead.Ok) scope.launch {
                            val summary = actions.summarizeBackup(read.config, read.created)
                            if (backupPicked === read) backupSummary = summary
                        }
                    }
                },
                onConfirm = {
                    val read = backupPicked as? BackupRead.Ok
                    backupPicked = null
                    backupSummary = null
                    if (read != null) scope.launch {
                        val ok = actions.importBackup(read.config)
                        backupMessage = if (ok) restoredText else keepFailedText
                    }
                },
                onCancelPick = { backupPicked = null; backupSummary = null },
                onUndo = {
                    backupMessage = null
                    scope.launch { if (actions.undoImport()) backupMessage = undoneText }
                },
                onClose = { backupOpen = false; backupPicked = null; backupSummary = null; backupMessage = null },
            )
        }

        if (access != null && onboarding) OnboardingScreen(
            isHomeRoleHeld = access.isHomeRoleHeld,
            isListenerEnabled = access.isListenerEnabled,
            onRequestHomeRole = access.requestHomeRole,
            onOpenListenerSettings = access.openListenerSettings,
            onFinish = { actions.apply { it.copy(onboarded = true) } },
        )

        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp))
    }
    }
}

/** A theme open in the editor: [isNew] for a copy not saved yet, which keeps [basedOn] for its first Save. */
private data class ThemeEdit(val pack: ThemePack, val isNew: Boolean, val basedOn: String)

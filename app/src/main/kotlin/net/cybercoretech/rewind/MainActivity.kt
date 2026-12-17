package net.cybercoretech.rewind

import kotlinx.coroutines.flow.combine
import net.cybercoretech.rewind.widgets.host.pickableProviders
import net.cybercoretech.rewind.widgets.host.WidgetBindCoordinator
import net.cybercoretech.rewind.widgets.widgetAdder
import net.cybercoretech.rewind.widgets.cleanupWidgets
import net.cybercoretech.rewind.pages.widgets.LocalWidgetViews
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.ui.graphics.asImageBitmap
import android.os.UserManager
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import net.cybercoretech.rewind.model.BackupRead
import net.cybercoretech.rewind.settings.BACKUP_UNREADABLE
import net.cybercoretech.rewind.settings.readBackup
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.cybercoretech.rewind.apps.AndroidAppCatalog
import net.cybercoretech.rewind.apps.AndroidAppLauncher
import net.cybercoretech.rewind.apps.AndroidDefaultApps
import net.cybercoretech.rewind.apps.AndroidInstalledCheck
import net.cybercoretech.rewind.apps.HomeRole
import net.cybercoretech.rewind.apps.notifications.NotificationPreviews
import net.cybercoretech.rewind.catalog.CatalogEvent
import net.cybercoretech.rewind.data.ConfigStore
import net.cybercoretech.rewind.exports.refreshExports
import net.cybercoretech.rewind.home.HomeActions
import net.cybercoretech.rewind.home.HomeScreen
import net.cybercoretech.rewind.home.HomeViewModel
import net.cybercoretech.rewind.home.NotificationShade
import net.cybercoretech.rewind.home.SystemIconMask
import net.cybercoretech.rewind.home.openWallpaperChooser
import net.cybercoretech.rewind.onboarding.PlatformAccess
import net.cybercoretech.rewind.onboarding.isPreviewListenerEnabled
import net.cybercoretech.rewind.onboarding.openDefaultAppsSettings
import net.cybercoretech.rewind.onboarding.openPreviewListenerSettings
import net.cybercoretech.rewind.apps.icons.IconPackRepository
import net.cybercoretech.rewind.model.IconChoice
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.ui.assetReader
import net.cybercoretech.rewind.theme.ui.folders.IconMatch
import net.cybercoretech.rewind.theme.ui.folders.LocalIconMatch
import net.cybercoretech.rewind.theme.ui.preloadPackFonts

class MainActivity : ComponentActivity() {
    /** Fires when Home is pressed while this activity is already the top one. */
    private val homePressed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Bumped on every Home press so an open grid folder closes even when already on its page. */
    private var homeTick by mutableIntStateOf(0)

    /** The phone's icon shape for Match icons folders; re-read on resume, as it can change in system settings. */
    private var iconMask by mutableStateOf(SystemIconMask.read())

    /** Called when the home role prompt is answered; set only while a prompt is open. */
    private var roleAnswered: (() -> Unit)? = null
    private val roleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        roleAnswered?.invoke()
        roleAnswered = null
    }

    /** Gets the export result; set only while the Save screen is open. A recreated activity loses it, so nothing is written then. */
    private var exported: ((Boolean?) -> Unit)? = null
    private val exportLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val done = exported ?: return@registerForActivityResult
        exported = null
        if (uri == null) return@registerForActivityResult done(null)
        lifecycleScope.launch {
            val text = viewModel.exportText(LocalDateTime.now().format(BACKUP_STAMP), appVersion())
            val saved = text != null && withContext(Dispatchers.IO) {
                runCatching { contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) } != null }.getOrDefault(false)
            }
            done(saved)
        }
    }

    /** Gets the picked backup; set only while the Open screen is open. */
    private var picked: ((BackupRead) -> Unit)? = null
    private val importLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val done = picked ?: return@registerForActivityResult
        picked = null
        if (uri == null) return@registerForActivityResult
        lifecycleScope.launch { done(withContext(Dispatchers.IO) { readBackup({ contentResolver.openInputStream(uri) }) }) }
    }

    private val widgets get() = (application as RewindApp).widgets

    /** Widget messages for the home screen's snackbar (no room any more, the widget's app didn't open). */
    private val widgetMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)

    private val widgetBindLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        widgetCoordinator.onBindResult(result.resultCode == RESULT_OK)
    }

    /** One bind at a time; the flow lives on the app, so a recreated activity carries on with it. */
    private val widgetCoordinator: WidgetBindCoordinator by lazy {
        WidgetBindCoordinator(
            flow = widgets.flow,
            launchBind = { widgetBindLauncher.launch(it) },
            launchConfigure = { id -> widgets.host.host.startAppWidgetConfigureActivityForResult(this, id, 0, REQUEST_CONFIGURE_WIDGET, null) },
            addWidget = widgetAdder(
                current = { viewModel.state.value?.config },
                apply = { next -> viewModel.apply { next } },
                page = { widgets.pageSize },
                say = { widgetMessages.tryEmit(it) },
                noRoom = getString(R.string.widget_no_room),
            ),
            onFailed = { widgetMessages.tryEmit(it) },
        )
    }

    // A widget's configure screen can only be started by the host, with a request code, so its result comes here.
    @Deprecated("Needed for AppWidgetHost.startAppWidgetConfigureActivityForResult")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == REQUEST_CONFIGURE_WIDGET) widgetCoordinator.onConfigureResult(resultCode == RESULT_OK)
        else @Suppress("DEPRECATION") super.onActivityResult(requestCode, resultCode, data)
    }

    private fun appVersion(): String = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull() ?: "?"

    @OptIn(ExperimentalCoroutinesApi::class)
    private val viewModel: HomeViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = HomeViewModel(
                store = ConfigStore(applicationContext.filesDir),
                catalog = AndroidAppCatalog(applicationContext),
                defaults = AndroidDefaultApps(applicationContext),
                launcher = AndroidAppLauncher(applicationContext),
                installed = AndroidInstalledCheck(applicationContext),
                packs = PackCatalog(assetReader(applicationContext))::load,
                packNotice = { applicationContext.getString(R.string.pack_fallback_notice, it) },
                // ConfigStore is not thread-safe: all store access shares one thread.
                io = Dispatchers.IO.limitedParallelism(1),
                exports = { refreshExports(applicationContext) },
            ) as T
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetCoordinator.restore(widgets.pending)
        // Host ids nothing uses any more (removed widgets, pages, a cancelled bind, a restore) are given back after
        // each change. Unknown ids (config not loaded, or unreadable) mean nothing is deleted.
        lifecycleScope.launch {
            // An Undo ending (its held ids released) counts as a change too.
            combine(viewModel.state.map { it?.config }.distinctUntilChanged(), viewModel.heldWidgetIds) { c, held -> c to held }
                .collectLatest {
                    withContext(Dispatchers.Default) {
                        runCatching { cleanupWidgets(widgets.host, viewModel::widgetIdsInUse) { widgets.flow.inFlightId } }
                    }
                }
        }
        // Pack fonts would otherwise load on the main thread the first time text uses them.
        lifecycleScope.launch(Dispatchers.Default) { preloadPackFonts(applicationContext) }
        val themedIcons = themedIconsFor(applicationContext)
        val icons = ThemedIconLoader(themedIcons)
        val packIndex = PackIconIndex(IconPackRepository(applicationContext))
        // A changed default app (dialer, browser ...) sends no event, so its glyph is re-checked on every resume.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) { withContext(Dispatchers.Default) { themedIcons.refreshRoles() } }
        }
        val homeRole = HomeRole(this)
        val access = PlatformAccess(
            isHomeRoleHeld = homeRole::isHeld,
            isListenerEnabled = { isPreviewListenerEnabled(this) },
            requestHomeRole = { answered ->
                roleAnswered = answered
                // Nothing launched means no result will arrive, so move on at once.
                if (!homeRole.request(roleLauncher)) { roleAnswered = null; answered() }
            },
            openListenerSettings = { openPreviewListenerSettings(this) { startActivity(it) } },
            openDefaultApps = { openDefaultAppsSettings { startActivity(it) } },
        )
        setContent {
            val state by viewModel.state.collectAsState()
            val previews by NotificationPreviews.previews.collectAsState()
            val actions = remember {
                HomeActions(
                    apply = viewModel::apply,
                    launch = viewModel::launch,
                    appInfo = viewModel::appInfo,
                    dismissNotice = viewModel::dismissNotice,
                    openPreview = NotificationPreviews::open,
                    dismissPreview = NotificationPreviews::dismiss,
                    openWallpaperChooser = { openWallpaperChooser(getString(R.string.wallpaper_chooser_title), ::startActivity) },
                    openExternal = { intent ->
                        try { startActivity(intent); true } catch (_: android.content.ActivityNotFoundException) { false }
                    },
                    appVersion = appVersion(),
                    installedIconPacks = { IconPackRepository(applicationContext).installed() },
                    iconPackIcons = packIndex::names,
                    iconPackMatch = packIndex::match,
                    themePacks = { PackCatalog(assetReader(applicationContext)).all() },
                    exportBackup = { done ->
                        exported = done
                        val name = "rewind-backup-${LocalDateTime.now().format(BACKUP_FILE_STAMP)}.json"
                        if (runCatching { exportLauncher.launch(name) }.isFailure) { exported = null; done(false) }
                    },
                    pickBackup = { done ->
                        picked = done
                        if (runCatching { importLauncher.launch(arrayOf("*/*")) }.isFailure) { picked = null; done(BackupRead.Damaged(BACKUP_UNREADABLE)) }
                    },
                    summarizeBackup = viewModel::summarize,
                    importBackup = viewModel::importConfig,
                    undoImport = viewModel::undoImport,
                    canUndoImport = viewModel.canUndoImport,
                    openShade = { NotificationShade.open(this) },
                    widgetProviders = { pickableProviders(widgets.providers.list(), unavailableProfiles(), ownPackage = packageName) },
                    widgetPreview = { entry, px -> widgets.providers.preview(entry, px)?.asImageBitmap() },
                    addWidget = { entry, target, size ->
                        widgets.pageSize = size
                        widgetCoordinator.start(entry, target)
                        widgets.pending = widgetCoordinator.pending
                    },
                    widgetBusy = { widgetCoordinator.busy },
                    widgetMessages = widgetMessages,
                    holdWidgetIds = viewModel::holdWidgetIds,
                )
            }
            // The window shows the system wallpaper; HomeScreen puts a subtle scrim over it.
            // Forward catalog events to the icon cache.
            LaunchedEffect(Unit) {
                viewModel.catalogEvents.collect { event ->
                    themedIcons.invalidateFor(event)
                    // Installing or removing an app can change which one is the default dialer, browser ...
                    if (event is CatalogEvent.PackageUpserted || event is CatalogEvent.PackageRemoved) {
                        withContext(Dispatchers.Default) { themedIcons.refreshRoles() }
                    }
                }
            }
            state?.let { ui ->
                // Selected during the first composition (and on every later change), so no icon is drawn in a stale pack or choice.
                val choice = remember(ui.pack, ui.config.iconChoice, ui.config.iconOverrides) {
                    val choice = IconChoice.parse(ui.config.iconChoice) ?: IconChoice.Rewind
                    icons.select(ui.pack, choice, ui.config.iconOverrides.associateBy { it.app })
                    choice
                }
                // Folders set to Match icons follow this style's shape (see IconMatch), on home and in Settings.
                CompositionLocalProvider(LocalIconMatch provides IconMatch(choice, iconMask), LocalWidgetViews provides widgets.views) {
                    HomeScreen(
                        ui = ui,
                        previews = previews,
                        icons = icons,
                        actions = actions,
                        homePressed = homePressed,
                        closeFolderSignal = homeTick,
                        access = access,
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Widgets update only while the home screen can be seen.
        runCatching { widgets.host.start() }
    }

    override fun onStop() {
        super.onStop()
        runCatching { widgets.host.stop() }
    }

    /** Serials of profiles that are paused or locked: their widgets can't be bound. */
    private fun unavailableProfiles(): Set<Long> {
        val users = getSystemService(UserManager::class.java)
        return users.userProfiles.filter { users.isQuietModeEnabled(it) || !users.isUserUnlocked(it) }
            .mapTo(HashSet()) { users.getSerialNumberForUser(it) }
    }

    override fun onResume() {
        super.onResume()
        // Assigned only on a real change: a new Path every resume would redraw the whole home screen each time.
        val mask = SystemIconMask.read()
        if (!SystemIconMask.sameShape(mask, iconMask)) iconMask = mask
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            homeTick++
            homePressed.tryEmit(Unit)
        }
    }
}

private const val REQUEST_CONFIGURE_WIDGET = 2049
private val BACKUP_STAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")
private val BACKUP_FILE_STAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm")

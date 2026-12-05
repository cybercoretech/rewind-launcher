package net.cybercoretech.rewind

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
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
import net.cybercoretech.rewind.home.HomeActions
import net.cybercoretech.rewind.home.HomeScreen
import net.cybercoretech.rewind.home.HomeViewModel
import net.cybercoretech.rewind.home.openWallpaperChooser
import net.cybercoretech.rewind.onboarding.PlatformAccess
import net.cybercoretech.rewind.onboarding.isPreviewListenerEnabled
import net.cybercoretech.rewind.onboarding.openPreviewListenerSettings
import net.cybercoretech.rewind.apps.icons.IconPackRepository
import net.cybercoretech.rewind.model.IconChoice
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.ui.assetReader
import net.cybercoretech.rewind.theme.ui.preloadPackFonts

class MainActivity : ComponentActivity() {
    /** Fires when Home is pressed while this activity is already the top one. */
    private val homePressed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Bumped on every Home press so an open grid folder closes even when already on its page. */
    private var homeTick by mutableIntStateOf(0)

    /** Called when the home role prompt is answered; set only while a prompt is open. */
    private var roleAnswered: (() -> Unit)? = null
    private val roleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        roleAnswered?.invoke()
        roleAnswered = null
    }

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
            ) as T
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
                    installedIconPacks = { IconPackRepository(applicationContext).installed() },
                    iconPackIcons = packIndex::names,
                    iconPackMatch = packIndex::match,
                    themePacks = { PackCatalog(assetReader(applicationContext)).all() },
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
                remember(ui.pack, ui.config.iconChoice, ui.config.iconOverrides) {
                    val choice = IconChoice.parse(ui.config.iconChoice) ?: IconChoice.Rewind
                    icons.select(ui.pack, choice, ui.config.iconOverrides.associateBy { it.app })
                    choice
                }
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            homeTick++
            homePressed.tryEmit(Unit)
        }
    }
}

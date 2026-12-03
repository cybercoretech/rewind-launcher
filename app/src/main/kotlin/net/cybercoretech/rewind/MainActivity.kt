package net.cybercoretech.rewind

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import net.cybercoretech.rewind.apps.AndroidAppCatalog
import net.cybercoretech.rewind.apps.AndroidAppLauncher
import net.cybercoretech.rewind.apps.AndroidDefaultApps
import net.cybercoretech.rewind.apps.AndroidInstalledCheck
import net.cybercoretech.rewind.apps.notifications.NotificationPreviews
import net.cybercoretech.rewind.data.ConfigStore
import net.cybercoretech.rewind.home.HomeActions
import net.cybercoretech.rewind.home.HomeScreen
import net.cybercoretech.rewind.home.HomeViewModel
import net.cybercoretech.rewind.home.openWallpaperChooser
import net.cybercoretech.rewind.pages.AndroidIconLoader

class MainActivity : ComponentActivity() {
    /** Fires when Home is pressed while this activity is already the top one. */
    private val homePressed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Bumped on every Home press so an open grid folder closes even when already on its page. */
    private var homeTick by mutableIntStateOf(0)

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
                // ConfigStore is not thread-safe: all store access shares one thread.
                io = Dispatchers.IO.limitedParallelism(1),
            ) as T
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val icons = AndroidIconLoader(applicationContext)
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
                    openWallpaperChooser = { openWallpaperChooser(getString(R.string.wallpaper_chooser_title), ::startActivity) },
                )
            }
            // The window shows the system wallpaper; HomeScreen puts a subtle scrim over it.
            state?.let { ui ->
                HomeScreen(
                    ui = ui,
                    previews = previews,
                    icons = icons,
                    actions = actions,
                    homePressed = homePressed,
                    closeFolderSignal = homeTick,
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

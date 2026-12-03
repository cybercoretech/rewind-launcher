package net.cybercoretech.rewind

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import net.cybercoretech.rewind.home.HomeViewModel
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.pages.AndroidIconLoader
import net.cybercoretech.rewind.pages.PageHost
import net.cybercoretech.rewind.pages.animateToHome
import net.cybercoretech.rewind.pages.grid.GridEditEvent
import net.cybercoretech.rewind.pages.grid.GridPage
import net.cybercoretech.rewind.pages.grid.toOp
import net.cybercoretech.rewind.pages.list.ListPage
import net.cybercoretech.rewind.pages.list.SwipeDir
import net.cybercoretech.rewind.pages.rememberPageHostState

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
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                val state by viewModel.state.collectAsState()
                val previews by NotificationPreviews.previews.collectAsState()
                state?.let { ui ->
                    val pager = rememberPageHostState(ui.config)
                    val config by rememberUpdatedState(ui.config)
                    LaunchedEffect(Unit) { homePressed.collect { pager.animateToHome(config) } }
                    PageHost(
                        state = ui,
                        pagerState = pager,
                        icons = icons,
                        onLaunch = viewModel::launch,
                        onDismissNotice = viewModel::dismissNotice,
                    ) { page ->
                        when (val content = page.content) {
                            is ListContent -> ListPage(
                                content = content,
                                apps = ui.apps,
                                visible = ui.visible,
                                previews = previews,
                                onLaunch = viewModel::launch,
                                onSwipeAction = { key, dir ->
                                    when (dir) {
                                        SwipeDir.RIGHT -> viewModel.appInfo(key)
                                        SwipeDir.LEFT -> Unit // no action until the swipe actions are configurable
                                    }
                                },
                                onOpenPreview = NotificationPreviews::open,
                                swipeDirs = setOf(SwipeDir.RIGHT), // LEFT has no action, so it stays with the pager
                            )
                            is GridContent -> GridPage(
                                content = content,
                                apps = ui.apps,
                                editing = false,
                                onLaunch = viewModel::launch,
                                onOpenFolder = {},
                                onEditEvent = { event ->
                                    when (event) {
                                        is GridEditEvent.AppInfo -> viewModel.appInfo(event.key)
                                        // GridPage opens the app picker itself; Task 12 will put a page-edit sheet in front.
                                        GridEditEvent.LongPressEmpty -> Unit
                                        else -> event.toOp(page.id)?.let(viewModel::apply)
                                    }
                                },
                                icons = icons,
                                active = pager.settledPage == config.pages.indexOfFirst { it.id == page.id },
                                closeFolderSignal = homeTick,
                                pickerApps = ui.visible,
                                snackbarHost = remember(page.id) { SnackbarHostState() },
                            )
                        }
                    }
                }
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

package net.cybercoretech.rewind

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import net.cybercoretech.rewind.data.ConfigStore
import net.cybercoretech.rewind.home.HomeViewModel
import net.cybercoretech.rewind.pages.AndroidIconLoader
import net.cybercoretech.rewind.pages.PageHost
import net.cybercoretech.rewind.pages.animateToHome
import net.cybercoretech.rewind.pages.rememberPageHostState

class MainActivity : ComponentActivity() {
    /** Fires when Home is pressed while this activity is already the top one. */
    private val homePressed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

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
                    ) { page -> Text(page.id, color = Color.White) } // Tasks 8 and 10 replace this placeholder
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) homePressed.tryEmit(Unit)
    }
}

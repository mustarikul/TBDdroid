package app.tbd.explorer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import app.tbd.explorer.ui.BrowseScreen
import app.tbd.explorer.ui.DownloadsScreen
import app.tbd.explorer.ui.LoginScreen
import app.tbd.explorer.ui.SettingsScreen
import app.tbd.explorer.ui.TbdTheme
import android.webkit.CookieManager

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CookieManager.getInstance().setAcceptCookie(true)
        setContent {
            TbdTheme {
                val vm: MainViewModel = viewModel()
                AppRoot(vm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppRoot(vm: MainViewModel) {
    val state = vm.state

    when {
        state.checking -> CenteredBox { CircularProgressIndicator() }

        !state.signedIn -> LoginScreen(state = state, vm = vm)

        else -> Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            when (state.tab) {
                                0 -> "Browse"
                                1 -> "Torrent files"
                                else -> "Settings"
                            }
                        )
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = state.tab == 0,
                        onClick = { vm.selectTab(0) },
                        icon = { Icon(Icons.Default.Search, contentDescription = null) },
                        label = { Text("Browse") },
                    )
                    NavigationBarItem(
                        selected = state.tab == 1,
                        onClick = { vm.selectTab(1) },
                        icon = { Icon(Icons.Default.Download, contentDescription = null) },
                        label = { Text("Files") },
                    )
                    NavigationBarItem(
                        selected = state.tab == 2,
                        onClick = { vm.selectTab(2) },
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        label = { Text("Settings") },
                    )
                }
            },
        ) { padding ->
            Box(Modifier.padding(padding)) {
                when (state.tab) {
                    0 -> BrowseScreen(state = state, vm = vm)
                    1 -> DownloadsScreen(state = state, vm = vm)
                    else -> SettingsScreen(state = state, vm = vm)
                }
            }
        }
    }
}

@Composable
private fun CenteredBox(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}

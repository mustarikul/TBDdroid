package app.tbd.explorer

import android.os.Bundle
import android.webkit.CookieManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import app.tbd.explorer.ui.BrowseScreen
import app.tbd.explorer.ui.DownloadsScreen
import app.tbd.explorer.ui.LoginScreen
import app.tbd.explorer.ui.MediaDetailScreen
import app.tbd.explorer.ui.MediaScreen
import app.tbd.explorer.ui.NoticeBanner
import app.tbd.explorer.ui.SettingsScreen
import app.tbd.explorer.ui.TbdTheme
import app.tbd.explorer.ui.TorrentDetailScreen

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
    val detail = state.mediaDetail
    val torrent = state.torrentDetail

    when {
        state.checking -> CenteredBox { CircularProgressIndicator() }

        !state.signedIn -> LoginScreen(state = state, vm = vm)

        else -> {
            val goBack: (() -> Unit)? = when {
                torrent != null -> vm::closeTorrent
                detail != null -> vm::closeMedia
                else -> null
            }

            BackHandler(enabled = goBack != null) { goBack?.invoke() }

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = when {
                                    torrent != null -> "Torrent"
                                    detail != null -> detail.title
                                    state.tab == 0 -> "Movies & TV"
                                    state.tab == 1 -> "Search"
                                    state.tab == 2 -> "Torrent files"
                                    else -> "Settings"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        navigationIcon = {
                            if (goBack != null) {
                                IconButton(onClick = goBack) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                }
                            }
                        },
                    )
                },
                bottomBar = {
                    if (goBack == null) {
                        NavigationBar {
                            NavigationBarItem(
                                selected = state.tab == 0,
                                onClick = { vm.selectTab(0) },
                                icon = { Icon(Icons.Default.Movie, contentDescription = null) },
                                label = { Text("Movies") },
                            )
                            NavigationBarItem(
                                selected = state.tab == 1,
                                onClick = { vm.selectTab(1) },
                                icon = { Icon(Icons.Default.Search, contentDescription = null) },
                                label = { Text("Search") },
                            )
                            NavigationBarItem(
                                selected = state.tab == 2,
                                onClick = { vm.selectTab(2) },
                                icon = { Icon(Icons.Default.Download, contentDescription = null) },
                                label = { Text("Files") },
                            )
                            NavigationBarItem(
                                selected = state.tab == 3,
                                onClick = { vm.selectTab(3) },
                                icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                label = { Text("Settings") },
                            )
                        }
                    }
                },
            ) { padding ->
                Column(Modifier.padding(padding).fillMaxSize()) {
                    NoticeBanner(
                        error = state.error,
                        info = state.info,
                        onDismiss = vm::dismissMessage,
                    )
                    when {
                        torrent != null -> TorrentDetailScreen(torrent, state, vm)
                        detail != null -> MediaDetailScreen(detail, state, vm)
                        state.tab == 0 -> MediaScreen(state, vm)
                        state.tab == 1 -> BrowseScreen(state, vm)
                        state.tab == 2 -> DownloadsScreen(state, vm)
                        else -> SettingsScreen(state, vm)
                    }
                }
            }
        }
    }
}

@Composable
private fun CenteredBox(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}

package app.tbd.explorer

import android.os.Bundle
import android.webkit.CookieManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.tbd.explorer.ui.BrowseScreen
import app.tbd.explorer.ui.DownloadsScreen
import app.tbd.explorer.ui.ExclusivesScreen
import app.tbd.explorer.ui.LoginScreen
import app.tbd.explorer.ui.MediaDetailScreen
import app.tbd.explorer.ui.MediaScreen
import app.tbd.explorer.ui.NoticeBanner
import app.tbd.explorer.ui.ProfileAvatar
import app.tbd.explorer.ui.ProfileScreen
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

private data class Tab(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

private val TABS = listOf(
    Tab("Movies", Icons.Default.Movie),
    Tab("Search", Icons.Default.Search),
    Tab("Exclusives", Icons.Default.Star),
    Tab("Files", Icons.Default.Download),
    Tab("Settings", Icons.Default.Settings),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppRoot(vm: MainViewModel) {
    val state = vm.state
    val detail = state.mediaDetail
    val torrent = state.torrentDetail
    val showProfile = state.showProfile

    when {
        state.checking -> CenteredBox { CircularProgressIndicator() }

        !state.signedIn || state.showAuth -> LoginScreen(state = state, vm = vm)

        else -> {
            val goBack: (() -> Unit)? = when {
                showProfile -> vm::closeProfile
                torrent != null -> vm::closeTorrent
                detail != null -> vm::closeMedia
                else -> null
            }

            BackHandler(enabled = goBack != null) { goBack?.invoke() }

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(R.drawable.tbd_banner),
                                    contentDescription = "TorrentBD",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.height(30.dp),
                                )
                                if (showProfile) {
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "My Profile",
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            if (goBack != null) {
                                IconButton(onClick = goBack) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                }
                            }
                        },
                        actions = {
                            if (!showProfile) {
                                ProfileBubble(state, vm)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                    )
                },
                bottomBar = {
                    if (goBack == null) {
                        NavigationBar {
                            TABS.forEachIndexed { index, tab ->
                                NavigationBarItem(
                                    selected = state.tab == index,
                                    onClick = { vm.selectTab(index) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                )
                            }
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
                        showProfile -> ProfileScreen(state, vm)
                        torrent != null -> TorrentDetailScreen(torrent, state, vm)
                        detail != null -> MediaDetailScreen(detail, state, vm)
                        state.tab == 0 -> MediaScreen(state, vm)
                        state.tab == 1 -> BrowseScreen(state, vm)
                        state.tab == 2 -> ExclusivesScreen(state, vm)
                        state.tab == 3 -> DownloadsScreen(state, vm)
                        else -> SettingsScreen(state, vm)
                    }
                }
            }
        }
    }
}

/** The round profile shortcut in the top-right corner of the app bar. */
@Composable
private fun ProfileBubble(state: UiState, vm: MainViewModel) {
    val avatarUrl = state.profile?.avatarUrl.orEmpty()
    Box(
        modifier = Modifier
            .padding(end = 6.dp)
            .clip(CircleShape)
            .clickable { vm.openProfile() }
            .padding(4.dp),
    ) {
        ProfileAvatar(url = avatarUrl, size = 32)
    }
}

@Composable
private fun CenteredBox(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}

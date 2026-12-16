package com.torrentbd.app

import android.Manifest
import android.os.Bundle
import android.webkit.CookieManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Forum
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.torrentbd.app.ui.BrowseScreen
import com.torrentbd.app.ui.ExclusivesScreen
import com.torrentbd.app.ui.ForumBoardScreen
import com.torrentbd.app.ui.ForumTopicScreen
import com.torrentbd.app.ui.ForumsScreen
import com.torrentbd.app.ui.HomeTorrentsScreen
import com.torrentbd.app.ui.LoginScreen
import com.torrentbd.app.ui.NoticeBanner
import com.torrentbd.app.ui.ProfileAvatar
import com.torrentbd.app.ui.ProfileScreen
import com.torrentbd.app.ui.SettingsScreen
import com.torrentbd.app.ui.TbdTheme
import com.torrentbd.app.ui.TorrentDetailScreen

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
    Tab("Exclusives", Icons.Default.Star),
    Tab("Torrents", Icons.Default.Download),
    Tab("Search", Icons.Default.Search),
    Tab("Forums", Icons.Default.Forum),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppRoot(vm: MainViewModel) {
    val state = vm.state
    val torrent = state.torrentDetail
    val showProfile = state.showProfile
    val showSettings = state.showSettings
    val forumTopic = state.forumTopic
    val forumBoard = state.forumBoard

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> vm.onStoragePermissionResult(granted) }

    LaunchedEffect(state.storagePermissionRequest) {
        if (state.storagePermissionRequest) {
            vm.consumeStoragePermissionRequest()
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }

    when {
        state.checking -> CenteredBox { CircularProgressIndicator() }

        !state.signedIn || state.showAuth -> LoginScreen(state = state, vm = vm)

        else -> {
            val goBack: (() -> Unit)? = when {
                showSettings -> vm::closeSettings
                showProfile -> vm::closeProfile
                torrent != null -> vm::closeTorrent
                forumTopic != null -> vm::closeForumTopic
                forumBoard != null -> vm::closeForumBoard
                else -> null
            }

            BackHandler(enabled = goBack != null) { goBack?.invoke() }

            val heading = when {
                showProfile -> "My Profile"
                showSettings -> "Settings"
                forumTopic != null || forumBoard != null -> state.forumTitle
                else -> ""
            }

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(R.drawable.tbd_banner),
                                    contentDescription = "TorrentBD",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.height(28.dp),
                                )
                                if (heading.isNotBlank()) {
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = heading,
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
                            IconButton(onClick = vm::openSettings) {
                                Icon(Icons.Default.Settings, contentDescription = "Settings")
                            }
                            ProfileBubble(state, vm)
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                    )
                },
                bottomBar = {
                    if (goBack == null && !showProfile && !showSettings) {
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
                        showSettings -> SettingsScreen(state, vm)
                        showProfile -> ProfileScreen(state, vm)
                        torrent != null -> TorrentDetailScreen(torrent, state, vm)
                        forumTopic != null -> ForumTopicScreen(state, vm)
                        forumBoard != null -> ForumBoardScreen(state, vm)
                        state.tab == 0 -> ExclusivesScreen(state, vm)
                        state.tab == 1 -> HomeTorrentsScreen(state, vm)
                        state.tab == 2 -> BrowseScreen(state, vm)
                        else -> ForumsScreen(state, vm)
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

package com.torrentbd.app

import android.Manifest
import android.os.Bundle
import android.webkit.CookieManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.torrentbd.app.ui.BrowseScreen
import com.torrentbd.app.ui.ExclusivesScreen
import com.torrentbd.app.ui.ExpressiveLoader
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
import com.torrentbd.app.ui.bouncyClickable
import com.torrentbd.app.ui.rememberReducedMotion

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

/**
 * What is on screen right now, carrying the payload the outgoing screen needs while its
 * exit transition is still running. [routeKey] keeps refreshes of the same screen still.
 */
private sealed interface Route {
    data class Tab(val index: Int) : Route
    data object Profile : Route
    data object Settings : Route
    data class Torrent(val detail: TorrentDetail) : Route
    data class Board(val board: ForumBoard) : Route
    data class Topic(val topic: ForumTopicPage) : Route
}

private fun routeKey(route: Route): String = when (route) {
    is Route.Tab -> "tab:${route.index}"
    Route.Profile -> "profile"
    Route.Settings -> "settings"
    is Route.Torrent -> "torrent:${route.detail.id}"
    is Route.Board -> "board:${route.board.id}"
    is Route.Topic -> "topic:${route.topic.id}"
}

private fun routeRank(route: Route): Int = when (route) {
    is Route.Tab -> route.index
    else -> TABS.size
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppRoot(vm: MainViewModel) {
    val state = vm.state
    val reduced = rememberReducedMotion()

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
        state.checking -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            ExpressiveLoader()
        }

        !state.signedIn || state.showAuth -> LoginScreen(state = state, vm = vm)

        else -> {
            val route: Route = when {
                state.showSettings -> Route.Settings
                state.showProfile -> Route.Profile
                state.torrentDetail != null -> Route.Torrent(state.torrentDetail)
                state.forumTopic != null -> Route.Topic(state.forumTopic)
                state.forumBoard != null -> Route.Board(state.forumBoard)
                else -> Route.Tab(state.tab)
            }

            val goBack: (() -> Unit)? = when (route) {
                Route.Settings -> vm::closeSettings
                Route.Profile -> vm::closeProfile
                is Route.Torrent -> vm::closeTorrent
                is Route.Topic -> vm::closeForumTopic
                is Route.Board -> vm::closeForumBoard
                is Route.Tab -> null
            }

            BackHandler(enabled = goBack != null) { goBack?.invoke() }

            val heading = when (route) {
                Route.Profile -> "My Profile"
                Route.Settings -> "Settings"
                is Route.Topic, is Route.Board -> state.forumTitle
                else -> ""
            }
            val gearTurn by animateFloatAsState(
                targetValue = if (route == Route.Settings) 45f else 0f,
                animationSpec = if (reduced) snap() else spring(
                    dampingRatio = 0.6f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "gearTurn",
            )
            val gearTint by animateColorAsState(
                targetValue = if (route == Route.Settings) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = tween(if (reduced) 0 else 200),
                label = "gearTint",
            )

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
                                AnimatedContent(
                                    targetState = heading,
                                    transitionSpec = {
                                        fadeIn(tween(if (reduced) 0 else 180)) togetherWith
                                            fadeOut(tween(if (reduced) 0 else 100))
                                    },
                                    label = "heading",
                                ) { text ->
                                    if (text.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = text,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        navigationIcon = {
                            AnimatedVisibility(
                                visible = goBack != null,
                                enter = scaleIn(
                                    animationSpec = spring(
                                        dampingRatio = 0.65f,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                    initialScale = 0.7f,
                                ) + fadeIn(tween(if (reduced) 0 else 140)),
                                exit = scaleOut(
                                    animationSpec = tween(if (reduced) 0 else 120),
                                    targetScale = 0.7f,
                                ) + fadeOut(tween(if (reduced) 0 else 100)),
                            ) {
                                IconButton(onClick = { goBack?.invoke() }) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(onClick = vm::openSettings) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Settings",
                                    tint = gearTint,
                                    modifier = Modifier.graphicsLayer { rotationZ = gearTurn },
                                )
                            }
                            ProfileBubble(
                                state = state,
                                selected = route == Route.Profile,
                                onClick = vm::openProfile,
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                    )
                },
                bottomBar = {
                    AnimatedVisibility(
                        visible = route is Route.Tab,
                        enter = slideInVertically(
                            animationSpec = spring(
                                dampingRatio = 0.82f,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                            initialOffsetY = { it },
                        ) + fadeIn(tween(if (reduced) 0 else 160)),
                        exit = slideOutVertically(
                            animationSpec = spring(
                                dampingRatio = 0.9f,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            targetOffsetY = { it },
                        ) + fadeOut(tween(if (reduced) 0 else 110)),
                    ) {
                        NavigationBar {
                            TABS.forEachIndexed { index, tab ->
                                NavigationBarItem(
                                    selected = state.tab == index,
                                    onClick = { vm.selectTab(index) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    alwaysShowLabel = true,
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
                    AnimatedContent(
                        targetState = route,
                        contentKey = { routeKey(it) },
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        transitionSpec = {
                            val forward = routeRank(targetState) >= routeRank(initialState)
                            if (reduced) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                val spatial = spring<androidx.compose.ui.unit.IntOffset>(
                                    dampingRatio = 0.8f,
                                    stiffness = 380f,
                                )
                                val enter = slideInHorizontally(
                                    animationSpec = spatial,
                                    initialOffsetX = { width ->
                                        if (forward) width / 10 else -width / 10
                                    },
                                ) + fadeIn(tween(160))
                                val exit = slideOutHorizontally(
                                    animationSpec = spatial,
                                    targetOffsetX = { width ->
                                        if (forward) -width / 14 else width / 14
                                    },
                                ) + fadeOut(tween(110))
                                enter togetherWith exit
                            }
                        },
                        label = "screenTransition",
                    ) { current ->
                        when (current) {
                            Route.Settings -> SettingsScreen(state, vm)
                            Route.Profile -> ProfileScreen(state, vm)
                            is Route.Torrent -> TorrentDetailScreen(current.detail, state, vm)
                            is Route.Topic -> ForumTopicScreen(state, vm, current.topic)
                            is Route.Board -> ForumBoardScreen(state, vm, current.board)
                            is Route.Tab -> when (current.index) {
                                0 -> ExclusivesScreen(state, vm)
                                1 -> HomeTorrentsScreen(state, vm)
                                2 -> BrowseScreen(state, vm)
                                else -> ForumsScreen(state, vm)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The round profile shortcut in the top-right corner of the app bar. */
@Composable
private fun ProfileBubble(state: UiState, selected: Boolean, onClick: () -> Unit) {
    val reduced = rememberReducedMotion()
    val ring by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(if (reduced) 0 else 220),
        label = "profileRing",
    )
    val avatarUrl = state.profile?.avatarUrl.orEmpty()
    Box(
        modifier = Modifier
            .padding(end = 6.dp)
            .size(40.dp)
            .clip(CircleShape)
            .border(2.dp, ring, CircleShape)
            .bouncyClickable(onClick = onClick)
            .padding(3.dp),
        contentAlignment = Alignment.Center,
    ) {
        ProfileAvatar(url = avatarUrl, size = 32)
    }
}

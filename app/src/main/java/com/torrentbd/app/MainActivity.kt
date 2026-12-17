package com.torrentbd.app

import android.os.Build
import android.os.Bundle
import android.webkit.CookieManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.torrentbd.app.ui.BrowseScreen
import com.torrentbd.app.ui.ExclusivesScreen
import com.torrentbd.app.ui.ForumBoardScreen
import com.torrentbd.app.ui.ForumTopicScreen
import com.torrentbd.app.ui.ForumsScreen
import com.torrentbd.app.ui.HomeTorrentsScreen
import com.torrentbd.app.ui.LoadingScreen
import com.torrentbd.app.ui.LoginScreen
import com.torrentbd.app.ui.NoticeBanner
import com.torrentbd.app.ui.ProfileAvatar
import com.torrentbd.app.ui.ProfileScreen
import com.torrentbd.app.ui.SettingsScreen
import com.torrentbd.app.ui.TbdTheme
import com.torrentbd.app.ui.TorrentDetailScreen
import com.torrentbd.app.ui.bouncyClickable
import com.torrentbd.app.ui.rememberReducedMotion
import kotlinx.coroutines.CancellationException

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        CookieManager.getInstance().setAcceptCookie(true)
        setContent {
            val vm: MainViewModel = viewModel()
            val systemDark = isSystemInDarkTheme()
            val dark = when (vm.state.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // Keep the status bar icons readable on the same surface as the top app bar.
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    baseDensity.density,
                    baseDensity.fontScale * vm.state.fontScale,
                ),
            ) {
                TbdTheme(dark = dark) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        AppRoot(vm)
                    }
                }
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
    Tab("Settings", Icons.Default.Settings),
)

/**
 * What is on screen right now, carrying the payload the outgoing screen needs while its
 * exit transition is still running. [routeKey] keeps refreshes of the same screen still.
 */
private sealed interface Route {
    data class Tab(val index: Int) : Route
    data object Profile : Route
    data class Torrent(val detail: TorrentDetail?, val id: String) : Route
    data class Board(val board: ForumBoard?, val id: String) : Route
    data class Topic(val topic: ForumTopicPage?, val id: String) : Route
}

private fun routeKey(route: Route): String = when (route) {
    is Route.Tab -> "tab:${route.index}"
    Route.Profile -> "profile"
    is Route.Torrent -> "torrent:${route.id}"
    is Route.Board -> "board:${route.id}"
    is Route.Topic -> "topic:${route.id}"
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
            permissionLauncher.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }

    when {
        state.checking -> LoadingScreen("Checking your session…")

        !state.signedIn || state.showAuth -> LoginScreen(state = state, vm = vm)

        else -> {
            val route: Route = when {
                state.torrentDetailId.isNotBlank() ->
                    Route.Torrent(state.torrentDetail, state.torrentDetailId)
                state.forumTopicId.isNotBlank() ->
                    Route.Topic(state.forumTopic, state.forumTopicId)
                state.forumId.isNotBlank() ->
                    Route.Board(state.forumBoard, state.forumId)
                state.showProfile -> Route.Profile
                else -> Route.Tab(state.tab)
            }

            val goBack: (() -> Unit)? = when (route) {
                Route.Profile -> vm::closeProfile
                is Route.Torrent -> vm::closeTorrent
                is Route.Topic -> vm::closeForumTopic
                is Route.Board -> vm::closeForumBoard
                is Route.Tab -> null
            }

            val backProgress = remember { Animatable(0f) }
            val stopSpring = spring<Float>(
                dampingRatio = 0.85f,
                stiffness = Spring.StiffnessMedium,
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PredictiveBackHandler(enabled = goBack != null) { progress ->
                    try {
                        progress.collect { event ->
                            backProgress.snapTo(event.progress.coerceIn(0f, 1f))
                        }
                        goBack?.invoke()
                        backProgress.animateTo(0f, stopSpring)
                    } catch (cancelled: CancellationException) {
                        backProgress.animateTo(0f, stopSpring)
                        throw cancelled
                    }
                }
            } else {
                BackHandler(enabled = goBack != null) { goBack?.invoke() }
            }
            LaunchedEffect(routeKey(route)) { backProgress.snapTo(0f) }

            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val progress = backProgress.value
                        val scale = 1f - progress * 0.07f
                        scaleX = scale
                        scaleY = scale
                        translationX = progress * 14.dp.toPx()
                    }
                    .clip(RoundedCornerShape((backProgress.value * 28).dp)),
                topBar = {
                    TbdTopBar(
                        showBack = goBack != null,
                        reduced = reduced,
                        onBack = { goBack?.invoke() },
                        profile = {
                            ProfileBubble(
                                state = state,
                                selected = route == Route.Profile,
                                onClick = vm::openProfile,
                            )
                        },
                    )
                },
                bottomBar = {
                    // Switched with the route instead of animating its height: an animated
                    // bar changes the body's bottom padding and makes every screen jump
                    // while it opens.
                    if (route is Route.Tab) {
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
                Box(Modifier.padding(padding).fillMaxSize()) {
                    AnimatedContent(
                        targetState = route,
                        contentKey = { routeKey(it) },
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            val forward = routeRank(targetState) >= routeRank(initialState)
                            if (reduced) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                val enter = slideInHorizontally(
                                    animationSpec = tween(
                                        durationMillis = 220,
                                        easing = FastOutSlowInEasing,
                                    ),
                                    initialOffsetX = { width ->
                                        if (forward) width / 12 else -width / 12
                                    },
                                ) + fadeIn(tween(150))
                                val exit = slideOutHorizontally(
                                    animationSpec = tween(
                                        durationMillis = 180,
                                        easing = FastOutSlowInEasing,
                                    ),
                                    targetOffsetX = { width ->
                                        if (forward) -width / 16 else width / 16
                                    },
                                ) + fadeOut(tween(120))
                                enter togetherWith exit
                            }
                        },
                        label = "screenTransition",
                    ) { current ->
                        when (current) {
                            Route.Profile -> ProfileScreen(state, vm)
                            is Route.Torrent -> TorrentDetailScreen(current.detail, state, vm)
                            is Route.Topic -> ForumTopicScreen(state, vm, current.topic)
                            is Route.Board -> ForumBoardScreen(state, vm, current.board)
                            is Route.Tab -> when (current.index) {
                                0 -> ExclusivesScreen(state, vm)
                                1 -> HomeTorrentsScreen(state, vm)
                                2 -> BrowseScreen(state, vm)
                                3 -> ForumsScreen(state, vm)
                                else -> SettingsScreen(state, vm)
                            }
                        }
                    }
                    // Floating over the body instead of taking layout space, so showing
                    // or dismissing a notice never pushes the screen contents around.
                    NoticeBanner(
                        error = state.error,
                        info = state.info,
                        onDismiss = vm::dismissMessage,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                }
            }
        }
    }
}

/**
 * The app header. The logo is centred against the full screen width, not the space
 * left over between the back button and the profile bubble, so showing or hiding
 * actions never shifts it. The surface is drawn behind the transparent status bar so
 * the status bar and header read as one surface.
 */
@Composable
private fun TbdTopBar(
    showBack: Boolean,
    reduced: Boolean,
    onBack: () -> Unit,
    profile: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(WindowInsets.statusBars)
            .height(60.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.tbd_banner),
            contentDescription = "TorrentBD",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.Center)
                .height(28.dp),
        )
        AnimatedVisibility(
            visible = showBack,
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
            modifier = Modifier.align(Alignment.CenterStart),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 6.dp),
        ) {
            profile()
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

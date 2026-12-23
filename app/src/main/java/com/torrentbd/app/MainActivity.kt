package com.torrentbd.app

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.webkit.CookieManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.torrentbd.app.ui.ActivityOverviewScreen
import com.torrentbd.app.ui.BonusBreakdownScreen
import com.torrentbd.app.ui.BonusHistoryScreen
import com.torrentbd.app.ui.BookmarksScreen
import com.torrentbd.app.ui.BrowseScreen
import com.torrentbd.app.ui.DownloadHistoryScreen
import com.torrentbd.app.ui.ExclusivesScreen
import com.torrentbd.app.ui.ForumBoardScreen
import com.torrentbd.app.ui.ForumTopicScreen
import com.torrentbd.app.ui.ForumsScreen
import com.torrentbd.app.ui.FeaturedScreen
import com.torrentbd.app.ui.FilmographyScreen
import com.torrentbd.app.ui.HnrScreen
import com.torrentbd.app.ui.HomeTorrentsScreen
import com.torrentbd.app.ui.LoadingScreen
import com.torrentbd.app.ui.LocalDataSaver
import com.torrentbd.app.ui.LoginScreen
import com.torrentbd.app.ui.MailboxScreen
import com.torrentbd.app.ui.MediaDetailScreen
import com.torrentbd.app.ui.MyDownloadsScreen
import com.torrentbd.app.ui.NotificationsScreen
import com.torrentbd.app.ui.NoticeBanner
import com.torrentbd.app.ui.PullToRefresh
import com.torrentbd.app.ui.ProfileAvatar
import com.torrentbd.app.ui.ScrollToTopHost
import com.torrentbd.app.ui.ProfileScreen
import com.torrentbd.app.ui.ReferenceArticleScreen
import com.torrentbd.app.ui.ReferenceScreen
import com.torrentbd.app.ui.RequestDetailScreen
import com.torrentbd.app.ui.RequestsScreen
import com.torrentbd.app.ui.ReseedScreen
import com.torrentbd.app.ui.SeedbonusScreen
import com.torrentbd.app.ui.SettingsScreen
import com.torrentbd.app.ui.TbdTheme
import com.torrentbd.app.ui.TeamsScreen
import com.torrentbd.app.ui.TorrentDetailScreen
import com.torrentbd.app.ui.UpdateNotice
import com.torrentbd.app.ui.UserClassesScreen
import com.torrentbd.app.ui.WatchlistsScreen
import com.torrentbd.app.ui.bouncyClickable
import com.torrentbd.app.ui.rememberReducedMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {
    private var incomingIntent by mutableStateOf<Intent?>(null)
    private var appVm: MainViewModel? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        incomingIntent = if (savedInstanceState == null) intent else null
        enableEdgeToEdge()
        CookieManager.getInstance().setAcceptCookie(true)
        setContent {
            val vm: MainViewModel = viewModel()
            appVm = vm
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
                TbdTheme(
                    dark = dark,
                    dynamic = vm.state.dynamicColor,
                    amoled = vm.state.amoledDark,
                ) {
                    CompositionLocalProvider(LocalDataSaver provides vm.state.dataSaver) {
                        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                            AppRoot(vm, incomingIntent)
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingIntent = intent
    }

    override fun onStart() {
        super.onStart()
        appVm?.onAppForegrounded()
    }

    override fun onStop() {
        super.onStop()
        appVm?.onAppBackgrounded()
    }
}

private data class Tab(
    val labelRes: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

private val TABS = listOf(
    Tab(R.string.nav_exclusives, Icons.Default.Star),
    Tab(R.string.nav_torrents, Icons.Default.Download),
    Tab(R.string.nav_search, Icons.Default.Search),
    Tab(R.string.nav_forums, Icons.Default.Forum),
    Tab(R.string.nav_settings, Icons.Default.Settings),
)

/**
 * What is on screen right now, carrying the payload the outgoing screen needs while its
 * exit transition is still running. [routeKey] keeps refreshes of the same screen still.
 */
private sealed interface Route {
    data class Tab(val index: Int) : Route
    data object Profile : Route
    data class Member(val id: String) : Route
    data class Torrent(val detail: TorrentDetail?, val id: String) : Route
    data class Board(val board: ForumBoard?, val id: String) : Route
    data class Topic(val topic: ForumTopicPage?, val id: String) : Route
    data class Media(val detail: MediaDetail?, val id: String, val kind: Tbd.MediaKind) : Route
    data object Filmography : Route
    data object Watchlists : Route
    data object Featured : Route
    data class Over(val overlay: Overlay) : Route
}

private fun routeKey(route: Route): String = when (route) {
    is Route.Tab -> "tab:${route.index}"
    Route.Profile -> "profile"
    is Route.Member -> "member:${route.id}"
    is Route.Torrent -> "torrent:${route.id}"
    is Route.Board -> "board:${route.id}"
    is Route.Topic -> "topic:${route.id}"
    is Route.Media -> "media:${route.kind.name}:${route.id}"
    Route.Filmography -> "filmography"
    Route.Watchlists -> "watchlists"
    Route.Featured -> "featured"
    is Route.Over -> "overlay:${route.overlay}"
}

/**
 * The screen the pending back action reveals. The view model derives routes from the open
 * ids, so the destination underneath a detail screen is fully known while the predictive
 * back gesture is still running; that lets the real previous screen sit behind the one
 * sliding away, as in Material 3 Expressive predictive back.
 */
private fun peekRouteFor(route: Route, state: UiState): Route? = when (route) {
    is Route.Torrent -> when {
        state.forumTopicId.isNotBlank() -> Route.Topic(state.forumTopic, state.forumTopicId)
        state.forumId.isNotBlank() -> Route.Board(state.forumBoard, state.forumId)
        state.mediaDetailId.isNotBlank() ->
            Route.Media(state.mediaDetail, state.mediaDetailId, state.mediaDetailKind)
        state.overlay != null -> Route.Over(state.overlay)
        state.showProfile -> Route.Profile
        else -> Route.Tab(state.tab)
    }
    is Route.Topic -> when {
        state.forumId.isNotBlank() -> Route.Board(state.forumBoard, state.forumId)
        state.overlay != null -> Route.Over(state.overlay)
        state.showProfile -> Route.Profile
        else -> Route.Tab(state.tab)
    }
    is Route.Media -> when {
        state.watchlistsOpen -> Route.Watchlists
        state.filmographyOpen -> Route.Filmography
        state.overlay != null -> Route.Over(state.overlay)
        state.showProfile -> Route.Profile
        else -> Route.Tab(state.tab)
    }
    is Route.Over -> when (val overlay = route.overlay) {
        is Overlay.ReferenceArticle -> Route.Over(Overlay.Reference(overlay.kind))
        is Overlay.RequestDetail -> Route.Over(Overlay.Requests)
        else -> if (state.showProfile) Route.Profile else Route.Tab(state.tab)
    }
    Route.Filmography ->
        if (state.mediaDetailId.isNotBlank()) {
            Route.Media(state.mediaDetail, state.mediaDetailId, state.mediaDetailKind)
        } else if (state.showProfile) Route.Profile else Route.Tab(state.tab)
    is Route.Member -> when {
        state.torrentDetailId.isNotBlank() ->
            Route.Torrent(state.torrentDetail, state.torrentDetailId)
        state.forumTopicId.isNotBlank() -> Route.Topic(state.forumTopic, state.forumTopicId)
        state.forumId.isNotBlank() -> Route.Board(state.forumBoard, state.forumId)
        state.mediaDetailId.isNotBlank() && !state.filmographyActive ->
            Route.Media(state.mediaDetail, state.mediaDetailId, state.mediaDetailKind)
        state.filmographyOpen -> Route.Filmography
        state.watchlistsOpen -> Route.Watchlists
        state.featuredOpen -> Route.Featured
        state.overlay != null -> Route.Over(state.overlay)
        state.showProfile -> Route.Profile
        else -> Route.Tab(state.tab)
    }
    Route.Profile -> Route.Tab(state.tab)
    is Route.Board, Route.Watchlists, Route.Featured ->
        if (state.showProfile) Route.Profile else Route.Tab(state.tab)
    is Route.Tab -> null
}

/** What pulling down on a route should reload, and which loading flag owns the indicator. */
private data class RefreshSpec(
    val refreshing: Boolean,
    val onRefresh: () -> Unit,
)

/**
 * Pull-to-refresh only applies to list/overview routes. Detail pages and the settings tab
 * return null so their own scrolling is never intercepted.
 */
private fun refreshSpecFor(route: Route, state: UiState, vm: MainViewModel): RefreshSpec? = when (route) {
    is Route.Tab -> when (route.index) {
        0 -> RefreshSpec(state.exclusivesLoading) { vm.loadExclusives(force = true) }
        1 -> if (state.hubTab == 0) {
            RefreshSpec(state.homeLoading) { vm.loadHomeTorrents(reset = true, keepContent = true) }
        } else {
            RefreshSpec(state.mediaLoading) { vm.loadMedia(reset = true, keepContent = true) }
        }
        2 -> RefreshSpec(state.busy) { vm.search(reset = true, keepContent = true) }
        3 -> RefreshSpec(state.forumsLoading) { vm.loadForums(force = true) }
        else -> null
    }
    Route.Profile -> RefreshSpec(state.profileLoading) { vm.loadProfile(force = true) }
    is Route.Filmography -> RefreshSpec(state.filmographyLoading) {
        vm.loadFilmography(reset = true, keepContent = true)
    }
    Route.Watchlists -> RefreshSpec(state.watchlistsLoading) {
        vm.openWatchlists(state.watchlistKind, keepContent = true)
    }
    Route.Featured -> RefreshSpec(state.featuredLoading) {
        vm.openFeatured(state.featuredPrevious, keepContent = true)
    }
    is Route.Torrent -> if (state.torrentDetail != null) {
        RefreshSpec(state.torrentDetailLoading) { vm.refreshTorrent() }
    } else null
    is Route.Over -> when (val overlay = route.overlay) {
        Overlay.Bookmarks -> RefreshSpec(state.bookmarksLoading) { vm.loadBookmarks(force = true) }
        Overlay.DownloadHistory -> RefreshSpec(state.downloadHistoryLoading) {
            vm.loadDownloadHistory(reset = true, keepContent = true)
        }
        Overlay.Activity -> RefreshSpec(state.activityLoading) { vm.loadActivityFull() }
        Overlay.Notifications -> RefreshSpec(state.notificationsLoading) { vm.loadNotifications() }
        Overlay.Requests -> RefreshSpec(state.requestsLoading) {
            vm.loadRequests(reset = true, keepContent = true)
        }
        Overlay.Reseed -> RefreshSpec(state.reseedLoading) {
            vm.loadReseed(reset = true, keepContent = true)
        }
        Overlay.Seedbonus -> RefreshSpec(state.seedbonusLoading) { vm.loadSeedbonus() }
        Overlay.BonusHistory -> RefreshSpec(state.bonusHistoryLoading) {
            vm.loadBonusHistory(reset = true, keepContent = true)
        }
        Overlay.BonusBreakdown -> RefreshSpec(state.seedRatesLoading) { vm.loadBonusBreakdown() }
        Overlay.Hnr -> RefreshSpec(state.hnrLoading) { vm.loadHnr() }
        is Overlay.Reference -> RefreshSpec(state.referenceLoading) { vm.retryReference() }
        Overlay.UserClasses -> RefreshSpec(state.userClassesLoading) { vm.loadUserClasses() }
        Overlay.Teams -> RefreshSpec(state.teamsLoading) { vm.loadTeams() }
        Overlay.Mailbox -> RefreshSpec(state.mailboxLoading) { vm.loadMailbox(force = true) }
        Overlay.MyDownloads -> RefreshSpec(false) { vm.refreshLocalDownloads() }
        is Overlay.ReferenceArticle, is Overlay.RequestDetail -> null
    }
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppRoot(vm: MainViewModel, incomingIntent: Intent?) {
    val state = vm.state
    val reduced = rememberReducedMotion()
    // Keeps each screen's rememberSaveable state (list position, pager page, ...) alive
    // while a detail route is on top, so pressing back lands exactly where the user left.
    val saveableStates = rememberSaveableStateHolder()

    LaunchedEffect(incomingIntent) {
        vm.handleShareIntent(incomingIntent)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> vm.onStoragePermissionResult(granted) }

    LaunchedEffect(state.storagePermissionRequest) {
        if (state.storagePermissionRequest) {
            vm.consumeStoragePermissionRequest()
            permissionLauncher.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> vm.onNotificationPermissionResult(granted) }

    LaunchedEffect(state.notificationPermissionRequest) {
        if (state.notificationPermissionRequest) {
            vm.consumeNotificationPermissionRequest()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            } else {
                vm.setBackgroundChecks(true)
            }
        }
    }

    when {
        state.checking -> LoadingScreen("Checking your session…")

        !state.signedIn || state.showAuth -> LoginScreen(state = state, vm = vm)

        state.appLocked -> LockScreen(state = state, vm = vm)

        else -> SignedInApp(
            state = state,
            vm = vm,
            reduced = reduced,
            saveableStates = saveableStates,
        )
    }

    state.updateInfo?.let { release ->
        UpdateNotice(release = release, onDismiss = vm::dismissUpdate)
    }
}

/** Gates the signed-in UI only; the login WebView is never covered by this screen. */
@Composable
private fun LockScreen(state: UiState, vm: MainViewModel) {
    val context = LocalContext.current
    val activity = (context as? FragmentActivity)
        ?: (LocaleHelper.findActivity(context) as? FragmentActivity)
    var prompting by remember { mutableStateOf(false) }

    fun unlock() {
        if (prompting) return
        if (activity == null) {
            vm.unlockApp()
            return
        }
        prompting = true
        AppLock.prompt(
            activity = activity,
            onSuccess = {
                prompting = false
                vm.unlockApp()
            },
            onError = { message ->
                prompting = false
                vm.setAppLockError(message)
            },
        )
    }

    LaunchedEffect(Unit) {
        if (state.appLockEnabled) unlock()
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(28.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = stringResource(R.string.lock_icon_description),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp),
            )
            androidx.compose.foundation.layout.Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.lock_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.lock_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state.appLockError?.let { message ->
                androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            androidx.compose.foundation.layout.Spacer(Modifier.height(20.dp))
            Button(onClick = { unlock() }) {
                Text(stringResource(R.string.lock_unlock))
            }
            androidx.compose.foundation.layout.Spacer(Modifier.height(6.dp))
            TextButton(onClick = vm::signOut) {
                Text(stringResource(R.string.lock_sign_out))
            }
        }
    }
}

private fun currentRoute(state: UiState): Route {
    val overlay = state.overlay
    return when {
        // A member profile is a detail route pushed over the torrent/search it came from.
        state.viewingUserId.isNotBlank() -> Route.Member(state.viewingUserId)
        state.torrentDetailId.isNotBlank() ->
            Route.Torrent(state.torrentDetail, state.torrentDetailId)
        state.forumTopicId.isNotBlank() ->
            Route.Topic(state.forumTopic, state.forumTopicId)
        state.forumId.isNotBlank() ->
            Route.Board(state.forumBoard, state.forumId)
        state.mediaDetailId.isNotBlank() && !state.filmographyActive ->
            Route.Media(state.mediaDetail, state.mediaDetailId, state.mediaDetailKind)
        state.filmographyOpen -> Route.Filmography
        state.watchlistsOpen -> Route.Watchlists
        state.featuredOpen -> Route.Featured
        overlay != null -> Route.Over(overlay)
        state.showProfile -> Route.Profile
        else -> Route.Tab(state.tab)
    }
}

private fun goBackFor(route: Route, vm: MainViewModel): (() -> Unit)? = when (route) {
    Route.Profile, is Route.Member -> vm::closeProfile
    is Route.Torrent -> vm::closeTorrent
    is Route.Topic -> vm::closeForumTopic
    is Route.Board -> vm::closeForumBoard
    is Route.Media -> vm::closeMediaDetail
    Route.Filmography -> vm::closeFilmography
    Route.Watchlists -> vm::closeWatchlists
    Route.Featured -> vm::closeFeatured
    is Route.Over -> vm::closeOverlay
    is Route.Tab -> null
}

/**
 * Every open detail page above the tab, oldest first. Each one stays composed while a
 * deeper page is on top, so going back reveals the real previous page (with its real
 * scroll position and loaded content) instead of a fresh copy that starts at the top.
 */
private fun detailChain(route: Route, state: UiState): List<Route> {
    if (route is Route.Tab) return emptyList()
    val chain = mutableListOf<Route>()
    var current: Route = route
    while (current !is Route.Tab && chain.size < 8) {
        chain += current
        current = peekRouteFor(current, state) ?: break
    }
    chain.reverse()
    return chain
}

@Composable
private fun SignedInApp(
    state: UiState,
    vm: MainViewModel,
    reduced: Boolean,
    saveableStates: SaveableStateHolder,
) {
    val route = currentRoute(state)
    val chain = detailChain(route, state)
    val goBack = goBackFor(route, vm)

    val backProgress = remember { Animatable(0f) }
    var gestureKey by remember { mutableStateOf<String?>(null) }
    val stopSpring = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMediumLow,
    )
    val routeKeyNow by rememberUpdatedState(routeKey(route))
    val goBackNow by rememberUpdatedState(goBack)

    // Success notices behave like snackbars: they dismiss themselves after a few seconds.
    LaunchedEffect(state.info) {
        val message = state.info
        if (message != null) {
            delay(6000L)
            vm.dismissInfo(message)
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
    ) {
        val wide = maxWidth >= 600.dp
        val widePane = wide && state.tab in 1..3 && (
            route is Route.Torrent || route is Route.Topic ||
                route is Route.Board || route is Route.Media
            )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !widePane) {
            PredictiveBackHandler(enabled = goBack != null) { progress ->
                gestureKey = routeKeyNow
                try {
                    progress.collect { event ->
                        backProgress.snapTo(event.progress.coerceIn(0f, 1f))
                    }
                    // Committed: finish sliding the current card off to the right, then pop it.
                    // The page underneath was never disposed, so it is already exactly as the
                    // user left it; no transition or reload is replayed on the way back.
                    if (!reduced && backProgress.value < 1f) {
                        val remaining = 1f - backProgress.value
                        backProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = (remaining * 220f).toInt().coerceAtLeast(70),
                                easing = FastOutSlowInEasing,
                            ),
                        )
                    }
                    goBackNow?.invoke()
                    backProgress.snapTo(0f)
                } catch (cancelled: CancellationException) {
                    // Released early (or interrupted by a new gesture): the screen must still
                    // spring back, so finish the animation outside the cancelled context.
                    withContext(NonCancellable) {
                        backProgress.animateTo(0f, stopSpring)
                    }
                    throw cancelled
                } finally {
                    gestureKey = null
                }
            }
        } else {
            // Tablet two-pane (and pre-Android 13): no card peek, a simple back pop.
            BackHandler(enabled = goBack != null) { goBack?.invoke() }
        }
        LaunchedEffect(routeKey(route)) {
            backProgress.snapTo(0f)
            gestureKey = null
        }

        Box(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxSize()) {
                // The tab layer is always composed, so returning from a detail page reveals
                // the list at its stored position instead of a fresh copy at the top. On a
                // tablet, a list tab shares the screen with the open detail pane.
                Box(
                    modifier = Modifier
                        .weight(if (widePane) 0.42f else 1f)
                        .fillMaxSize(),
                ) {
                    TabLayer(
                        state = state,
                        vm = vm,
                        reduced = reduced,
                        saveableStates = saveableStates,
                        compact = widePane,
                    )
                }
                if (widePane) {
                    Box(Modifier.weight(0.58f).fillMaxSize()) {
                        chain.forEachIndexed { index, layerRoute ->
                            val isTop = index == chain.lastIndex
                            key("pane-" + routeKey(layerRoute)) {
                                DetailLayer(
                                    route = layerRoute,
                                    state = state,
                                    vm = vm,
                                    reduced = reduced,
                                    saveableStates = saveableStates,
                                    paneMode = true,
                                    cardProgress = { 0f },
                                )
                            }
                        }
                    }
                }
            }

            if (!widePane) {
                // Detail pages stack on top of the tab (and of each other), each in its own
                // SaveableStateProvider. The previous page is live underneath while the top
                // card is dragged away in a predictive-back gesture.
                chain.forEachIndexed { index, layerRoute ->
                    val isTop = index == chain.lastIndex
                    key(routeKey(layerRoute)) {
                        DetailLayer(
                            route = layerRoute,
                            state = state,
                            vm = vm,
                            reduced = reduced,
                            saveableStates = saveableStates,
                            paneMode = false,
                            // Read the progress in the draw layer so a back gesture never
                            // recomposes the screens on every frame.
                            cardProgress = {
                                if (isTop && gestureKey == routeKey(layerRoute)) {
                                    backProgress.value.coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                            },
                        )
                    }
                }
            }

            // Floating over the layer body instead of taking layout space, so showing or
            // dismissing a notice never pushes the screen contents around.
            NoticeBanner(
                error = state.error,
                info = state.info,
                onDismiss = vm::dismissMessage,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 60.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TabLayer(
    state: UiState,
    vm: MainViewModel,
    reduced: Boolean,
    saveableStates: SaveableStateHolder,
    compact: Boolean = false,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TbdTopBar(
                showBack = false,
                reduced = reduced,
                onBack = {},
                profile = {
                    ProfileBubble(
                        state = state,
                        selected = state.showProfile && state.viewingUserId.isBlank(),
                        onClick = vm::openProfile,
                    )
                },
            )
        },
        bottomBar = {
            NavigationBar {
                TABS.forEachIndexed { index, tab ->
                    val label = stringResource(tab.labelRes)
                    NavigationBarItem(
                        selected = state.tab == index,
                        onClick = { vm.selectTab(index) },
                        icon = { Icon(tab.icon, contentDescription = label) },
                        label = if (compact) null else {
                            { Text(label) }
                        },
                        alwaysShowLabel = !compact,
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            AnimatedContent(
                targetState = state.tab,
                contentKey = { it },
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    if (reduced) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        val forward = targetState > initialState
                        val enter = slideInHorizontally(
                            animationSpec = spring(
                                dampingRatio = 0.86f,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                            initialOffsetX = { width ->
                                if (forward) width / 8 else -width / 8
                            },
                        ) + fadeIn(tween(200))
                        val exit = slideOutHorizontally(
                            animationSpec = tween(
                                durationMillis = 200,
                                easing = FastOutSlowInEasing,
                            ),
                            targetOffsetX = { width ->
                                if (forward) -width / 18 else width / 18
                            },
                        ) + fadeOut(tween(150))
                        enter togetherWith exit
                    }
                },
                label = "tabTransition",
            ) { tabIndex ->
                saveableStates.SaveableStateProvider("tab:$tabIndex") {
                    ScrollToTopHost(modifier = Modifier.fillMaxSize()) {
                        RouteBody(route = Route.Tab(tabIndex), state = state, vm = vm)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailLayer(
    route: Route,
    state: UiState,
    vm: MainViewModel,
    reduced: Boolean,
    saveableStates: SaveableStateHolder,
    paneMode: Boolean,
    cardProgress: () -> Float,
) {
    // One entrance per layer: only a page that was just pushed plays the Expressive
    // slide-in. A page that was already on the stack (now underneath) never replays it.
    // In the tablet two-pane layout the detail fades in instead of sliding over the list.
    val visible = remember { MutableTransitionState(false) }
    visible.targetState = true
    val enter = when {
        reduced -> EnterTransition.None
        paneMode -> fadeIn(tween(180))
        else -> slideInHorizontally(
            animationSpec = spring(
                dampingRatio = 0.86f,
                stiffness = Spring.StiffnessMediumLow,
            ),
            initialOffsetX = { width -> width / 8 },
        ) + fadeIn(tween(200))
    }
    AnimatedVisibility(
        visibleState = visible,
        enter = enter,
        exit = ExitTransition.None,
        modifier = Modifier.fillMaxSize(),
    ) {
        saveableStates.SaveableStateProvider(routeKey(route)) {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val progress = cardProgress().coerceIn(0f, 1f)
                        val scale = 1f - progress * 0.08f
                        scaleX = scale
                        scaleY = scale
                        // Slide the whole card clear to the right as the finger moves, so
                        // the live previous page underneath is genuinely revealed.
                        translationX = progress * size.width
                        shape = RoundedCornerShape((progress * 28f).dp)
                        clip = true
                        shadowElevation = progress * 18.dp.toPx()
                    },
                topBar = {
                    TbdTopBar(
                        showBack = true,
                        reduced = reduced,
                        onBack = { goBackFor(route, vm)?.invoke() },
                        profile = {
                            ProfileBubble(
                                state = state,
                                selected = route == Route.Profile,
                                onClick = vm::openProfile,
                            )
                        },
                    )
                },
            ) { padding ->
                Box(Modifier.padding(padding).fillMaxSize()) {
                    ScrollToTopHost(modifier = Modifier.fillMaxSize()) {
                        RouteBody(route = route, state = state, vm = vm)
                    }
                }
            }
        }
    }
}

/** A route body wrapped in pull-to-refresh when the route supports reloading. */
@Composable
private fun RouteBody(route: Route, state: UiState, vm: MainViewModel) {
    val refresh = refreshSpecFor(route, state, vm)
    if (refresh != null) {
        PullToRefresh(
            refreshing = refresh.refreshing,
            onRefresh = refresh.onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            RouteContent(route = route, state = state, vm = vm)
        }
    } else {
        RouteContent(route = route, state = state, vm = vm)
    }
}

/** The body of a route, shared by the live screen and the predictive-back peek. */
@Composable
private fun RouteContent(route: Route, state: UiState, vm: MainViewModel) {
    when (route) {
        Route.Profile, is Route.Member -> ProfileScreen(state, vm)
        is Route.Torrent -> TorrentDetailScreen(route.detail, state, vm)
        is Route.Topic -> ForumTopicScreen(state, vm, route.topic)
        is Route.Board -> ForumBoardScreen(state, vm, route.board)
        is Route.Media -> MediaDetailScreen(route.detail, state, vm)
        Route.Filmography -> FilmographyScreen(state, vm)
        Route.Watchlists -> WatchlistsScreen(state, vm)
        Route.Featured -> FeaturedScreen(state, vm)
        is Route.Over -> OverlayContent(route.overlay, state, vm)
        is Route.Tab -> when (route.index) {
            0 -> ExclusivesScreen(state, vm)
            1 -> HomeTorrentsScreen(state, vm)
            2 -> BrowseScreen(state, vm)
            3 -> ForumsScreen(state, vm)
            else -> SettingsScreen(state, vm)
        }
    }
}

/** Body for every 0.11.0 "Personal" / reference overlay screen. */
@Composable
private fun OverlayContent(overlay: Overlay, state: UiState, vm: MainViewModel) {
    when (overlay) {
        Overlay.Bookmarks -> BookmarksScreen(state, vm)
        Overlay.DownloadHistory -> DownloadHistoryScreen(state, vm)
        Overlay.Activity -> ActivityOverviewScreen(state, vm)
        Overlay.Notifications -> NotificationsScreen(state, vm)
        Overlay.Requests -> RequestsScreen(state, vm)
        is Overlay.RequestDetail -> RequestDetailScreen(state, vm)
        Overlay.Reseed -> ReseedScreen(state, vm)
        Overlay.Seedbonus -> SeedbonusScreen(state, vm)
        Overlay.BonusHistory -> BonusHistoryScreen(state, vm)
        Overlay.BonusBreakdown -> BonusBreakdownScreen(state, vm)
        Overlay.Hnr -> HnrScreen(state, vm)
        is Overlay.Reference -> ReferenceScreen(state, vm)
        is Overlay.ReferenceArticle -> ReferenceArticleScreen(state, vm)
        Overlay.UserClasses -> UserClassesScreen(state, vm)
        Overlay.Teams -> TeamsScreen(state, vm)
        Overlay.Mailbox -> MailboxScreen(state, vm)
        Overlay.MyDownloads -> MyDownloadsScreen(state, vm)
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
    Box(modifier = Modifier.padding(end = 6.dp).size(40.dp)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .border(2.dp, ring, CircleShape)
                .bouncyClickable(onClick = onClick)
                .padding(3.dp),
            contentAlignment = Alignment.Center,
        ) {
            ProfileAvatar(url = avatarUrl, size = 32)
        }
        if (state.unreadCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .background(MaterialTheme.colorScheme.error, CircleShape)
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (state.unreadCount > 99) "99+" else state.unreadCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onError,
                )
            }
        }
    }
}

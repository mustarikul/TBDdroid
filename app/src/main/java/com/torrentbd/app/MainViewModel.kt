package com.torrentbd.app

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/** User-selectable appearance, persisted across launches. */
enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

/** Secondary screens opened over a tab or the profile (0.11.0 Personal shelf and reference hub). */
sealed interface Overlay {
    data object Bookmarks : Overlay
    data object DownloadHistory : Overlay
    data object Activity : Overlay
    data object Notifications : Overlay
    data object Requests : Overlay
    data class RequestDetail(val id: String) : Overlay
    data object Reseed : Overlay
    data object Seedbonus : Overlay
    data object BonusHistory : Overlay
    data object BonusBreakdown : Overlay
    data object Hnr : Overlay
    data class Reference(val kind: Tbd.ReferenceKind) : Overlay
    data class ReferenceArticle(val kind: Tbd.ReferenceKind, val url: String, val title: String) : Overlay
    data object UserClasses : Overlay
    data object Teams : Overlay
    data object Mailbox : Overlay
    data object MyDownloads : Overlay
}

/** Choices offered by the request detail screen in 0.12.0. */
enum class RequestAction { VOTE, FILL, DELETE, DISCARD, RESET }

data class UiState(
    val checking: Boolean = true,
    val signedIn: Boolean = false,
    val showAuth: Boolean = false,
    val verifying: Boolean = false,
    val authMessage: String? = null,
    val busy: Boolean = false,
    val error: String? = null,
    val info: String? = null,
    val tab: Int = 0,
    val downloadingId: String = "",

    // exclusives carousel from the home page
    val exclusives: List<Exclusive> = emptyList(),
    val exclusivesLoading: Boolean = false,
    val exclusivesLoaded: Boolean = false,

    // Browse hub: Torrents | Movies | TV
    val hubTab: Int = 0,

    // home page Torrents block
    val homeTorrents: List<Torrent> = emptyList(),
    val homeLoading: Boolean = false,
    val homeFilter: Tbd.HomeFilter = Tbd.HomeFilter.ALL,
    val homeCategories: Set<String> = emptySet(),
    val homeQuery: String = "",
    val homeFreeleech: Boolean = false,
    val homeInternal: Boolean = false,
    val homeActive: Boolean = false,
    val homePage: Int = 1,
    val homeHasNext: Boolean = false,
    val homeLoaded: Boolean = false,

    // Discover (Movies / TV catalogues)
    val mediaKind: Tbd.MediaKind = Tbd.MediaKind.MOVIE,
    val mediaModule: Tbd.MediaModule = Tbd.MediaModule.NEW,
    val mediaFilter: Tbd.MediaFilter = Tbd.MediaFilter(),
    val mediaItems: List<MediaItem> = emptyList(),
    val mediaTitle: String = "",
    val mediaPage: Int = 1,
    val mediaHasNext: Boolean = false,
    val mediaLoading: Boolean = false,
    val mediaLoaded: Boolean = false,

    // title page
    val mediaDetail: MediaDetail? = null,
    val mediaDetailId: String = "",
    val mediaDetailKind: Tbd.MediaKind = Tbd.MediaKind.MOVIE,
    val mediaDetailLoading: Boolean = false,

    // filmography list opened from a director / writer / star link
    val filmographyOpen: Boolean = false,
    val filmographyActive: Boolean = false,
    val filmographyUrl: String = "",
    val filmographyTitle: String = "",
    val filmographyKind: Tbd.MediaKind = Tbd.MediaKind.MOVIE,
    val filmographyItems: List<MediaItem> = emptyList(),
    val filmographyPage: Int = 1,
    val filmographyHasNext: Boolean = false,
    val filmographyLoading: Boolean = false,

    // read-only watchlists
    val watchlistsOpen: Boolean = false,
    val watchlistKind: Tbd.MediaKind = Tbd.MediaKind.MOVIE,
    val watchlists: List<Watchlist>? = null,
    val watchlistsLoading: Boolean = false,

    // featured torrents archive
    val featuredOpen: Boolean = false,
    val featuredPrevious: Boolean = false,
    val featured: List<FeaturedTorrent>? = null,
    val featuredLoading: Boolean = false,

    // torrent details (id is set the instant a row is tapped, before the page loads)
    val torrentDetail: TorrentDetail? = null,
    val torrentDetailId: String = "",
    val torrentDetailLoading: Boolean = false,

    // account
    val profile: UserProfile? = null,
    val profileLoading: Boolean = false,
    val showProfile: Boolean = false,
    // another member's profile opened from an uploader/comment link (kept apart from own profile)
    val viewedProfile: UserProfile? = null,
    val viewedProfileLoading: Boolean = false,
    val viewingUserId: String = "",
    val viewedFromProfile: Boolean = false,

    // appearance
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val fontScale: Float = 1f,

    // forums
    val forums: ForumsPage? = null,
    val forumsLoading: Boolean = false,
    val forumsLoaded: Boolean = false,
    val forumBoard: ForumBoard? = null,
    val forumBoardLoading: Boolean = false,
    val forumTopic: ForumTopicPage? = null,
    val forumTopicLoading: Boolean = false,
    val forumTitle: String = "",
    val forumId: String = "",
    val forumTopicId: String = "",

    // search (all Khoj scopes)
    val query: String = "",
    val searchScope: Tbd.SearchScope = Tbd.SearchScope.TORRENTS,
    val searchFilters: SearchFilters = SearchFilters(),
    val searchTorrents: List<Torrent> = emptyList(),
    val searchMedia: List<MediaItem> = emptyList(),
    val searchTopics: List<ForumSearchResult> = emptyList(),
    val searchFaqs: List<FaqResult> = emptyList(),
    val searchUsers: List<UserResult> = emptyList(),
    val searchHistory: List<String> = emptyList(),
    val total: Int? = null,
    val page: Int = 1,
    val hasNext: Boolean = false,
    val searched: Boolean = false,

    // one-shot request for WRITE_EXTERNAL_STORAGE on Android 8/9
    val storagePermissionRequest: Boolean = false,

    // ---- 0.11.0 "Personal" ----
    val overlay: Overlay? = null,

    // personal shelf
    val bookmarks: BookmarksPage? = null,
    val bookmarksLoading: Boolean = false,
    val downloadHistory: List<DownloadHistoryItem> = emptyList(),
    val downloadHistoryPage: Int = 1,
    val downloadHistoryHasNext: Boolean = false,
    val downloadHistoryLoading: Boolean = false,
    val downloadHistoryQuery: String = "",
    val recentItems: List<RecentItem> = emptyList(),

    // full activity + tracker status
    val activityInfo: ActivityInfo? = null,
    val activityLoading: Boolean = false,
    val trackerStatus: TrackerStatus? = null,
    val trackerLoading: Boolean = false,

    // notifications centre
    val notifications: List<NotificationItem> = emptyList(),
    val notificationsLoading: Boolean = false,
    val notificationsQuery: String = "",
    val notificationsMarking: Boolean = false,
    val unreadCount: Int = 0,

    // torrent comments (read only)
    val comments: List<CommentItem> = emptyList(),
    val commentsPage: Int = 1,
    val commentsHasNext: Boolean = false,
    val commentsTotal: Int? = null,
    val commentsLoading: Boolean = false,

    // requests & reseed requests
    val requests: List<RequestItem> = emptyList(),
    val requestCategories: List<Pair<String, String>> = emptyList(),
    val requestPage: Int = 1,
    val requestHasNext: Boolean = false,
    val requestsLoading: Boolean = false,
    val requestSort: Tbd.RequestSort = Tbd.RequestSort.REWARD,
    val requestQuery: String = "",
    val requestCategory: String = "",
    val requestMineOnly: Boolean = false,
    val requestDetail: RequestDetail? = null,
    val requestDetailLoading: Boolean = false,
    val reseedItems: List<ReseedRequest> = emptyList(),
    val reseedPage: Int = 1,
    val reseedHasNext: Boolean = false,
    val reseedLoading: Boolean = false,

    // seedbonus
    val seedbonusInfo: SeedbonusPage? = null,
    val seedbonusLoading: Boolean = false,
    val bonusHistory: List<BonusHistoryItem> = emptyList(),
    val bonusHistoryLoading: Boolean = false,
    val bonusHistoryPage: Int = 1,
    val bonusHistoryHasNext: Boolean = false,
    val seedRates: List<SeedRate> = emptyList(),
    val seedRatesLoading: Boolean = false,

    // hit & run
    val hnr: HnrPage? = null,
    val hnrLoading: Boolean = false,

    // ---- 0.12.0 participation ----
    val actionBusy: String = "",
    val actionDone: Set<String> = emptySet(),
    val commentPosting: Boolean = false,
    val commentPostedAt: Long = 0L,
    val commentVersion: Int = 0,
    val bbPreview: String? = null,
    val bbPreviewLoading: Boolean = false,
    val requestForm: RequestFormOptions? = null,
    val requestFormLoading: Boolean = false,
    val requestFormVersion: Int = 0,
    val requestActionBusy: Boolean = false,
    val requestDetailVersion: Int = 0,
    val seedbonusBusy: String = "",
    val hnrBusy: String = "",
    val mediaBusy: String = "",
    val watchlistCreating: Boolean = false,
    val watchlistVersion: Int = 0,
    val forumActionBusy: String = "",
    val forumReplyPosting: Boolean = false,
    val forumReplyVersion: Int = 0,
    val mailboxThreads: List<MailThread> = emptyList(),
    val mailboxLoading: Boolean = false,
    val mailboxQuery: String = "",
    val mailboxLoaded: Boolean = false,
    val mailSending: Boolean = false,
    val mailVersion: Int = 0,
    val pmCheck: PmCheck? = null,
    val pmChecking: Boolean = false,

    // reference hub
    val referenceDoc: ReferenceDoc? = null,
    val referenceLoading: Boolean = false,
    val referenceQuery: String = "",
    val referenceArticle: ReferenceSection? = null,
    val referenceArticleLoading: Boolean = false,
    val userClasses: List<UserClassInfo>? = null,
    val userClassesLoading: Boolean = false,
    val teams: List<TeamInfo>? = null,
    val teamsLoading: Boolean = false,

    // settings / update
    val dataSaver: Boolean = false,
    val updateInfo: UpdateInfo? = null,
    val updateChecking: Boolean = false,

    // ---- 0.13.0 platform / polish ----
    val torrentDetailOffline: Boolean = false,
    val bookmarksOffline: Boolean = false,
    val watchlistsOffline: Boolean = false,
    val referenceOffline: Boolean = false,
    val referenceArticleOffline: Boolean = false,
    val localDownloads: List<LocalDownload> = emptyList(),
    val cacheSize: Long = 0L,
    val backgroundChecks: Boolean = true,
    val notificationPermissionRequest: Boolean = false,
    val dynamicColor: Boolean = true,
    val amoledDark: Boolean = false,
    val startTab: Int = 0,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val appLockEnabled: Boolean = false,
    val appLocked: Boolean = false,
    val appLockError: String? = null,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val session = TbdSession(app)
    private val prefs = app.getSharedPreferences("tbddroid_settings", Context.MODE_PRIVATE)

    var state by mutableStateOf(UiState())
        private set

    /** Guards against several failed requests bouncing to the login screen at once. */
    private var checkingAuth = false
    private var lastLoginCheck = 0L
    private var pendingDownload: Pair<String, String>? = null
    private var homeJob: Job? = null
    private var homeToken = 0
    private var mediaJob: Job? = null
    private var mediaToken = 0
    private var filmographyJob: Job? = null
    private var filmographyToken = 0
    private var searchJob: Job? = null
    private var searchToken = 0
    private var pendingDeepLink: DeepDestination? = null

    private fun computeCacheSize(): Long {
        val refBytes = prefs.all.entries
            .filter { it.key.startsWith("ref_cache_") }
            .sumOf { ((it.value as? String)?.length ?: 0).toLong() }
        return OfflineCache.size(getApplication()) + refBytes
    }

    init {
        val lockEnabled = prefs.getBoolean("app_lock", false)
        state = state.copy(
            themeMode = runCatching {
                ThemeMode.valueOf(
                    prefs.getString("theme_mode", ThemeMode.SYSTEM.name).orEmpty(),
                )
            }.getOrDefault(ThemeMode.SYSTEM),
            fontScale = prefs.getFloat("font_scale", 1f).coerceIn(0.85f, 1.35f),
            searchHistory = prefs.getString("search_history", "")
                .orEmpty()
                .split('\n')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .take(12),
            dataSaver = prefs.getBoolean("data_saver", false),
            recentItems = readRecentItems(),
            localDownloads = AppDownloads.load(app),
            cacheSize = computeCacheSize(),
            backgroundChecks = prefs.getBoolean("background_checks", true),
            dynamicColor = prefs.getBoolean("dynamic_color", true),
            amoledDark = prefs.getBoolean("amoled_dark", false),
            startTab = prefs.getInt("start_tab", 0).coerceIn(0, 4),
            language = AppLanguage.entries.firstOrNull {
                it.code == prefs.getString("language", "").orEmpty()
            } ?: AppLanguage.SYSTEM,
            searchScope = runCatching {
                Tbd.SearchScope.valueOf(
                    prefs.getString("default_search_scope", Tbd.SearchScope.TORRENTS.name).orEmpty(),
                )
            }.getOrDefault(Tbd.SearchScope.TORRENTS),
            appLockEnabled = lockEnabled,
            appLocked = lockEnabled,
        )
        if (session.hasSession()) {
            viewModelScope.launch {
                val ok = runCatching { session.verifySignedIn() }.getOrDefault(false)
                if (ok) enterApp() else {
                    state = state.copy(
                        checking = false,
                        signedIn = false,
                        showAuth = true,
                        authMessage = null,
                    )
                }
            }
        } else {
            state = state.copy(checking = false, showAuth = true)
        }
    }

    // ---------------------------------------------------------------- auth

    /**
     * Called by the login WebView when the cookie changes (or when the user taps Continue).
     * The app UI is only opened after the server confirms the session is fully signed in:
     * a session cookie can already exist while the email code / security check is pending.
     */
    fun verifyLogin(manual: Boolean = false) {
        if (state.verifying || state.signedIn) return
        if (!session.hasSession()) {
            state = state.copy(
                authMessage = null,
                error = if (manual) "No session yet — finish signing in on the page." else state.error,
            )
            return
        }
        // Automatic polls are throttled so a pending verification is not hammered.
        val now = SystemClock.elapsedRealtime()
        if (!manual && now - lastLoginCheck < 2500) return
        lastLoginCheck = now

        state = state.copy(
            verifying = true,
            error = null,
            authMessage = if (manual) "Checking your sign-in…"
            else "Security verification in progress — waiting for the site to finish signing you in…",
        )

        viewModelScope.launch {
            val ok = runCatching { session.verifySignedIn() }.getOrDefault(false)
            if (ok) {
                enterApp()
            } else {
                state = state.copy(
                    verifying = false,
                    authMessage = "Still waiting for the site to finish signing you in " +
                        "(email code / security check)…",
                    error = if (manual) "Not signed in yet. Finish the steps on the page above, then tap Continue." else null,
                )
            }
        }
    }

    /** Kept for the Continue button in the login screen. */
    fun onWebSignedIn() = verifyLogin(manual = true)

    private fun enterApp() {
        val start = state.startTab.coerceIn(0, 4)
        state = state.copy(
            verifying = false,
            showAuth = false,
            signedIn = true,
            checking = false,
            authMessage = null,
            error = null,
            info = null,
            tab = start,
            appLocked = state.appLockEnabled,
        )
        loadExclusives()
        loadHomeTorrents(reset = true)
        if (start == 3) loadForums()
        if (start == 2) search(reset = true)
        loadProfile()
        refreshUnreadCount()
        maybeCheckUpdate()
        if (state.backgroundChecks) {
            BackgroundRefresh.schedule(getApplication())
            BackgroundRefresh.syncNow(getApplication())
        }
        pendingDeepLink?.let { destination ->
            pendingDeepLink = null
            openDeepDestination(destination)
        }
    }

    // ---------------------------------------------------------------- deep links & app lock

    /** Called with the launch intent and every new intent while the activity is alive. */
    fun handleShareIntent(intent: Intent?) {
        val destination = DeepLinks.parseIntent(intent) ?: return
        if (!state.signedIn || state.showAuth) {
            pendingDeepLink = destination
        } else {
            openDeepDestination(destination)
        }
    }

    fun handleDeepLink(uri: android.net.Uri?) {
        val destination = DeepLinks.parseUri(uri) ?: return
        if (!state.signedIn || state.showAuth) pendingDeepLink = destination
        else openDeepDestination(destination)
    }

    private fun openDeepDestination(destination: DeepDestination) {
        // A link, shortcut or notification opens a fresh destination over the tab;
        // close whatever detail/overlay was already on screen first.
        state = state.copy(
            showProfile = false,
            viewingUserId = "",
            viewedProfile = null,
            viewedProfileLoading = false,
            viewedFromProfile = false,
            torrentDetail = null,
            torrentDetailId = "",
            torrentDetailLoading = false,
            torrentDetailOffline = false,
            forumTopicId = "",
            forumTopic = null,
            forumTopicLoading = false,
            forumId = "",
            forumBoard = null,
            forumBoardLoading = false,
            mediaDetail = null,
            mediaDetailId = "",
            mediaDetailLoading = false,
            filmographyOpen = false,
            filmographyActive = false,
            watchlistsOpen = false,
            featuredOpen = false,
            overlay = null,
            error = null,
        )
        when (destination) {
            is DeepDestination.Torrent -> {
                state = state.copy(tab = 1, overlay = null, showProfile = false)
                openTorrent(destination.id)
            }
            is DeepDestination.ForumTopic -> {
                state = state.copy(tab = 3, overlay = null, showProfile = false)
                openForumTopic(destination.id, "")
            }
            is DeepDestination.Media -> {
                state = state.copy(tab = 1, overlay = null, showProfile = false)
                openMediaDetail(destination.kind, destination.id)
            }
            is DeepDestination.Search -> {
                state = state.copy(
                    tab = 2,
                    query = destination.query,
                    showProfile = false,
                    overlay = null,
                )
                search(reset = true)
            }
            DeepDestination.SearchTab -> {
                state = state.copy(showProfile = false, overlay = null)
                selectTab(2)
            }
            DeepDestination.Bookmarks -> openBookmarks()
            DeepDestination.Hnr -> openHnr()
            DeepDestination.Mailbox -> openMailbox()
            DeepDestination.Seedbonus -> openSeedbonus()
            DeepDestination.Notifications -> openNotifications()
            DeepDestination.MyDownloads -> openMyDownloads()
        }
    }

    fun lockIfNeeded() {
        if (state.signedIn && state.appLockEnabled && !state.showAuth) {
            state = state.copy(appLocked = true, appLockError = null)
        }
    }

    fun lockApp() {
        if (state.appLockEnabled) state = state.copy(appLocked = true, appLockError = null)
    }

    fun unlockApp() {
        state = state.copy(appLocked = false, appLockError = null)
    }

    fun setAppLockError(message: String?) {
        state = state.copy(appLockError = message)
    }

    fun openAuth() {
        state = state.copy(showAuth = true, error = null, authMessage = null)
    }

    fun closeAuth() {
        if (state.signedIn) state = state.copy(showAuth = false)
    }

    fun signOut() {
        viewModelScope.launch {
            BackgroundRefresh.cancel(getApplication())
            BackgroundRefresh.reset(getApplication())
            pendingDeepLink = null
            session.signOut()
            val old = state
            state = UiState(
                checking = false,
                showAuth = true,
                themeMode = old.themeMode,
                fontScale = old.fontScale,
                dataSaver = old.dataSaver,
                backgroundChecks = old.backgroundChecks,
                dynamicColor = old.dynamicColor,
                amoledDark = old.amoledDark,
                startTab = old.startTab,
                language = old.language,
                searchScope = old.searchScope,
                appLockEnabled = old.appLockEnabled,
                localDownloads = old.localDownloads,
                cacheSize = old.cacheSize,
            )
        }
    }

    // ---------------------------------------------------------------- tabs

    fun selectTab(index: Int) {
        if (state.tab == index) {
            when (index) {
                0 -> loadExclusives(force = true)
                1 -> when (state.hubTab) {
                    0 -> loadHomeTorrents(reset = true)
                    else -> loadMedia(reset = true)
                }
                3 -> loadForums(force = true)
            }
            return
        }
        state = state.copy(
            tab = index,
            showProfile = false,
        )
        when (index) {
            0 -> loadExclusives(force = true)
            1 -> if (state.hubTab == 0) {
                loadHomeTorrents(reset = state.homeTorrents.isEmpty())
            } else {
                loadMedia(reset = state.mediaItems.isEmpty())
            }
            2 -> if (!state.busy && !state.searched) search(reset = true)
            3 -> loadForums()
            else -> Unit
        }
    }

    // ---------------------------------------------------------------- exclusives

    fun loadExclusives(force: Boolean = false) {
        if (state.exclusivesLoading) return
        if (!force && state.exclusivesLoaded && state.exclusives.isNotEmpty()) return
        state = state.copy(exclusivesLoading = true, error = null)
        viewModelScope.launch {
            runCatching { session.exclusives() }
                .onSuccess { items ->
                    state = state.copy(
                        exclusives = items,
                        exclusivesLoading = false,
                        exclusivesLoaded = true,
                    )
                }
                .onFailure { failure ->
                    state = state.copy(exclusivesLoading = false)
                    report(failure)
                }
        }
    }

    // ---------------------------------------------------------------- browse hub

    fun selectHubTab(index: Int) {
        if (state.hubTab == index) {
            if (index == 0) loadHomeTorrents(reset = true) else loadMedia(reset = true)
            return
        }
        val kind = if (index == 1) Tbd.MediaKind.MOVIE else Tbd.MediaKind.TV
        val reloadMedia = index != 0 &&
            (state.mediaKind != kind || !state.mediaLoaded)
        state = state.copy(
            hubTab = index,
            mediaKind = if (index == 0) state.mediaKind else kind,
        )
        if (index == 0) {
            if (!state.homeLoaded || state.homeTorrents.isEmpty()) loadHomeTorrents(reset = state.homeTorrents.isEmpty())
        } else if (reloadMedia) {
            loadMedia(reset = true)
        }
    }

    fun setHomeFilter(filter: Tbd.HomeFilter) {
        if (state.homeFilter == filter) return
        state = state.copy(homeFilter = filter)
        loadHomeTorrents(reset = true)
    }

    fun setHomeCategory(category: String) {
        val next = when {
            category.isBlank() -> emptySet()
            category in state.homeCategories -> state.homeCategories - category
            else -> state.homeCategories + category
        }
        if (next == state.homeCategories) return
        state = state.copy(homeCategories = next)
        loadHomeTorrents(reset = true)
    }

    fun setHomeQuery(value: String) {
        state = state.copy(homeQuery = value)
        loadHomeTorrents(reset = true)
    }

    fun toggleHomeFreeleech() {
        state = state.copy(homeFreeleech = !state.homeFreeleech)
        loadHomeTorrents(reset = true)
    }

    fun toggleHomeInternal() {
        state = state.copy(homeInternal = !state.homeInternal)
        loadHomeTorrents(reset = true)
    }

    fun toggleHomeActive() {
        state = state.copy(homeActive = !state.homeActive)
        loadHomeTorrents(reset = true)
    }

    fun clearHomeFilters() {
        state = state.copy(
            homeQuery = "",
            homeCategories = emptySet(),
            homeFreeleech = false,
            homeInternal = false,
            homeActive = false,
            homeFilter = Tbd.HomeFilter.ALL,
        )
        loadHomeTorrents(reset = true)
    }

    fun loadHomeTorrents(reset: Boolean = true, keepContent: Boolean = false) {
        if (!reset && (state.homeLoading || !state.homeHasNext)) return
        if (reset) {
            homeJob?.cancel()
            homeToken++
        }
        val token = homeToken
        val page = if (reset) 1 else state.homePage + 1
        val filter = state.homeFilter
        val categories = state.homeCategories
        val query = state.homeQuery
        val freeleech = state.homeFreeleech
        val internal = state.homeInternal
        val active = state.homeActive
        val clear = reset && !keepContent
        state = state.copy(
            homeLoading = true,
            error = null,
            homeTorrents = if (clear) emptyList() else state.homeTorrents,
            homePage = if (clear) 1 else state.homePage,
            homeHasNext = if (clear) false else state.homeHasNext,
        )

        homeJob = viewModelScope.launch {
            val outcome = runCatching {
                session.homeTorrents(
                    filter = filter,
                    categories = categories,
                    page = page,
                    query = query,
                    freeleech = freeleech,
                    internalOnly = internal,
                    activeOnly = active,
                )
            }
            if (token != homeToken) return@launch
            outcome
                .onSuccess { result ->
                    state = state.copy(
                        homeLoading = false,
                        homeTorrents = if (reset) result.items
                        else (state.homeTorrents + result.items).distinctBy { it.id },
                        homePage = result.page,
                        homeHasNext = result.hasNext,
                        homeLoaded = true,
                    )
                }
                .onFailure { failure ->
                    state = state.copy(homeLoading = false)
                    report(failure)
                }
        }
    }

    // ---------------------------------------------------------------- discover

    fun setMediaModule(module: Tbd.MediaModule) {
        if (state.mediaModule == module) return
        state = state.copy(mediaModule = module)
        loadMedia(reset = true)
    }

    fun applyMediaFilter(filter: Tbd.MediaFilter) {
        state = state.copy(mediaFilter = filter, mediaModule = Tbd.MediaModule.FILTER)
        loadMedia(reset = true)
    }

    fun clearMediaFilter() {
        state = state.copy(mediaFilter = Tbd.MediaFilter(), mediaModule = Tbd.MediaModule.NEW)
        loadMedia(reset = true)
    }

    fun loadMedia(reset: Boolean = true, keepContent: Boolean = false) {
        if (!reset && (state.mediaLoading || !state.mediaHasNext)) return
        if (reset) {
            mediaJob?.cancel()
            mediaToken++
        }
        val token = mediaToken
        val kind = state.mediaKind
        val module = state.mediaModule
        val filter = state.mediaFilter
        val page = if (reset) 1 else state.mediaPage + 1
        val clear = reset && !keepContent
        state = state.copy(
            mediaLoading = true,
            error = null,
            mediaItems = if (clear) emptyList() else state.mediaItems,
            mediaPage = if (clear) 1 else state.mediaPage,
            mediaHasNext = if (clear) false else state.mediaHasNext,
        )
        mediaJob = viewModelScope.launch {
            val outcome = runCatching { session.media(kind, module, page, filter) }
            if (token != mediaToken) return@launch
            outcome
                .onSuccess { result ->
                    state = state.copy(
                        mediaLoading = false,
                        mediaItems = if (reset) result.items
                        else (state.mediaItems + result.items).distinctBy { it.id },
                        mediaTitle = result.title,
                        mediaPage = result.page,
                        mediaHasNext = result.hasNext,
                        mediaLoaded = true,
                    )
                }
                .onFailure { failure ->
                    state = state.copy(mediaLoading = false)
                    report(failure)
                }
        }
    }

    fun openMediaDetail(
        kind: Tbd.MediaKind,
        id: String,
        keepFilmography: Boolean = false,
    ) {
        if (state.mediaDetailLoading && state.mediaDetailId == id) return
        state = state.copy(
            tab = 1,
            mediaDetail = null,
            mediaDetailId = id,
            mediaDetailKind = kind,
            mediaDetailLoading = true,
            filmographyOpen = if (keepFilmography) state.filmographyOpen else false,
            filmographyActive = false,
            filmographyUrl = if (keepFilmography) state.filmographyUrl else "",
            error = null,
        )
        viewModelScope.launch {
            runCatching { session.mediaDetail(kind, id) }
                .onSuccess { detail ->
                    if (state.mediaDetailId != id) return@onSuccess
                    state = state.copy(mediaDetail = detail, mediaDetailLoading = false)
                }
                .onFailure { failure ->
                    if (state.mediaDetailId != id) return@onFailure
                    state = state.copy(mediaDetailLoading = false)
                    report(failure)
                }
        }
    }

    fun retryMediaDetail() {
        val id = state.mediaDetailId
        if (id.isNotBlank() && !state.mediaDetailLoading) {
            openMediaDetail(state.mediaDetailKind, id, keepFilmography = true)
        }
    }

    fun closeMediaDetail() {
        state = state.copy(
            mediaDetail = null,
            mediaDetailId = "",
            mediaDetailLoading = false,
        )
    }

    fun openFilmography(kind: Tbd.MediaKind, title: String, url: String) {
        if (url.isBlank()) return
        state = state.copy(
            filmographyOpen = true,
            filmographyActive = true,
            filmographyUrl = url,
            filmographyTitle = title,
            filmographyKind = kind,
            filmographyItems = emptyList(),
            filmographyPage = 1,
            filmographyHasNext = false,
            filmographyLoading = false,
            error = null,
        )
        loadFilmography(reset = true)
    }

    fun loadFilmography(reset: Boolean = true, keepContent: Boolean = false) {
        if (state.filmographyUrl.isBlank()) return
        if (!reset && (state.filmographyLoading || !state.filmographyHasNext)) return
        if (reset) {
            filmographyJob?.cancel()
            filmographyToken++
        }
        val token = filmographyToken
        val url = state.filmographyUrl
        val kind = state.filmographyKind
        val page = if (reset) 1 else state.filmographyPage + 1
        val clear = reset && !keepContent
        state = state.copy(
            filmographyLoading = true,
            filmographyItems = if (clear) emptyList() else state.filmographyItems,
            filmographyPage = if (clear) 1 else state.filmographyPage,
            filmographyHasNext = if (clear) false else state.filmographyHasNext,
            error = null,
        )
        filmographyJob = viewModelScope.launch {
            val outcome = runCatching { session.mediaListUrl(kind, url, page) }
            if (token != filmographyToken) return@launch
            outcome
                .onSuccess { result ->
                    state = state.copy(
                        filmographyLoading = false,
                        filmographyItems = if (reset) result.items
                        else (state.filmographyItems + result.items).distinctBy { it.id },
                        filmographyPage = result.page,
                        filmographyHasNext = result.hasNext,
                    )
                }
                .onFailure { failure ->
                    state = state.copy(filmographyLoading = false)
                    report(failure)
                }
        }
    }

    fun closeFilmography() {
        state = state.copy(
            filmographyOpen = false,
            filmographyActive = false,
            filmographyUrl = "",
            filmographyTitle = "",
            filmographyItems = emptyList(),
            filmographyLoading = false,
        )
    }

    // ---------------------------------------------------------------- watchlists

    fun openWatchlists(kind: Tbd.MediaKind, keepContent: Boolean = false) {
        state = state.copy(
            tab = 1,
            watchlistsOpen = true,
            watchlistKind = kind,
            watchlists = if (keepContent && kind == state.watchlistKind) state.watchlists else null,
            watchlistsLoading = true,
            watchlistsOffline = false,
            error = null,
        )
        viewModelScope.launch {
            runCatching { session.watchlists(kind) }
                .onSuccess { result ->
                    if (kind != state.watchlistKind || !state.watchlistsOpen) {
                        state = state.copy(watchlistsLoading = false)
                        return@onSuccess
                    }
                    state = state.copy(
                        watchlists = result.value,
                        watchlistsLoading = false,
                        watchlistsOffline = result.offline,
                        cacheSize = computeCacheSize(),
                        error = if (result.offline) {
                            "Offline copy — could not reach TorrentBD. Pull down to refresh."
                        } else null,
                    )
                }
                .onFailure { failure ->
                    state = state.copy(watchlistsLoading = false)
                    report(failure)
                }
        }
    }

    fun retryWatchlists() {
        if (!state.watchlistsLoading) openWatchlists(state.watchlistKind)
    }

    fun closeWatchlists() {
        state = state.copy(
            watchlistsOpen = false,
            watchlists = null,
            watchlistsLoading = false,
        )
    }

    // ---------------------------------------------------------------- featured archive

    fun openFeatured(previous: Boolean = false, keepContent: Boolean = false) {
        state = state.copy(
            featuredOpen = true,
            featuredPrevious = previous,
            featured = if (keepContent && previous == state.featuredPrevious) state.featured else null,
            featuredLoading = true,
            error = null,
        )
        viewModelScope.launch {
            runCatching { session.featured(previous) }
                .onSuccess { items ->
                    if (previous != state.featuredPrevious || !state.featuredOpen) {
                        state = state.copy(featuredLoading = false)
                        return@onSuccess
                    }
                    state = state.copy(featured = items, featuredLoading = false)
                }
                .onFailure { failure ->
                    state = state.copy(featuredLoading = false)
                    report(failure)
                }
        }
    }

    fun setFeaturedPrevious(previous: Boolean) {
        if (state.featuredPrevious == previous && state.featured != null) return
        openFeatured(previous)
    }

    fun retryFeatured() {
        if (!state.featuredLoading) openFeatured(state.featuredPrevious)
    }

    fun closeFeatured() {
        state = state.copy(
            featuredOpen = false,
            featured = null,
            featuredLoading = false,
        )
    }

    // ---------------------------------------------------------------- torrent details

    fun openTorrent(id: String) {
        if (state.torrentDetailLoading) return
        // Open the detail route straight away so its loading screen replaces the tap
        // immediately; the page data arrives into the already-open screen.
        state = state.copy(
            torrentDetail = null,
            torrentDetailId = id,
            torrentDetailLoading = true,
            torrentDetailOffline = false,
            comments = emptyList(),
            commentsPage = 1,
            commentsHasNext = false,
            commentsTotal = null,
            commentsLoading = false,
            bbPreview = null,
            bbPreviewLoading = false,
            error = null,
        )
        viewModelScope.launch {
            runCatching { session.torrentDetail(id) }
                .onSuccess { result ->
                    if (state.torrentDetailId != id) return@onSuccess
                    val detail = result.value
                    state = state.copy(
                        torrentDetail = detail,
                        torrentDetailLoading = false,
                        torrentDetailOffline = result.offline,
                        cacheSize = computeCacheSize(),
                        error = if (result.offline) {
                            "Offline copy — comments and actions need a connection. Pull down to refresh."
                        } else null,
                    )
                    rememberRecent(
                        RecentItem(
                            kind = RecentKind.TORRENT,
                            id = id,
                            title = detail.title,
                            subtitle = detail.sections.firstOrNull()?.title.orEmpty(),
                            url = Tbd.torrentDetailUrl(id),
                        ),
                    )
                    if (!result.offline) loadComments(id, page = 1, reset = true)
                }
                .onFailure { failure ->
                    if (state.torrentDetailId != id) return@onFailure
                    state = state.copy(torrentDetailLoading = false)
                    report(failure)
                }
        }
    }

    fun retryTorrent() {
        val id = state.torrentDetailId
        if (id.isNotBlank() && !state.torrentDetailLoading) openTorrent(id)
    }

    /** Pull-to-refresh on a detail page: keeps the current copy visible while reloading. */
    fun refreshTorrent() {
        val id = state.torrentDetailId
        if (id.isBlank() || state.torrentDetailLoading) return
        state = state.copy(torrentDetailLoading = true, error = null)
        viewModelScope.launch {
            runCatching { session.torrentDetail(id) }
                .onSuccess { result ->
                    if (state.torrentDetailId != id) return@onSuccess
                    val detail = result.value
                    state = state.copy(
                        torrentDetail = detail,
                        torrentDetailLoading = false,
                        torrentDetailOffline = result.offline,
                        cacheSize = computeCacheSize(),
                        error = if (result.offline) {
                            "Still offline — showing the saved copy. Pull down to try again."
                        } else null,
                    )
                    if (!result.offline) loadComments(id, page = 1, reset = true, force = true)
                }
                .onFailure { failure ->
                    if (state.torrentDetailId != id) return@onFailure
                    state = state.copy(torrentDetailLoading = false)
                    if (state.torrentDetail != null) {
                        state = state.copy(error = "Could not refresh (${failure.message ?: "offline"}).")
                    } else report(failure)
                }
        }
    }

    fun closeTorrent() {
        state = state.copy(
            torrentDetail = null,
            torrentDetailId = "",
            torrentDetailLoading = false,
            torrentDetailOffline = false,
            comments = emptyList(),
            commentsPage = 1,
            commentsHasNext = false,
            commentsTotal = null,
            commentsLoading = false,
            bbPreview = null,
            bbPreviewLoading = false,
        )
    }

    // ---------------------------------------------------------------- account

    fun loadProfile(force: Boolean = false) {
        if (state.profileLoading) return
        if (!force && state.profile != null) return
        state = state.copy(profileLoading = true)
        viewModelScope.launch {
            runCatching { session.account() }
                .onSuccess { profile ->
                    state = state.copy(profile = profile, profileLoading = false)
                }
                .onFailure { failure ->
                    state = state.copy(profileLoading = false)
                    report(failure)
                }
        }
    }

    fun openProfile() {
        // Profile is a root destination: close any detail/overlay above it so tapping the
        // avatar always lands on the profile, then load a fresh snapshot.
        state = state.copy(
            showProfile = true,
            overlay = null,
            torrentDetail = null,
            torrentDetailId = "",
            torrentDetailLoading = false,
            forumTopic = null,
            forumTopicId = "",
            forumTopicLoading = false,
            forumTitle = "",
            forumId = "",
            forumBoard = null,
            forumBoardLoading = false,
            mediaDetail = null,
            mediaDetailId = "",
            mediaDetailLoading = false,
            filmographyOpen = false,
            filmographyActive = false,
            watchlistsOpen = false,
            featuredOpen = false,
            comments = emptyList(),
            commentsLoading = false,
            viewingUserId = "",
            viewedProfile = null,
            viewedProfileLoading = false,
            viewedFromProfile = false,
            profile = null,
            error = null,
        )
        loadProfile(force = true)
    }

    fun closeProfile() {
        val keepProfile = state.viewingUserId.isNotBlank() && state.viewedFromProfile
        state = state.copy(
            showProfile = keepProfile,
            viewingUserId = "",
            viewedProfile = null,
            viewedProfileLoading = false,
            viewedFromProfile = false,
        )
    }

    /** Opens another member's (or the signed-in user's) profile from an uploader link. */
    fun openUser(id: String) {
        if (id.isBlank() || id == state.profile?.userId.orEmpty()) {
            openProfile()
            return
        }
        // Keep the signed-in user's own profile (and top-bar avatar) untouched.
        state = state.copy(
            showProfile = true,
            viewingUserId = id,
            viewedProfile = null,
            viewedProfileLoading = true,
            viewedFromProfile = state.showProfile,
            error = null,
        )
        viewModelScope.launch {
            runCatching { session.userProfile(id) }
                .onSuccess { member ->
                    if (!state.showProfile || state.viewingUserId != id) return@onSuccess
                    state = state.copy(viewedProfile = member, viewedProfileLoading = false)
                }
                .onFailure { failure ->
                    if (state.viewingUserId != id) return@onFailure
                    state = state.copy(viewedProfileLoading = false)
                    report(failure)
                }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        if (state.themeMode == mode) return
        state = state.copy(themeMode = mode)
        prefs.edit().putString("theme_mode", mode.name).apply()
    }

    fun setFontScale(scale: Float) {
        val clamped = scale.coerceIn(0.85f, 1.35f)
        if (state.fontScale == clamped) return
        state = state.copy(fontScale = clamped)
        prefs.edit().putFloat("font_scale", clamped).apply()
    }

    // ---------------------------------------------------------------- forums

    fun loadForums(force: Boolean = false) {
        if (state.forumsLoading) return
        if (!force && state.forumsLoaded && state.forums != null) return
        state = state.copy(forumsLoading = true, error = null)
        viewModelScope.launch {
            runCatching { session.forums() }
                .onSuccess { page ->
                    state = state.copy(
                        forums = page,
                        forumsLoading = false,
                        forumsLoaded = true,
                    )
                }
                .onFailure { failure ->
                    state = state.copy(forumsLoading = false)
                    report(failure)
                }
        }
    }

    fun openForum(id: String, title: String) {
        if (state.forumBoardLoading && state.forumId == id) return
        state = state.copy(
            forumTopic = null,
            forumTopicId = "",
            forumTopicLoading = false,
            forumBoard = null,
            forumBoardLoading = true,
            forumTitle = title,
            forumId = id,
            bbPreview = null,
            bbPreviewLoading = false,
            error = null,
        )
        viewModelScope.launch {
            runCatching { session.forumBoard(id) }
                .onSuccess { board ->
                    if (state.forumId != id) return@onSuccess
                    state = state.copy(forumBoard = board, forumBoardLoading = false)
                }
                .onFailure { failure ->
                    if (state.forumId != id) return@onFailure
                    state = state.copy(forumBoardLoading = false)
                    report(failure)
                }
        }
    }

    fun closeForumBoard() {
        state = state.copy(
            forumBoard = null,
            forumTopic = null,
            forumBoardLoading = false,
            forumTitle = "",
            forumId = "",
            forumTopicId = "",
            bbPreview = null,
            bbPreviewLoading = false,
        )
    }

    fun openForumTopic(id: String, title: String) {
        if (state.forumTopicLoading && state.forumTopicId == id) return
        state = state.copy(
            forumTopic = null,
            forumTopicLoading = true,
            forumTitle = title,
            forumTopicId = id,
            bbPreview = null,
            bbPreviewLoading = false,
            error = null,
        )
        viewModelScope.launch {
            runCatching { session.forumTopic(id) }
                .onSuccess { topic ->
                    if (state.forumTopicId != id) return@onSuccess
                    state = state.copy(forumTopic = topic, forumTopicLoading = false)
                    rememberRecent(
                        RecentItem(
                            kind = RecentKind.TOPIC,
                            id = id,
                            title = topic.title.ifBlank { title }.ifBlank { "Forum topic" },
                            subtitle = "Forum topic",
                            url = Tbd.forumTopicUrl(id),
                        ),
                    )
                }
                .onFailure { failure ->
                    if (state.forumTopicId != id) return@onFailure
                    state = state.copy(forumTopicLoading = false)
                    report(failure)
                }
        }
    }

    fun closeForumTopic() {
        state = state.copy(
            forumTopic = null,
            forumTopicLoading = false,
            forumTopicId = "",
            forumTitle = state.forumBoard?.title.orEmpty(),
            bbPreview = null,
            bbPreviewLoading = false,
        )
    }

    fun retryForumBoard() {
        val id = state.forumId
        if (id.isNotBlank()) openForum(id, state.forumTitle)
    }

    fun retryForumTopic() {
        val id = state.forumTopicId
        if (id.isNotBlank()) openForumTopic(id, state.forumTitle)
    }

    // ---------------------------------------------------------------- search

    fun setQuery(value: String) {
        state = state.copy(query = value)
    }

    fun setSearchScope(scope: Tbd.SearchScope) {
        if (state.searchScope == scope) return
        state = state.copy(
            searchScope = scope,
            searchFilters = SearchFilters(),
            searchTorrents = emptyList(),
            searchMedia = emptyList(),
            searchTopics = emptyList(),
            searchFaqs = emptyList(),
            searchUsers = emptyList(),
            total = null,
            page = 1,
            hasNext = false,
            searched = false,
        )
        if (state.query.isNotBlank()) search(reset = true)
    }

    fun updateSearchFilters(filters: SearchFilters) {
        state = state.copy(searchFilters = filters)
        search(reset = true)
    }

    fun clearSearchFilters() {
        state = state.copy(searchFilters = SearchFilters())
        search(reset = true)
    }

    fun applySearchHistory(query: String) {
        state = state.copy(query = query)
        search(reset = true)
    }

    fun clearSearchHistory() {
        state = state.copy(searchHistory = emptyList())
        prefs.edit().remove("search_history").apply()
    }

    fun search(reset: Boolean = true, keepContent: Boolean = false) {
        if (!reset && state.busy) return
        if (reset) {
            searchJob?.cancel()
            searchToken++
        }
        val token = searchToken
        val page = if (reset) 1 else state.page + 1
        val scope = state.searchScope
        val filters = state.searchFilters
        val query = state.query
        val clear = reset && !keepContent
        if (clear && query.isNotBlank()) rememberSearch(query)
        state = state.copy(
            busy = true,
            error = null,
            info = null,
            searchTorrents = if (clear) emptyList() else state.searchTorrents,
            searchMedia = if (clear) emptyList() else state.searchMedia,
            searchTopics = if (clear) emptyList() else state.searchTopics,
            searchFaqs = if (clear) emptyList() else state.searchFaqs,
            searchUsers = if (clear) emptyList() else state.searchUsers,
            total = if (clear) null else state.total,
            page = if (clear) 1 else state.page,
            hasNext = if (clear) false else state.hasNext,
        )

        searchJob = viewModelScope.launch {
            val outcome = runCatching {
                session.search(scope = scope, query = query, page = page, filters = filters)
            }
            if (token != searchToken) return@launch
            outcome.onSuccess { result ->
                state = state.copy(
                    busy = false,
                    signedIn = true,
                    showAuth = false,
                    searchTorrents = if (scope == Tbd.SearchScope.TORRENTS) {
                        if (reset) result.torrents else (state.searchTorrents + result.torrents).distinctBy { it.id }
                    } else state.searchTorrents,
                    searchMedia = if (scope == Tbd.SearchScope.MOVIES || scope == Tbd.SearchScope.SERIES) {
                        if (reset) result.media else (state.searchMedia + result.media).distinctBy { it.id }
                    } else state.searchMedia,
                    searchTopics = if (scope == Tbd.SearchScope.FORUMS) {
                        if (reset) result.topics else (state.searchTopics + result.topics).distinctBy { it.topicId }
                    } else state.searchTopics,
                    searchFaqs = if (scope == Tbd.SearchScope.FAQ) result.faqs else state.searchFaqs,
                    searchUsers = if (scope == Tbd.SearchScope.USERS) result.users else state.searchUsers,
                    total = result.total,
                    page = page,
                    hasNext = result.hasNext,
                    searched = true,
                )
            }.onFailure { failure ->
                state = state.copy(
                    busy = false,
                    searched = if (reset) true else state.searched,
                )
                report(failure)
            }
        }
    }

    private fun rememberSearch(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        val next = (listOf(clean) + state.searchHistory.filterNot { it.equals(clean, true) }).take(12)
        state = state.copy(searchHistory = next)
        prefs.edit().putString("search_history", next.joinToString("\n")).apply()
    }

    fun nextPage() {
        if (state.hasNext) search(reset = false)
    }

    fun jumpToFirstPage() {
        if (state.page > 1) search(reset = true)
    }

    // ---------------------------------------------------------------- save images

    fun saveImage(url: String) {
        if (url.isBlank()) return
        viewModelScope.launch {
            runCatching { session.downloadImage(url) }
                .onSuccess { location -> state = state.copy(info = "Image saved to $location") }
                .onFailure { failure -> state = state.copy(error = "Could not save image: ${failure.message}") }
        }
    }

    // ---------------------------------------------------------------- downloads

    fun download(id: String, title: String) {
        if (state.busy) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                getApplication(),
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingDownload = id to title
            state = state.copy(
                storagePermissionRequest = true,
                info = "Allow storage access to save the .torrent in your Downloads folder.",
            )
            return
        }
        doDownload(id, title)
    }

    fun consumeStoragePermissionRequest() {
        state = state.copy(storagePermissionRequest = false)
    }

    fun onStoragePermissionResult(granted: Boolean) {
        val pending = pendingDownload
        pendingDownload = null
        state = state.copy(storagePermissionRequest = false)
        if (granted && pending != null) {
            doDownload(pending.first, pending.second)
        } else if (!granted) {
            state = state.copy(
                error = "Storage permission was denied, so the file could not be saved to Downloads.",
            )
        }
    }

    private fun doDownload(id: String, title: String) {
        if (state.busy) return
        state = state.copy(busy = true, downloadingId = id, error = null, info = null)
        viewModelScope.launch {
            runCatching {
                val (name, bytes) = session.downloadPayload(id, title)
                AppDownloads.save(getApplication(), id, title, name, bytes)
            }
                .onSuccess { saved ->
                    state = state.copy(
                        busy = false,
                        downloadingId = "",
                        localDownloads = AppDownloads.load(getApplication()),
                        info = "Saved to ${saved.location}",
                    )
                }
                .onFailure { failure ->
                    state = state.copy(
                        busy = false,
                        downloadingId = "",
                        error = "Download failed: ${failure.message}",
                    )
                }
        }
    }

    fun openMyDownloads() {
        state = state.copy(
            overlay = Overlay.MyDownloads,
            localDownloads = AppDownloads.load(getApplication()),
            cacheSize = computeCacheSize(),
            error = null,
        )
    }

    fun refreshLocalDownloads() {
        state = state.copy(
            localDownloads = AppDownloads.load(getApplication()),
            cacheSize = computeCacheSize(),
        )
    }

    /** Opens a saved torrent's detail page from My downloads, leaving the overlay. */
    fun openLocalDownloadDetail(id: String) {
        state = state.copy(tab = 1, overlay = null, showProfile = false, error = null)
        openTorrent(id)
    }

    fun removeLocalDownload(id: String) {
        AppDownloads.remove(getApplication(), id)
        state = state.copy(
            localDownloads = AppDownloads.load(getApplication()),
            info = "Removed from My downloads. The saved file stays in Download/TBDdroid.",
        )
    }

    fun refreshCacheSize() {
        state = state.copy(cacheSize = computeCacheSize())
    }

    fun clearCache() {
        OfflineCache.clear(getApplication())
        val editor = prefs.edit()
        prefs.all.keys.filter { it.startsWith("ref_cache_") }.forEach { editor.remove(it) }
        editor.apply()
        state = state.copy(
            cacheSize = computeCacheSize(),
            info = "Cached torrents, bookmarks, watchlists and reference pages cleared.",
        )
    }

    fun dismissMessage() {
        state = state.copy(info = null, error = null)
    }

    /** Auto-dismiss for the success banner, without clearing a newer error. */
    fun dismissInfo(message: String) {
        if (state.info == message) state = state.copy(info = null)
    }

    // ---------------------------------------------------------------- 0.11.0 personal shelf

    fun openBookmarks() {
        state = state.copy(overlay = Overlay.Bookmarks, error = null)
        loadBookmarks(force = true)
    }

    fun loadBookmarks(force: Boolean = false) {
        if (state.bookmarksLoading) return
        if (!force && state.bookmarks != null) return
        state = state.copy(bookmarksLoading = true)
        viewModelScope.launch {
            runCatching { session.bookmarks() }
                .onSuccess { result ->
                    state = state.copy(
                        bookmarks = result.value,
                        bookmarksLoading = false,
                        bookmarksOffline = result.offline,
                        cacheSize = computeCacheSize(),
                        error = if (result.offline) {
                            "Offline copy — could not reach TorrentBD. Pull down to refresh."
                        } else null,
                    )
                }
                .onFailure { failure ->
                    state = state.copy(bookmarksLoading = false)
                    report(failure)
                }
        }
    }

    fun openDownloadHistory() {
        state = state.copy(overlay = Overlay.DownloadHistory, error = null)
        loadDownloadHistory(reset = true)
    }

    fun setDownloadHistoryQuery(query: String) {
        state = state.copy(downloadHistoryQuery = query)
    }

    fun loadDownloadHistory(reset: Boolean = true, keepContent: Boolean = false) {
        if (!reset && (state.downloadHistoryLoading || !state.downloadHistoryHasNext)) return
        val page = if (reset) 1 else state.downloadHistoryPage + 1
        val query = state.downloadHistoryQuery
        val clear = reset && !keepContent
        state = state.copy(
            downloadHistoryLoading = true,
            downloadHistory = if (clear) emptyList() else state.downloadHistory,
            downloadHistoryPage = if (clear) 1 else state.downloadHistoryPage,
            downloadHistoryHasNext = if (clear) false else state.downloadHistoryHasNext,
        )
        viewModelScope.launch {
            runCatching { session.downloadHistory(query, page) }
                .onSuccess { result ->
                    if (query != state.downloadHistoryQuery) return@onSuccess
                    state = state.copy(
                        downloadHistoryLoading = false,
                        downloadHistory = if (reset) result.items
                        else (state.downloadHistory + result.items).distinctBy { it.id },
                        downloadHistoryPage = result.page,
                        downloadHistoryHasNext = result.hasNext,
                    )
                }
                .onFailure { failure ->
                    state = state.copy(downloadHistoryLoading = false)
                    report(failure)
                }
        }
    }

    fun openRecentItem(item: RecentItem) {
        when (item.kind) {
            RecentKind.TORRENT -> openTorrent(item.id)
            RecentKind.TOPIC -> openForumTopic(item.id, item.title)
            RecentKind.MEDIA -> openMediaDetail(item.mediaKind, item.id)
        }
    }

    private fun readRecentItems(): List<RecentItem> {
        val raw = prefs.getString("recent_items", "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val json = array.optJSONObject(index) ?: return@mapNotNull null
                val kind = runCatching { RecentKind.valueOf(json.optString("kind")) }.getOrNull()
                    ?: return@mapNotNull null
                val id = json.optString("id")
                val title = json.optString("title")
                if (id.isBlank() || title.isBlank()) return@mapNotNull null
                RecentItem(
                    kind = kind,
                    id = id,
                    title = title,
                    subtitle = json.optString("subtitle"),
                    mediaKind = runCatching { Tbd.MediaKind.valueOf(json.optString("mediaKind")) }
                        .getOrDefault(Tbd.MediaKind.MOVIE),
                    url = json.optString("url"),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun persistRecentItems(items: List<RecentItem>) {
        runCatching {
            val array = JSONArray()
            items.forEach { item ->
                array.put(
                    JSONObject().apply {
                        put("kind", item.kind.name)
                        put("id", item.id)
                        put("title", item.title)
                        put("subtitle", item.subtitle)
                        put("mediaKind", item.mediaKind.name)
                        put("url", item.url)
                    },
                )
            }
            prefs.edit().putString("recent_items", array.toString()).apply()
        }
    }

    private fun rememberRecent(item: RecentItem) {
        val next = (listOf(item) + state.recentItems.filterNot {
            it.kind == item.kind && it.id == item.id
        }).take(24)
        state = state.copy(recentItems = next)
        persistRecentItems(next)
    }

    // ---------------------------------------------------------------- full activity

    fun openActivity() {
        state = state.copy(overlay = Overlay.Activity, error = null)
        loadActivityFull()
    }

    fun loadActivityFull() {
        if (state.activityLoading) return
        state = state.copy(activityLoading = true, trackerLoading = true)
        viewModelScope.launch {
            runCatching { session.account() }
                .onSuccess { profile ->
                    state = state.copy(
                        activityInfo = profile.activity,
                        activityLoading = false,
                        profile = state.profile ?: profile,
                    )
                }
                .onFailure { failure ->
                    state = state.copy(activityLoading = false)
                    report(failure)
                }
            val userId = state.profile?.userId.orEmpty()
            runCatching { session.trackerStatus(userId) }
                .onSuccess { status ->
                    state = state.copy(trackerStatus = status, trackerLoading = false)
                }
                .onFailure {
                    state = state.copy(trackerLoading = false)
                }
        }
    }

    // ---------------------------------------------------------------- notifications

    fun openNotifications() {
        state = state.copy(overlay = Overlay.Notifications, error = null)
        loadNotifications()
    }

    fun setNotificationsQuery(query: String) {
        state = state.copy(notificationsQuery = query)
    }

    fun loadNotifications() {
        if (state.notificationsLoading) return
        val query = state.notificationsQuery
        state = state.copy(notificationsLoading = true)
        viewModelScope.launch {
            runCatching { session.notifications(query) }
                .onSuccess { items ->
                    if (query != state.notificationsQuery) return@onSuccess
                    state = state.copy(
                        notifications = items,
                        notificationsLoading = false,
                        unreadCount = items.count { it.unread },
                    )
                }
                .onFailure { failure ->
                    state = state.copy(notificationsLoading = false)
                    report(failure)
                }
        }
    }

    private fun refreshUnreadCount() {
        viewModelScope.launch {
            runCatching { session.notifications("") }
                .onSuccess { items ->
                    val pageUnread = items.count { it.unread }
                    val unread = if (pageUnread > 0) {
                        pageUnread
                    } else {
                        runCatching { session.pendingNotifications() }.getOrNull() ?: 0
                    }
                    state = state.copy(
                        unreadCount = unread,
                        notifications = if (state.overlay == Overlay.Notifications) {
                            items
                        } else state.notifications,
                    )
                    BackgroundRefresh.baseline(getApplication(), unread)
                }
        }
    }

    fun markAllNotificationsRead() {
        if (state.notificationsMarking) return
        val ids = state.notifications.map { it.id }
        state = state.copy(
            notificationsMarking = true,
            unreadCount = 0,
            notifications = state.notifications.map { it.copy(unread = false) },
        )
        viewModelScope.launch {
            runCatching { session.markNotificationsRead(ids) }
                .onSuccess { ok ->
                    state = state.copy(notificationsMarking = false)
                    if (ok) {
                        state = state.copy(info = "All notifications marked as read.")
                    } else {
                        state = state.copy(error = "The site did not confirm marking notifications as read.")
                    }
                }
                .onFailure { failure ->
                    state = state.copy(notificationsMarking = false)
                    report(failure)
                }
        }
    }

    // ---------------------------------------------------------------- torrent comments (read only)

    private fun loadComments(torrentId: String, page: Int, reset: Boolean, force: Boolean = false) {
        if (state.torrentDetailId != torrentId) return
        if (!reset && (state.commentsLoading || !state.commentsHasNext)) return
        if (reset && state.commentsLoading && !force) return
        state = state.copy(
            commentsLoading = true,
            comments = if (reset) emptyList() else state.comments,
            commentsPage = if (reset) 1 else state.commentsPage,
            commentsHasNext = if (reset) false else state.commentsHasNext,
        )
        viewModelScope.launch {
            runCatching { session.comments(torrentId, page) }
                .onSuccess { result ->
                    if (state.torrentDetailId != torrentId) return@onSuccess
                    state = state.copy(
                        commentsLoading = false,
                        comments = if (reset) result.items else (state.comments + result.items)
                            .distinctBy { it.id + "|" + it.author + "|" + it.body.take(60) },
                        commentsPage = result.page,
                        commentsHasNext = result.hasNext,
                        commentsTotal = result.total,
                    )
                }
                .onFailure { failure ->
                    if (state.torrentDetailId != torrentId) return@onFailure
                    state = state.copy(commentsLoading = false)
                    report(failure)
                }
        }
    }

    fun loadMoreComments() {
        val id = state.torrentDetailId
        if (id.isNotBlank() && state.commentsHasNext && !state.commentsLoading) {
            loadComments(id, state.commentsPage + 1, reset = false)
        }
    }

    fun retryComments() {
        val id = state.torrentDetailId
        if (id.isNotBlank() && !state.commentsLoading) loadComments(id, 1, reset = true)
    }

    // ---------------------------------------------------------------- requests

    fun openRequests() {
        state = state.copy(overlay = Overlay.Requests, error = null)
        loadRequests(reset = true)
    }

    fun setRequestSort(sort: Tbd.RequestSort) {
        if (state.requestSort == sort) return
        state = state.copy(requestSort = sort)
        loadRequests(reset = true)
    }

    fun setRequestQuery(query: String) {
        state = state.copy(requestQuery = query)
    }

    fun setRequestCategory(category: String) {
        if (state.requestCategory == category) return
        state = state.copy(requestCategory = category)
        loadRequests(reset = true)
    }

    fun toggleRequestMine() {
        state = state.copy(requestMineOnly = !state.requestMineOnly)
        loadRequests(reset = true)
    }

    fun loadRequests(reset: Boolean = true, keepContent: Boolean = false) {
        if (!reset && (state.requestsLoading || !state.requestHasNext)) return
        val page = if (reset) 1 else state.requestPage + 1
        val mine = if (state.requestMineOnly) state.profile?.userId.orEmpty() else ""
        val clear = reset && !keepContent
        state = state.copy(
            requestsLoading = true,
            requests = if (clear) emptyList() else state.requests,
            requestPage = if (clear) 1 else state.requestPage,
            requestHasNext = if (clear) false else state.requestHasNext,
        )
        viewModelScope.launch {
            runCatching {
                session.requests(
                    sort = state.requestSort,
                    query = state.requestQuery,
                    category = state.requestCategory,
                    mineUserId = mine,
                    page = page,
                )
            }
                .onSuccess { result ->
                    state = state.copy(
                        requestsLoading = false,
                        requests = if (reset) result.items
                        else (state.requests + result.items).distinctBy { it.id },
                        requestPage = result.page,
                        requestHasNext = result.hasNext,
                        requestCategories = if (result.categories.isNotEmpty()) {
                            result.categories
                        } else state.requestCategories,
                    )
                }
                .onFailure { failure ->
                    state = state.copy(requestsLoading = false)
                    report(failure)
                }
        }
    }

    fun openRequestDetail(id: String) {
        state = state.copy(
            overlay = Overlay.RequestDetail(id),
            requestDetail = null,
            requestDetailLoading = true,
            error = null,
        )
        viewModelScope.launch {
            runCatching { session.requestDetail(id) }
                .onSuccess { detail ->
                    if ((state.overlay as? Overlay.RequestDetail)?.id != id) return@onSuccess
                    state = state.copy(requestDetail = detail, requestDetailLoading = false)
                }
                .onFailure { failure ->
                    if ((state.overlay as? Overlay.RequestDetail)?.id != id) return@onFailure
                    state = state.copy(requestDetailLoading = false)
                    report(failure)
                }
        }
    }

    fun retryRequestDetail() {
        val overlay = state.overlay as? Overlay.RequestDetail ?: return
        if (!state.requestDetailLoading) openRequestDetail(overlay.id)
    }

    fun openReseed() {
        state = state.copy(overlay = Overlay.Reseed, error = null)
        loadReseed(reset = true)
    }

    fun loadReseed(reset: Boolean = true, keepContent: Boolean = false) {
        if (!reset && (state.reseedLoading || !state.reseedHasNext)) return
        val page = if (reset) 1 else state.reseedPage + 1
        val clear = reset && !keepContent
        state = state.copy(
            reseedLoading = true,
            reseedItems = if (clear) emptyList() else state.reseedItems,
            reseedPage = if (clear) 1 else state.reseedPage,
            reseedHasNext = if (clear) false else state.reseedHasNext,
        )
        viewModelScope.launch {
            runCatching { session.reseedRequests(page) }
                .onSuccess { result ->
                    state = state.copy(
                        reseedLoading = false,
                        reseedItems = if (reset) result.items
                        else (state.reseedItems + result.items).distinctBy { it.torrentId },
                        reseedPage = result.page,
                        reseedHasNext = result.hasNext,
                    )
                }
                .onFailure { failure ->
                    state = state.copy(reseedLoading = false)
                    report(failure)
                }
        }
    }

    // ---------------------------------------------------------------- seedbonus

    fun openSeedbonus() {
        state = state.copy(overlay = Overlay.Seedbonus, error = null)
        loadSeedbonus()
    }

    fun loadSeedbonus() {
        if (state.seedbonusLoading) return
        state = state.copy(seedbonusLoading = true)
        viewModelScope.launch {
            runCatching { session.seedbonus() }
                .onSuccess { info ->
                    state = state.copy(seedbonusInfo = info, seedbonusLoading = false)
                }
                .onFailure { failure ->
                    state = state.copy(seedbonusLoading = false)
                    report(failure)
                }
        }
    }

    fun openBonusHistory() {
        state = state.copy(overlay = Overlay.BonusHistory, error = null)
        loadBonusHistory(reset = true)
    }

    fun loadBonusHistory(reset: Boolean = true, keepContent: Boolean = false) {
        if (!reset && (state.bonusHistoryLoading || !state.bonusHistoryHasNext)) return
        val page = if (reset) 1 else state.bonusHistoryPage + 1
        val clear = reset && !keepContent
        state = state.copy(
            bonusHistoryLoading = true,
            bonusHistory = if (clear) emptyList() else state.bonusHistory,
            bonusHistoryPage = if (clear) 1 else state.bonusHistoryPage,
            bonusHistoryHasNext = if (clear) false else state.bonusHistoryHasNext,
        )
        viewModelScope.launch {
            runCatching { session.seedbonusHistory(page) }
                .onSuccess { items ->
                    state = state.copy(
                        bonusHistoryLoading = false,
                        bonusHistory = if (reset) items else (state.bonusHistory + items)
                            .distinctBy { it.date + "|" + it.type + "|" + it.points + "|" + it.effect },
                        bonusHistoryPage = page,
                        bonusHistoryHasNext = items.isNotEmpty(),
                    )
                }
                .onFailure { failure ->
                    state = state.copy(bonusHistoryLoading = false)
                    report(failure)
                }
        }
    }

    fun openBonusBreakdown() {
        state = state.copy(overlay = Overlay.BonusBreakdown, error = null)
        loadBonusBreakdown()
    }

    fun loadBonusBreakdown() {
        if (state.seedRatesLoading) return
        state = state.copy(seedRatesLoading = true)
        viewModelScope.launch {
            runCatching { session.seedbonusBreakdown() }
                .onSuccess { rates ->
                    state = state.copy(seedRates = rates, seedRatesLoading = false)
                }
                .onFailure { failure ->
                    state = state.copy(seedRatesLoading = false)
                    report(failure)
                }
        }
    }

    // ---------------------------------------------------------------- hit & run

    fun openHnr() {
        state = state.copy(overlay = Overlay.Hnr, error = null)
        loadHnr()
    }

    fun loadHnr() {
        if (state.hnrLoading) return
        state = state.copy(hnrLoading = true)
        viewModelScope.launch {
            runCatching { session.hnr() }
                .onSuccess { page ->
                    state = state.copy(hnr = page, hnrLoading = false)
                }
                .onFailure { failure ->
                    state = state.copy(hnrLoading = false)
                    report(failure)
                }
        }
    }

    // ---------------------------------------------------------------- reference hub

    fun openReference(kind: Tbd.ReferenceKind) {
        state = state.copy(
            overlay = Overlay.Reference(kind),
            referenceQuery = "",
            referenceDoc = readCachedReference(kind),
            referenceLoading = false,
            referenceOffline = false,
            error = null,
        )
        loadReference(kind)
    }

    fun setReferenceQuery(query: String) {
        state = state.copy(referenceQuery = query)
    }

    fun retryReference() {
        val overlay = state.overlay as? Overlay.Reference ?: return
        loadReference(overlay.kind)
    }

    private fun loadReference(kind: Tbd.ReferenceKind) {
        state = state.copy(referenceLoading = true, error = null)
        viewModelScope.launch {
            runCatching { session.reference(kind) }
                .onSuccess { doc ->
                    cacheReference(kind, doc)
                    if (state.overlay == Overlay.Reference(kind)) {
                        state = state.copy(
                            referenceDoc = doc,
                            referenceLoading = false,
                            referenceOffline = false,
                            cacheSize = computeCacheSize(),
                        )
                    } else {
                        state = state.copy(referenceLoading = false)
                    }
                }
                .onFailure { failure ->
                    val cached = readCachedReference(kind)
                    if (state.overlay == Overlay.Reference(kind)) {
                        state = if (cached != null) {
                            state.copy(
                                referenceDoc = cached,
                                referenceLoading = false,
                                referenceOffline = true,
                                error = "Showing saved copy — could not refresh (${failure.message ?: "offline"}).",
                            )
                        } else {
                            state.copy(referenceLoading = false, referenceOffline = false)
                        }
                    } else {
                        state = state.copy(referenceLoading = false)
                    }
                    if (cached == null) report(failure)
                }
        }
    }

    fun openReferenceArticle(
        kind: Tbd.ReferenceKind,
        url: String,
        title: String,
        inlineBody: String = "",
    ) {
        state = state.copy(
            overlay = Overlay.ReferenceArticle(kind, url, title),
            error = null,
            referenceArticleLoading = false,
            referenceArticleOffline = false,
            referenceArticle = null,
        )
        if (url.isBlank()) {
            state = state.copy(
                referenceArticle = ReferenceSection(
                    id = "inline",
                    title = title,
                    body = inlineBody,
                    url = "",
                ),
            )
            return
        }
        loadReferenceArticle(kind, url, title)
    }

    private fun loadReferenceArticle(kind: Tbd.ReferenceKind, url: String, title: String) {
        val cached = readCachedReferenceArticle(url, title)
        state = state.copy(
            referenceArticle = cached,
            referenceArticleLoading = true,
            referenceArticleOffline = false,
            error = null,
        )
        viewModelScope.launch {
            runCatching { session.referenceArticle(url, title) }
                .onSuccess { (resolvedTitle, body) ->
                    cacheReferenceArticle(url, resolvedTitle, body)
                    if ((state.overlay as? Overlay.ReferenceArticle)?.url == url) {
                        state = state.copy(
                            referenceArticle = ReferenceSection(
                                id = url,
                                title = resolvedTitle,
                                body = body,
                                url = url,
                            ),
                            referenceArticleLoading = false,
                            referenceArticleOffline = false,
                            cacheSize = computeCacheSize(),
                        )
                    }
                }
                .onFailure { failure ->
                    if ((state.overlay as? Overlay.ReferenceArticle)?.url == url) {
                        state = if (cached != null) {
                            state.copy(
                                referenceArticle = cached,
                                referenceArticleLoading = false,
                                referenceArticleOffline = true,
                                error = "Showing saved copy — could not refresh (${failure.message ?: "offline"}).",
                            )
                        } else {
                            state.copy(referenceArticleLoading = false, referenceArticleOffline = false)
                        }
                    }
                    if (cached == null) report(failure)
                }
        }
    }

    fun retryReferenceArticle() {
        val overlay = state.overlay as? Overlay.ReferenceArticle ?: return
        if (overlay.url.isNotBlank() && !state.referenceArticleLoading) {
            loadReferenceArticle(overlay.kind, overlay.url, overlay.title)
        }
    }

    private fun cacheReference(kind: Tbd.ReferenceKind, doc: ReferenceDoc) {
        runCatching {
            val array = JSONArray()
            doc.sections.forEach { section ->
                array.put(
                    JSONObject().apply {
                        put("id", section.id)
                        put("title", section.title)
                        put("body", section.body)
                        put("url", section.url)
                    },
                )
            }
            val json = JSONObject().apply {
                put("title", doc.title)
                put("sections", array)
            }
            prefs.edit().putString("ref_cache_${kind.name}", json.toString()).apply()
        }
    }

    private fun readCachedReference(kind: Tbd.ReferenceKind): ReferenceDoc? =
        runCatching {
            val raw = prefs.getString("ref_cache_${kind.name}", "").orEmpty()
            if (raw.isBlank()) return null
            val json = JSONObject(raw)
            val array = json.optJSONArray("sections") ?: JSONArray()
            val sections = (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val title = item.optString("title")
                if (title.isBlank()) return@mapNotNull null
                ReferenceSection(
                    id = item.optString("id"),
                    title = title,
                    body = item.optString("body"),
                    url = item.optString("url"),
                )
            }
            if (sections.isEmpty()) null
            else ReferenceDoc(title = json.optString("title"), sections = sections)
        }.getOrNull()

    private fun cacheReferenceArticle(url: String, title: String, body: String) {
        runCatching {
            val json = JSONObject().apply {
                put("title", title)
                put("body", body)
            }
            prefs.edit().putString("ref_cache_article_${url.hashCode()}", json.toString()).apply()
        }
    }

    private fun readCachedReferenceArticle(url: String, fallbackTitle: String): ReferenceSection? =
        runCatching {
            val raw = prefs.getString("ref_cache_article_${url.hashCode()}", "").orEmpty()
            if (raw.isBlank()) return null
            val json = JSONObject(raw)
            val body = json.optString("body")
            if (body.isBlank()) return null
            ReferenceSection(
                id = url,
                title = json.optString("title").ifBlank { fallbackTitle },
                body = body,
                url = url,
            )
        }.getOrNull()

    fun openUserClasses() {
        state = state.copy(overlay = Overlay.UserClasses, error = null)
        loadUserClasses()
    }

    fun loadUserClasses() {
        if (state.userClassesLoading) return
        state = state.copy(userClassesLoading = true)
        viewModelScope.launch {
            runCatching { session.userClasses() }
                .onSuccess { classes ->
                    state = state.copy(userClasses = classes, userClassesLoading = false)
                }
                .onFailure { failure ->
                    state = state.copy(userClassesLoading = false)
                    report(failure)
                }
        }
    }

    fun openTeams() {
        state = state.copy(overlay = Overlay.Teams, error = null)
        loadTeams()
    }

    fun loadTeams() {
        if (state.teamsLoading) return
        state = state.copy(teamsLoading = true)
        viewModelScope.launch {
            runCatching { session.teams() }
                .onSuccess { teams ->
                    state = state.copy(teams = teams, teamsLoading = false)
                }
                .onFailure { failure ->
                    state = state.copy(teamsLoading = false)
                    report(failure)
                }
        }
    }

    fun closeOverlay() {
        when (val overlay = state.overlay) {
            is Overlay.ReferenceArticle -> {
                state = state.copy(
                    overlay = Overlay.Reference(overlay.kind),
                    referenceArticle = null,
                    referenceArticleLoading = false,
                    error = null,
                )
            }
            is Overlay.RequestDetail -> {
                state = state.copy(
                    overlay = Overlay.Requests,
                    requestDetail = null,
                    requestDetailLoading = false,
                    error = null,
                )
            }
            else -> {
                state = state.copy(overlay = null, error = null)
            }
        }
    }

    // ---------------------------------------------------------------- 0.12.0 participation

    /**
     * Runs one user-initiated write. Controls are disabled while the call is in flight,
     * the call is never retried automatically, and the site's answer becomes either the
     * success or the failure banner.
     */
    private fun launchWrite(
        onStart: () -> Unit,
        onFinish: () -> Unit,
        call: suspend () -> ActionOutcome,
        onSuccess: (ActionOutcome) -> Unit = {},
    ) {
        viewModelScope.launch {
            state = state.copy(error = null, info = null)
            onStart()
            val outcome = try {
                call()
            } catch (failure: Throwable) {
                onFinish()
                val message = failure.message ?: "Request failed"
                if (looksAuthFailure(message)) report(failure)
                else state = state.copy(error = message)
                return@launch
            }
            onFinish()
            if (outcome.success) {
                onSuccess(outcome)
                state = state.copy(info = outcome.message.ifBlank { "Done." }, error = null)
            } else {
                state = state.copy(
                    error = outcome.message.ifBlank { "The site rejected that request." },
                )
            }
        }
    }

    // ---- torrent detail actions ----

    fun toggleTorrentBookmark(id: String, add: Boolean) {
        if (id.isBlank() || state.actionBusy.isNotBlank()) return
        launchWrite(
            onStart = { state = state.copy(actionBusy = "bookmark:$id") },
            onFinish = { state = state.copy(actionBusy = "") },
            call = { session.setTorrentBookmark(id, add) },
        ) {
            state = state.copy(
                torrentDetail = state.torrentDetail?.takeIf { it.id == id }?.let { detail ->
                    detail.copy(action = detail.action.copy(bookmarked = add))
                },
                bookmarks = null,
            )
        }
    }

    fun thankTorrent(id: String) {
        val key = "thanks:$id"
        if (id.isBlank() || state.actionBusy.isNotBlank() || key in state.actionDone) return
        launchWrite(
            onStart = { state = state.copy(actionBusy = key) },
            onFinish = { state = state.copy(actionBusy = "") },
            call = { session.thankTorrent(id) },
        ) {
            state = state.copy(
                actionDone = state.actionDone + key,
                torrentDetail = state.torrentDetail?.takeIf { it.id == id }?.let { detail ->
                    detail.copy(action = detail.action.copy(canThank = false))
                },
            )
        }
    }

    fun repTorrent(id: String) {
        val key = "rep:$id"
        if (id.isBlank() || state.actionBusy.isNotBlank() || key in state.actionDone) return
        launchWrite(
            onStart = { state = state.copy(actionBusy = key) },
            onFinish = { state = state.copy(actionBusy = "") },
            call = { session.repTorrent(id) },
        ) {
            state = state.copy(
                actionDone = state.actionDone + key,
                torrentDetail = state.torrentDetail?.takeIf { it.id == id }?.let { detail ->
                    detail.copy(action = detail.action.copy(canRep = false))
                },
            )
        }
    }

    fun giftTorrentSeedbonus(id: String, amount: Int) {
        if (id.isBlank() || state.actionBusy.isNotBlank()) return
        launchWrite(
            onStart = { state = state.copy(actionBusy = "gift:$id") },
            onFinish = { state = state.copy(actionBusy = "") },
            call = { session.giftSeedbonus(id, amount) },
        ) {
            loadProfile(force = true)
        }
    }

    fun reportTorrent(id: String, reason: String, dupeLink: String, comment: String) {
        if (id.isBlank() || reason.isBlank() || state.actionBusy.isNotBlank()) return
        launchWrite(
            onStart = { state = state.copy(actionBusy = "report:$id") },
            onFinish = { state = state.copy(actionBusy = "") },
            call = { session.reportTorrent(id, reason, dupeLink, comment) },
        )
    }

    fun sendReseed(id: String, bounty: String) {
        val key = "reseed:$id"
        if (id.isBlank() || state.actionBusy.isNotBlank() || key in state.actionDone) return
        launchWrite(
            onStart = { state = state.copy(actionBusy = key) },
            onFinish = { state = state.copy(actionBusy = "") },
            call = { session.sendReseedRequest(id, bounty) },
        ) {
            state = state.copy(
                actionDone = state.actionDone + key,
                torrentDetail = state.torrentDetail?.takeIf { it.id == id }?.let { detail ->
                    detail.copy(action = detail.action.copy(canReseed = false))
                },
            )
            loadProfile(force = true)
        }
    }

    fun rateTorrentTitle(icId: String, rating: Int) {
        val id = state.torrentDetailId
        if (id.isBlank() || icId.isBlank() || state.actionBusy.isNotBlank()) return
        if (rating < 10 || rating > 100) {
            state = state.copy(error = "Choose a rating between 10 and 100.")
            return
        }
        launchWrite(
            onStart = { state = state.copy(actionBusy = "rate:$id") },
            onFinish = { state = state.copy(actionBusy = "") },
            call = { session.setSiteRating(icId, rating, Tbd.torrentDetailUrl(id)) },
        )
    }

    // ---- torrent comments ----

    fun postTorrentComment(text: String, tagQuoted: Boolean, taggedUsers: String) {
        val id = state.torrentDetailId
        if (id.isBlank() || text.isBlank() || state.commentPosting) return
        val now = SystemClock.elapsedRealtime()
        if (state.commentPostedAt > 0L && now - state.commentPostedAt < 60_000L) {
            val wait = ((60_000L - (now - state.commentPostedAt)) / 1000L).coerceAtLeast(1L)
            state = state.copy(error = "Please wait ${wait}s before posting another comment.")
            return
        }
        launchWrite(
            onStart = { state = state.copy(commentPosting = true) },
            onFinish = { state = state.copy(commentPosting = false) },
            call = { session.postTorrentComment(id, text, tagQuoted, taggedUsers) },
        ) {
            state = state.copy(
                commentPostedAt = SystemClock.elapsedRealtime(),
                commentVersion = state.commentVersion + 1,
                bbPreview = null,
            )
            loadComments(id, page = 1, reset = true, force = true)
        }
    }

    fun previewBbcode(text: String) {
        if (text.isBlank() || state.bbPreviewLoading) return
        state = state.copy(bbPreviewLoading = true, bbPreview = null, error = null)
        viewModelScope.launch {
            runCatching { previewHtmlToText(session.previewBbcode(text)) }
                .onSuccess { state = state.copy(bbPreview = it, bbPreviewLoading = false) }
                .onFailure { failure ->
                    state = state.copy(bbPreviewLoading = false)
                    report(failure)
                }
        }
    }

    fun dismissBbPreview() {
        state = state.copy(bbPreview = null, bbPreviewLoading = false)
    }

    // ---- requests ----

    fun loadRequestFormOptions(force: Boolean = false) {
        if (state.requestFormLoading) return
        if (!force && state.requestForm != null) return
        state = state.copy(requestFormLoading = true)
        viewModelScope.launch {
            runCatching { session.requestFormOptions() }
                .onSuccess { options ->
                    state = state.copy(requestForm = options, requestFormLoading = false)
                }
                .onFailure { failure ->
                    state = state.copy(requestFormLoading = false)
                    report(failure)
                }
        }
    }

    fun createRequest(
        name: String,
        category: String,
        details: String,
        bounty: String,
        expiry: String,
    ) {
        if (state.requestActionBusy || name.isBlank() || category.isBlank() || details.isBlank()) return
        launchWrite(
            onStart = { state = state.copy(requestActionBusy = true) },
            onFinish = { state = state.copy(requestActionBusy = false) },
            call = { session.createRequest(name, category, details, bounty, expiry) },
        ) {
            state = state.copy(
                requestFormVersion = state.requestFormVersion + 1,
                requestMineOnly = true,
            )
            if (state.overlay == Overlay.Requests) loadRequests(reset = true, keepContent = true)
        }
    }

    fun requestAction(action: RequestAction, fillUrl: String = "", reason: String = "") {
        val detail = state.requestDetail ?: return
        if (state.requestActionBusy) return
        val id = detail.id
        if (action == RequestAction.FILL && fillUrl.isBlank()) {
            state = state.copy(error = "Enter the torrent URL first.")
            return
        }
        if ((action == RequestAction.DELETE || action == RequestAction.DISCARD ||
                action == RequestAction.RESET) && reason.isBlank()
        ) {
            state = state.copy(error = "Enter a reason first.")
            return
        }
        val module: String
        val extra: List<Pair<String, String>>
        val fallback: String
        when (action) {
            RequestAction.VOTE -> {
                module = "voteForRequest"
                extra = emptyList()
                fallback = "Vote added."
            }
            RequestAction.FILL -> {
                module = "fillRequest"
                extra = listOf("request_fill_url" to fillUrl.trim())
                fallback = "Request filled."
            }
            RequestAction.DELETE -> {
                module = "deleteRequest"
                extra = listOf("delete_reason" to reason.trim())
                fallback = "Request deleted."
            }
            RequestAction.DISCARD -> {
                module = "discardRequest"
                extra = listOf("discard_reason" to reason.trim())
                fallback = "Request discarded."
            }
            RequestAction.RESET -> {
                module = "resetRequest"
                extra = listOf("reset_reason" to reason.trim())
                fallback = "Request reset."
            }
        }
        val referer = Tbd.requestDetailUrl(id)
        launchWrite(
            onStart = { state = state.copy(requestActionBusy = true) },
            onFinish = { state = state.copy(requestActionBusy = false) },
            call = { session.requestPageAction(module, id, referer, extra, fallback) },
        ) {
            state = state.copy(
                requestDetailVersion = state.requestDetailVersion + 1,
                actionDone = if (action == RequestAction.VOTE) {
                    state.actionDone + "reqvote:" + id
                } else state.actionDone,
            )
            if (action == RequestAction.DELETE || action == RequestAction.DISCARD) {
                val overlay = state.overlay
                if (overlay is Overlay.RequestDetail && overlay.id == id) {
                    state = state.copy(
                        overlay = Overlay.Requests,
                        requestDetail = null,
                        requestDetailLoading = false,
                    )
                }
                loadRequests(reset = true, keepContent = true)
            } else {
                openRequestDetail(id)
            }
        }
    }

    // ---- media rating & watchlists ----

    private fun refreshMediaDetail(kind: Tbd.MediaKind, id: String) {
        viewModelScope.launch {
            runCatching { session.mediaDetail(kind, id) }.onSuccess { fresh ->
                if (state.mediaDetailId == id) state = state.copy(mediaDetail = fresh)
            }
        }
    }

    fun rateMediaTitle(rating: Int) {
        val detail = state.mediaDetail ?: return
        val icId = detail.icId
        if (icId.isBlank() || state.mediaBusy.isNotBlank()) return
        if (rating < 10 || rating > 100) {
            state = state.copy(error = "Choose a rating between 10 and 100.")
            return
        }
        launchWrite(
            onStart = { state = state.copy(mediaBusy = "media-rate:${detail.id}") },
            onFinish = { state = state.copy(mediaBusy = "") },
            call = {
                session.setSiteRating(icId, rating, Tbd.mediaDetailUrl(detail.kind, detail.id))
            },
        ) {
            state = state.copy(
                mediaDetail = state.mediaDetail?.takeIf { it.id == detail.id }?.let { current ->
                    current.copy(myRating = rating)
                },
            )
        }
    }

    fun addMediaToWatchlist(icId: String, wlId: String, newName: String) {
        val detail = state.mediaDetail ?: return
        if (icId.isBlank() || state.mediaBusy.isNotBlank()) return
        if (wlId.isBlank() && newName.isBlank()) {
            state = state.copy(error = "Choose a watchlist or enter a new name.")
            return
        }
        launchWrite(
            onStart = { state = state.copy(mediaBusy = "media-wl:${detail.id}") },
            onFinish = { state = state.copy(mediaBusy = "") },
            call = {
                session.addToWatchlist(
                    icId = icId,
                    wlId = wlId,
                    newName = newName,
                    kind = detail.kind,
                    referer = Tbd.mediaDetailUrl(detail.kind, detail.id),
                )
            },
        ) {
            state = state.copy(watchlists = null)
            refreshMediaDetail(detail.kind, detail.id)
        }
    }

    fun createWatchlist(name: String, privacy: String) {
        val kind = state.watchlistKind
        if (name.isBlank() || state.watchlistCreating) return
        launchWrite(
            onStart = { state = state.copy(watchlistCreating = true) },
            onFinish = { state = state.copy(watchlistCreating = false) },
            call = { session.createWatchlist(name, kind, privacy) },
        ) {
            state = state.copy(watchlistVersion = state.watchlistVersion + 1)
            if (state.watchlistsOpen) openWatchlists(kind, keepContent = true)
        }
    }

    // ---- seedbonus shop & hit & run ----

    fun redeemShopItem(item: SeedbonusShopItem) {
        if (!item.redeemable || item.fields.isEmpty() || state.seedbonusBusy.isNotBlank()) return
        launchWrite(
            onStart = { state = state.copy(seedbonusBusy = item.name + "|" + item.cost) },
            onFinish = { state = state.copy(seedbonusBusy = "") },
            call = { session.redeemShopItem(item.fields) },
        ) {
            loadSeedbonus()
            loadProfile(force = true)
        }
    }

    fun zapHnr(item: HnrItem, coupon: Boolean) {
        if (state.hnrBusy.isNotBlank()) return
        if (!coupon && item.zapCost.isBlank()) {
            state = state.copy(error = "The zap cost was not shown - open hnr.php in the browser.")
            return
        }
        val key = item.torrentId + if (coupon) ":coupon" else ":sb"
        launchWrite(
            onStart = { state = state.copy(hnrBusy = key) },
            onFinish = { state = state.copy(hnrBusy = "") },
            call = { session.zapHnr(item.torrentId, coupon) },
        ) {
            state = state.copy(
                hnr = state.hnr?.let { page ->
                    page.copy(items = page.items.filterNot { it.torrentId == item.torrentId })
                },
            )
            loadProfile(force = true)
        }
    }

    // ---- forums ----

    fun toggleForumTopicFlag(follow: Boolean) {
        val topicId = state.forumTopicId
        if (topicId.isBlank() || state.forumActionBusy.isNotBlank()) return
        val task = if (follow) "followForumTopic" else "bookmarkForumTopic"
        val key = (if (follow) "follow:" else "bookmark:") + topicId
        launchWrite(
            onStart = { state = state.copy(forumActionBusy = key) },
            onFinish = { state = state.copy(forumActionBusy = "") },
            call = { session.toggleForumTopicTask(topicId, task) },
        ) {
            state = state.copy(
                forumTopic = state.forumTopic?.takeIf { it.id == topicId }?.let { topic ->
                    topic.copy(
                        extra = if (follow) topic.extra.copy(followed = !topic.extra.followed)
                        else topic.extra.copy(bookmarked = !topic.extra.bookmarked),
                    )
                },
                bookmarks = if (follow) state.bookmarks else null,
            )
        }
    }

    fun voteForumPost(postId: String) {
        val topicId = state.forumTopicId
        if (topicId.isBlank() || postId.isBlank() || state.forumActionBusy.isNotBlank()) return
        val doneKey = "fvote:$topicId:$postId"
        if (doneKey in state.actionDone) return
        var newLikes = ""
        launchWrite(
            onStart = { state = state.copy(forumActionBusy = "vote:$postId") },
            onFinish = { state = state.copy(forumActionBusy = "") },
            call = {
                val result = session.rateForumPost(topicId, postId)
                newLikes = result.likes
                result.outcome
            },
        ) {
            state = state.copy(
                actionDone = state.actionDone + doneKey,
                forumTopic = state.forumTopic?.takeIf { it.id == topicId }?.let { topic ->
                    topic.copy(
                        posts = topic.posts.map { post ->
                            if (post.id == postId) post.copy(likes = newLikes.ifBlank { post.likes })
                            else post
                        },
                        extra = topic.extra.copy(votablePostIds = topic.extra.votablePostIds - postId),
                    )
                },
            )
        }
    }

    private fun refreshForumTopic(topicId: String) {
        viewModelScope.launch {
            runCatching { session.forumTopic(topicId) }.onSuccess { fresh ->
                if (state.forumTopicId == topicId) state = state.copy(forumTopic = fresh)
            }
        }
    }

    fun postForumReply(text: String, tagQuoted: Boolean, followTopic: Boolean, taggedUsers: String) {
        val topicId = state.forumTopicId
        if (topicId.isBlank() || text.isBlank() || state.forumReplyPosting) return
        launchWrite(
            onStart = { state = state.copy(forumReplyPosting = true) },
            onFinish = { state = state.copy(forumReplyPosting = false) },
            call = { session.postForumReply(topicId, text, tagQuoted, followTopic, taggedUsers) },
        ) {
            state = state.copy(
                forumReplyVersion = state.forumReplyVersion + 1,
                bbPreview = null,
            )
            refreshForumTopic(topicId)
        }
    }

    fun createForumTopic(forumId: String, name: String, body: String, notify: Boolean) {
        if (forumId.isBlank() || name.isBlank() || body.isBlank() || state.forumReplyPosting) return
        launchWrite(
            onStart = { state = state.copy(forumReplyPosting = true) },
            onFinish = { state = state.copy(forumReplyPosting = false) },
            call = { session.createForumTopic(forumId, name, body, notify) },
        ) {
            state = state.copy(
                forumReplyVersion = state.forumReplyVersion + 1,
                bbPreview = null,
            )
            val boardId = state.forumId
            if (boardId.isNotBlank()) {
                viewModelScope.launch {
                    runCatching { session.forumBoard(boardId) }.onSuccess { fresh ->
                        if (state.forumId == boardId) state = state.copy(forumBoard = fresh)
                    }
                }
            }
        }
    }

    fun tagForumPost(postId: String, usernames: String) {
        if (postId.isBlank() || usernames.isBlank() || state.forumActionBusy.isNotBlank()) return
        launchWrite(
            onStart = { state = state.copy(forumActionBusy = "tag:$postId") },
            onFinish = { state = state.copy(forumActionBusy = "") },
            call = { session.tagForumPost(postId, usernames) },
        )
    }

    fun reportForumPost(postId: String, reason: String) {
        val topicId = state.forumTopicId
        if (topicId.isBlank() || postId.isBlank() || reason.isBlank() ||
            state.forumActionBusy.isNotBlank()
        ) return
        launchWrite(
            onStart = { state = state.copy(forumActionBusy = "freport:$postId") },
            onFinish = { state = state.copy(forumActionBusy = "") },
            call = { session.reportForumPost(topicId, postId, reason) },
        )
    }

    // ---- mailbox ----

    fun openMailbox() {
        state = state.copy(
            overlay = Overlay.Mailbox,
            mailboxQuery = "",
            pmCheck = null,
            mailboxLoaded = false,
            error = null,
        )
        loadMailbox(force = true)
    }

    fun setMailboxQuery(query: String) {
        state = state.copy(mailboxQuery = query)
    }

    fun searchMailbox() {
        loadMailbox(force = true)
    }

    fun loadMailbox(force: Boolean = false) {
        if (state.mailboxLoading) return
        if (!force && state.mailboxLoaded) return
        val query = state.mailboxQuery
        state = state.copy(mailboxLoading = true, error = null)
        viewModelScope.launch {
            runCatching { session.mailbox(query) }
                .onSuccess { threads ->
                    state = state.copy(
                        mailboxThreads = threads,
                        mailboxLoading = false,
                        mailboxLoaded = true,
                    )
                }
                .onFailure { failure ->
                    state = state.copy(mailboxLoading = false)
                    report(failure)
                }
        }
    }

    fun sendMail(to: String, subject: String, msg: String) {
        if (to.isBlank() || subject.isBlank() || msg.isBlank() || state.mailSending) return
        launchWrite(
            onStart = { state = state.copy(mailSending = true) },
            onFinish = { state = state.copy(mailSending = false) },
            call = { session.sendMail(to, subject, msg) },
        ) {
            state = state.copy(mailVersion = state.mailVersion + 1, pmCheck = null)
            loadMailbox(force = true)
        }
    }

    fun replyMail(threadId: String, msg: String) {
        if (threadId.isBlank() || msg.isBlank() || state.mailSending) return
        launchWrite(
            onStart = { state = state.copy(mailSending = true) },
            onFinish = { state = state.copy(mailSending = false) },
            call = { session.replyMail(threadId, msg) },
        ) {
            state = state.copy(mailVersion = state.mailVersion + 1)
            loadMailbox(force = true)
        }
    }

    fun deleteMailThread(threadId: String) {
        if (threadId.isBlank() || state.mailSending) return
        launchWrite(
            onStart = { state = state.copy(mailSending = true) },
            onFinish = { state = state.copy(mailSending = false) },
            call = { session.deleteMailThread(threadId) },
        ) {
            state = state.copy(
                mailboxThreads = state.mailboxThreads.filterNot { it.id == threadId },
                mailVersion = state.mailVersion + 1,
            )
        }
    }

    fun checkPmReceiver(username: String) {
        if (username.isBlank() || state.pmChecking) return
        state = state.copy(pmChecking = true, pmCheck = null)
        viewModelScope.launch {
            runCatching { session.validatePmReceiver(username) }
                .onSuccess { state = state.copy(pmCheck = it, pmChecking = false) }
                .onFailure { failure ->
                    state = state.copy(pmChecking = false)
                    report(failure)
                }
        }
    }

    fun clearPmCheck() {
        state = state.copy(pmCheck = null)
    }

    // ---------------------------------------------------------------- settings & updates

    fun setDataSaver(enabled: Boolean) {
        if (state.dataSaver == enabled) return
        state = state.copy(dataSaver = enabled)
        prefs.edit().putBoolean("data_saver", enabled).apply()
    }

    fun setDynamicColor(enabled: Boolean) {
        if (state.dynamicColor == enabled) return
        state = state.copy(dynamicColor = enabled)
        prefs.edit().putBoolean("dynamic_color", enabled).apply()
    }

    fun setAmoledDark(enabled: Boolean) {
        if (state.amoledDark == enabled) return
        state = state.copy(amoledDark = enabled)
        prefs.edit().putBoolean("amoled_dark", enabled).apply()
    }

    fun setStartTab(index: Int) {
        val clamped = index.coerceIn(0, 4)
        if (state.startTab == clamped) return
        state = state.copy(startTab = clamped)
        prefs.edit().putInt("start_tab", clamped).apply()
    }

    fun setDefaultSearchScope(scope: Tbd.SearchScope) {
        if (state.searchScope == scope) return
        state = state.copy(searchScope = scope, searchFilters = SearchFilters())
        prefs.edit().putString("default_search_scope", scope.name).apply()
    }

    fun setLanguage(language: AppLanguage) {
        if (state.language == language) return
        state = state.copy(language = language)
        prefs.edit().putString("language", language.code).apply()
    }

    fun setAppLockEnabled(enabled: Boolean) {
        if (enabled) {
            if (!AppLock.available(getApplication())) {
                state = state.copy(
                    appLockEnabled = false,
                    error = "Set up a fingerprint, face or screen lock in Android settings first.",
                )
                return
            }
            prefs.edit().putBoolean("app_lock", true).apply()
            state = state.copy(
                appLockEnabled = true,
                appLocked = true,
                appLockError = null,
                error = null,
            )
        } else {
            prefs.edit().putBoolean("app_lock", false).apply()
            state = state.copy(
                appLockEnabled = false,
                appLocked = false,
                appLockError = null,
            )
        }
    }

    fun setBackgroundChecks(enabled: Boolean) {
        if (!enabled) {
            prefs.edit().putBoolean(BackgroundRefresh.KEY_ENABLED, false).apply()
            BackgroundRefresh.cancel(getApplication())
            state = state.copy(backgroundChecks = false, notificationPermissionRequest = false)
            return
        }
        if (state.backgroundChecks) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                getApplication(),
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            state = state.copy(
                notificationPermissionRequest = true,
                info = "Allow notifications so new site alerts can reach you.",
            )
            return
        }
        enableBackgroundChecks()
    }

    private fun enableBackgroundChecks() {
        prefs.edit().putBoolean(BackgroundRefresh.KEY_ENABLED, true).apply()
        state = state.copy(backgroundChecks = true, notificationPermissionRequest = false)
        if (state.signedIn) {
            BackgroundRefresh.schedule(getApplication())
            BackgroundRefresh.syncNow(getApplication())
        }
    }

    fun consumeNotificationPermissionRequest() {
        state = state.copy(notificationPermissionRequest = false)
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        state = state.copy(notificationPermissionRequest = false)
        if (granted) {
            enableBackgroundChecks()
        } else {
            prefs.edit().putBoolean(BackgroundRefresh.KEY_ENABLED, false).apply()
            BackgroundRefresh.cancel(getApplication())
            state = state.copy(
                backgroundChecks = false,
                error = "Notification permission was denied, so background checks stay off.",
            )
        }
    }

    private var backgroundedAt = 0L

    fun onAppBackgrounded() {
        if (state.signedIn && state.appLockEnabled && !state.showAuth) {
            backgroundedAt = SystemClock.elapsedRealtime()
        }
    }

    fun onAppForegrounded() {
        val since = backgroundedAt
        backgroundedAt = 0L
        if (since > 0L && SystemClock.elapsedRealtime() - since >= 60_000L) {
            lockIfNeeded()
        }
    }

    fun clearLocalData() {
        OfflineCache.clear(getApplication())
        val editor = prefs.edit()
        editor.remove("recent_items")
        prefs.all.keys.filter { it.startsWith("ref_cache_") }.forEach { editor.remove(it) }
        editor.apply()
        state = state.copy(
            recentItems = emptyList(),
            cacheSize = computeCacheSize(),
            info = "Local data cleared: recently viewed, cached pages and cached reference pages.",
        )
    }

    fun checkForUpdates() = maybeCheckUpdate(force = true)

    private fun maybeCheckUpdate(force: Boolean = false) {
        if (state.updateChecking) return
        val now = System.currentTimeMillis()
        val last = prefs.getLong("last_update_check", 0L)
        if (!force && last > 0L && now - last < 24L * 60 * 60 * 1000) return
        state = state.copy(updateChecking = true)
        viewModelScope.launch {
            val release = runCatching { session.latestRelease() }.getOrNull()
            if (release != null) {
                prefs.edit().putLong("last_update_check", now).apply()
                val dismissed = prefs.getString("dismissed_update", "").orEmpty()
                val newer = isNewerVersion(release.version, BuildConfig.VERSION_NAME)
                state = state.copy(
                    updateChecking = false,
                    updateInfo = if (newer && dismissed != release.version) release else null,
                )
                if (force && !newer) {
                    state = state.copy(info = "TBDdroid ${BuildConfig.VERSION_NAME} is up to date.")
                }
            } else {
                state = state.copy(updateChecking = false)
                if (force) state = state.copy(error = "Could not check for updates right now.")
            }
        }
    }

    fun dismissUpdate() {
        state.updateInfo?.let { release ->
            prefs.edit().putString("dismissed_update", release.version).apply()
        }
        state = state.copy(updateInfo = null)
    }

    private fun isNewerVersion(candidate: String, current: String): Boolean {
        val a = candidate.trim().removePrefix("v").removePrefix("V").substringBefore('-')
            .split('.').mapNotNull { it.toIntOrNull() }
        val b = current.trim().removePrefix("v").removePrefix("V").substringBefore('-')
            .split('.').mapNotNull { it.toIntOrNull() }
        if (a.isEmpty()) return false
        for (index in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(index) { 0 }
            val y = b.getOrElse(index) { 0 }
            if (x != y) return x > y
        }
        return false
    }


    // ---------------------------------------------------------------- helpers

    /**
     * Turns a really expired session into the login screen, and keeps other failures as a
     * banner. Before bouncing the user back to the WebView, the session is checked with
     * the server, so a temporary Cloudflare challenge or 403 never closes the app UI.
     */
    private fun report(failure: Throwable) {
        val message = failure.message ?: "Request failed"
        if (!looksAuthFailure(message)) {
            state = state.copy(error = message)
            return
        }
        if (checkingAuth) return
        checkingAuth = true
        viewModelScope.launch {
            val stillSignedIn = runCatching { session.verifySignedIn() }.getOrDefault(false)
            checkingAuth = false
            if (stillSignedIn) {
                state = state.copy(error = message)
            } else {
                BackgroundRefresh.cancel(getApplication())
                BackgroundRefresh.reset(getApplication())
                state = state.copy(
                    signedIn = false,
                    showAuth = true,
                    verifying = false,
                    authMessage = "Sign in again to continue.",
                    error = "Your session expired. Sign in again.",
                    torrentDetail = null,
                    torrentDetailId = "",
                    torrentDetailLoading = false,
                    forumBoard = null,
                    forumBoardLoading = false,
                    forumTopic = null,
                    forumTopicLoading = false,
                    forumTitle = "",
                    forumId = "",
                    forumTopicId = "",
                    showProfile = false,
                    viewingUserId = "",
                    viewedProfile = null,
                    viewedProfileLoading = false,
                    viewedFromProfile = false,
                    overlay = null,
                    comments = emptyList(),
                    commentsLoading = false,
                )
            }
        }
    }

    private fun looksAuthFailure(message: String): Boolean =
        message.contains("HTTP 403") || message.contains("HTTP 401") ||
            message.contains("empty answer") || message.contains("Cloudflare", ignoreCase = true)
}

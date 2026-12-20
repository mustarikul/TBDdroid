package com.torrentbd.app

import android.Manifest
import android.app.Application
import android.content.Context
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

/** User-selectable appearance, persisted across launches. */
enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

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

    init {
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
        state = state.copy(
            verifying = false,
            showAuth = false,
            signedIn = true,
            checking = false,
            authMessage = null,
            error = null,
            info = null,
            tab = 0,
        )
        loadExclusives()
        loadHomeTorrents(reset = true)
        loadProfile()
    }

    fun openAuth() {
        state = state.copy(showAuth = true, error = null, authMessage = null)
    }

    fun closeAuth() {
        if (state.signedIn) state = state.copy(showAuth = false)
    }

    fun signOut() {
        viewModelScope.launch {
            session.signOut()
            state = UiState(checking = false, showAuth = true)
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
            0 -> loadExclusives()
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

    fun loadHomeTorrents(reset: Boolean = true) {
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
        state = state.copy(
            homeLoading = true,
            error = null,
            homeTorrents = if (reset) emptyList() else state.homeTorrents,
            homePage = if (reset) 1 else state.homePage,
            homeHasNext = if (reset) false else state.homeHasNext,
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

    fun loadMedia(reset: Boolean = true) {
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
        state = state.copy(
            mediaLoading = true,
            error = null,
            mediaItems = if (reset) emptyList() else state.mediaItems,
            mediaPage = if (reset) 1 else state.mediaPage,
            mediaHasNext = if (reset) false else state.mediaHasNext,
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
            showProfile = false,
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
            showProfile = false,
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

    fun loadFilmography(reset: Boolean = true) {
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
        state = state.copy(
            filmographyLoading = true,
            filmographyItems = if (reset) emptyList() else state.filmographyItems,
            filmographyPage = if (reset) 1 else state.filmographyPage,
            filmographyHasNext = if (reset) false else state.filmographyHasNext,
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

    fun openWatchlists(kind: Tbd.MediaKind) {
        state = state.copy(
            tab = 1,
            showProfile = false,
            watchlistsOpen = true,
            watchlistKind = kind,
            watchlists = null,
            watchlistsLoading = true,
            error = null,
        )
        viewModelScope.launch {
            runCatching { session.watchlists(kind) }
                .onSuccess { lists ->
                    if (kind != state.watchlistKind || !state.watchlistsOpen) {
                        state = state.copy(watchlistsLoading = false)
                        return@onSuccess
                    }
                    state = state.copy(watchlists = lists, watchlistsLoading = false)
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

    fun openFeatured(previous: Boolean = false) {
        state = state.copy(
            showProfile = false,
            featuredOpen = true,
            featuredPrevious = previous,
            featured = null,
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
            showProfile = false,
            torrentDetail = null,
            torrentDetailId = id,
            torrentDetailLoading = true,
            error = null,
        )
        viewModelScope.launch {
            runCatching { session.torrentDetail(id) }
                .onSuccess { detail ->
                    if (state.torrentDetailId != id) return@onSuccess
                    state = state.copy(torrentDetail = detail, torrentDetailLoading = false)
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

    fun closeTorrent() {
        state = state.copy(
            torrentDetail = null,
            torrentDetailId = "",
            torrentDetailLoading = false,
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
        // Clear the previous snapshot so the profile screen opens on its loading state
        // until the fresh account details answer arrives.
        state = state.copy(
            showProfile = true,
            profile = null,
            error = null,
        )
        loadProfile(force = true)
    }

    fun closeProfile() {
        state = state.copy(showProfile = false)
    }

    /** Opens another member's (or the signed-in user's) profile from an uploader link. */
    fun openUser(id: String) {
        if (id.isBlank()) {
            openProfile()
            return
        }
        state = state.copy(
            showProfile = true,
            profile = null,
            profileLoading = true,
            error = null,
        )
        viewModelScope.launch {
            runCatching { session.userProfile(id) }
                .onSuccess { profile ->
                    if (!state.showProfile) return@onSuccess
                    state = state.copy(profile = profile, profileLoading = false)
                }
                .onFailure { failure ->
                    state = state.copy(profileLoading = false)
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
            showProfile = false,
            forumTopic = null,
            forumTopicId = "",
            forumTopicLoading = false,
            forumBoard = null,
            forumBoardLoading = true,
            forumTitle = title,
            forumId = id,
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
        )
    }

    fun openForumTopic(id: String, title: String) {
        if (state.forumTopicLoading && state.forumTopicId == id) return
        state = state.copy(
            showProfile = false,
            forumTopic = null,
            forumTopicLoading = true,
            forumTitle = title,
            forumTopicId = id,
            error = null,
        )
        viewModelScope.launch {
            runCatching { session.forumTopic(id) }
                .onSuccess { topic ->
                    if (state.forumTopicId != id) return@onSuccess
                    state = state.copy(forumTopic = topic, forumTopicLoading = false)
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

    fun search(reset: Boolean = true) {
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
        if (reset && query.isNotBlank()) rememberSearch(query)
        state = state.copy(
            busy = true,
            error = null,
            info = null,
            searchTorrents = if (reset) emptyList() else state.searchTorrents,
            searchMedia = if (reset) emptyList() else state.searchMedia,
            searchTopics = if (reset) emptyList() else state.searchTopics,
            searchFaqs = if (reset) emptyList() else state.searchFaqs,
            searchUsers = if (reset) emptyList() else state.searchUsers,
            total = if (reset) null else state.total,
            page = if (reset) 1 else state.page,
            hasNext = if (reset) false else state.hasNext,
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
            runCatching { session.download(id, title) }
                .onSuccess { saved ->
                    state = state.copy(
                        busy = false,
                        downloadingId = "",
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

    fun dismissMessage() {
        state = state.copy(info = null, error = null)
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
                )
            }
        }
    }

    private fun looksAuthFailure(message: String): Boolean =
        message.contains("HTTP 403") || message.contains("HTTP 401") ||
            message.contains("empty answer") || message.contains("Cloudflare", ignoreCase = true)
}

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

    // home page Torrents block
    val homeTorrents: List<Torrent> = emptyList(),
    val homeLoading: Boolean = false,
    val homeFilter: Tbd.HomeFilter = Tbd.HomeFilter.ALL,
    val homeCategories: Set<String> = emptySet(),
    val homePage: Int = 1,
    val homeHasNext: Boolean = false,
    val homeLoaded: Boolean = false,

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

    // search
    val query: String = "",
    val category: String = "",
    val sort: String = "time",
    val freeleechOnly: Boolean = false,
    val internalOnly: Boolean = false,
    val activeOnly: Boolean = false,
    val items: List<Torrent> = emptyList(),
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

    init {
        state = state.copy(
            themeMode = runCatching {
                ThemeMode.valueOf(
                    prefs.getString("theme_mode", ThemeMode.SYSTEM.name).orEmpty(),
                )
            }.getOrDefault(ThemeMode.SYSTEM),
            fontScale = prefs.getFloat("font_scale", 1f).coerceIn(0.85f, 1.35f),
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
                1 -> loadHomeTorrents(reset = true)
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
            1 -> loadHomeTorrents(reset = state.homeTorrents.isEmpty())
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

    // ---------------------------------------------------------------- home torrents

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

    fun loadHomeTorrents(reset: Boolean = true) {
        if (state.homeLoading) return
        if (!reset && !state.homeHasNext) return

        val page = if (reset) 1 else state.homePage + 1
        val filter = state.homeFilter
        val categories = state.homeCategories
        state = state.copy(
            homeLoading = true,
            error = null,
            homeTorrents = if (reset) emptyList() else state.homeTorrents,
            homePage = if (reset) 1 else state.homePage,
            homeHasNext = if (reset) false else state.homeHasNext,
        )

        viewModelScope.launch {
            runCatching { session.homeTorrents(filter, categories, page) }
                .onSuccess { result ->
                    // Ignore a slow response for a filter the user already switched away from.
                    if (filter != state.homeFilter || categories != state.homeCategories) {
                        state = state.copy(homeLoading = false)
                        return@onSuccess
                    }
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

    // ---------------------------------------------------------------- torrent details

    fun openTorrent(id: String) {
        if (state.torrentDetailLoading) return
        // Open the detail route straight away so its loading screen replaces the tap
        // immediately; the page data arrives into the already-open screen.
        state = state.copy(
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

    fun setCategory(value: String) {
        state = state.copy(category = value)
        search(reset = true)
    }

    fun setSort(value: String) {
        state = state.copy(sort = value)
        search(reset = true)
    }

    fun toggleFreeleech() {
        state = state.copy(freeleechOnly = !state.freeleechOnly)
        search(reset = true)
    }

    fun toggleInternal() {
        state = state.copy(internalOnly = !state.internalOnly)
        search(reset = true)
    }

    fun toggleActive() {
        state = state.copy(activeOnly = !state.activeOnly)
        search(reset = true)
    }

    fun search(reset: Boolean = true) {
        if (state.busy) return
        val page = if (reset) 1 else state.page + 1
        state = state.copy(
            busy = true,
            error = null,
            info = null,
            items = if (reset) emptyList() else state.items,
            total = if (reset) null else state.total,
            page = if (reset) 1 else state.page,
            hasNext = if (reset) false else state.hasNext,
        )

        viewModelScope.launch {
            runCatching {
                session.search(
                    query = state.query,
                    page = page,
                    category = state.category,
                    sort = state.sort,
                    freeleech = state.freeleechOnly,
                    internalOnly = state.internalOnly,
                    activeOnly = state.activeOnly,
                )
            }.onSuccess { result ->
                state = state.copy(
                    busy = false,
                    signedIn = true,
                    showAuth = false,
                    items = if (reset) result.items else state.items + result.items,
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

    fun nextPage() {
        if (state.hasNext) search(reset = false)
    }

    fun jumpToFirstPage() {
        if (state.page > 1) search(reset = true)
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

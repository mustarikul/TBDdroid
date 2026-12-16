package app.tbd.explorer

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import java.io.File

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

    // catalogue
    val kind: Tbd.MediaKind = Tbd.MediaKind.MOVIE,
    val module: Tbd.MediaModule = Tbd.MediaModule.RECENT,
    val media: List<MediaItem> = emptyList(),
    val mediaPage: Int = 1,
    val mediaHasNext: Boolean = false,
    val mediaLoading: Boolean = false,

    // exclusives carousel from the home page
    val exclusives: List<Exclusive> = emptyList(),
    val exclusivesLoading: Boolean = false,
    val exclusivesLoaded: Boolean = false,

    // detail screens
    val mediaDetail: MediaDetail? = null,
    val torrentDetail: TorrentDetail? = null,

    // account
    val profile: UserProfile? = null,
    val profileLoading: Boolean = false,
    val showProfile: Boolean = false,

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

    // files
    val downloads: List<DownloadItem> = emptyList(),
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val session = TbdSession(app)

    var state by mutableStateOf(UiState())
        private set

    /** Guards against several failed requests bouncing to the login screen at once. */
    private var checkingAuth = false
    private var lastLoginCheck = 0L

    init {
        refreshDownloads()
        if (session.hasSession()) {
            viewModelScope.launch {
                val ok = runCatching { session.verifySignedIn() }.getOrDefault(false)
                if (ok) {
                    state = state.copy(checking = false, signedIn = true, showAuth = false)
                    loadMedia(reset = true)
                    loadProfile()
                } else {
                    state = state.copy(checking = false, signedIn = false, showAuth = true, authMessage = null)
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
                state = state.copy(
                    verifying = false,
                    showAuth = false,
                    signedIn = true,
                    checking = false,
                    authMessage = null,
                    error = null,
                    info = null,
                )
                loadMedia(reset = true)
                loadProfile()
                if (state.tab == 2) loadExclusives()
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

    fun openAuth() {
        state = state.copy(showAuth = true, error = null, authMessage = null)
    }

    fun closeAuth() {
        if (state.signedIn) state = state.copy(showAuth = false)
    }

    fun signOut() {
        viewModelScope.launch {
            session.signOut()
            state = UiState(checking = false, showAuth = true, downloads = state.downloads)
            refreshDownloads()
        }
    }

    // ---------------------------------------------------------------- catalogue

    fun selectTab(index: Int) {
        state = state.copy(tab = index)
        when (index) {
            2 -> loadExclusives()
            3 -> refreshDownloads()
        }
    }

    fun selectKind(kind: Tbd.MediaKind) {
        if (kind == state.kind) return
        state = state.copy(kind = kind, mediaDetail = null, torrentDetail = null)
        loadMedia(reset = true)
    }

    fun selectModule(module: Tbd.MediaModule) {
        if (module == state.module) return
        state = state.copy(module = module)
        loadMedia(reset = true)
    }

    fun loadMedia(reset: Boolean = true) {
        if (state.mediaLoading) return
        if (!reset && !state.mediaHasNext) return

        val page = if (reset) 1 else state.mediaPage + 1
        state = state.copy(mediaLoading = true, error = null)
        if (reset) {
            state = state.copy(media = emptyList(), mediaPage = 1, mediaHasNext = false)
        }

        viewModelScope.launch {
            runCatching { session.media(state.kind, state.module, page) }
                .onSuccess { result ->
                    state = state.copy(
                        mediaLoading = false,
                        media = if (reset) result.items else (state.media + result.items).distinctBy { it.id },
                        mediaPage = result.page,
                        mediaHasNext = result.hasNext,
                        signedIn = true,
                        showAuth = false,
                    )
                }
                .onFailure { failure ->
                    state = state.copy(mediaLoading = false)
                    report(failure)
                }
        }
    }

    fun openMedia(item: MediaItem) {
        if (state.busy || state.mediaLoading) return
        state = state.copy(mediaLoading = true, error = null)
        viewModelScope.launch {
            runCatching { session.mediaDetail(state.kind, item.id) }
                .onSuccess { detail -> state = state.copy(mediaLoading = false, mediaDetail = detail) }
                .onFailure { failure ->
                    state = state.copy(mediaLoading = false)
                    report(failure)
                }
        }
    }

    fun closeMedia() {
        state = state.copy(mediaDetail = null, torrentDetail = null)
    }

    fun openTorrent(id: String) {
        if (state.busy) return
        state = state.copy(busy = true, error = null)
        viewModelScope.launch {
            runCatching { session.torrentDetail(id) }
                .onSuccess { detail -> state = state.copy(busy = false, torrentDetail = detail) }
                .onFailure { failure ->
                    state = state.copy(busy = false)
                    report(failure)
                }
        }
    }

    fun closeTorrent() {
        state = state.copy(torrentDetail = null)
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
        state = state.copy(showProfile = true, error = null)
        loadProfile(force = true)
    }

    fun closeProfile() {
        state = state.copy(showProfile = false)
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
        state = state.copy(busy = true, error = null, info = null)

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
                state = state.copy(busy = false)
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
        state = state.copy(busy = true, error = null, info = null)
        viewModelScope.launch {
            runCatching { session.download(id, title) }
                .onSuccess { file ->
                    state = state.copy(busy = false, info = "Saved ${file.name}")
                    refreshDownloads()
                }
                .onFailure { failure ->
                    state = state.copy(busy = false, error = "Download failed: ${failure.message}")
                }
        }
    }

    fun refreshDownloads() {
        val dir = Tbd.downloadDir(getApplication<Application>())
        val files = (dir.listFiles() ?: emptyArray())
            .filter { it.isFile && it.name.endsWith(".torrent", ignoreCase = true) }
            .sortedByDescending { it.lastModified() }
            .map {
                DownloadItem(
                    name = it.name,
                    path = it.absolutePath,
                    sizeBytes = it.length(),
                    modified = it.lastModified(),
                )
            }
        state = state.copy(downloads = files)
    }

    fun deleteDownload(item: DownloadItem) {
        runCatching { File(item.path).delete() }
        refreshDownloads()
        state = state.copy(info = "Deleted ${item.name}")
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
                    mediaDetail = null,
                    torrentDetail = null,
                    showProfile = false,
                )
            }
        }
    }

    private fun looksAuthFailure(message: String): Boolean =
        message.contains("HTTP 403") || message.contains("HTTP 401") ||
            message.contains("empty answer") || message.contains("Cloudflare", ignoreCase = true)
}

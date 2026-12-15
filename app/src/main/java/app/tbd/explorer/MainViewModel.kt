package app.tbd.explorer

import android.app.Application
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

    // detail screens
    val mediaDetail: MediaDetail? = null,
    val torrentDetail: TorrentDetail? = null,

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

    init {
        refreshDownloads()
        if (session.hasSession()) {
            state = state.copy(signedIn = true, checking = false)
            loadMedia(reset = true)
        } else {
            state = state.copy(checking = false, showAuth = true)
        }
    }

    // ---------------------------------------------------------------- auth

    /** Called by the login WebView once the site has set its session cookies. */
    fun onWebSignedIn() {
        if (!session.hasSession()) {
            state = state.copy(error = "No session yet — finish signing in on the page.")
            return
        }
        state = state.copy(
            showAuth = false,
            signedIn = true,
            checking = false,
            error = null,
            info = null,
        )
        loadMedia(reset = true)
    }

    fun openAuth() {
        state = state.copy(showAuth = true, error = null)
    }

    fun closeAuth() {
        if (session.hasSession()) onWebSignedIn() else state = state.copy(showAuth = false)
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
        if (index == 2) refreshDownloads()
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

    /** Turns an expired session into a prompt, and keeps other failures as a banner. */
    private fun report(failure: Throwable) {
        val message = failure.message ?: "Request failed"
        if (message.contains("HTTP 403") || message.contains("empty answer") ||
            message.contains("Cloudflare", ignoreCase = true)
        ) {
            state = state.copy(
                signedIn = false,
                showAuth = true,
                error = "Your session expired. Sign in again.",
            )
        } else {
            state = state.copy(error = message)
        }
    }
}

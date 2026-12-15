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
    val downloads: List<DownloadItem> = emptyList(),
    val tab: Int = 0,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val session = TbdSession(app)

    var state by mutableStateOf(UiState())
        private set

    init {
        refreshDownloads()
        if (session.hasSession()) {
            state = state.copy(signedIn = true, checking = false)
            search(reset = true)
        } else {
            state = state.copy(checking = false, showAuth = true)
        }
    }

    // ---------- auth ----------

    /** Called by the login WebView once the site has set its session cookies. */
    fun onWebSignedIn() {
        if (!session.hasSession()) {
            state = state.copy(error = "No session yet — finish signing in on the page.")
            return
        }
        state = state.copy(showAuth = false, error = null, info = null)
        search(reset = true)
    }

    fun openAuth() {
        state = state.copy(showAuth = true, error = null)
    }

    fun closeAuth() {
        if (session.hasSession()) onWebSignedIn()
        else state = state.copy(showAuth = false)
    }

    fun signOut() {
        viewModelScope.launch {
            session.signOut()
            state = UiState(checking = false, showAuth = true)
            refreshDownloads()
        }
    }

    // ---------- browsing ----------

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

    fun selectTab(index: Int) {
        state = state.copy(tab = index)
        if (index == 1) refreshDownloads()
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
            }.onFailure { error ->
                val message = error.message ?: "Request failed"
                if (message.contains("HTTP 403") || message.contains("empty answer")) {
                    state = state.copy(
                        busy = false,
                        signedIn = false,
                        showAuth = true,
                        error = "Your session expired. Sign in again.",
                    )
                } else {
                    state = state.copy(busy = false, error = message)
                }
            }
        }
    }

    fun nextPage() {
        if (state.hasNext) search(reset = false)
    }

    fun jumpToFirstPage() {
        if (state.page > 1) search(reset = true)
    }

    // ---------- downloads ----------

    fun download(torrent: Torrent) {
        if (state.busy) return
        state = state.copy(busy = true, error = null, info = null)
        viewModelScope.launch {
            runCatching { session.download(torrent.id, torrent.title) }
                .onSuccess { file ->
                    state = state.copy(busy = false, info = "Saved ${file.name}")
                    refreshDownloads()
                }
                .onFailure { error ->
                    state = state.copy(busy = false, error = "Download failed: ${error.message}")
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
}

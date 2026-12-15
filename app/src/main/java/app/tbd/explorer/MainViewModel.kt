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
    val busy: Boolean = false,
    val error: String? = null,
    val info: String? = null,
    val otpNeeded: Boolean = false,
    val username: String = "",
    val password: String = "",
    val otp: String = "",
    val query: String = "",
    val category: String = "",
    val sort: String = "seeders",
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
        if (session.hasSession()) {
            state = state.copy(signedIn = true, checking = false)
            search(reset = true)
        } else {
            state = state.copy(checking = false)
        }
        refreshDownloads()
    }

    // ---------- auth ----------

    fun setUsername(value: String) {
        state = state.copy(username = value, error = null)
    }

    fun setPassword(value: String) {
        state = state.copy(password = value, error = null)
    }

    fun setOtp(value: String) {
        state = state.copy(otp = value, error = null)
    }

    fun signIn() {
        val username = state.username.trim()
        val password = state.password
        if (username.isEmpty() || password.isEmpty()) {
            state = state.copy(error = "Enter both your ID and password.")
            return
        }
        state = state.copy(busy = true, error = null, info = null)
        viewModelScope.launch {
            val result = runCatching { session.login(username, password) }
                .getOrElse { LoginResult.Failed(it.message ?: "Network error") }
            handleLogin(result)
        }
    }

    fun submitOtp() {
        val code = state.otp.trim()
        if (code.isEmpty()) {
            state = state.copy(error = "Enter the code from your email.")
            return
        }
        state = state.copy(busy = true, error = null, info = null)
        viewModelScope.launch {
            val result = runCatching { session.login(state.username.trim(), state.password, code, 2) }
                .getOrElse { LoginResult.Failed(it.message ?: "Network error") }
            handleLogin(result)
        }
    }

    /** Called after the WebView fallback has established a session. */
    fun onWebSignedIn() {
        if (!session.hasSession()) {
            state = state.copy(error = "No session found yet. Finish signing in first.")
            return
        }
        state = state.copy(
            signedIn = true,
            otpNeeded = false,
            password = "",
            error = null,
            info = null,
        )
        search(reset = true)
    }

    private fun handleLogin(result: LoginResult) {
        when (result) {
            is LoginResult.Success -> {
                state = state.copy(
                    signedIn = true,
                    busy = false,
                    otpNeeded = false,
                    password = "",
                    otp = "",
                    error = null,
                    info = null,
                )
                search(reset = true)
            }

            is LoginResult.NeedsOtp -> state = state.copy(
                busy = false,
                otpNeeded = true,
                info = result.message.ifBlank { "Enter the code sent to your email." },
            )

            is LoginResult.Failed -> state = state.copy(busy = false, error = result.message)

            is LoginResult.Blocked -> state = state.copy(
                busy = false,
                error = result.message,
            )
        }
    }

    fun signOut() {
        viewModelScope.launch {
            session.signOut()
            state = UiState(checking = false)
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
            val result = runCatching {
                session.search(
                    query = state.query,
                    page = page,
                    category = state.category,
                    sort = state.sort,
                    freeleech = state.freeleechOnly,
                    internalOnly = state.internalOnly,
                    activeOnly = state.activeOnly,
                )
            }
            result.onSuccess { resultPage ->
                state = state.copy(
                    busy = false,
                    items = if (reset) resultPage.items else state.items + resultPage.items,
                    total = resultPage.total,
                    page = page,
                    hasNext = resultPage.hasNext,
                    searched = true,
                )
            }.onFailure { error ->
                state = state.copy(
                    busy = false,
                    error = error.message ?: "Search failed",
                )
            }
        }
    }

    fun nextPage() {
        if (state.hasNext) search(reset = false)
    }

    fun previousPage() {
        if (state.page > 1) {
            // The endpoint only goes forward, so re-run from page 1 and keep the last page.
            state = state.copy(page = 1)
            search(reset = true)
        }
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

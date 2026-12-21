package com.torrentbd.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.torrentbd.app.ActivityInfo
import com.torrentbd.app.ActivityTorrent
import com.torrentbd.app.BonusHistoryItem
import com.torrentbd.app.CommentItem
import com.torrentbd.app.DownloadHistoryItem
import com.torrentbd.app.HnrItem
import com.torrentbd.app.MainViewModel
import com.torrentbd.app.NotificationItem
import com.torrentbd.app.RequestItem
import com.torrentbd.app.ReseedRequest
import com.torrentbd.app.SeedRate
import com.torrentbd.app.Tbd
import com.torrentbd.app.UiState

@Composable
private fun CenteredMessage(
    text: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
    )
}

// ---------------------------------------------------------------- bookmarks

@Composable
fun BookmarksScreen(state: UiState, vm: MainViewModel) {
    val page = state.bookmarks
    when {
        page == null && state.bookmarksLoading -> LoadingScreen("Loading bookmarks…")
        page == null -> CenteredMessage(
            text = state.error ?: "Could not load your bookmarks.",
            actionLabel = "Retry",
            onAction = { vm.loadBookmarks(force = true) },
        )
        else -> LazyColumn(
            state = rememberScrollToTopListState(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Bookmarks",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    IconButton(
                        onClick = { vm.loadBookmarks(force = true) },
                        enabled = !state.bookmarksLoading,
                    ) {
                        if (state.bookmarksLoading) {
                            ExpressiveLoader(size = 18.dp)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh bookmarks")
                        }
                    }
                }
            }

            item { SectionTitle("Torrents (${page.torrents.size})") }
            if (page.torrents.isEmpty()) {
                item {
                    Text(
                        text = "No bookmarked torrents yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                itemsIndexed(page.torrents, key = { _, torrent -> "bt-${torrent.id}" }) { index, torrent ->
                    TorrentResultCard(
                        torrent = torrent,
                        enabled = !state.busy,
                        onClick = { vm.openTorrent(torrent.id) },
                        onDownload = { vm.download(torrent.id, torrent.title) },
                        downloading = state.busy && state.downloadingId == torrent.id,
                        modifier = Modifier.staggeredAppear(index),
                    )
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                SectionTitle("Forum topics (${page.topics.size})")
            }
            if (page.topics.isEmpty()) {
                item {
                    Text(
                        text = "No bookmarked forum topics yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(page.topics, key = { "btopic-${it.id}" }) { topic ->
                    Card(
                        Modifier
                            .fillMaxWidth()
                            .bouncyClickable { vm.openForumTopic(topic.id, topic.title) },
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                text = topic.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (topic.meta.isNotBlank()) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = topic.meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- download history

@Composable
fun DownloadHistoryScreen(state: UiState, vm: MainViewModel) {
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = state.downloadHistoryQuery,
            onValueChange = vm::setDownloadHistoryQuery,
            placeholder = { Text("Search downloaded torrents") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (state.downloadHistoryQuery.isNotBlank()) {
                    IconButton(onClick = {
                        vm.setDownloadHistoryQuery("")
                        vm.loadDownloadHistory(reset = true)
                    }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { vm.loadDownloadHistory(reset = true) }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        )

        when {
            state.downloadHistoryLoading && state.downloadHistory.isEmpty() ->
                LoadingScreen("Loading download history…")

            state.downloadHistory.isEmpty() -> CenteredMessage(
                text = state.error ?: "No download history found.",
                actionLabel = "Retry",
                onAction = { vm.loadDownloadHistory(reset = true) },
            )

            else -> LazyColumn(
                state = rememberScrollToTopListState(),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Text(
                        text = "Download history · page ${state.downloadHistoryPage}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                itemsIndexed(
                    state.downloadHistory,
                    key = { _, item -> "dh-${item.id}" },
                ) { index, item ->
                    DownloadHistoryCard(
                        item = item,
                        state = state,
                        vm = vm,
                        modifier = Modifier.staggeredAppear(index),
                    )
                }
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (state.downloadHistoryLoading) {
                            ExpressiveLoader(size = 18.dp)
                        } else {
                            TextButton(
                                onClick = { vm.loadDownloadHistory(reset = false) },
                                enabled = state.downloadHistoryHasNext,
                            ) { Text(if (state.downloadHistoryHasNext) "Load next page" else "End of list") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadHistoryCard(
    item: DownloadHistoryItem,
    state: UiState,
    vm: MainViewModel,
    modifier: Modifier = Modifier,
) {
    val downloading = state.busy && state.downloadingId == item.id
    Card(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.active) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .background(Color(0xFF2E7D32), CircleShape),
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = if (item.active) "Active" else "Inactive",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.active) Color(0xFF2E7D32)
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { vm.openTorrent(item.id) },
                )
                Spacer(Modifier.height(4.dp))
                val meta = listOfNotNull(
                    item.uploader.takeIf { it.isNotBlank() }?.let { "by $it" },
                    item.size.takeIf { it.isNotBlank() },
                    item.completedOn.takeIf { it.isNotBlank() }?.let { "Completed $it" },
                    item.seedTime.takeIf { it.isNotBlank() }?.let { "Seed time $it" },
                )
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta.joinToString("  ·  "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = { vm.openTorrent(item.id) },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                ) { Text("Open torrent") }
            }
            IconButton(
                onClick = { vm.download(item.id, item.title) },
                enabled = !state.busy,
            ) {
                if (downloading) {
                    ExpressiveLoader(size = 16.dp)
                } else {
                    Icon(
                        Icons.Default.FileDownload,
                        contentDescription = "Re-download .torrent",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- activity

@Composable
fun ActivityOverviewScreen(state: UiState, vm: MainViewModel) {
    val info = state.activityInfo
    when {
        info == null && state.activityLoading -> LoadingScreen("Loading activity…")
        info == null -> CenteredMessage(
            text = state.error ?: "Could not load your activity.",
            actionLabel = "Retry",
            onAction = { vm.loadActivityFull() },
        )
        else -> LazyColumn(
            state = rememberScrollToTopListState(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Activity",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (state.activityLoading) {
                        ExpressiveLoader(size = 18.dp)
                    } else {
                        IconButton(onClick = { vm.loadActivityFull() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh activity")
                        }
                    }
                }
            }

            item {
                TrackerBadge(
                    label = state.trackerStatus?.label ?: if (state.trackerLoading) {
                        "Checking tracker status…"
                    } else "Tracker status unavailable",
                    online = state.trackerStatus?.online,
                    loading = state.trackerLoading,
                )
            }

            if (info.stats.isNotEmpty()) {
                items(info.stats.chunked(2)) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (label, value) ->
                            StatCard(label = label, value = value, modifier = Modifier.weight(1f))
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActivityCount(
                        label = "Currently Seeding",
                        value = info.seeding,
                        modifier = Modifier.weight(1f),
                        container = MaterialTheme.colorScheme.secondaryContainer,
                    )
                    ActivityCount(
                        label = "Currently Leeching",
                        value = info.leeching,
                        modifier = Modifier.weight(1f),
                        container = MaterialTheme.colorScheme.errorContainer,
                    )
                }
            }

            item { SectionTitle("Currently Seeding (${info.seedingItems.size})") }
            if (info.seedingItems.isEmpty()) {
                item {
                    Text(
                        text = "You are not seeding any torrents right now.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(info.seedingItems, key = { "seed-${it.id}" }) { torrent ->
                    ActivityTorrentRow(torrent = torrent, vm = vm)
                }
            }

            item { SectionTitle("Currently Leeching (${info.leechingItems.size})") }
            if (info.leechingItems.isEmpty()) {
                item {
                    Text(
                        text = "You are not leeching any torrents right now.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(info.leechingItems, key = { "leech-${it.id}" }) { torrent ->
                    ActivityTorrentRow(torrent = torrent, vm = vm)
                }
            }
        }
    }
}

@Composable
private fun TrackerBadge(label: String, online: Boolean?, loading: Boolean) {
    val container = when (online) {
        true -> Color(0xFF2E7D32).copy(alpha = 0.16f)
        false -> MaterialTheme.colorScheme.errorContainer
        null -> MaterialTheme.colorScheme.surfaceVariant
    }
    val content = when (online) {
        true -> Color(0xFF1B5E20)
        false -> MaterialTheme.colorScheme.onErrorContainer
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(color = container, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (loading) {
                ExpressiveLoader(size = 14.dp)
                Spacer(Modifier.width(8.dp))
            }
            Text(label, style = MaterialTheme.typography.labelLarge, color = content)
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ActivityCount(
    label: String,
    value: Int,
    modifier: Modifier = Modifier,
    container: Color,
) {
    Surface(color = container, shape = MaterialTheme.shapes.small, modifier = modifier) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun ActivityTorrentRow(torrent: ActivityTorrent, vm: MainViewModel) {
    Card(
        Modifier
            .fillMaxWidth()
            .bouncyClickable { vm.openTorrent(torrent.id) },
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = torrent.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = listOfNotNull(
                torrent.size.takeIf { it.isNotBlank() },
                torrent.seedtime.takeIf { it.isNotBlank() }?.let { "Seed time $it" },
                torrent.ratio.takeIf { it.isNotBlank() }?.let { "Ratio $it" },
                torrent.uploaded.takeIf { it.isNotBlank() }?.let { "↑ $it" },
                torrent.downloaded.takeIf { it.isNotBlank() }?.let { "↓ $it" },
            )
            if (meta.isNotEmpty()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = meta.joinToString("  ·  "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- notifications

@Composable
fun NotificationsScreen(state: UiState, vm: MainViewModel) {
    val uri = LocalUriHandler.current
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = state.notificationsQuery,
            onValueChange = vm::setNotificationsQuery,
            placeholder = { Text("Search notifications") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (state.notificationsQuery.isNotBlank()) {
                    IconButton(onClick = {
                        vm.setNotificationsQuery("")
                        vm.loadNotifications()
                    }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { vm.loadNotifications() }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (state.unreadCount > 0) "${state.unreadCount} unread" else "All caught up",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (state.notificationsLoading) {
                ExpressiveLoader(size = 18.dp)
            } else {
                TextButton(
                    onClick = vm::markAllNotificationsRead,
                    enabled = state.unreadCount > 0 && !state.notificationsMarking,
                ) {
                    Text(if (state.notificationsMarking) "Marking…" else "Mark all read")
                }
            }
        }

        when {
            state.notificationsLoading && state.notifications.isEmpty() -> LoadingScreen("Loading notifications…")
            state.notifications.isEmpty() -> CenteredMessage(
                text = state.error ?: "No notifications to show.",
                actionLabel = "Retry",
                onAction = { vm.loadNotifications() },
            )
            else -> LazyColumn(
                state = rememberScrollToTopListState(),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(
                    state.notifications,
                    key = { _, item -> "notif-${item.id}-${item.title.take(20)}" },
                ) { index, item ->
                    NotificationCard(
                        item = item,
                        modifier = Modifier.staggeredAppear(index),
                        onClick = {
                            val url = item.url
                            when {
                                url.contains("action=viewtopic", true) &&
                                    Regex("topicid=(\\d+)").containsMatchIn(url) -> {
                                    val id = Regex("topicid=(\\d+)").find(url)?.groupValues?.get(1)
                                        .orEmpty()
                                    if (id.isNotBlank()) vm.openForumTopic(id, item.title)
                                }
                                url.contains("torrents-details.php", true) &&
                                    Regex("id=(\\d+)").containsMatchIn(url) -> {
                                    val id = Regex("id=(\\d+)").find(url)?.groupValues?.get(1)
                                        .orEmpty()
                                    if (id.isNotBlank()) vm.openTorrent(id)
                                }
                                url.isNotBlank() -> runCatching { uri.openUri(url) }
                                else -> Unit
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    item: NotificationItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Card(
        modifier
            .fillMaxWidth()
            .bouncyClickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.unread) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape),
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    if (item.kind.isNotBlank()) {
                        Badge(
                            text = item.kind,
                            container = MaterialTheme.colorScheme.secondaryContainer,
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    if (item.time.isNotBlank()) {
                        Text(
                            text = item.time,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (item.unread) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- requests

@Composable
fun RequestsScreen(state: UiState, vm: MainViewModel) {
    Column(Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(Tbd.RequestSort.entries.toList()) { sort ->
                FilterChip(
                    selected = state.requestSort == sort,
                    onClick = { vm.setRequestSort(sort) },
                    label = { Text(sort.label) },
                )
            }
            item {
                FilterChip(
                    selected = state.requestMineOnly,
                    onClick = vm::toggleRequestMine,
                    label = { Text("My Requests") },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = state.requestQuery,
                onValueChange = vm::setRequestQuery,
                placeholder = { Text("Request name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.loadRequests(reset = true) }),
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = { vm.loadRequests(reset = true) }) { Text("Search") }
        }

        if (state.requestCategories.isNotEmpty() || state.requestCategory.isNotBlank()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = state.requestCategory.isBlank(),
                        onClick = { vm.setRequestCategory("") },
                        label = { Text("All categories") },
                    )
                }
                items(state.requestCategories) { (value, label) ->
                    FilterChip(
                        selected = state.requestCategory == value,
                        onClick = { vm.setRequestCategory(value) },
                        label = { Text(label) },
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        when {
            state.requestsLoading && state.requests.isEmpty() -> LoadingScreen("Loading requests…")
            state.requests.isEmpty() -> CenteredMessage(
                text = state.error ?: "No requests match these filters.",
                actionLabel = "Retry",
                onAction = { vm.loadRequests(reset = true) },
            )
            else -> LazyColumn(
                state = rememberScrollToTopListState(),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Text(
                        text = "Requests · page ${state.requestPage}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                itemsIndexed(state.requests, key = { _, item -> "req-${item.id}" }) { index, item ->
                    RequestCard(
                        item = item,
                        modifier = Modifier.staggeredAppear(index),
                        onClick = { vm.openRequestDetail(item.id) },
                    )
                }
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (state.requestsLoading) {
                            ExpressiveLoader(size = 18.dp)
                        } else {
                            TextButton(
                                onClick = { vm.loadRequests(reset = false) },
                                enabled = state.requestHasNext,
                            ) { Text(if (state.requestHasNext) "Load next page" else "End of list") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestCard(item: RequestItem, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier
            .fillMaxWidth()
            .bouncyClickable(onClick = onClick),
    ) {
        Column(Modifier.padding(12.dp)) {
            if (item.category.isNotBlank()) {
                Badge(item.category, MaterialTheme.colorScheme.secondaryContainer)
                Spacer(Modifier.height(5.dp))
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(5.dp))
            val meta = listOfNotNull(
                item.bounty.takeIf { it.isNotBlank() }?.let { "Upload $it" },
                item.seedbonus.takeIf { it.isNotBlank() }?.let { "Bonus $it" },
                item.votes.takeIf { it.isNotBlank() }?.let { "Votes $it" },
                item.expiry.takeIf { it.isNotBlank() }?.let { "Expires $it" },
            )
            if (meta.isNotEmpty()) {
                Text(
                    text = meta.joinToString("  ·  "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (item.addedBy.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Added by ${item.addedBy}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun RequestDetailScreen(state: UiState, vm: MainViewModel) {
    val uri = LocalUriHandler.current
    val detail = state.requestDetail
    when {
        detail == null && state.requestDetailLoading -> LoadingScreen("Loading request…")
        detail == null -> CenteredMessage(
            text = state.error ?: "Could not load this request.",
            actionLabel = "Retry",
            onAction = vm::retryRequestDetail,
        )
        else -> LazyColumn(
            state = rememberScrollToTopListState(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Card(Modifier.staggeredAppear(0)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = detail.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (detail.rows.isNotEmpty()) {
                            detail.rows.forEach { (label, value) ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Text(
                                        text = label,
                                        modifier = Modifier.width(110.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = value,
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (detail.description.isNotBlank()) {
                item {
                    Card(Modifier.staggeredAppear(1)) {
                        Column(Modifier.padding(14.dp)) {
                            SectionTitle("Description")
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = detail.description,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
            item {
                Text(
                    text = "Voting and filling requests arrive in 0.12.0.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = {
                    runCatching { uri.openUri(Tbd.requestDetailUrl(detail.id)) }
                }) { Text("Open in browser") }
            }
        }
    }
}

// ---------------------------------------------------------------- reseed requests

@Composable
fun ReseedScreen(state: UiState, vm: MainViewModel) {
    when {
        state.reseedLoading && state.reseedItems.isEmpty() -> LoadingScreen("Loading reseed requests…")
        state.reseedItems.isEmpty() -> CenteredMessage(
            text = state.error ?: "No reseed requests right now.",
            actionLabel = "Retry",
            onAction = { vm.loadReseed(reset = true) },
        )
        else -> LazyColumn(
            state = rememberScrollToTopListState(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    text = "Reseed requests · page ${state.reseedPage}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            itemsIndexed(
                state.reseedItems,
                key = { _, item -> "reseed-${item.torrentId}" },
            ) { index, item ->
                ReseedCard(item = item, vm = vm, modifier = Modifier.staggeredAppear(index))
            }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.reseedLoading) {
                        ExpressiveLoader(size = 18.dp)
                    } else {
                        TextButton(
                            onClick = { vm.loadReseed(reset = false) },
                            enabled = state.reseedHasNext,
                        ) { Text(if (state.reseedHasNext) "Load next page" else "End of list") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReseedCard(item: ReseedRequest, vm: MainViewModel, modifier: Modifier = Modifier) {
    Card(
        modifier
            .fillMaxWidth()
            .bouncyClickable { vm.openTorrent(item.torrentId) },
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            val meta = listOfNotNull(
                item.requester.takeIf { it.isNotBlank() }?.let { "Requested by $it" },
                item.validTill.takeIf { it.isNotBlank() }?.let { "Valid till $it" },
                item.reward.takeIf { it.isNotBlank() }?.let { "Reward $it" },
            )
            Text(
                text = meta.joinToString("  ·  "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------------------------------------------------------------- seedbonus

@Composable
fun SeedbonusScreen(state: UiState, vm: MainViewModel) {
    val info = state.seedbonusInfo
    when {
        info == null && state.seedbonusLoading -> LoadingScreen("Loading Seedbonus…")
        info == null -> CenteredMessage(
            text = state.error ?: "Could not load Seedbonus.",
            actionLabel = "Retry",
            onAction = { vm.loadSeedbonus() },
        )
        else -> LazyColumn(
            state = rememberScrollToTopListState(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Card(Modifier.staggeredAppear(0)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(
                            text = "Current balance",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = info.balance.ifBlank { "—" },
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = vm::openBonusHistory) { Text("History") }
                            OutlinedButton(onClick = vm::openBonusBreakdown) { Text("Breakdown") }
                        }
                    }
                }
            }

            if (info.howItWorks.isNotEmpty()) {
                item {
                    Card(Modifier.staggeredAppear(1)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SectionTitle("How it works")
                            info.howItWorks.forEach { line ->
                                Text(
                                    text = "•  $line",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionTitle("Shop (${info.shop.size})")
            }
            if (info.shop.isEmpty()) {
                item {
                    Text(
                        text = "No shop items were found on this page.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                itemsIndexed(info.shop, key = { _, item -> "shop-${item.name}-${item.cost}" }) { index, item ->
                    Card(Modifier.staggeredAppear(index + 2)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = item.name,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (item.cost.isNotBlank()) {
                                    Spacer(Modifier.width(8.dp))
                                    Badge(item.cost, MaterialTheme.colorScheme.primaryContainer)
                                }
                            }
                            if (item.description.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Redemption in the shop arrives in 0.12.0 — this screen is read-only.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun BonusHistoryScreen(state: UiState, vm: MainViewModel) {
    when {
        state.bonusHistoryLoading && state.bonusHistory.isEmpty() -> LoadingScreen("Loading history…")
        state.bonusHistory.isEmpty() -> CenteredMessage(
            text = state.error ?: "No Seedbonus trades recorded yet.",
            actionLabel = "Retry",
            onAction = { vm.loadBonusHistory(reset = true) },
        )
        else -> LazyColumn(
            state = rememberScrollToTopListState(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    text = "Seedbonus history · page ${state.bonusHistoryPage}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            itemsIndexed(
                state.bonusHistory,
                key = { index, item -> "bonus-$index-${item.date}-${item.type}" },
            ) { index, item ->
                BonusHistoryCard(item = item, modifier = Modifier.staggeredAppear(index))
            }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.bonusHistoryLoading) {
                        ExpressiveLoader(size = 18.dp)
                    } else {
                        TextButton(
                            onClick = { vm.loadBonusHistory(reset = false) },
                            enabled = state.bonusHistoryHasNext,
                        ) { Text(if (state.bonusHistoryHasNext) "Load next page" else "End of list") }
                    }
                }
            }
        }
    }
}

@Composable
private fun BonusHistoryCard(item: BonusHistoryItem, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.type.ifBlank { "Trade" },
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (item.points.isNotBlank()) {
                    Badge(item.points, MaterialTheme.colorScheme.primaryContainer)
                }
            }
            if (item.date.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.date,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val extra = listOfNotNull(
                item.redeemValue.takeIf { it.isNotBlank() }?.let { "Redeem value $it" },
                item.effect.takeIf { it.isNotBlank() }?.let { "Effect $it" },
            )
            if (extra.isNotEmpty()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = extra.joinToString("  ·  "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun BonusBreakdownScreen(state: UiState, vm: MainViewModel) {
    when {
        state.seedRatesLoading && state.seedRates.isEmpty() -> LoadingScreen("Loading seeding rates…")
        state.seedRates.isEmpty() -> CenteredMessage(
            text = state.error ?: "No per-torrent seeding rates are available right now.",
            actionLabel = "Retry",
            onAction = { vm.loadBonusBreakdown() },
        )
        else -> LazyColumn(
            state = rememberScrollToTopListState(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    text = "Per-torrent seeding rates",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            itemsIndexed(state.seedRates, key = { _, item -> "rate-${item.torrentId}" }) { index, item ->
                SeedRateCard(item = item, vm = vm, modifier = Modifier.staggeredAppear(index))
            }
        }
    }
}

@Composable
private fun SeedRateCard(item: SeedRate, vm: MainViewModel, modifier: Modifier = Modifier) {
    Card(
        modifier
            .fillMaxWidth()
            .bouncyClickable { vm.openTorrent(item.torrentId) },
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            val meta = listOfNotNull(
                item.rate.takeIf { it.isNotBlank() }?.let { "Rate $it" },
                item.seedtime.takeIf { it.isNotBlank() }?.let { "Seed time $it" },
                item.size.takeIf { it.isNotBlank() },
            )
            Text(
                text = meta.joinToString("  ·  "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------------------------------------------------------------- hit & run

@Composable
fun HnrScreen(state: UiState, vm: MainViewModel) {
    val page = state.hnr
    when {
        page == null && state.hnrLoading -> LoadingScreen("Loading hit & runs…")
        page == null -> CenteredMessage(
            text = state.error ?: "Could not load hit & run warnings.",
            actionLabel = "Retry",
            onAction = { vm.loadHnr() },
        )
        else -> LazyColumn(
            state = rememberScrollToTopListState(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (page.intro.isNotBlank()) {
                item {
                    Card(Modifier.staggeredAppear(0)) {
                        Column(Modifier.padding(14.dp)) {
                            SectionTitle("Seed To Go")
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = page.intro,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
            item { SectionTitle("Hit & run torrents (${page.items.size})") }
            if (page.items.isEmpty()) {
                item {
                    Text(
                        text = "No hit & run warnings — you are seeding everything required.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                itemsIndexed(page.items, key = { _, item -> "hnr-${item.torrentId}" }) { index, item ->
                    HnrCard(item = item, vm = vm, modifier = Modifier.staggeredAppear(index + 1))
                }
            }
            item {
                Text(
                    text = "Zapping hit & runs arrives in 0.12.0 — this screen is read-only.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HnrCard(item: HnrItem, vm: MainViewModel, modifier: Modifier = Modifier) {
    Card(
        modifier
            .fillMaxWidth()
            .bouncyClickable { vm.openTorrent(item.torrentId) },
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            val meta = listOfNotNull(
                item.seedtime.takeIf { it.isNotBlank() }?.let { "Seed time $it" },
                item.seedToGo.takeIf { it.isNotBlank() }?.let { "Seed to go $it" },
                item.data.takeIf { it.isNotBlank() },
            )
            if (meta.isNotEmpty()) {
                Text(
                    text = meta.joinToString("  ·  "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

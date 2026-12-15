package app.tbd.explorer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.tbd.explorer.MainViewModel
import app.tbd.explorer.Tbd
import app.tbd.explorer.Torrent
import app.tbd.explorer.UiState

@Composable
fun BrowseScreen(state: UiState, vm: MainViewModel) {
    var selected by remember { mutableStateOf<Torrent?>(null) }

    Column(Modifier.fillMaxSize()) {

        OutlinedTextField(
            value = state.query,
            onValueChange = vm::setQuery,
            placeholder = { Text("Search torrents") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (state.busy) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    IconButton(onClick = { vm.search(reset = true) }) {
                        Icon(Icons.Default.Search, contentDescription = "Search")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { vm.search(reset = true) }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(Tbd.CATEGORIES) { (value, label) ->
                FilterChip(
                    selected = state.category == value,
                    onClick = { vm.setCategory(value) },
                    label = { Text(label) },
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(Tbd.SORTS) { (value, label) ->
                FilterChip(
                    selected = state.sort == value,
                    onClick = { vm.setSort(value) },
                    label = { Text("Sort: $label") },
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = state.freeleechOnly,
                onClick = vm::toggleFreeleech,
                label = { Text("Freeleech") },
            )
            FilterChip(
                selected = state.internalOnly,
                onClick = vm::toggleInternal,
                label = { Text("Internal") },
            )
            FilterChip(
                selected = state.activeOnly,
                onClick = vm::toggleActive,
                label = { Text("Active") },
            )
        }

        MessageBanner(state.error, state.info, vm::dismissMessage)

            if (state.items.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    if (state.searched) "Nothing found. Try a different search or filter."
                    else "Loading the newest torrents…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    buildString {
                        append(state.total?.let { "$it results" } ?: "${state.items.size} results")
                        append(" · page ${state.page}")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { vm.search(reset = true) }, enabled = !state.busy) {
                    Text("Refresh")
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.items) { torrent ->
                    TorrentCard(
                        torrent = torrent,
                        enabled = !state.busy,
                        onClick = { selected = torrent },
                        onDownload = { vm.download(torrent.id, torrent.title) },
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = vm::jumpToFirstPage, enabled = state.page > 1 && !state.busy) {
                            Text("First page")
                        }
                        Spacer(Modifier.width(12.dp))
                        Text("Page ${state.page}", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.width(12.dp))
                        TextButton(onClick = vm::nextPage, enabled = state.hasNext && !state.busy) {
                            Text("Next")
                        }
                    }
                }
            }
        }
    }

    selected?.let { torrent ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = {
                Text(torrent.title, maxLines = 3, overflow = TextOverflow.Ellipsis)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DetailLine("Category", torrent.category)
                    DetailLine("Size", torrent.size)
                    DetailLine("Seeders", torrent.seeders.toString())
                    DetailLine("Leechers", torrent.leechers.toString())
                    DetailLine("Completed", torrent.completed.toString())
                    DetailLine("Uploader", torrent.uploader)
                    DetailLine("Added", torrent.added)
                    DetailLine("Torrent ID", torrent.id)
                    if (torrent.freeleech) DetailLine("Promo", "Freeleech")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.download(torrent.id, torrent.title)
                        selected = null
                    }
                ) { Text("Download .torrent") }
            },
            dismissButton = {
                TextButton(onClick = { selected = null }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    if (value.isBlank()) return
    Row {
        Text(
            label,
            Modifier.width(96.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun TorrentCard(
    torrent: Torrent,
    enabled: Boolean,
    onClick: () -> Unit,
    onDownload: () -> Unit,
) {
    Card(colors = CardDefaults.cardColors()) {
        Row(
            modifier = Modifier.clickable(onClick = onClick).padding(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = torrent.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = listOfNotNull(
                        torrent.category.takeIf { it.isNotBlank() },
                        torrent.size.takeIf { it.isNotBlank() },
                        "S ${torrent.seeders}",
                        "L ${torrent.leechers}",
                        "C ${torrent.completed}",
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (torrent.uploader.isNotBlank() || torrent.added.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = listOfNotNull(
                            torrent.uploader.takeIf { it.isNotBlank() },
                            torrent.added.takeIf { it.isNotBlank() },
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (torrent.freeleech) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            "FREELEECH",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
            IconButton(onClick = onDownload, enabled = enabled) {
                Icon(
                    Icons.Default.FileDownload,
                    contentDescription = "Download .torrent",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
fun MessageBanner(error: String?, info: String?, onDismiss: () -> Unit) {
    val text = error ?: info ?: return
    val container = if (error != null) MaterialTheme.colorScheme.errorContainer
    else MaterialTheme.colorScheme.secondaryContainer
    val content = if (error != null) MaterialTheme.colorScheme.onErrorContainer
    else MaterialTheme.colorScheme.onSecondaryContainer

    Surface(color = container, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = content)
            TextButton(onClick = onDismiss) { Text("Dismiss") }
        }
    }
}

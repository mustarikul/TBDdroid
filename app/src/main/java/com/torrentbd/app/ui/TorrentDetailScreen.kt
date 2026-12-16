package com.torrentbd.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.torrentbd.app.MainViewModel
import com.torrentbd.app.TorrentDetail
import com.torrentbd.app.UiState

/** The torrent's own page: stats, the files inside it, and the download button. */
@Composable
fun TorrentDetailScreen(detail: TorrentDetail?, state: UiState, vm: MainViewModel) {
    when {
        detail == null && state.torrentDetailLoading -> {
            LoadingScreen("Loading torrent…")
        }

        detail == null -> {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = state.error ?: "Could not load this torrent.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = vm::retryTorrent) { Text("Retry") }
            }
        }

        else -> TorrentDetailContent(detail, state, vm)
    }
}

@Composable
private fun TorrentDetailContent(detail: TorrentDetail, state: UiState, vm: MainViewModel) {
    val downloading = state.busy && state.downloadingId == detail.downloadId
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(Modifier.staggeredAppear()) {
                if (detail.posterUrl.isNotBlank()) {
                    PosterImage(
                        url = detail.posterUrl,
                        modifier = Modifier.width(96.dp).aspectRatio(2f / 3f),
                        contentDescription = detail.title,
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = detail.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { vm.download(detail.downloadId, detail.title) },
                        enabled = !state.busy,
                    ) {
                        if (downloading) {
                            ExpressiveLoader(dotSize = 4.dp, color = LocalContentColor.current)
                        } else {
                            Icon(Icons.Default.Download, contentDescription = null)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(if (downloading) "Working…" else "Download .torrent")
                    }
                }
            }
        }

        if (detail.info.isNotEmpty()) {
            item {
                Card(Modifier.staggeredAppear(1)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        detail.info.forEach { pair ->
                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    text = pair.first,
                                    modifier = Modifier.width(96.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(pair.second, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Files (${detail.files.size})",
                modifier = Modifier.staggeredAppear(2),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        items(detail.files) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = pair.first,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = pair.second,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

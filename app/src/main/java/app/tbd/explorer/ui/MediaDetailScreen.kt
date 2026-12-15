package app.tbd.explorer.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.tbd.explorer.MainViewModel
import app.tbd.explorer.MediaDetail
import app.tbd.explorer.MediaTorrent
import app.tbd.explorer.UiState

/** A movie or series: cover, facts, and every torrent the site lists for it. */
@Composable
fun MediaDetailScreen(detail: MediaDetail, state: UiState, vm: MainViewModel) {
    val uriHandler = LocalUriHandler.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row {
                PosterImage(
                    url = detail.posterUrl,
                    modifier = Modifier.width(110.dp).aspectRatio(2f / 3f),
                    contentDescription = detail.title,
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = detail.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    if (detail.year.isNotBlank()) {
                        Text(
                            text = detail.year,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (detail.genres.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(detail.genres, style = MaterialTheme.typography.bodySmall)
                    }
                    if (detail.language.isNotBlank()) {
                        Text(
                            text = detail.language,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    detail.ratings.forEach { (label, value) ->
                        Text(
                            text = "$label  $value",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (detail.imdbUrl.isNotBlank()) {
                        TextButton(
                            onClick = { runCatching { uriHandler.openUri(detail.imdbUrl) } },
                            contentPadding = PaddingValues(0.dp),
                        ) { Text("Open on IMDb") }
                    }
                }
            }
        }

        if (detail.plot.isNotBlank()) {
            item {
                Text(detail.plot, style = MaterialTheme.typography.bodyMedium)
            }
        }

        val facts = listOf(
            "Released" to detail.released,
            "Director" to detail.director,
            "Writer" to detail.writer,
            "Stars" to detail.stars,
        ).filter { it.second.isNotBlank() }

        if (facts.isNotEmpty()) {
            item {
                Card {
                    Column(Modifier.padding(12.dp)) {
                        facts.forEach { (label, value) ->
                            Row(Modifier.padding(vertical = 2.dp)) {
                                Text(
                                    text = label,
                                    modifier = Modifier.width(78.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(value, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Torrents (${detail.torrents.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        if (detail.torrents.isEmpty()) {
            item {
                Text(
                    "No torrents listed for this title yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        items(detail.torrents, key = { it.id }) { torrent ->
            MediaTorrentCard(
                torrent = torrent,
                enabled = !state.busy,
                onOpen = { vm.openTorrent(torrent.id) },
                onDownload = { vm.download(torrent.id, torrent.title) },
            )
        }
    }
}

@Composable
private fun MediaTorrentCard(
    torrent: MediaTorrent,
    enabled: Boolean,
    onOpen: () -> Unit,
    onDownload: () -> Unit,
) {
    Card {
        Row(
            modifier = Modifier.clickable(onClick = onOpen).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = torrent.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (torrent.freeleech) {
                        Badge(
                            text = "FREELEECH",
                            container = MaterialTheme.colorScheme.tertiaryContainer,
                            content = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                    if (torrent.internal) {
                        Badge(
                            text = "INTERNAL",
                            container = MaterialTheme.colorScheme.secondaryContainer,
                            content = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    if (torrent.type.isNotBlank()) {
                        Badge(
                            text = torrent.type,
                            container = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = listOfNotNull(
                        torrent.size.ifBlank { null },
                        "S ${torrent.seeders}",
                        "L ${torrent.leechers}",
                        "C ${torrent.completed}",
                    ).joinToString("  ·  "),
                    style = MaterialTheme.typography.labelMedium,
                )
                val sub = listOfNotNull(
                    torrent.uploader.ifBlank { null },
                    torrent.added.ifBlank { null },
                ).joinToString("  ·  ")
                if (sub.isNotBlank()) {
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onDownload, enabled = enabled) {
                Icon(Icons.Default.Download, contentDescription = "Download .torrent")
            }
        }
    }
}

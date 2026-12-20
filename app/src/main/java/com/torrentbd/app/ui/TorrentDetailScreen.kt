package com.torrentbd.app.ui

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.torrentbd.app.DetailSection
import com.torrentbd.app.MainViewModel
import com.torrentbd.app.TorrentDetail
import com.torrentbd.app.UiState

/** The torrent's own page: ratings, plot, grouped facts, MediaInfo, description, screenshots, files. */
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
    val sections: List<DetailSection> = detail.sections.ifEmpty {
        if (detail.info.isEmpty()) emptyList()
        else listOf(DetailSection("Details", detail.info))
    }
    var slot = 0
    fun nextSlot(): Int = slot++

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "hero") {
            Row(Modifier.staggeredAppear(nextSlot())) {
                if (detail.posterUrl.isNotBlank()) {
                    PosterImage(
                        url = detail.posterUrl,
                        modifier = Modifier
                            .width(104.dp)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(12.dp)),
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
                    if (detail.imdbRating.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        ImdbRatingBadge(
                            rating = detail.imdbRating,
                            url = detail.imdbUrl,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { vm.download(detail.downloadId, detail.title) },
                        enabled = !state.busy,
                    ) {
                        if (downloading) {
                            ExpressiveLoader(size = 16.dp, color = LocalContentColor.current)
                        } else {
                            Icon(Icons.Default.Download, contentDescription = null)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(if (downloading) "Working…" else "Download .torrent")
                    }
                }
            }
        }

        if (detail.ratings.isNotEmpty()) {
            item(key = "ratings") {
                DetailCard(title = "Ratings", slot = nextSlot()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(detail.ratings) { (label, value) ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (detail.plot.isNotBlank()) {
            item(key = "plot") {
                DetailCard(title = "Story", slot = nextSlot()) {
                    Text(
                        text = detail.plot,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        if (detail.facts.isNotEmpty()) {
            item(key = "facts") {
                DetailCard(title = "About", slot = nextSlot()) {
                    detail.facts.forEach { (label, value) ->
                        DetailRow(label = label, value = value)
                    }
                }
            }
        }

        if (detail.description.isNotBlank()) {
            item(key = "description") {
                DetailCard(title = "Description", slot = nextSlot()) {
                    Text(
                        text = detail.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        items(sections.size, key = { "section-$it" }) { index ->
            val section = sections[index]
            DetailCard(title = section.title, slot = nextSlot()) {
                section.rows.forEach { (label, value) ->
                    DetailRow(label = label, value = value)
                }
            }
        }

        items(detail.mediaInfo.size, key = { "media-$it" }) { index ->
            val section = detail.mediaInfo[index]
            DetailCard(title = section.title, slot = nextSlot()) {
                section.rows.forEach { (label, value) ->
                    DetailRow(label = label, value = value)
                }
            }
        }

        if (detail.screenshots.isNotEmpty()) {
            item(key = "screenshots") {
                DetailCard(title = "Screenshots (${detail.screenshots.size})", slot = nextSlot()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(detail.screenshots) { url ->
                            val uri = LocalUriHandler.current
                            PosterImage(
                                url = url,
                                modifier = Modifier
                                    .width(200.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { runCatching { uri.openUri(url) } },
                                contentDescription = "Screenshot",
                            )
                        }
                    }
                }
            }
        }

        if (detail.files.isNotEmpty()) {
            item(key = "files-title") {
                Text(
                    text = "Files (${detail.files.size})",
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .staggeredAppear(nextSlot()),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            items(detail.files) { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp, horizontal = 2.dp),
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
}

@Composable
private fun ImdbRatingBadge(rating: String, url: String) {
    val uri = LocalUriHandler.current
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(enabled = url.isNotBlank()) {
                runCatching { uri.openUri(url) }
            },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                modifier = Modifier.width(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "IMDb $rating / 10",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun DetailCard(
    title: String,
    slot: Int,
    content: @Composable () -> Unit,
) {
    Card(Modifier.staggeredAppear(slot)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            text = label,
            modifier = Modifier.width(104.dp),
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

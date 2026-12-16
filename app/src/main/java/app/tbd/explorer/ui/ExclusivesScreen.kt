package app.tbd.explorer.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.tbd.explorer.Exclusive
import app.tbd.explorer.MainViewModel
import app.tbd.explorer.UiState

/**
 * The home page's "Exclusives" showcase as its own tab: a swipeable deck of cards, one
 * torrent per page, with its poster, title, size and swarm counts.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExclusivesScreen(state: UiState, vm: MainViewModel) {
    when {
        state.exclusivesLoading && state.exclusives.isEmpty() -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        state.exclusives.isEmpty() -> {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = state.error ?: "No exclusives to show right now.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { vm.loadExclusives(force = true) }) { Text("Retry") }
            }
        }

        else -> {
            val items = state.exclusives
            val pagerState = rememberPagerState(initialPage = 0, pageCount = { items.size })

            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Exclusives",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "Swipe to explore",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    pageSpacing = 12.dp,
                ) { page ->
                    ExclusiveCard(
                        item = items[page],
                        enabled = !state.busy,
                        onClick = { vm.openTorrent(items[page].id) },
                    )
                }

                if (items.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items.indices.forEach { index ->
                            val selected = index == pagerState.currentPage
                            Surface(
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape,
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .size(if (selected) 9.dp else 7.dp),
                            ) {}
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExclusiveCard(item: Exclusive, enabled: Boolean, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick),
    ) {
        Column {
            PosterImage(
                url = item.posterUrl,
                modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f),
                contentDescription = item.title,
            )
            Column(Modifier.padding(14.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.size.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = item.size,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatPill("Seeders", item.seeders.toString(), MaterialTheme.colorScheme.secondaryContainer)
                    StatPill("Leechers", item.leechers.toString(), MaterialTheme.colorScheme.errorContainer)
                    StatPill("Completed", item.completed.toString(), MaterialTheme.colorScheme.tertiaryContainer)
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String, container: androidx.compose.ui.graphics.Color) {
    Surface(color = container, shape = RoundedCornerShape(6.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "$label $value",
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

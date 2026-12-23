package com.torrentbd.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.torrentbd.app.R
import com.torrentbd.app.TbdImages
import com.torrentbd.app.Torrent
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.flow.distinctUntilChanged

/** True while the user has chosen "Data saver": posters and avatars are left unloaded. */
val LocalDataSaver = staticCompositionLocalOf { false }

/** A poster with a neutral box underneath, so the layout stays stable while loading. */
@Composable
fun PosterImage(
    url: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
        if (url.isNotBlank() && !LocalDataSaver.current) {
            val context = LocalContext.current
            AsyncImage(
                model = ImageRequest.Builder(context).data(url).crossfade(true).build(),
                imageLoader = TbdImages.loader(context),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}


/**
 * Modern scroll-aware headers: hide the in-page controls while a list scrolls down and
 * bring them back on the first upward drag. A small delta is accumulated so finger jitter
 * does not toggle the header; at the top of the list the header is always shown.
 */
@Composable
fun rememberScrollAwareHeader(listState: LazyListState, enabled: Boolean = true): Boolean {
    var visible by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(listState, enabled) {
        if (!enabled) {
            visible = true
            return@LaunchedEffect
        }
        var lastPosition = -1L
        var accumulated = 0L
        snapshotFlow {
            listState.firstVisibleItemIndex.toLong() * 100_000L +
                listState.firstVisibleItemScrollOffset.toLong()
        }.distinctUntilChanged().collect { position ->
            if (lastPosition < 0L) lastPosition = position
            val delta = position - lastPosition
            lastPosition = position
            val atTop = listState.firstVisibleItemIndex == 0 &&
                listState.firstVisibleItemScrollOffset <= 4
            if (atTop) {
                visible = true
                accumulated = 0L
            } else if (delta != 0L) {
                if (accumulated != 0L && (delta > 0L) != (accumulated > 0L)) {
                    accumulated = delta
                } else {
                    accumulated += delta
                }
                if (accumulated > 24L) {
                    visible = false
                    accumulated = 0L
                } else if (accumulated < -24L) {
                    visible = true
                    accumulated = 0L
                }
            }
        }
    }
    return visible
}

/**
 * One torrent result row, shared by the home Torrents block and the Search tab: type,
 * title, size, uploader, time, swarm counts and a direct .torrent download button.
 */
@Composable
fun TorrentResultCard(
    torrent: Torrent,
    enabled: Boolean,
    onClick: () -> Unit,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier,
    downloading: Boolean = false,
) {
    Card(
        modifier
            .fillMaxWidth()
            .bouncyClickable(enabled = enabled, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) {
                if (torrent.category.isNotBlank() || torrent.freeleech) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (torrent.category.isNotBlank()) {
                            Badge(
                                text = torrent.category,
                                container = MaterialTheme.colorScheme.secondaryContainer,
                            )
                        }
                        if (torrent.freeleech) {
                            Spacer(Modifier.width(6.dp))
                            Badge(
                                text = "FREELEECH",
                                container = MaterialTheme.colorScheme.primaryContainer,
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                }
                Text(
                    text = torrent.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = listOfNotNull(
                        torrent.size.takeIf { it.isNotBlank() },
                        "S ${torrent.seeders}",
                        "L ${torrent.leechers}",
                        "C ${torrent.completed}",
                    ).joinToString("  ·  "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (torrent.uploader.isNotBlank() || torrent.added.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = listOfNotNull(
                            torrent.uploader.takeIf { it.isNotBlank() },
                            torrent.added.takeIf { it.isNotBlank() },
                        ).joinToString("  ·  "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onDownload, enabled = enabled) {
                if (downloading) {
                    ExpressiveLoader(size = 16.dp)
                } else {
                    Icon(
                        Icons.Default.FileDownload,
                        contentDescription = "Download .torrent",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
fun Badge(
    text: String,
    container: Color,
    content: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(color = container, shape = RoundedCornerShape(4.dp)) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = content,
        )
    }
}

@Composable
fun NoticeBanner(
    error: String?,
    info: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var message by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    LaunchedEffect(error, info) {
        if (error != null || info != null) {
            message = error ?: info.orEmpty()
            isError = error != null
        }
    }

    AnimatedVisibility(
        visible = error != null || info != null,
        enter = expandVertically(
            animationSpec = spring(
                dampingRatio = 0.82f,
                stiffness = Spring.StiffnessMedium,
            ),
        ) + fadeIn(),
        exit = shrinkVertically(
            animationSpec = spring(
                dampingRatio = 0.9f,
                stiffness = Spring.StiffnessMedium,
            ),
        ) + fadeOut(),
    ) {
        Surface(
            color = if (isError) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(0.dp, 0.dp, 18.dp, 18.dp),
            modifier = modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = message,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isError) MaterialTheme.colorScheme.onErrorContainer
                    else MaterialTheme.colorScheme.onSecondaryContainer,
                )
                TextButton(onClick = onDismiss) { Text("OK") }
            }
        }
    }
}

/** Full-area loading state with the app's expressive loader and a short status line. */
@Composable
fun LoadingScreen(label: String = "Loading…", modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ExpressiveLoader()
            Spacer(Modifier.height(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** "Offline copy" chip shown when a screen is displaying saved data instead of a live page. */
@Composable
fun OfflineChip(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.CloudOff,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = stringResource(R.string.offline_chip),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/** Counts up to [value] when it changes, or snaps straight there with reduced motion. */
@Composable
fun AnimatedCounter(
    value: Int,
    modifier: Modifier = Modifier,
    suffix: String = "",
) {
    val reduced = rememberReducedMotion()
    val animated by animateIntAsState(
        targetValue = value,
        animationSpec = tween(durationMillis = 520),
        label = "animatedCounter",
    )
    val shown = if (reduced) value else animated
    Text(
        text = shown.toString() + suffix,
        modifier = modifier,
    )
}

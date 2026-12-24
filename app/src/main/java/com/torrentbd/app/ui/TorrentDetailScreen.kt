package com.torrentbd.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.ImageRequest
import com.torrentbd.app.TbdImages
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.torrentbd.app.DetailSection
import com.torrentbd.app.MainViewModel
import com.torrentbd.app.Tbd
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TorrentDetailContent(detail: TorrentDetail, state: UiState, vm: MainViewModel) {
    val downloading = state.busy && state.downloadingId == detail.downloadId
    val sections: List<DetailSection> = detail.sections.ifEmpty {
        if (detail.info.isEmpty()) emptyList()
        else listOf(DetailSection("Details", detail.info))
    }
    var slot = 0
    fun nextSlot(): Int = slot++
    val uri = LocalUriHandler.current
    val view = LocalView.current
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    var visibleComments by remember(detail.id) { mutableStateOf(4) }

    LazyColumn(
        state = rememberScrollToTopListState(),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "hero") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredAppear(nextSlot()),
                shape = TbdHeroShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 1.dp,
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp)) {
                    if (detail.posterUrl.isNotBlank()) {
                        PosterImage(
                            url = detail.posterUrl,
                            modifier = Modifier
                                .width(108.dp)
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(22.dp)),
                            contentDescription = detail.title,
                        )
                        Spacer(Modifier.width(14.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = detail.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() },
                        )
                        if (state.torrentDetailOffline) {
                            Spacer(Modifier.height(6.dp))
                            OfflineChip()
                        }
                        if (detail.imdbRating.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            ImdbRatingBadge(
                                rating = detail.imdbRating,
                                url = detail.imdbUrl,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                view.confirmHaptic()
                                vm.download(detail.downloadId, detail.title)
                            },
                            enabled = !state.busy,
                            shape = TbdPillShape,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            if (downloading) {
                                ExpressiveLoader(size = 16.dp, color = LocalContentColor.current)
                            } else {
                                Icon(Icons.Default.Download, contentDescription = null)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(if (downloading) "Working…" else "Download .torrent")
                        }
                        if (detail.trailerUrl.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = {
                                    view.tickHaptic()
                                    runCatching { uri.openUri(detail.trailerUrl) }
                                },
                                shape = TbdPillShape,
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Play trailer")
                            }
                        }
                    }
                }
            }
        }

        item(key = "actions") {
            TorrentActionsCard(detail, state, vm)
        }

        detail.uploader?.let { uploader ->
            item(key = "uploader") {
                DetailCard(title = "Uploaded by", slot = nextSlot()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (uploader.userId.isNotBlank() && !uploader.anonymous) {
                                        Modifier.clickable { vm.openUser(uploader.userId) }
                                    } else Modifier,
                                ),
                        ) {
                            Text(
                                text = uploader.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (uploader.userId.isNotBlank() && !uploader.anonymous) {
                                    MaterialTheme.colorScheme.primary
                                } else MaterialTheme.colorScheme.onSurface,
                            )
                            val meta = listOfNotNull(
                                uploader.rank.takeIf { it.isNotBlank() },
                                uploader.reputation.takeIf { it.isNotBlank() }
                                    ?.let { "Reputation $it" },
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
                    if (uploader.badges.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(uploader.badges) { badge ->
                                Badge(badge, MaterialTheme.colorScheme.secondaryContainer)
                            }
                        }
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
                            val link = detail.ratingLinks[label].orEmpty()
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(enabled = link.isNotBlank()) {
                                        runCatching { uri.openUri(link) }
                                    },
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
            var expanded by remember(section.title) { mutableStateOf(true) }
            DetailCard(
                title = section.title,
                slot = nextSlot(),
                action = {
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(
                            if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (expanded) "Collapse" else "Expand",
                        )
                    }
                },
            ) {
                AnimatedVisibility(visible = expanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        section.rows.forEach { (label, value) ->
                            DetailRow(label = label, value = value)
                        }
                    }
                }
            }
        }

        if (detail.screenshots.isNotEmpty()) {
            item(key = "screenshots") {
                DetailCard(title = "Screenshots (${detail.screenshots.size})", slot = nextSlot()) {
                    val pagerState = rememberPagerState(pageCount = { detail.screenshots.size })
                    Box(Modifier.fillMaxWidth()) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxWidth(),
                        ) { page ->
                            ScreenshotImage(
                                url = detail.screenshots[page],
                                contentDescription = "Screenshot ${page + 1}",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewerIndex = page },
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.6f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp),
                        ) {
                            Text(
                                text = "${pagerState.currentPage + 1} / ${detail.screenshots.size}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }

        item(key = "comments-header") {
            DetailCard(
                title = "Comments" + (state.commentsTotal?.let { " ($it)" }
                    ?: state.comments.takeIf { it.isNotEmpty() }?.let { " (${it.size})" }
                    ?: ""),
                slot = nextSlot(),
                action = {
                    TextButton(onClick = {
                        runCatching { uri.openUri(Tbd.commentsUrl(detail.id, 1)) }
                    }) { Text("Open in browser") }
                },
            ) {
                TorrentCommentComposer(detail.id, state, vm)
                if (state.commentsLoading && state.comments.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExpressiveLoader(size = 16.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Loading comments…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else if (state.comments.isEmpty()) {
                    Text(
                        text = "No comments on this torrent yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    val shown = minOf(visibleComments, state.comments.size)
                    val total = state.commentsTotal ?: state.comments.size
                    Text(
                        text = "Showing $shown of $total comments.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        itemsIndexed(
            state.comments.take(visibleComments),
            key = { index, comment -> "comment-$index-${comment.id}-${comment.author}" },
        ) { index, comment ->
            Card(Modifier.fillMaxWidth().staggeredAppear(nextSlot())) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (comment.userId.isNotBlank()) {
                                        Modifier.clickable { vm.openUser(comment.userId) }
                                    } else Modifier,
                                ),
                        ) {
                            Text(
                                text = comment.author,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (comment.userId.isNotBlank()) {
                                    MaterialTheme.colorScheme.primary
                                } else MaterialTheme.colorScheme.onSurface,
                            )
                            val meta = listOfNotNull(
                                comment.rank.takeIf { it.isNotBlank() },
                                comment.time.takeIf { it.isNotBlank() },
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
                    if (comment.body.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = comment.body,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }

        if (state.comments.isNotEmpty() || state.commentsHasNext) {
            item(key = "comments-footer") {
                val hiddenLoaded = state.comments.size > visibleComments
                val canLoadMore = state.commentsHasNext
                if (state.commentsLoading) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExpressiveLoader(size = 18.dp)
                    }
                } else if (hiddenLoaded || canLoadMore) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = {
                                visibleComments += 4
                                if (!hiddenLoaded && canLoadMore) vm.loadMoreComments()
                            },
                        ) { Text("Show more comments") }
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

    viewerIndex?.let { index ->
        if (detail.screenshots.isNotEmpty()) {
            ScreenshotViewer(
                urls = detail.screenshots,
                initialIndex = index.coerceIn(0, detail.screenshots.lastIndex),
                onDismiss = { viewerIndex = null },
                onSave = vm::saveImage,
            )
        }
    }
}

/** Full-screen screenshot pager with pinch zoom and a save button. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScreenshotViewer(
    urls: List<String>,
    initialIndex: Int,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { urls.size })
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        offset = if (scale > 1f) offset + panChange else Offset.Zero
    }
    LaunchedEffect(pagerState.currentPage) {
        scale = 1f
        offset = Offset.Zero
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .transformable(transformState),
                    contentAlignment = Alignment.Center,
                ) {
                    ScreenshotImage(
                        url = urls[page],
                        contentDescription = "Screenshot ${page + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            },
                    )
                }
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.55f),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${urls.size}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        )
                        IconButton(onClick = { onSave(urls[pagerState.currentPage]) }) {
                            Icon(Icons.Default.SaveAlt, contentDescription = "Save image", tint = Color.White)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

/** Screenshot thumbnail / preview with a loader until the image is ready. */
@Composable
private fun ScreenshotImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (url.isBlank() || LocalDataSaver.current) {
            Text(
                text = if (url.isBlank()) "No image" else "Data saver is on",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context).data(url).crossfade(true).build(),
                imageLoader = TbdImages.loader(context),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            ) {
                when (painter.state) {
                    is AsyncImagePainter.State.Loading -> ExpressiveLoader(
                        size = 18.dp,
                        contained = false,
                    )
                    is AsyncImagePainter.State.Error -> Text(
                        text = "Couldn't load image",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> SubcomposeAsyncImageContent()
                }
            }
        }
    }
}

@Composable
private fun ImdbRatingBadge(rating: String, url: String) {
    val uri = LocalUriHandler.current
    val view = LocalView.current
    Surface(
        shape = TbdPillShape,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier
            .clip(TbdPillShape)
            .clickable(enabled = url.isNotBlank()) {
                view.tickHaptic()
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
    action: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.staggeredAppear(slot),
        shape = TbdInnerShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                action?.invoke()
            }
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

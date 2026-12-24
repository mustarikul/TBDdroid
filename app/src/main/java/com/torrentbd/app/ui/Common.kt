package com.torrentbd.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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

/** A poster with a tonally matched box underneath, so the layout stays stable while loading. */
@Composable
fun PosterImage(
    url: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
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
 * One torrent result row, shared by the home Torrents block and the Search tab: a tonal
 * contained card with a leading accent bar, category pills, title, size, uploader, time,
 * swarm counts and a direct .torrent download button.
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
    val scheme = MaterialTheme.colorScheme
    val view = LocalView.current
    val accent = if (torrent.freeleech) scheme.primary else scheme.tertiary
    Card(
        modifier = modifier
            .fillMaxWidth()
            .bouncyClickable(enabled = enabled, onClick = onClick),
        shape = TbdInnerShape,
        colors = CardDefaults.cardColors(
            containerColor = scheme.surfaceContainerLow,
            contentColor = scheme.onSurface,
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp,
            pressedElevation = 1.dp,
            focusedElevation = 1.dp,
            hoveredElevation = 1.dp,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 5.dp)
                    .width(4.dp)
                    .height(40.dp)
                    .clip(TbdPillShape)
                    .background(accent),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                if (torrent.category.isNotBlank() || torrent.freeleech) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (torrent.category.isNotBlank()) {
                            Badge(
                                text = torrent.category,
                                container = scheme.secondaryContainer,
                                content = scheme.onSecondaryContainer,
                            )
                        }
                        if (torrent.category.isNotBlank() && torrent.freeleech) {
                            Spacer(Modifier.width(6.dp))
                        }
                        if (torrent.freeleech) {
                            Badge(
                                text = "FREELEECH",
                                container = scheme.primaryContainer,
                                content = scheme.onPrimaryContainer,
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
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
                    color = scheme.onSurfaceVariant,
                )
                if (torrent.uploader.isNotBlank() || torrent.added.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = listOfNotNull(
                            torrent.uploader.takeIf { it.isNotBlank() },
                            torrent.added.takeIf { it.isNotBlank() },
                        ).joinToString("  ·  "),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = {
                    view.confirmHaptic()
                    onDownload()
                },
                enabled = enabled,
            ) {
                if (downloading) {
                    ExpressiveLoader(size = 18.dp)
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(scheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.FileDownload,
                            contentDescription = "Download .torrent",
                            tint = scheme.onPrimaryContainer,
                        )
                    }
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
    Surface(color = container, contentColor = content, shape = TbdPillShape) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = content,
        )
    }
}

/**
 * Floating tonal notice used for errors and confirmations. It slides and springs in from
 * the top edge, plays a reject/confirm haptic once, and dismisses itself or on tap.
 */
@Composable
fun NoticeBanner(
    error: String?,
    info: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduced = rememberReducedMotion()
    val view = LocalView.current
    var message by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    LaunchedEffect(error, info) {
        if (error != null || info != null) {
            message = error ?: info.orEmpty()
            isError = error != null
            if (error != null) view.rejectHaptic() else view.confirmHaptic()
        }
    }

    AnimatedVisibility(
        visible = error != null || info != null,
        modifier = modifier,
        enter = if (reduced) {
            fadeIn(tween(0))
        } else {
            slideInVertically(
                animationSpec = TbdMotion.expressiveSpatial(),
                initialOffsetY = { height -> -height },
            ) + fadeIn(tween(TbdMotion.FAST_MS)) + scaleIn(
                animationSpec = TbdMotion.expressiveSpatial(),
                initialScale = 0.94f,
            )
        },
        exit = if (reduced) {
            fadeOut(tween(0))
        } else {
            slideOutVertically(
                animationSpec = TbdMotion.standardSpatial(),
                targetOffsetY = { height -> -height },
            ) + fadeOut(tween(TbdMotion.FAST_MS)) + scaleOut(
                animationSpec = TbdMotion.standardSpatial(),
                targetScale = 0.94f,
            )
        },
    ) {
        val container = if (isError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        }
        val content = if (isError) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        }
        Surface(
            color = container,
            contentColor = content,
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 3.dp,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
        ) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (isError) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = message,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = content,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
                TextButton(
                    onClick = {
                        view.tickHaptic()
                        onDismiss()
                    },
                ) {
                    Text("OK", fontWeight = FontWeight.Bold, color = content)
                }
            }
        }
    }
}

/** Full-area loading state with the app's expressive loader and a short status line. */
@Composable
fun LoadingScreen(label: String = "Loading…", modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ExpressiveLoader(size = 56.dp)
            Spacer(Modifier.height(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** "Offline copy" chip shown when a screen is displaying saved data instead of a live page. */
@Composable
fun OfflineChip(modifier: Modifier = Modifier) {
    Surface(
        shape = TbdPillShape,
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

/**
 * Expressive two-or-more-way switcher: a tonal rounded track with a primary pill that
 * glides between options. Used for the Browse hub's Torrents / Movies / TV switch.
 * Selection plays a segment tick and the whole control exposes proper Tab semantics.
 */
@Composable
fun TbdSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduced = rememberReducedMotion()
    val view = LocalView.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val interactionSource = remember { MutableInteractionSource() }
                val container by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        Color.Transparent
                    },
                    animationSpec = if (reduced) snap() else TbdMotion.effects(),
                    label = "segmentContainer",
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = if (reduced) snap() else TbdMotion.effects(),
                    label = "segmentContent",
                )
                val scale by animateFloatAsState(
                    targetValue = if (selected || reduced) 1f else 0.97f,
                    animationSpec = if (reduced) snap() else TbdMotion.expressiveSpatialFast(),
                    label = "segmentScale",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .padding(horizontal = 2.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(20.dp))
                        .background(container)
                        .selectable(
                            selected = selected,
                            interactionSource = interactionSource,
                            indication = LocalIndication.current,
                            role = Role.Tab,
                            onClick = {
                                if (selected) view.tickHaptic() else view.toggleHaptic()
                                onSelect(index)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(horizontal = 8.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Expressive hero header: an asymmetric tonal container with a rounded icon tile,
 * emphasised title, optional version/status pill and optional supporting copy.
 */
@Composable
fun TbdHeroHeader(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badge: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = TbdHeroShape,
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = 1.dp,
    ) {
        Box(Modifier.fillMaxWidth().padding(20.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor.copy(alpha = 0.10f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(84.dp),
            )
            Column(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(contentColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = title,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!badge.isNullOrBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = TbdPillShape,
                            color = contentColor.copy(alpha = 0.14f),
                            contentColor = contentColor,
                        ) {
                            Text(
                                text = badge,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = contentColor,
                                maxLines = 1,
                            )
                        }
                    }
                }
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = contentColor.copy(alpha = 0.86f),
                    )
                }
            }
        }
    }
}

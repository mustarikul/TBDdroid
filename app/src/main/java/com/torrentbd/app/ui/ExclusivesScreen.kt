package com.torrentbd.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.torrentbd.app.Exclusive
import com.torrentbd.app.MainViewModel
import com.torrentbd.app.R
import com.torrentbd.app.UiState
import kotlinx.coroutines.flow.drop
import kotlin.math.absoluteValue

/**
 * The home page's "Exclusives" showcase as its own tab: a swipeable deck of cards, one
 * torrent per page, with its poster, title, size and swarm counts. Each card uses an
 * asymmetric expressive hero shape, a coral EXCLUSIVE pill and a contained stats footer.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExclusivesScreen(state: UiState, vm: MainViewModel) {
    val reduced = rememberReducedMotion()
    val view = LocalView.current
    when {
        state.exclusivesLoading && state.exclusives.isEmpty() -> {
            LoadingScreen("Loading exclusives…")
        }

        state.exclusives.isEmpty() -> {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = TbdHeroShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(84.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = state.error ?: "No exclusives to show right now.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        view.tickHaptic()
                        vm.loadExclusives(force = true)
                    },
                ) { Text("Retry") }
            }
        }

        else -> {
            val items = state.exclusives
            val pagerState = rememberPagerState(initialPage = 0, pageCount = { items.size })
            // The deck is newest-first. When a refresh brings in a new leading card, snap
            // back to the front so the additions are the first thing shown instead of
            // staying parked on an older card.
            val leadId = items.firstOrNull()?.id
            var seenLead by rememberSaveable { mutableStateOf<String?>(null) }
            LaunchedEffect(leadId) {
                if (seenLead != null && leadId != seenLead) {
                    pagerState.animateScrollToPage(0)
                }
                seenLead = leadId
            }
            // A crisp detent as each card settles, so swiping the deck has a physical edge.
            LaunchedEffect(pagerState) {
                snapshotFlow { pagerState.currentPage }.drop(1).collect {
                    view.detentHaptic()
                }
            }

            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 4.dp)
                        .staggeredAppear(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Exclusives",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() },
                        )
                        Spacer(Modifier.height(5.dp))
                        Surface(
                            shape = TbdPillShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.animateContentSize(
                                animationSpec = if (reduced) snap() else TbdMotion.standardSpatial(),
                            ),
                        ) {
                            AnimatedContent(
                                targetState = "${pagerState.currentPage + 1} / ${items.size}",
                                transitionSpec = {
                                    fadeIn(tween(if (reduced) 0 else 180)) togetherWith
                                        fadeOut(tween(if (reduced) 0 else 120))
                                },
                                label = "exclusiveCounter",
                            ) { counter ->
                                Text(
                                    text = counter,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                    FilledTonalButton(
                        onClick = {
                            view.tickHaptic()
                            vm.openFeatured(false)
                        },
                    ) { Text("Featured archive") }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    pageSpacing = 12.dp,
                    // Settle quickly so a tap right after a swipe lands on the card instead
                    // of being swallowed by a slow snap animation still in progress.
                    flingBehavior = PagerDefaults.flingBehavior(
                        state = pagerState,
                        lowVelocityAnimationSpec = tween(
                            durationMillis = 140,
                            easing = FastOutSlowInEasing,
                        ),
                        snapAnimationSpec = tween(
                            durationMillis = 140,
                            easing = FastOutSlowInEasing,
                        ),
                    ),
                ) { page ->
                    val pageOffset = (
                        (pagerState.currentPage - page) +
                            pagerState.currentPageOffsetFraction
                        ).absoluteValue.coerceIn(0f, 1f)
                    val pageScale = if (reduced) 1f else lerp(0.9f, 1f, 1f - pageOffset)
                    val pageAlpha = if (reduced) 1f else lerp(0.55f, 1f, 1f - pageOffset)
                    Box(
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            scaleX = pageScale
                            scaleY = pageScale
                            alpha = pageAlpha
                        },
                    ) {
                        ExclusiveCard(
                            item = items[page],
                            enabled = !state.busy,
                            onClick = { vm.openTorrent(items[page].id) },
                        )
                    }
                }

                if (items.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items.indices.forEach { index ->
                            val selected = index == pagerState.currentPage
                            val indicatorWidth by animateDpAsState(
                                targetValue = if (selected) 24.dp else 8.dp,
                                animationSpec = if (reduced) snap() else spring(
                                    dampingRatio = 0.55f,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                                label = "exclusiveIndicator",
                            )
                            val indicatorColor by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                animationSpec = if (reduced) snap() else TbdMotion.effects(),
                                label = "exclusiveIndicatorColor",
                            )
                            Surface(
                                color = indicatorColor,
                                shape = CircleShape,
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .height(8.dp)
                                    .width(indicatorWidth),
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
        shape = TbdHeroShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp,
            pressedElevation = 2.dp,
        ),
        modifier = Modifier
            .fillMaxSize()
            .bouncyClickable(enabled = enabled, pressScale = 0.975f, onClick = onClick),
    ) {
        Column(Modifier.fillMaxSize()) {
            // The poster takes the remaining space instead of forcing a fixed 2:3 height,
            // so the title, size and swarm counts always stay inside the card.
            Box(Modifier.fillMaxWidth().weight(1f)) {
                PosterImage(
                    url = item.posterUrl,
                    modifier = Modifier.fillMaxSize(),
                    contentDescription = item.title,
                )
                Surface(
                    shape = TbdPillShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.exclusive_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = listOfNotNull(
                        item.size.takeIf { it.isNotBlank() },
                        "Seeders ${item.seeders}",
                        "Leechers ${item.leechers}",
                        "Completed ${item.completed}",
                    ).joinToString("  ·  "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

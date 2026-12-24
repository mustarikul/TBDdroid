package com.torrentbd.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.torrentbd.app.MainViewModel
import com.torrentbd.app.Tbd
import com.torrentbd.app.UiState

/**
 * The middle tab of the app: a Browse hub with a Torrents / Movies / TV switch.
 * Torrents mirrors the website's home block (sort chips, categories, toggle filters,
 * name filter and paging); Movies and TV open the Discover catalogues.
 *
 * The in-page controls sit in an overlay header that slides away under the permanent
 * TorrentBD top bar while the torrent list scrolls down, and slides back on scroll up.
 */
@Composable
fun HomeTorrentsScreen(state: UiState, vm: MainViewModel) {
    val listState = rememberScrollToTopListState()
    val headerVisible = rememberScrollAwareHeader(
        listState = listState,
        enabled = state.hubTab == 0 && state.homeTorrents.isNotEmpty(),
    )
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val headerOffset by animateFloatAsState(
        targetValue = if (headerVisible) 0f else 1f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "homeHeaderOffset",
    )
    val headerHeight = with(LocalDensity.current) { headerHeightPx.toDp() }

    Box(Modifier.fillMaxSize().clipToBounds()) {
        when (state.hubTab) {
            1, 2 -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = headerHeight),
            ) {
                DiscoverSection(state, vm)
            }

            else -> TorrentsHub(state, vm, listState, headerHeight)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { headerHeightPx = it.height }
                .graphicsLayer {
                    translationY = -headerOffset * headerHeightPx
                }
                .background(MaterialTheme.colorScheme.background),
        ) {
            TbdSegmentedControl(
                options = listOf("Torrents", "Movies", "TV"),
                selectedIndex = state.hubTab,
                onSelect = vm::selectHubTab,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )

            if (state.hubTab == 0) {
                TorrentsHubHeader(state, vm)
            }
        }
    }
}

@Composable
private fun TorrentsHubHeader(state: UiState, vm: MainViewModel) {
    val view = LocalView.current
    Column {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(Tbd.HomeFilter.values().toList()) { filter ->
                FilterChip(
                    selected = state.homeFilter == filter,
                    onClick = {
                        view.toggleHaptic()
                        vm.setHomeFilter(filter)
                    },
                    label = { Text(filter.label) },
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = state.homeCategories.isEmpty(),
                    onClick = {
                        view.toggleHaptic()
                        vm.setHomeCategory("")
                    },
                    label = { Text("All categories") },
                )
            }
            items(Tbd.HOME_CATEGORIES) { category ->
                FilterChip(
                    selected = category in state.homeCategories,
                    onClick = {
                        view.toggleHaptic()
                        vm.setHomeCategory(category)
                    },
                    label = { Text(category) },
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = state.homeFreeleech,
                onClick = {
                    view.toggleHaptic()
                    vm.toggleHomeFreeleech()
                },
                label = { Text("Freeleech") },
            )
            FilterChip(
                selected = state.homeInternal,
                onClick = {
                    view.toggleHaptic()
                    vm.toggleHomeInternal()
                },
                label = { Text("Internal") },
            )
            FilterChip(
                selected = state.homeActive,
                onClick = {
                    view.toggleHaptic()
                    vm.toggleHomeActive()
                },
                label = { Text("Active") },
            )
        }

        OutlinedTextField(
            value = state.homeQuery,
            onValueChange = vm::setHomeQuery,
            placeholder = { Text("Filter by name") },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (state.homeQuery.isNotBlank()) {
                    IconButton(
                        onClick = {
                            view.tickHaptic()
                            vm.setHomeQuery("")
                        },
                    ) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear name filter")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { vm.loadHomeTorrents(reset = true) }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = listOfNotNull(
                    state.homeFilter.label,
                    state.homeCategories.takeIf { it.isNotEmpty() }
                        ?.joinToString(", "),
                ).joinToString("  ·  "),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (state.homeCategories.isNotEmpty() || state.homeQuery.isNotBlank() ||
                state.homeFreeleech || state.homeInternal || state.homeActive ||
                state.homeFilter != Tbd.HomeFilter.ALL
            ) {
                TextButton(
                    onClick = {
                        view.tickHaptic()
                        vm.clearHomeFilters()
                    },
                ) { Text("Clear all") }
            }
        }

        Spacer(Modifier.height(2.dp))
    }
}

@Composable
private fun TorrentsHub(
    state: UiState,
    vm: MainViewModel,
    listState: LazyListState,
    headerHeight: Dp,
) {
    val view = LocalView.current
    when {
        state.homeLoading && state.homeTorrents.isEmpty() -> Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = headerHeight),
        ) {
            LoadingScreen("Loading torrents…")
        }

        state.homeTorrents.isEmpty() -> Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = headerHeight),
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = state.error ?: "No torrents on this page. Try another filter.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        view.tickHaptic()
                        vm.loadHomeTorrents(reset = true)
                    },
                    enabled = !state.homeLoading,
                ) { Text("Retry") }
            }
        }

        else -> LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = headerHeight + 4.dp,
                bottom = 4.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = TbdPillShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                        Text(
                            text = "Page ${state.homePage} · ${state.homeTorrents.size} shown",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (state.homeLoading) {
                        ExpressiveLoader(size = 18.dp)
                    }
                }
            }
            itemsIndexed(
                state.homeTorrents,
                key = { _, torrent -> torrent.id },
            ) { index, torrent ->
                TorrentResultCard(
                    torrent = torrent,
                    enabled = !state.busy,
                    onClick = { vm.openTorrent(torrent.id) },
                    onDownload = { vm.download(torrent.id, torrent.title) },
                    downloading = state.busy && state.downloadingId == torrent.id,
                    modifier = Modifier.staggeredAppear(index),
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            view.tickHaptic()
                            vm.loadHomeTorrents(reset = false)
                        },
                        enabled = state.homeHasNext && !state.homeLoading,
                    ) {
                        Text(if (state.homeHasNext) "Load next page" else "End of list")
                    }
                }
            }
        }
    }
}

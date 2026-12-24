package com.torrentbd.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.torrentbd.app.MainViewModel
import com.torrentbd.app.SearchFilters
import com.torrentbd.app.Tbd
import com.torrentbd.app.UiState

@Composable
fun BrowseScreen(state: UiState, vm: MainViewModel) {
    val scope = state.searchScope
    val uri = LocalUriHandler.current
    val reduced = rememberReducedMotion()
    val view = LocalView.current
    var showFilters by remember { mutableStateOf(false) }
    val listState = rememberScrollToTopListState()
    val activeChips = activeFilterChips(state.searchFilters, scope)
    val filterCount = activeFilterCount(state.searchFilters, scope)

    val resultCount = when (scope) {
        Tbd.SearchScope.TORRENTS -> state.searchTorrents.size
        Tbd.SearchScope.MOVIES, Tbd.SearchScope.SERIES -> state.searchMedia.size
        Tbd.SearchScope.FORUMS -> state.searchTopics.size
        Tbd.SearchScope.FAQ -> state.searchFaqs.size
        Tbd.SearchScope.USERS -> state.searchUsers.size
    }
    val headerVisible = rememberScrollAwareHeader(
        listState = listState,
        enabled = resultCount > 0,
    )
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val headerOffset by animateFloatAsState(
        targetValue = if (headerVisible) 0f else 1f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "searchHeaderOffset",
    )
    val headerHeight = with(LocalDensity.current) { headerHeightPx.toDp() }

    Box(Modifier.fillMaxSize().clipToBounds()) {
        when {
            state.busy && resultCount == 0 -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = headerHeight),
            ) {
                LoadingScreen("Searching…")
            }

            resultCount == 0 -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = headerHeight),
            ) {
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
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                modifier = Modifier.size(38.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = if (state.searched) "Nothing found. Try a different search or filter."
                        else "Search ${scope.label.lowercase()} or pick a filter.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = headerHeight + 4.dp,
                        bottom = 4.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when (scope) {
                        Tbd.SearchScope.TORRENTS -> itemsIndexed(
                            state.searchTorrents,
                            key = { _, torrent -> "t-${torrent.id}" },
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
                        Tbd.SearchScope.MOVIES, Tbd.SearchScope.SERIES -> itemsIndexed(
                            state.searchMedia,
                            key = { _, item -> "m-${item.id}" },
                        ) { index, item ->
                            MediaCard(
                                item = item,
                                onClick = { vm.openMediaDetail(item.kind, item.id) },
                                modifier = Modifier.staggeredAppear(index),
                            )
                        }
                        Tbd.SearchScope.FORUMS -> itemsIndexed(
                            state.searchTopics,
                            key = { _, item -> "f-${item.topicId}" },
                        ) { index, topic ->
                            Card(
                                Modifier
                                    .fillMaxWidth()
                                    .staggeredAppear(index)
                                    .bouncyClickable {
                                        vm.openForumTopic(topic.topicId, topic.title)
                                    },
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(
                                        text = topic.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (topic.meta.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = topic.meta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                        Tbd.SearchScope.FAQ -> {
                            itemsIndexed(
                                state.searchFaqs,
                                key = { _, item -> "faq-${item.id}" },
                            ) { index, faq ->
                                Card(
                                    Modifier
                                        .fillMaxWidth()
                                        .staggeredAppear(index)
                                        .bouncyClickable {
                                            runCatching { uri.openUri(faq.url) }
                                        },
                                ) {
                                    Text(
                                        text = faq.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }
                        }
                        Tbd.SearchScope.USERS -> itemsIndexed(
                            state.searchUsers,
                            key = { _, item -> "u-${item.id}" },
                        ) { index, user ->
                            Card(
                                Modifier
                                    .fillMaxWidth()
                                    .staggeredAppear(index)
                                    .bouncyClickable { vm.openUser(user.id) },
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(
                                        text = user.username,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    if (user.rank.isNotBlank() || user.details.isNotBlank()) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = listOf(user.rank, user.details)
                                                .filter { it.isNotBlank() }
                                                .distinct()
                                                .joinToString("  ·  "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (scope != Tbd.SearchScope.FAQ && (state.page > 1 || state.hasNext)) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(
                                    onClick = {
                                        view.tickHaptic()
                                        vm.jumpToFirstPage()
                                    },
                                    enabled = state.page > 1 && !state.busy,
                                ) { Text("First page") }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = TbdPillShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                ) {
                                    Text(
                                        text = "Page ${state.page}",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                TextButton(
                                    onClick = {
                                        view.tickHaptic()
                                        vm.nextPage()
                                    },
                                    enabled = state.hasNext && !state.busy,
                                ) { Text("Next") }
                            }
                        }
                    }
                }
            }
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
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                items(Tbd.SearchScope.values().toList()) { item ->
                    FilterChip(
                        selected = scope == item,
                        onClick = {
                            view.toggleHaptic()
                            vm.setSearchScope(item)
                        },
                        label = { Text(item.label) },
                    )
                }
            }

            OutlinedTextField(
                value = state.query,
                onValueChange = vm::setQuery,
                placeholder = {
                    Text(
                        when (scope) {
                            Tbd.SearchScope.TORRENTS -> "Search torrents"
                            Tbd.SearchScope.MOVIES -> "Search movies"
                            Tbd.SearchScope.SERIES -> "Search TV series"
                            Tbd.SearchScope.FORUMS -> "Search forum topics"
                            Tbd.SearchScope.FAQ -> "Search FAQ"
                            Tbd.SearchScope.USERS -> "Search users"
                        },
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.busy) {
                        ExpressiveLoader(size = 16.dp)
                    } else {
                        Row {
                            if (state.query.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        view.tickHaptic()
                                        vm.setQuery("")
                                    },
                                ) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                }
                            }
                            IconButton(
                                onClick = {
                                    view.confirmHaptic()
                                    vm.search(reset = true)
                                },
                            ) {
                                Icon(Icons.Default.Search, contentDescription = "Search")
                            }
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.search(reset = true) }),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = {
                        view.tickHaptic()
                        showFilters = !showFilters
                    },
                ) {
                    Text(if (showFilters) "Hide filters" else "Filters" + if (filterCount > 0) " ($filterCount)" else "")
                }
                if (filterCount > 0) {
                    TextButton(
                        onClick = {
                            view.tickHaptic()
                            vm.clearSearchFilters()
                        },
                    ) { Text("Clear all") }
                }
                Spacer(Modifier.weight(1f))
                if (state.query.isNotBlank() && scope == Tbd.SearchScope.TORRENTS) {
                    TextButton(
                        onClick = {
                            view.confirmHaptic()
                            vm.search(reset = true)
                        },
                    ) { Text("Refresh") }
                }
            }

            AnimatedVisibility(
                visible = showFilters,
                enter = expandVertically(
                    animationSpec = if (reduced) snap() else TbdMotion.standardSpatial(),
                ) + fadeIn(tween(if (reduced) 0 else TbdMotion.DEFAULT_MS)),
                exit = shrinkVertically(
                    animationSpec = if (reduced) snap() else TbdMotion.standardSpatial(),
                ) + fadeOut(tween(if (reduced) 0 else TbdMotion.FAST_MS)),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 1.dp,
                ) {
                    SearchFilterPanel(
                        scope = scope,
                        initial = state.searchFilters,
                        onApply = vm::updateSearchFilters,
                    )
                }
            }

            if (activeChips.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(bottom = 4.dp),
                ) {
                    items(activeChips) { label ->
                        Badge(
                            text = label,
                            container = MaterialTheme.colorScheme.secondaryContainer,
                        )
                    }
                }
            }

            if (state.query.isBlank() && state.searchHistory.isNotEmpty() && state.searchFilters == SearchFilters()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Recent",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            view.tickHaptic()
                            vm.clearSearchHistory()
                        },
                    ) { Text("Clear history") }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.searchHistory) { history ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                view.tickHaptic()
                                vm.applySearchHistory(history)
                            },
                            label = { Text(history) },
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            if (resultCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = TbdPillShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                        Text(
                            text = buildString {
                                append(state.total?.let { "$it results" } ?: "$resultCount results")
                                append(" · page ${state.page}")
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (state.busy) ExpressiveLoader(size = 16.dp)
                }
                Spacer(Modifier.height(2.dp))
            }
        }
    }
}

private fun activeFilterCount(filters: SearchFilters, scope: Tbd.SearchScope): Int {
    var count = 0
    if (filters.special.isNotBlank() && !isDefaultSpecial(filters.special, scope)) count++
    if (scope == Tbd.SearchScope.TORRENTS) {
        if (filters.categories.isNotEmpty()) count++
        if (filters.sort.isNotBlank() && filters.sort != "time") count++
        if (filters.freeleech) count++
        if (filters.internalOnly) count++
        if (filters.activeOnly) count++
        if (filters.yearFrom.isNotBlank()) count++
        if (filters.yearTo.isNotBlank()) count++
        if (filters.minRating.isNotBlank()) count++
    }
    if (scope == Tbd.SearchScope.MOVIES || scope == Tbd.SearchScope.SERIES) {
        if (filters.genre.isNotBlank()) count++
        if (filters.yearFrom.isNotBlank()) count++
        if (filters.yearTo.isNotBlank()) count++
        if (filters.minRating.isNotBlank()) count++
    }
    if (scope == Tbd.SearchScope.FORUMS) {
        if (filters.deepSearch) count++
        if (filters.forumSection.isNotBlank()) count++
    }
    return count
}

private fun isDefaultSpecial(value: String, scope: Tbd.SearchScope): Boolean = when (scope) {
    Tbd.SearchScope.MOVIES -> value == "new_movies"
    Tbd.SearchScope.SERIES -> value == "new_series"
    Tbd.SearchScope.TORRENTS -> value == "all_torrent"
    else -> value.isBlank()
}

private fun activeFilterChips(filters: SearchFilters, scope: Tbd.SearchScope): List<String> {
    val chips = mutableListOf<String>()
    if (filters.special.isNotBlank() && !isDefaultSpecial(filters.special, scope)) {
        val label = when (scope) {
            Tbd.SearchScope.TORRENTS -> Tbd.TORRENT_SPECIALS
            Tbd.SearchScope.MOVIES -> Tbd.MOVIE_SPECIALS
            Tbd.SearchScope.SERIES -> Tbd.SERIES_SPECIALS
            else -> emptyList()
        }.firstOrNull { it.first == filters.special }?.second ?: filters.special
        chips += label
    }
    if (scope == Tbd.SearchScope.TORRENTS) {
        filters.categories.forEach { chips += it }
        if (filters.sort.isNotBlank() && filters.sort != "time") {
            chips += "Sort: " + (Tbd.SORTS.firstOrNull { it.first == filters.sort }?.second ?: filters.sort)
        }
        if (filters.freeleech) chips += "Freeleech"
        if (filters.internalOnly) chips += "Internal"
        if (filters.activeOnly) chips += "Active"
    }
    if (scope == Tbd.SearchScope.TORRENTS || scope == Tbd.SearchScope.MOVIES || scope == Tbd.SearchScope.SERIES) {
        if (filters.genre.isNotBlank() && scope != Tbd.SearchScope.TORRENTS) chips += "Genre: ${filters.genre}"
        if (filters.yearFrom.isNotBlank()) chips += "From ${filters.yearFrom}"
        if (filters.yearTo.isNotBlank()) chips += "To ${filters.yearTo}"
        if (filters.minRating.isNotBlank()) chips += "Rating ≥ ${filters.minRating}"
    }
    if (scope == Tbd.SearchScope.FORUMS) {
        if (filters.deepSearch) chips += "Deep search"
        if (filters.forumSection.isNotBlank()) {
            chips += "Section: " + (Tbd.FORUM_SECTIONS.firstOrNull { it.first == filters.forumSection }?.second
                ?: filters.forumSection)
        }
    }
    return chips
}

@Composable
private fun SearchFilterPanel(
    scope: Tbd.SearchScope,
    initial: SearchFilters,
    onApply: (SearchFilters) -> Unit,
) {
    val view = LocalView.current
    var special by remember(initial, scope) { mutableStateOf(initial.special) }
    var categories by remember(initial) { mutableStateOf(initial.categories) }
    var sort by remember(initial) { mutableStateOf(initial.sort.ifBlank { "time" }) }
    var freeleech by remember(initial) { mutableStateOf(initial.freeleech) }
    var internalOnly by remember(initial) { mutableStateOf(initial.internalOnly) }
    var activeOnly by remember(initial) { mutableStateOf(initial.activeOnly) }
    var yearFrom by remember(initial) { mutableStateOf(initial.yearFrom) }
    var yearTo by remember(initial) { mutableStateOf(initial.yearTo) }
    var minRating by remember(initial) { mutableStateOf(initial.minRating) }
    var deepSearch by remember(initial) { mutableStateOf(initial.deepSearch) }
    var forumSection by remember(initial) { mutableStateOf(initial.forumSection) }
    var genre by remember(initial) { mutableStateOf(initial.genre) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 420.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val specials = when (scope) {
            Tbd.SearchScope.TORRENTS -> Tbd.TORRENT_SPECIALS
            Tbd.SearchScope.MOVIES -> Tbd.MOVIE_SPECIALS
            Tbd.SearchScope.SERIES -> Tbd.SERIES_SPECIALS
            else -> emptyList()
        }
        if (specials.isNotEmpty()) {
            Text("Special filter", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(specials) { (value, label) ->
                    FilterChip(
                        selected = special == value,
                        onClick = { special = if (special == value) "" else value },
                        label = { Text(label) },
                    )
                }
            }
        }

        if (scope == Tbd.SearchScope.TORRENTS) {
            Text("Categories", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(Tbd.HOME_CATEGORIES) { category ->
                    FilterChip(
                        selected = category in categories,
                        onClick = {
                            categories = if (category in categories) categories - category else categories + category
                        },
                        label = { Text(category) },
                    )
                }
            }
            Text("Sort by", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(Tbd.SORTS) { (value, label) ->
                    FilterChip(
                        selected = sort == value,
                        onClick = { sort = value },
                        label = { Text(label) },
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = freeleech,
                    onClick = { freeleech = !freeleech },
                    label = { Text("Freeleech") },
                )
                FilterChip(
                    selected = internalOnly,
                    onClick = { internalOnly = !internalOnly },
                    label = { Text("Internal") },
                )
                FilterChip(
                    selected = activeOnly,
                    onClick = { activeOnly = !activeOnly },
                    label = { Text("Active") },
                )
            }
        }

        if (scope == Tbd.SearchScope.MOVIES || scope == Tbd.SearchScope.SERIES) {
            Text("Genre", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = genre.isBlank(),
                        onClick = { genre = "" },
                        label = { Text("Any") },
                    )
                }
                items(Tbd.MEDIA_GENRES) { item ->
                    FilterChip(
                        selected = genre == item,
                        onClick = { genre = if (genre == item) "" else item },
                        label = { Text(item) },
                    )
                }
            }
        }

        if (scope == Tbd.SearchScope.FORUMS) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = deepSearch,
                    onClick = { deepSearch = !deepSearch },
                    label = { Text("Deep search") },
                )
            }
            Text("Forum section", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = forumSection.isBlank(),
                        onClick = { forumSection = "" },
                        label = { Text("All sections") },
                    )
                }
                items(Tbd.FORUM_SECTIONS) { (value, label) ->
                    FilterChip(
                        selected = forumSection == value,
                        onClick = { forumSection = if (forumSection == value) "" else value },
                        label = { Text(label) },
                    )
                }
            }
        }

        if (scope == Tbd.SearchScope.TORRENTS || scope == Tbd.SearchScope.MOVIES ||
            scope == Tbd.SearchScope.SERIES
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = yearFrom,
                    onValueChange = { yearFrom = it.filter(Char::isDigit).take(4) },
                    label = { Text("Year from") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = yearTo,
                    onValueChange = { yearTo = it.filter(Char::isDigit).take(4) },
                    label = { Text("Year to") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Text("Minimum rating", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = minRating.isBlank(),
                        onClick = { minRating = "" },
                        label = { Text("Any") },
                    )
                }
                items(listOf("5.5", "6", "6.5", "7", "7.5", "8", "8.5", "9")) { value ->
                    FilterChip(
                        selected = minRating == value,
                        onClick = { minRating = if (minRating == value) "" else value },
                        label = { Text(value) },
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    view.tickHaptic()
                    onApply(SearchFilters())
                    special = ""
                    categories = emptySet()
                    sort = "time"
                    freeleech = false
                    internalOnly = false
                    activeOnly = false
                    yearFrom = ""
                    yearTo = ""
                    minRating = ""
                    deepSearch = false
                    forumSection = ""
                    genre = ""
                },
            ) { Text("Reset") }
            androidx.compose.material3.Button(
                onClick = {
                    view.confirmHaptic()
                    onApply(
                        SearchFilters(
                            special = special.ifBlank {
                                when (scope) {
                                    Tbd.SearchScope.MOVIES -> "new_movies"
                                    Tbd.SearchScope.SERIES -> "new_series"
                                    Tbd.SearchScope.TORRENTS -> "all_torrent"
                                    else -> ""
                                }
                            },
                            categories = categories,
                            sort = sort,
                            freeleech = freeleech,
                            internalOnly = internalOnly,
                            activeOnly = activeOnly,
                            yearFrom = yearFrom,
                            yearTo = yearTo,
                            minRating = minRating,
                            deepSearch = deepSearch,
                            forumSection = forumSection,
                            genre = genre,
                        ),
                    )
                },
            ) { Text("Apply filters") }
        }
        Spacer(Modifier.height(2.dp))
    }
}

package com.torrentbd.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.torrentbd.app.MainViewModel
import com.torrentbd.app.Overlay
import com.torrentbd.app.ReferenceSection
import com.torrentbd.app.TeamInfo
import com.torrentbd.app.Tbd
import com.torrentbd.app.UiState
import com.torrentbd.app.UpdateInfo
import com.torrentbd.app.UserClassInfo

// ---------------------------------------------------------------- rules & FAQ

@Composable
fun ReferenceScreen(state: UiState, vm: MainViewModel) {
    val overlay = state.overlay as? Overlay.Reference
    val kind = overlay?.kind ?: Tbd.ReferenceKind.RULES
    val doc = state.referenceDoc
    Column(Modifier.fillMaxSize()) {
        if (kind == Tbd.ReferenceKind.FAQ) {
            OutlinedTextField(
                value = state.referenceQuery,
                onValueChange = vm::setReferenceQuery,
                placeholder = { Text("Search FAQ") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.referenceQuery.isNotBlank()) {
                        IconButton(onClick = { vm.setReferenceQuery("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }

        when {
            doc == null && state.referenceLoading -> LoadingScreen("Loading ${kind.label}…")
            doc == null -> Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = state.error ?: "Could not load ${kind.label}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = vm::retryReference) { Text("Retry") }
            }
            else -> {
                val query = state.referenceQuery.trim().lowercase()
                val sections = if (query.isBlank()) doc.sections else doc.sections.filter { section ->
                    section.title.lowercase().contains(query) ||
                        section.body.lowercase().contains(query)
                }
                LazyColumn(
                    state = rememberScrollToTopListState(),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = doc.title.ifBlank { kind.label },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = if (state.referenceLoading) "Refreshing…"
                                    else "Saved for offline reading",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (state.referenceOffline) {
                                OfflineChip()
                                Spacer(Modifier.width(6.dp))
                            }
                            if (state.referenceLoading) {
                                ExpressiveLoader(size = 18.dp)
                            } else {
                                TextButton(onClick = vm::retryReference) { Text("Refresh") }
                            }
                        }
                    }
                    if (sections.isEmpty()) {
                        item {
                            Text(
                                text = if (query.isBlank()) "No sections were found on this page."
                                else "No FAQ entries match “${state.referenceQuery}”.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        itemsIndexed(
                            sections,
                            key = { index, section -> "ref-$index-${section.id}-${section.title.take(24)}" },
                        ) { index, section ->
                            ReferenceSectionCard(
                                section = section,
                                kind = kind,
                                index = index,
                                onOpen = {
                                    when {
                                        section.url.isNotBlank() -> vm.openReferenceArticle(
                                            kind,
                                            section.url,
                                            section.title,
                                        )
                                        section.body.length > 260 -> vm.openReferenceArticle(
                                            kind,
                                            "",
                                            section.title,
                                            inlineBody = section.body,
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferenceSectionCard(
    section: ReferenceSection,
    kind: Tbd.ReferenceKind,
    index: Int,
    onOpen: () -> Unit,
) {
    val openable = section.url.isNotBlank() || section.body.length > 260
    Card(
        Modifier
            .fillMaxWidth()
            .staggeredAppear(index)
            .then(if (openable) Modifier.bouncyClickable(onClick = onOpen) else Modifier),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = section.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (section.body.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = section.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (openable) 4 else 12,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (openable) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (section.url.isNotBlank()) "Read full ${kind.label.lowercase()} entry →"
                    else "Read more →",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
fun ReferenceArticleScreen(state: UiState, vm: MainViewModel) {
    val overlay = state.overlay as? Overlay.ReferenceArticle
    val article = state.referenceArticle
    when {
        article == null && state.referenceArticleLoading -> LoadingScreen("Loading entry…")
        article == null -> Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = state.error ?: "Could not load this entry.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = vm::retryReferenceArticle) { Text("Retry") }
        }
        else -> LazyColumn(
            state = rememberScrollToTopListState(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    text = article.title.ifBlank { overlay?.title.orEmpty() },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (state.referenceArticleOffline) {
                    Spacer(Modifier.height(4.dp))
                    OfflineChip()
                }
                if (state.referenceArticleLoading) {
                    Spacer(Modifier.height(4.dp))
                    ExpressiveLoader(size = 16.dp)
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    SelectionContainer {
                        Text(
                            text = article.body.ifBlank { "No text was found for this entry." },
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- user classes

@Composable
fun UserClassesScreen(state: UiState, vm: MainViewModel) {
    val classes = state.userClasses
    when {
        classes == null && state.userClassesLoading -> LoadingScreen("Loading user classes…")
        classes == null -> Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = state.error ?: "Could not load user classes.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = { vm.loadUserClasses() }) { Text("Retry") }
        }
        else -> {
            val ownRank = state.profile?.rank.orEmpty().trim()
            LazyColumn(
                state = rememberScrollToTopListState(),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Card(Modifier.staggeredAppear(0)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "User classes",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (ownRank.isNotBlank()) {
                                    Text(
                                        text = "Your rank: $ownRank",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            OutlinedButton(onClick = vm::openSeedbonus) { Text("Bonus shop") }
                        }
                    }
                }
                if (classes.isEmpty()) {
                    item {
                        Text(
                            text = "No user classes were found on this page.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    itemsIndexed(
                        classes,
                        key = { index, item -> "class-$index-${item.name.lowercase()}" },
                    ) { index, item ->
                        UserClassCard(item = item, ownRank = ownRank, index = index)
                    }
                }
            }
        }
    }
}

@Composable
private fun UserClassCard(item: UserClassInfo, ownRank: String, index: Int) {
    val isOwn = ownRank.isNotBlank() && (
        item.name.equals(ownRank, ignoreCase = true) ||
            ownRank.contains(item.name, ignoreCase = true) ||
            item.name.contains(ownRank, ignoreCase = true)
        )
    Card(Modifier.fillMaxWidth().staggeredAppear(index)) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isOwn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                if (isOwn) {
                    Badge("Your rank", MaterialTheme.colorScheme.primaryContainer)
                }
            }
            if (item.requirements.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "Requirements",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = item.requirements,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (item.perks.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "Perks",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = item.perks,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- teams

@Composable
fun TeamsScreen(state: UiState, vm: MainViewModel) {
    val teams = state.teams
    when {
        teams == null && state.teamsLoading -> LoadingScreen("Loading teams…")
        teams == null -> Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = state.error ?: "Could not load teams.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = { vm.loadTeams() }) { Text("Retry") }
        }
        teams.isEmpty() -> Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "No teams are listed right now.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        else -> LazyColumn(
            state = rememberScrollToTopListState(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(
                teams,
                key = { index, team -> "team-$index-${team.name.lowercase()}" },
            ) { index, team ->
                TeamCard(team = team, index = index)
            }
        }
    }
}

@Composable
private fun TeamCard(team: TeamInfo, index: Int) {
    Card(Modifier.fillMaxWidth().staggeredAppear(index)) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = team.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            val meta = listOfNotNull(
                team.owner.takeIf { it.isNotBlank() }?.let { "Owner $it" },
                team.members.takeIf { it.isNotBlank() }?.let { "Members $it" },
            )
            if (meta.isNotEmpty()) {
                Text(
                    text = meta.joinToString("  ·  "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (team.description.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    text = team.description,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- update notice

@Composable
fun UpdateNotice(release: UpdateInfo, onDismiss: () -> Unit) {
    val uri = LocalUriHandler.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Update available — ${release.tag.ifBlank { "v${release.version}" }}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column {
                Text(
                    text = "A newer TBDdroid build is on GitHub.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (release.notes.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Release notes",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = release.notes.take(1500),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 12,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "If the new build was signed with a different key, Android may ask you " +
                        "to uninstall this version before installing it. Downloading the .torrent " +
                        "files you already saved is unaffected.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (release.url.isNotBlank()) runCatching { uri.openUri(release.url) }
                onDismiss()
            }) { Text("Open release page") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Later") }
        },
    )
}

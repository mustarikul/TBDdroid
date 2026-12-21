package com.torrentbd.app.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.torrentbd.app.ForumBoard
import com.torrentbd.app.ForumPost
import com.torrentbd.app.ForumSection
import com.torrentbd.app.ForumTopicPage
import com.torrentbd.app.ForumTopicSummary
import com.torrentbd.app.MainViewModel
import com.torrentbd.app.UiState

/** The forum index: latest topics, then every section grouped like the website. */
@Composable
fun ForumsScreen(state: UiState, vm: MainViewModel) {
    val forums = state.forums
    when {
        forums == null && state.forumsLoading -> {
            LoadingScreen("Loading forums…")
        }

        forums == null -> {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = state.error ?: "Could not load the forums.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { vm.loadForums(force = true) }) { Text("Retry") }
            }
        }

        else -> {
            LazyColumn(
                state = rememberScrollToTopListState(),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (forums.latest.isNotEmpty()) {
                    item {
                        ForumCard(title = "Latest Forum Topics") {
                            forums.latest.forEachIndexed { index, topic ->
                                if (index > 0) HorizontalDivider()
                                ForumTopicRow(
                                    topic = topic,
                                    modifier = Modifier.staggeredAppear(index),
                                ) { vm.openForumTopic(topic.id, topic.title) }
                            }
                        }
                    }
                }

                forums.groups.forEach { group ->
                    item {
                        ForumCard(title = "Forum: ${group.title}") {
                            group.sections.forEachIndexed { index, section ->
                                if (index > 0) HorizontalDivider()
                                ForumSectionRow(
                                    section = section,
                                    modifier = Modifier.staggeredAppear(index),
                                ) { vm.openForum(section.id, section.title) }
                            }
                        }
                    }
                }

                if (forums.latest.isEmpty() && forums.groups.isEmpty()) {
                    item {
                        Text(
                            text = "The forum index came back empty. Pull the tab again to reload.",
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        TextButton(onClick = { vm.loadForums(force = true) }) {
                            Text(if (state.forumsLoading) "Refreshing…" else "Refresh forums")
                        }
                    }
                }
            }
        }
    }
}

/** One forum section's topic list. */
@Composable
fun ForumBoardScreen(
    state: UiState,
    vm: MainViewModel,
    board: ForumBoard? = state.forumBoard,
) {
    when {
        board == null && state.forumBoardLoading -> {
            LoadingScreen("Loading topics…")
        }

        board == null -> {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = state.error ?: "Could not load this forum section.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = vm::retryForumBoard) { Text("Retry") }
            }
        }

        else -> {
            LazyColumn(
                state = rememberScrollToTopListState(),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Text(
                        text = board.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${board.topics.size} topics on this page",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                itemsIndexed(board.topics, key = { _, topic -> topic.id }) { index, topic ->
                    Card(
                        Modifier
                            .fillMaxWidth()
                            .staggeredAppear(index)
                            .bouncyClickable { vm.openForumTopic(topic.id, topic.title) },
                    ) {
                        ForumTopicRow(topic = topic)
                    }
                }

                if (board.topics.isEmpty()) {
                    item {
                        Text(
                            text = "No topics on this page.",
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        TextButton(onClick = vm::retryForumBoard, enabled = !state.forumBoardLoading) {
                            Text(if (state.forumBoardLoading) "Loading…" else "Refresh")
                        }
                    }
                }
            }
        }
    }
}

/** A forum topic: the original post and every reply, in page order. */
@Composable
fun ForumTopicScreen(
    state: UiState,
    vm: MainViewModel,
    topic: ForumTopicPage? = state.forumTopic,
) {
    when {
        topic == null && state.forumTopicLoading -> {
            LoadingScreen("Loading posts…")
        }

        topic == null -> {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = state.error ?: "Could not load this topic.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = vm::retryForumTopic) { Text("Retry") }
            }
        }

        else -> {
            LazyColumn(
                state = rememberScrollToTopListState(),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Text(
                        text = topic.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${topic.posts.size} posts on this page",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                itemsIndexed(topic.posts, key = { _, post -> post.id }) { index, post ->
                    ForumPostCard(post, Modifier.staggeredAppear(index))
                }

                if (topic.posts.isEmpty()) {
                    item {
                        Text(
                            text = "This topic has no readable posts.",
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ForumCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                text = title,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            HorizontalDivider()
            content()
        }
    }
}

@Composable
private fun ForumTopicRow(
    topic: ForumTopicSummary,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.bouncyClickable(onClick = onClick)
                else Modifier,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            if (topic.pinned) {
                Icon(
                    imageVector = Icons.Default.PushPin,
                    contentDescription = "Pinned",
                    modifier = Modifier.padding(end = 6.dp, top = 2.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = topic.title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val facts = listOfNotNull(
                topic.replies.takeIf { it.isNotBlank() }?.let { "$it replies" },
                topic.views.takeIf { it.isNotBlank() }?.let { "$it views" },
                topic.lastPost.takeIf { it.isNotBlank() }?.let { "Last: $it" },
            ).joinToString("  ·  ")
            Text(
                text = facts,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ForumSectionRow(
    section: ForumSection,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .bouncyClickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(
            text = section.title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
        )
        if (section.description.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = section.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = listOfNotNull(
                section.topics.takeIf { it.isNotBlank() }?.let { "$it topics" },
                section.posts.takeIf { it.isNotBlank() }?.let { "$it posts" },
                section.lastActivity.takeIf { it.isNotBlank() }?.let { "Last: $it" },
            ).joinToString("  ·  "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ForumPostCard(post: ForumPost, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = post.author.ifBlank { "Forum member" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (post.rank.isNotBlank()) {
                        Text(
                            text = post.rank,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (post.likes.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = "▲ ${post.likes}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = post.posted,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (post.quote.isNotBlank() || post.quoteAuthor.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Row(Modifier.fillMaxWidth().padding(10.dp)) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(3.dp),
                                    modifier = Modifier.width(3.dp).height(44.dp),
                                ) {}
                                Spacer(Modifier.width(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    if (post.quoteAuthor.isNotBlank()) {
                                        Text(
                                            text = post.quoteAuthor,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Text(
                                        text = post.quote.ifBlank { "(quoted post)" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = post.body.ifBlank { "(no text)" },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

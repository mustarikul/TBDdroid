package com.torrentbd.app.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.torrentbd.app.ForumBoard
import com.torrentbd.app.ForumPost
import com.torrentbd.app.ForumSection
import com.torrentbd.app.ForumTopicPage
import com.torrentbd.app.ForumTopicSummary
import com.torrentbd.app.MainViewModel
import com.torrentbd.app.R
import com.torrentbd.app.Tbd
import com.torrentbd.app.UiState

/** The forum index: latest topics, then every section grouped like the website. */
@Composable
fun ForumsScreen(state: UiState, vm: MainViewModel) {
    val forums = state.forums
    val view = LocalView.current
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
                OutlinedButton(
                    onClick = {
                        view.tickHaptic()
                        vm.loadForums(force = true)
                    },
                ) { Text("Retry") }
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
                    TbdHeroHeader(
                        title = stringResource(R.string.nav_forums),
                        icon = Icons.Default.Forum,
                        modifier = Modifier.staggeredAppear(0),
                    )
                }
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
                        TextButton(
                            onClick = {
                                view.tickHaptic()
                                vm.loadForums(force = true)
                            },
                        ) {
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
    var showNewTopic by remember { mutableStateOf(false) }
    LaunchedEffect(state.forumReplyVersion) {
        if (state.forumReplyVersion > 0) showNewTopic = false
    }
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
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
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { showNewTopic = true },
                            enabled = !state.forumReplyPosting,
                        ) { Text("New topic") }
                    }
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
    if (showNewTopic && board != null) {
        NewTopicDialog(
            board = board,
            state = state,
            vm = vm,
            onDismiss = { if (!state.forumReplyPosting) showNewTopic = false },
        )
    }
}

@Composable
private fun NewTopicDialog(board: ForumBoard, state: UiState, vm: MainViewModel, onDismiss: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf(TextFieldValue("")) }
    var notify by remember { mutableStateOf(true) }
    val busy = state.forumReplyPosting
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            Text(
                text = "New topic in ${board.title}",
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    label = { Text("Topic title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                )
                BbCodeToolbar(
                    onWrap = { open, close, hint ->
                        draft = applyBbCode(draft, open, close, hint)
                    },
                    enabled = !busy,
                )
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Post body (BBCode supported)") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = notify,
                        onCheckedChange = { notify = it },
                        enabled = !busy,
                    )
                    Text(
                        text = "Receive notifications for replies",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                BbPreviewPanel(state, vm)
                if (busy) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExpressiveLoader(size = 16.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Posting topic...", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { vm.createForumTopic(board.id, title.trim(), draft.text, notify) },
                enabled = !busy && title.isNotBlank() && draft.text.isNotBlank(),
            ) { Text(if (busy) "Posting..." else "Create topic") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") }
        },
    )
}

/** A forum topic: the original post and every reply, in page order. */
@Composable
fun ForumTopicScreen(
    state: UiState,
    vm: MainViewModel,
    topic: ForumTopicPage? = state.forumTopic,
) {
    val uri = LocalUriHandler.current
    var draft by remember(topic?.id) { mutableStateOf(TextFieldValue("")) }
    var tagQuoted by remember(topic?.id) { mutableStateOf(false) }
    var taggedUsers by remember(topic?.id) { mutableStateOf("") }
    var followReply by remember(topic?.id) { mutableStateOf(false) }
    var reportPost by remember(topic?.id) { mutableStateOf<ForumPost?>(null) }
    var tagPost by remember(topic?.id) { mutableStateOf<ForumPost?>(null) }
    LaunchedEffect(state.forumReplyVersion) {
        if (state.forumReplyVersion > 0) {
            draft = TextFieldValue("")
            tagQuoted = false
            taggedUsers = ""
            followReply = false
        }
    }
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
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = topic.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "${topic.posts.size} posts on this page",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val followBusy = state.forumActionBusy == "follow:${topic.id}"
                            val bookmarkBusy = state.forumActionBusy == "bookmark:${topic.id}"
                            FilterChip(
                                selected = topic.extra.followed,
                                onClick = { vm.toggleForumTopicFlag(true) },
                                label = {
                                    Text(
                                        when {
                                            followBusy -> "Updating..."
                                            topic.extra.followed -> "Following"
                                            else -> "Follow topic"
                                        },
                                    )
                                },
                                enabled = state.forumActionBusy.isBlank(),
                            )
                            FilterChip(
                                selected = topic.extra.bookmarked,
                                onClick = { vm.toggleForumTopicFlag(false) },
                                label = {
                                    Text(
                                        when {
                                            bookmarkBusy -> "Updating..."
                                            topic.extra.bookmarked -> "Bookmarked"
                                            else -> "Bookmark"
                                        },
                                    )
                                },
                                enabled = state.forumActionBusy.isBlank(),
                            )
                        }
                    }
                }

                itemsIndexed(topic.posts, key = { _, post -> post.id }) { index, post ->
                    val doneKey = "fvote:${topic.id}:${post.id}"
                    val votable = post.id in topic.extra.votablePostIds || doneKey in state.actionDone
                    ForumPostCard(post, Modifier.staggeredAppear(index)) {
                        if (votable) {
                            if (doneKey in state.actionDone) {
                                Text(
                                    text = "Upvoted",
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            } else {
                                TextButton(
                                    onClick = { vm.voteForumPost(post.id) },
                                    enabled = state.forumActionBusy.isBlank(),
                                ) {
                                    if (state.forumActionBusy == "vote:${post.id}") {
                                        ExpressiveLoader(size = 14.dp, contained = false)
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text("Upvote")
                                }
                            }
                        }
                        TextButton(
                            onClick = {
                                draft = prependToDraft(draft, bbQuoteBlock(post))
                                vm.dismissBbPreview()
                            },
                            enabled = topic.extra.canReply && !state.forumReplyPosting,
                        ) { Text("Quote") }
                        TextButton(
                            onClick = { tagPost = post },
                            enabled = state.forumActionBusy.isBlank(),
                        ) { Text("Tag users") }
                        TextButton(
                            onClick = { reportPost = post },
                            enabled = state.forumActionBusy.isBlank(),
                        ) { Text("Report") }
                    }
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

                item(key = "reply-composer") {
                    if (topic.extra.canReply) {
                        Card(Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Reply to this topic",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                BbCodeToolbar(
                                    onWrap = { open, close, hint ->
                                        draft = applyBbCode(draft, open, close, hint)
                                    },
                                    enabled = !state.forumReplyPosting,
                                )
                                OutlinedTextField(
                                    value = draft,
                                    onValueChange = { draft = it },
                                    label = { Text("Your reply (BBCode supported)") },
                                    minLines = 3,
                                    maxLines = 8,
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !state.forumReplyPosting,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = tagQuoted,
                                        onCheckedChange = { tagQuoted = it },
                                        enabled = !state.forumReplyPosting,
                                    )
                                    Text(
                                        text = "Tag quoted users",
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (tagQuoted) {
                                    OutlinedTextField(
                                        value = taggedUsers,
                                        onValueChange = { taggedUsers = it },
                                        label = { Text("Usernames to tag (comma separated)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        enabled = !state.forumReplyPosting,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = followReply,
                                        onCheckedChange = { followReply = it },
                                        enabled = !state.forumReplyPosting,
                                    )
                                    Text(
                                        text = "Notify me of replies to this topic",
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                BbPreviewPanel(state, vm)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = { vm.previewBbcode(draft.text) },
                                        enabled = !state.bbPreviewLoading &&
                                            draft.text.isNotBlank() && !state.forumReplyPosting,
                                    ) { Text("Preview") }
                                    Spacer(Modifier.weight(1f))
                                    Button(
                                        onClick = {
                                            vm.postForumReply(
                                                draft.text,
                                                tagQuoted,
                                                followReply,
                                                taggedUsers.trim(),
                                            )
                                        },
                                        enabled = !state.forumReplyPosting && draft.text.isNotBlank(),
                                    ) {
                                        if (state.forumReplyPosting) {
                                            ExpressiveLoader(size = 14.dp, contained = false)
                                            Spacer(Modifier.width(6.dp))
                                        }
                                        Text(if (state.forumReplyPosting) "Posting..." else "Post reply")
                                    }
                                }
                                if (state.forumReplyPosting) {
                                    Text(
                                        text = "Posting your reply...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "You cannot reply to this topic (it may be locked, or your account lacks permission).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = {
                                    runCatching { uri.openUri(Tbd.forumTopicUrl(topic.id)) }
                                },
                            ) { Text("Open in browser") }
                        }
                    }
                }
            }
        }
    }

    tagPost?.let { post ->
        var usernames by remember(post.id) { mutableStateOf("") }
        val busy = state.forumActionBusy == "tag:${post.id}"
        AlertDialog(
            onDismissRequest = { if (!busy) tagPost = null },
            title = { Text("Tag users in post", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tag members in ${post.author.ifBlank { "this post" }}'s post so they get a notification. Separate usernames with commas.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = usernames,
                        onValueChange = { usernames = it },
                        label = { Text("Usernames (comma separated)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                    )
                    if (busy) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ExpressiveLoader(size = 16.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Tagging users...", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val text = usernames.trim()
                        tagPost = null
                        vm.tagForumPost(post.id, text)
                    },
                    enabled = usernames.isNotBlank() && state.forumActionBusy.isBlank(),
                ) { Text("Tag users") }
            },
            dismissButton = {
                TextButton(onClick = { tagPost = null }, enabled = !busy) { Text("Cancel") }
            },
        )
    }

    reportPost?.let { post ->
        var reason by remember(post.id) { mutableStateOf("") }
        val busy = state.forumActionBusy == "freport:${post.id}"
        AlertDialog(
            onDismissRequest = { if (!busy) reportPost = null },
            title = { Text("Report post", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Report ${post.author.ifBlank { "this post" }}'s post to the staff. A reason is required.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason for reporting") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                    )
                    if (busy) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ExpressiveLoader(size = 16.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Sending report...", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val text = reason.trim()
                        reportPost = null
                        vm.reportForumPost(post.id, text)
                    },
                    enabled = reason.isNotBlank() && state.forumActionBusy.isBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) { Text("Send report") }
            },
            dismissButton = {
                TextButton(onClick = { reportPost = null }, enabled = !busy) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ForumCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = TbdInnerShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(18.dp)
                        .clip(TbdPillShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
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
private fun ForumPostCard(
    post: ForumPost,
    modifier: Modifier = Modifier,
    actions: (@Composable () -> Unit)? = null,
) {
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
            if (actions != null) {
                Spacer(Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    actions()
                }
            }
        }
    }
}

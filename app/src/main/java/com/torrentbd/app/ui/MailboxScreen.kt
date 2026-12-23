package com.torrentbd.app.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.torrentbd.app.MailMessage
import com.torrentbd.app.MailThread
import com.torrentbd.app.MainViewModel
import com.torrentbd.app.UiState

/**
 * Private messages: searchable inbox, thread view with reply, compose with optional
 * username validation, and delete-with-confirmation. Every send is explicit and never
 * retried automatically.
 */
@Composable
fun MailboxScreen(state: UiState, vm: MainViewModel) {
    var mode by remember { mutableStateOf("list") }
    var activeThreadId by remember { mutableStateOf("") }
    var showDelete by remember { mutableStateOf(false) }
    var composeTo by remember { mutableStateOf("") }
    var composeSubject by remember { mutableStateOf("") }
    var composeMsg by remember { mutableStateOf("") }
    var replyDraft by remember { mutableStateOf("") }

    // A successful send/reply/delete bumps mailVersion: clear the drafts and leave compose.
    LaunchedEffect(state.mailVersion) {
        if (state.mailVersion > 0) {
            replyDraft = ""
            composeTo = ""
            composeSubject = ""
            composeMsg = ""
            if (mode == "compose") mode = "list"
            vm.clearPmCheck()
        }
    }
    LaunchedEffect(state.mailboxThreads) {
        if (mode == "thread" && state.mailboxThreads.none { it.id == activeThreadId }) {
            mode = "list"
        }
    }

    when (mode) {
        "thread" -> {
            val thread = state.mailboxThreads.firstOrNull { it.id == activeThreadId }
            if (thread == null) {
                // The thread disappeared (deleted or refreshed away): render the list.
                MailboxList(
                    state = state,
                    vm = vm,
                    onOpen = { id ->
                        activeThreadId = id
                        mode = "thread"
                    },
                    onCompose = {
                        vm.clearPmCheck()
                        mode = "compose"
                    },
                )
            } else {
                MailThreadView(
                    thread = thread,
                    state = state,
                    replyDraft = replyDraft,
                    onReplyDraft = { replyDraft = it },
                    onBack = { mode = "list" },
                    onDelete = { showDelete = true },
                    onReply = {
                        val text = replyDraft.trim()
                        if (text.isNotBlank()) vm.replyMail(thread.id, text)
                    },
                )
                if (showDelete) {
                    ConfirmActionDialog(
                        title = "Delete conversation",
                        message = "Delete the whole conversation with ${thread.sender.ifBlank { "this member" }} (${thread.subject.ifBlank { "no subject" }})? This cannot be undone.",
                        confirmLabel = "Delete",
                        onConfirm = {
                            showDelete = false
                            mode = "list"
                            vm.deleteMailThread(thread.id)
                        },
                        onDismiss = { if (!state.mailSending) showDelete = false },
                        busy = state.mailSending,
                        destructive = true,
                    )
                }
            }
        }

        "compose" -> MailCompose(
            state = state,
            vm = vm,
            to = composeTo,
            subject = composeSubject,
            message = composeMsg,
            onTo = {
                composeTo = it
                val current = state.pmCheck
                if (current != null && !current.username.equals(it.trim(), ignoreCase = true)) {
                    vm.clearPmCheck()
                }
            },
            onSubject = { composeSubject = it },
            onMessage = { composeMsg = it },
            onBack = {
                vm.clearPmCheck()
                mode = "list"
            },
            onSend = {
                vm.sendMail(composeTo.trim(), composeSubject.trim(), composeMsg)
            },
        )

        else -> MailboxList(
            state = state,
            vm = vm,
            onOpen = { id ->
                activeThreadId = id
                mode = "thread"
            },
            onCompose = {
                vm.clearPmCheck()
                mode = "compose"
            },
        )
    }
}

@Composable
private fun MailboxList(
    state: UiState,
    vm: MainViewModel,
    onOpen: (String) -> Unit,
    onCompose: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Mailbox",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            IconButton(
                onClick = { vm.loadMailbox(force = true) },
                enabled = !state.mailboxLoading,
            ) {
                if (state.mailboxLoading) {
                    ExpressiveLoader(size = 18.dp)
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh mailbox")
                }
            }
            OutlinedButton(
                onClick = onCompose,
                enabled = !state.mailSending,
            ) { Text("Compose") }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = state.mailboxQuery,
                onValueChange = vm::setMailboxQuery,
                placeholder = { Text("Search messages") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.searchMailbox() }),
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = { vm.searchMailbox() },
                enabled = !state.mailboxLoading,
            ) { Text("Search") }
        }

        when {
            state.mailboxLoading && state.mailboxThreads.isEmpty() ->
                LoadingScreen("Loading inbox…")

            state.mailboxThreads.isEmpty() -> Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = state.error ?: if (state.mailboxQuery.isBlank()) {
                        "Your inbox is empty."
                    } else {
                        "No messages match that search."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { vm.loadMailbox(force = true) }) { Text("Retry") }
            }

            else -> LazyColumn(
                state = rememberScrollToTopListState(),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Text(
                        text = "${state.mailboxThreads.size} conversations" +
                            if (state.mailboxQuery.isBlank()) "" else " for \"${state.mailboxQuery}\"",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                itemsIndexed(
                    state.mailboxThreads,
                    key = { _, thread -> "mail-${thread.id}" },
                ) { index, thread ->
                    MailThreadCard(
                        thread = thread,
                        modifier = Modifier.staggeredAppear(index),
                        onClick = { onOpen(thread.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MailThreadCard(thread: MailThread, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (thread.unread) {
                    Badge("NEW", MaterialTheme.colorScheme.primaryContainer)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = thread.subject.ifBlank { "(no subject)" },
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (thread.unread) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(4.dp))
            val meta = listOfNotNull(
                thread.sender.takeIf { it.isNotBlank() }?.let { "From $it" },
                thread.date.takeIf { it.isNotBlank() },
                if (thread.messages.size > 1) "${thread.messages.size} messages" else null,
            )
            if (meta.isNotEmpty()) {
                Text(
                    text = meta.joinToString("  ·  "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MailThreadView(
    thread: MailThread,
    state: UiState,
    replyDraft: String,
    onReplyDraft: (String) -> Unit,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onReply: () -> Unit,
) {
    val busy = state.mailSending
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack, enabled = !busy) { Text("Back") }
            Column(Modifier.weight(1f)) {
                Text(
                    text = thread.subject.ifBlank { "(no subject)" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (thread.sender.isNotBlank()) {
                    Text(
                        text = "With ${thread.sender}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            TextButton(onClick = onDelete, enabled = !busy) { Text("Delete") }
        }

        if (thread.messages.isEmpty()) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "This conversation has no readable messages. Open it on the site to view the full thread.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                state = rememberScrollToTopListState(),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(
                    thread.messages,
                    key = { index, message -> "msg-${thread.id}-$index-${message.time}" },
                ) { _, message ->
                    MailMessageCard(message)
                }
            }
        }

        Card(Modifier.fillMaxWidth().padding(8.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedTextField(
                    value = replyDraft,
                    onValueChange = onReplyDraft,
                    label = { Text("Reply to ${thread.sender.ifBlank { "this conversation" }}") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Plain text; the site formats it.",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onReply,
                        enabled = !busy && replyDraft.isNotBlank(),
                    ) {
                        if (busy) {
                            ExpressiveLoader(size = 14.dp, contained = false)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(if (busy) "Sending…" else "Send reply")
                    }
                }
            }
        }
    }
}

@Composable
private fun MailMessageCard(message: MailMessage) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (message.mine) "You" else message.from.ifBlank { "Member" },
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (message.mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                if (message.time.isNotBlank()) {
                    Text(
                        text = message.time,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (message.body.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = message.body,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun MailCompose(
    state: UiState,
    vm: MainViewModel,
    to: String,
    subject: String,
    message: String,
    onTo: (String) -> Unit,
    onSubject: (String) -> Unit,
    onMessage: (String) -> Unit,
    onBack: () -> Unit,
    onSend: () -> Unit,
) {
    val busy = state.mailSending
    val check = state.pmCheck?.takeIf { it.username.equals(to.trim(), ignoreCase = true) }
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack, enabled = !busy) { Text("Back") }
            Text(
                text = "New message",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        LazyColumn(
            state = rememberScrollToTopListState(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = to,
                        onValueChange = onTo,
                        label = { Text("Recipient username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = { vm.checkPmReceiver(to.trim()) },
                            enabled = to.isNotBlank() && !state.pmChecking && !busy,
                        ) {
                            if (state.pmChecking) {
                                ExpressiveLoader(size = 14.dp, contained = false)
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(if (state.pmChecking) "Checking…" else "Check user")
                        }
                        if (check != null) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = check.message.ifBlank {
                                    if (check.ok) "User clear." else "User not found."
                                },
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (check.ok) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = subject,
                        onValueChange = onSubject,
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = onMessage,
                        label = { Text("Message") },
                        minLines = 6,
                        maxLines = 12,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Messages are sent to the site's mailbox and cannot be unsent.",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onSend,
                            enabled = !busy && to.isNotBlank() && subject.isNotBlank() && message.isNotBlank(),
                        ) {
                            if (busy) {
                                ExpressiveLoader(size = 14.dp, contained = false)
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(if (busy) "Sending…" else "Send")
                        }
                    }
                    if (busy) {
                        Text(
                            text = "Sending your message…",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

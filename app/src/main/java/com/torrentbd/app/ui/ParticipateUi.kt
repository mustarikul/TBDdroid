package com.torrentbd.app.ui

import android.os.SystemClock
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.torrentbd.app.ForumPost
import com.torrentbd.app.MainViewModel
import com.torrentbd.app.UiState
import kotlinx.coroutines.delay

// ---------------------------------------------------------------- 0.12.0 shared participation UI

/**
 * Confirmation dialog for every irreversible or spending action. The confirm button is
 * disabled while the request is in flight, so a double tap can never submit twice.
 */
@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    busy: Boolean = false,
    destructive: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(message, style = MaterialTheme.typography.bodyMedium)
                if (busy) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExpressiveLoader(size = 16.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Sending…",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !busy,
                colors = if (destructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") }
        },
    )
}

/** A horizontally scrolling single-select row of chips, used for short option lists. */
@Composable
fun ChoiceChips(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { (value, label) ->
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = { Text(label) },
                enabled = enabled,
            )
        }
    }
}

// ---------------------------------------------------------------- BBCode helpers

private data class BbAction(
    val label: String,
    val open: String,
    val close: String,
    val hint: String,
)

private val BB_ACTIONS = listOf(
    BbAction("Bold", "[b]", "[/b]", "bold text"),
    BbAction("Italic", "[i]", "[/i]", "italic text"),
    BbAction("Underline", "[u]", "[/u]", "underlined text"),
    BbAction("URL", "[url]", "[/url]", "https://example.com"),
    BbAction("Quote", "[quote]", "[/quote]", "quoted text"),
    BbAction("Spoiler", "[spoiler]", "[/spoiler]", "hidden text"),
    BbAction("Center", "[center]", "[/center]", "centered text"),
)

/**
 * Wraps the current selection in a BBCode tag. With no selection a placeholder is inserted
 * and kept selected, so typing replaces it straight away.
 */
fun applyBbCode(
    value: TextFieldValue,
    open: String,
    close: String,
    hint: String,
): TextFieldValue {
    val text = value.text
    val start = value.selection.min.coerceIn(0, text.length)
    val end = value.selection.max.coerceIn(0, text.length)
    val selected = text.substring(start, end)
    val inner = selected.ifEmpty { hint }
    val replacement = open + inner + close
    val next = text.replaceRange(start, end, replacement)
    val selection = if (selected.isEmpty()) {
        TextRange(start + open.length, start + open.length + inner.length)
    } else {
        TextRange(start + replacement.length)
    }
    return TextFieldValue(next, selection)
}

/** Prepends a quote block to the draft and puts the cursor at the end. */
fun prependToDraft(value: TextFieldValue, prefix: String): TextFieldValue {
    val next = prefix + value.text
    return TextFieldValue(next, TextRange(next.length))
}

/** Site-style quote block for a forum post, capped like the website's own quote button. */
fun bbQuoteBlock(post: ForumPost): String {
    val author = post.author.trim().ifBlank { "member" }.substringBefore(" ")
    val body = post.body.replace(Regex("\\s+"), " ").trim().take(320)
    return "[fquote=$author#fpid=${post.id}]$body[/fquote]\n"
}

/** Compact BBCode toolbar shared by the torrent comment and forum reply composers. */
@Composable
fun BbCodeToolbar(
    onWrap: (open: String, close: String, hint: String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BB_ACTIONS.forEach { action ->
            OutlinedButton(
                onClick = { onWrap(action.open, action.close, action.hint) },
                enabled = enabled,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
            ) {
                Text(action.label, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

/** Seconds left before another torrent comment may be posted (client-side 60 s throttle). */
@Composable
fun rememberCooldownSeconds(postedAt: Long, windowMillis: Long = 60_000L): Int {
    var remaining by remember(postedAt) { mutableIntStateOf(0) }
    LaunchedEffect(postedAt) {
        if (postedAt <= 0L) {
            remaining = 0
            return@LaunchedEffect
        }
        while (true) {
            val left = windowMillis - (SystemClock.elapsedRealtime() - postedAt)
            remaining = if (left > 0L) ((left + 999L) / 1000L).toInt() else 0
            if (remaining <= 0) break
            delay(1000L)
        }
    }
    return remaining
}

/** Shared preview panel for the BBCode composers (forum reply, new topic and comments). */
@Composable
fun BbPreviewPanel(state: UiState, vm: MainViewModel, modifier: Modifier = Modifier) {
    if (state.bbPreviewLoading) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            ExpressiveLoader(size = 16.dp)
            Spacer(Modifier.width(8.dp))
            Text("Building preview...", style = MaterialTheme.typography.labelSmall)
        }
    } else {
        state.bbPreview?.let { preview ->
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Preview",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        TextButton(onClick = vm::dismissBbPreview) { Text("Close") }
                    }
                    Text(
                        text = preview.ifBlank { "(empty preview)" },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

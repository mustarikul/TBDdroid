package com.torrentbd.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.torrentbd.app.MainViewModel
import com.torrentbd.app.TorrentDetail
import com.torrentbd.app.UiState
import kotlin.math.roundToInt

private val REPORT_REASONS = listOf(
    "Incorrect/Missing Info",
    "Wrong Category",
    "Content violates TBD rules",
    "Duplicate Upload",
    "Other",
)

private val GIFT_AMOUNTS = listOf(50, 100, 200, 500, 1000)

/** Bookmark, thanks, rep, gift, report, reseed and optional site rating for a torrent. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TorrentActionsCard(detail: TorrentDetail, state: UiState, vm: MainViewModel) {
    val action = detail.action
    val busy = state.actionBusy
    val id = detail.id
    var showGift by remember(id) { mutableStateOf(false) }
    var showReport by remember(id) { mutableStateOf(false) }
    var showReseed by remember(id) { mutableStateOf(false) }
    var rating by remember(id, action.icId) { mutableFloatStateOf(50f) }

    val thanked = !action.canThank || "thanks:$id" in state.actionDone
    val repped = !action.canRep || "rep:$id" in state.actionDone
    val reseedSent = !action.canReseed || "reseed:$id" in state.actionDone

    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Participate",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                OutlinedButton(
                    onClick = { vm.toggleTorrentBookmark(id, !action.bookmarked) },
                    enabled = busy.isBlank(),
                ) {
                    if (busy == "bookmark:$id") {
                        ExpressiveLoader(size = 14.dp, contained = false)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        when {
                            busy == "bookmark:$id" -> "Saving…"
                            action.bookmarked -> "Unbookmark"
                            else -> "Bookmark"
                        },
                    )
                }
                OutlinedButton(
                    onClick = { vm.thankTorrent(id) },
                    enabled = busy.isBlank() && !thanked,
                ) {
                    Text(
                        when {
                            busy == "thanks:$id" -> "Sending…"
                            thanked -> "Thanked"
                            else -> "Thank uploader"
                        },
                    )
                }
                OutlinedButton(
                    onClick = { vm.repTorrent(id) },
                    enabled = busy.isBlank() && !repped,
                ) {
                    Text(
                        when {
                            busy == "rep:$id" -> "Sending…"
                            repped -> "Rep added"
                            else -> "Add rep point"
                        },
                    )
                }
                if (action.canGift) {
                    OutlinedButton(onClick = { showGift = true }, enabled = busy.isBlank()) {
                        Text("Gift Seedbonus")
                    }
                }
                OutlinedButton(onClick = { showReport = true }, enabled = busy.isBlank()) {
                    Text("Report")
                }
                if (!reseedSent) {
                    OutlinedButton(onClick = { showReseed = true }, enabled = busy.isBlank()) {
                        Text("Request reseed")
                    }
                }
            }
            if (thanked && repped) {
                Text(
                    text = "Thanks and rep are one-time actions per torrent and are now locked on this screen.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (action.icId.isNotBlank()) {
                HorizontalDivider(Modifier.padding(vertical = 2.dp))
                val shown = (rating / 10f).roundToInt().coerceIn(1, 10) * 10
                Text(
                    text = "Rate this title on TBD: $shown / 100",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Slider(
                    value = rating,
                    onValueChange = { rating = it },
                    valueRange = 10f..100f,
                    steps = 8,
                    enabled = busy.isBlank(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "10 = worst · 100 = best",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { vm.rateTorrentTitle(action.icId, shown) },
                        enabled = busy.isBlank(),
                    ) {
                        if (busy == "rate:$id") {
                            ExpressiveLoader(size = 14.dp, contained = false)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(if (busy == "rate:$id") "Saving…" else "Save rating")
                    }
                }
            }
        }
    }

    if (showGift) {
        GiftDialog(
            busy = busy == "gift:$id",
            onDismiss = { showGift = false },
            onConfirm = { amount ->
                showGift = false
                vm.giftTorrentSeedbonus(id, amount)
            },
        )
    }
    if (showReport) {
        ReportDialog(
            busy = busy == "report:$id",
            onDismiss = { showReport = false },
            onConfirm = { reason, dupeLink, comment ->
                showReport = false
                vm.reportTorrent(id, reason, dupeLink, comment)
            },
        )
    }
    if (showReseed) {
        ReseedDialog(
            quota = action.reseedQuota,
            busy = busy == "reseed:$id",
            onDismiss = { showReseed = false },
            onConfirm = { bounty ->
                showReseed = false
                vm.sendReseed(id, bounty)
            },
        )
    }
}

@Composable
private fun GiftDialog(busy: Boolean, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    var amount by remember { mutableStateOf(50) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Gift Seedbonus", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "The chosen amount is transferred from your Seedbonus balance to the uploader as a gift. This cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                ChoiceChips(
                    options = GIFT_AMOUNTS.map { it.toString() to "$it" },
                    selected = amount.toString(),
                    onSelect = { value -> amount = value.toIntOrNull() ?: 50 },
                )
                Text(
                    text = "Cost: $amount Seedbonus from your balance.",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(amount) }, enabled = !busy) { Text("Gift $amount SB") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReportDialog(
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit,
) {
    var reason by remember { mutableStateOf("") }
    var dupeLink by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    val needsLink = reason == "Duplicate Upload"
    val valid = reason.isNotBlank() && (!needsLink || dupeLink.isNotBlank()) && !busy
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Report torrent", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Reports go to the moderators. Choose the reason that fits best; duplicate uploads need a link to the original.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    REPORT_REASONS.forEach { option ->
                        FilterChip(
                            selected = reason == option,
                            onClick = { reason = option },
                            label = { Text(option, style = MaterialTheme.typography.labelSmall) },
                            enabled = !busy,
                        )
                    }
                }
                if (needsLink) {
                    OutlinedTextField(
                        value = dupeLink,
                        onValueChange = { dupeLink = it },
                        label = { Text("Link to the original torrent") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                    )
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Comment for the moderators (optional)") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                )
                if (busy) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExpressiveLoader(size = 16.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Sending report…", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason, dupeLink, comment) },
                enabled = valid,
            ) { Text("Send report") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } },
    )
}

@Composable
private fun ReseedDialog(
    quota: String,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var bounty by remember { mutableStateOf("") }
    val bountyValue = bounty.trim().toIntOrNull()
    val bountyError = when {
        bounty.isBlank() -> null
        bountyValue == null || bountyValue < 500 || bountyValue > 2000 ->
            "Bounty must be between 500 and 2000 Seedbonus, or left empty."
        else -> null
    }
    val valid = bountyError == null && !busy
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Request reseed", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "A reseed request costs 300 Seedbonus immediately. You can add an optional bounty (500–2000 SB) that the reseeder receives. Cost and bounty are deducted right away; if nobody reseeds within 7 days the bounty is credited back.",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (quota.isNotBlank()) {
                    Text(
                        text = "Your daily request quota: $quota",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedTextField(
                    value = bounty,
                    onValueChange = { value -> bounty = value.filter { it.isDigit() } },
                    label = { Text("Optional bounty (500–2000 SB)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = bountyError != null,
                    supportingText = bountyError?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                )
                val total = 300 + (bountyValue ?: 0)
                Text(
                    text = "Deducted now: $total Seedbonus" +
                        if (bounty.isBlank()) " (300 cost, no bounty)." else " (300 cost + ${bountyValue ?: 0} bounty).",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (busy) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExpressiveLoader(size = 16.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Sending request…", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(bounty.trim()) }, enabled = valid) { Text("Send request") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } },
    )
}

/**
 * Comment composer for the torrent page: BBCode toolbar, optional tagging of quoted users,
 * a server-side preview (ajgetpreview.php) and a 60 second client-side posting throttle.
 */
@Composable
fun TorrentCommentComposer(detailId: String, state: UiState, vm: MainViewModel) {
    var draft by remember(detailId) { mutableStateOf(TextFieldValue("")) }
    var tagQuoted by remember(detailId) { mutableStateOf(false) }
    var taggedUsers by remember(detailId) { mutableStateOf("") }
    val cooldown = rememberCooldownSeconds(state.commentPostedAt)
    val posting = state.commentPosting
    val canPost = !posting && cooldown <= 0 && draft.text.isNotBlank()

    // Clear the draft after a successful post so the refreshed list is what the user sees.
    LaunchedEffect(state.commentVersion) {
        if (state.commentVersion > 0) {
            draft = TextFieldValue("")
            tagQuoted = false
            taggedUsers = ""
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BbCodeToolbar(
            onWrap = { open, close, hint ->
                draft = applyBbCode(draft, open, close, hint)
            },
            enabled = !posting,
        )
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Write a comment (BBCode supported)") },
            minLines = 3,
            maxLines = 8,
            enabled = !posting,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = tagQuoted,
                onCheckedChange = { tagQuoted = it },
                enabled = !posting,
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
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Usernames to tag (comma separated)") },
                singleLine = true,
                enabled = !posting,
            )
        }
        if (state.bbPreviewLoading) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ExpressiveLoader(size = 16.dp)
                Spacer(Modifier.width(8.dp))
                Text("Building preview…", style = MaterialTheme.typography.labelSmall)
            }
        } else {
            state.bbPreview?.let { preview ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Preview",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { vm.previewBbcode(draft.text) },
                enabled = !state.bbPreviewLoading && draft.text.isNotBlank() && !posting,
            ) { Text("Preview") }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = { vm.postTorrentComment(draft.text, tagQuoted, taggedUsers.trim()) },
                enabled = canPost,
            ) {
                if (posting) {
                    ExpressiveLoader(size = 14.dp, contained = false)
                    Spacer(Modifier.width(6.dp))
                }
                Text(if (posting) "Posting…" else "Post comment")
            }
        }
        if (posting) {
            Text(
                text = "Posting your comment…",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else if (cooldown > 0) {
            Text(
                text = "Posted. You can post another comment in ${cooldown}s.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                text = "Comments are public. One comment per 60 seconds.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

package com.torrentbd.app.ui

import androidx.compose.foundation.background
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.torrentbd.app.MainViewModel
import com.torrentbd.app.RecentKind
import com.torrentbd.app.TbdImages
import com.torrentbd.app.UiState
import com.torrentbd.app.UserProfile
import coil.compose.AsyncImage
import coil.request.ImageRequest

/** The signed-in user's profile, or another member's profile opened from a link. */
@Composable
fun ProfileScreen(state: UiState, vm: MainViewModel) {
    if (state.viewingUserId.isNotBlank()) {
        val member = state.viewedProfile
        when {
            member == null && state.viewedProfileLoading -> LoadingScreen("Loading profile…")

            member == null -> Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = state.error ?: "Could not load this profile.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = { vm.openUser(state.viewingUserId) }) { Text("Retry") }
            }

            else -> MemberProfileContent(member)
        }
        return
    }

    val profile = state.profile
    when {
        profile == null && state.profileLoading -> {
            LoadingScreen("Loading profile…")
        }

        profile == null -> {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = state.error ?: "Could not load your profile.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = { vm.loadProfile(force = true) }) { Text("Retry") }
            }
        }

        else -> ProfileContent(profile, state, vm)
    }
}

/** A read-only view of another member's profile (uploader, commenter, search result). */
@Composable
private fun MemberProfileContent(profile: UserProfile) {
    LazyColumn(
        state = rememberScrollToTopListState(),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = TbdHeroShape,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ProfileAvatar(url = profile.avatarUrl, size = 96)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = profile.username.ifBlank { "Member" },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    if (profile.rank.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            shape = TbdPillShape,
                        ) {
                            Text(
                                text = profile.rank,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
        val details = (profile.rows + profile.extra).distinctBy { it.first }
        if (details.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = TbdInnerShape,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        details.forEach { (label, value) ->
                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    text = label,
                                    modifier = Modifier.width(120.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = value,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        } else if (!profile.avatarUrl.isNullOrBlank() || profile.username.isNotBlank()) {
            item {
                Text(
                    text = "This member has not shared any public profile details.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ProfileContent(profile: UserProfile, state: UiState, vm: MainViewModel) {
    LazyColumn(
        state = rememberScrollToTopListState(),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth().staggeredAppear(0),
                shape = TbdHeroShape,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 2.dp,
                        modifier = Modifier.padding(3.dp),
                    ) {
                        Box(Modifier.padding(4.dp)) {
                            ProfileAvatar(url = profile.avatarUrl, size = 96)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = profile.username.ifBlank { "Signed in" },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        if (state.profileLoading) {
                            Spacer(Modifier.width(10.dp))
                            ExpressiveLoader(size = 18.dp)
                        }
                    }
                    if (profile.rank.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            shape = TbdPillShape,
                        ) {
                            Text(
                                text = profile.rank,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth().staggeredAppear(1),
                shape = TbdInnerShape,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "You",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Your bookmarks, history, requests, mailbox, Seedbonus and site reference. Writes always ask before sending.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProfileShortcut(
                            title = "Bookmarks",
                            subtitle = "Torrents & topics",
                            modifier = Modifier.weight(1f),
                            onClick = vm::openBookmarks,
                        )
                        ProfileShortcut(
                            title = "Download history",
                            subtitle = "Past downloads",
                            modifier = Modifier.weight(1f),
                            onClick = vm::openDownloadHistory,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProfileShortcut(
                            title = "Activity",
                            subtitle = "Stats & tracker",
                            modifier = Modifier.weight(1f),
                            onClick = vm::openActivity,
                        )
                        ProfileShortcut(
                            title = "Notifications",
                            subtitle = "Site alerts",
                            badge = if (state.unreadCount > 0) state.unreadCount.toString() else "",
                            modifier = Modifier.weight(1f),
                            onClick = vm::openNotifications,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProfileShortcut(
                            title = "Requests",
                            subtitle = "Request, vote & fill",
                            modifier = Modifier.weight(1f),
                            onClick = vm::openRequests,
                        )
                        ProfileShortcut(
                            title = "Reseed requests",
                            subtitle = "Help seed back",
                            modifier = Modifier.weight(1f),
                            onClick = vm::openReseed,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProfileShortcut(
                            title = "Mailbox",
                            subtitle = "Inbox, compose & reply",
                            modifier = Modifier.weight(1f),
                            onClick = vm::openMailbox,
                        )
                        ProfileShortcut(
                            title = "Seedbonus",
                            subtitle = "Balance & shop",
                            modifier = Modifier.weight(1f),
                            onClick = vm::openSeedbonus,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProfileShortcut(
                            title = "Hit & run",
                            subtitle = "Seed To Go & zap",
                            modifier = Modifier.weight(1f),
                            onClick = vm::openHnr,
                        )
                        ProfileShortcut(
                            title = "Rules",
                            subtitle = "Saved offline",
                            modifier = Modifier.weight(1f),
                            onClick = { vm.openReference(com.torrentbd.app.Tbd.ReferenceKind.RULES) },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProfileShortcut(
                            title = "FAQ",
                            subtitle = "Searchable",
                            modifier = Modifier.weight(1f),
                            onClick = { vm.openReference(com.torrentbd.app.Tbd.ReferenceKind.FAQ) },
                        )
                        ProfileShortcut(
                            title = "User classes",
                            subtitle = "Ranks & perks",
                            modifier = Modifier.weight(1f),
                            onClick = vm::openUserClasses,
                        )
                        ProfileShortcut(
                            title = "Teams",
                            subtitle = "Release groups",
                            modifier = Modifier.weight(1f),
                            onClick = vm::openTeams,
                        )
                    }
                }
            }
        }

        if (state.recentItems.isNotEmpty()) {
            item {
                Card(Modifier.staggeredAppear(2)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Recently viewed",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        state.recentItems.take(8).forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncyClickable { vm.openRecentItem(item) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                    )
                                    if (item.subtitle.isNotBlank()) {
                                        Text(
                                            text = item.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Badge(
                                    text = if (item.kind == RecentKind.TORRENT) "Torrent" else "Topic",
                                    container = MaterialTheme.colorScheme.secondaryContainer,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (profile.rows.isNotEmpty()) {
            item {
                Card(Modifier.staggeredAppear(1)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        profile.rows.forEach { (label, value) ->
                            val shown = if (
                                label.equals("Activity", ignoreCase = true) &&
                                profile.activity != null
                            ) {
                                "↑ ${profile.activity.seeding}    ↓ ${profile.activity.leeching}"
                            } else {
                                value
                            }
                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    text = label,
                                    modifier = Modifier.width(120.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = shown,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        }

        profile.activity?.let { activity ->
            item {
                Card(Modifier.staggeredAppear(2)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Activity",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            TextButton(
                                onClick = { vm.loadProfile(force = true) },
                                enabled = !state.profileLoading,
                            ) { Text(if (state.profileLoading) "Refreshing…" else "Refresh") }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ActivityCounter(
                                label = "Seeding",
                                value = activity.seeding,
                                modifier = Modifier.weight(1f),
                                container = MaterialTheme.colorScheme.secondaryContainer,
                            )
                            ActivityCounter(
                                label = "Leeching",
                                value = activity.leeching,
                                modifier = Modifier.weight(1f),
                                container = MaterialTheme.colorScheme.errorContainer,
                            )
                        }

                        val items = activity.seedingItems + activity.leechingItems
                        if (items.isEmpty()) {
                            Text(
                                text = "No torrents are seeding or downloading right now.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            items.take(8).forEach { torrent ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bouncyClickable { vm.openTorrent(torrent.id) }
                                        .padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Text(
                                        text = torrent.title,
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                    )
                                    if (torrent.size.isNotBlank()) {
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = torrent.size,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (profile.extra.isNotEmpty()) {
            item {
                Card(Modifier.staggeredAppear(3)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Account details",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        profile.extra.forEach { (label, value) ->
                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    text = label,
                                    modifier = Modifier.width(150.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = value,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileShortcut(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    badge: String = "",
    onClick: () -> Unit,
) {
    Card(
        modifier = modifier.bouncyClickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp, pressedElevation = 1.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                if (badge.isNotBlank()) {
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = if (badge.length > 2) "99+" else badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onError,
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ActivityCounter(
    label: String,
    value: Int,
    modifier: Modifier = Modifier,
    container: androidx.compose.ui.graphics.Color,
) {
    val reduced = rememberReducedMotion()
    val shown by animateIntAsState(
        targetValue = value,
        animationSpec = if (reduced) snap() else spring(
            dampingRatio = 0.7f,
            stiffness = 300f,
        ),
        label = "activityCount",
    )
    Surface(color = container, shape = RoundedCornerShape(22.dp), modifier = modifier) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text(
                text = shown.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun ProfileAvatar(url: String, size: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (url.isNotBlank() && !LocalDataSaver.current) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(url).crossfade(true).build(),
                imageLoader = TbdImages.loader(context),
                contentDescription = "Profile picture",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Filled.AccountCircle,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

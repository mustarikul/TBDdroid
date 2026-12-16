package com.torrentbd.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.torrentbd.app.BuildConfig
import com.torrentbd.app.MainViewModel
import com.torrentbd.app.Tbd
import com.torrentbd.app.UiState

@Composable
fun SettingsScreen(state: UiState, vm: MainViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NoticeBanner(state.error, state.info, vm::dismissMessage)

        Card(Modifier.staggeredAppear(0)) {
            Column(Modifier.padding(16.dp)) {
                Text("Session", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Signed in. The app keeps only the site's session cookies; your password " +
                        "was typed on the site's own login page, never here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "TorrentBD binds the session to your IP by default (_bind_ip), so switching " +
                        "between Wi-Fi and mobile data will ask you to sign in again.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = vm::signOut) { Text("Sign out and clear cookies") }
            }
        }

        Card(Modifier.staggeredAppear(1)) {
            Column(Modifier.padding(16.dp)) {
                Text("Keep your torrents private", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Every .torrent file the site gives you carries your personal passkey in its " +
                        "announce URL. Sharing one hands over your account. Downloads are saved " +
                        "in your phone's public Downloads folder — open one with your torrent " +
                        "client, and never send it to other people.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Card(Modifier.staggeredAppear(2)) {
            Column(Modifier.padding(16.dp)) {
                Text("Site", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(Tbd.BASE, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Downloads are limited to .torrent files from download.php. The app does not " +
                        "join swarms, seed, or fetch any content.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Card(Modifier.staggeredAppear(3)) {
            Column(Modifier.padding(16.dp)) {
                Text("About", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "TBDdroid ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Unofficial client. Using it may conflict with the tracker's rules, and " +
                        "downloading copyrighted material may be illegal where you live. Your account, your call.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Text(
                "Made for personal use",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

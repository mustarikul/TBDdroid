package com.torrentbd.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.torrentbd.app.BuildConfig
import com.torrentbd.app.MainViewModel
import com.torrentbd.app.Tbd
import com.torrentbd.app.ThemeMode
import com.torrentbd.app.UiState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(state: UiState, vm: MainViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollToTopScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(Modifier.fillMaxWidth().staggeredAppear(0)) {
            Column(Modifier.padding(16.dp)) {
                Text("Appearance", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Choose the theme, or follow the system setting.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.themeMode == mode,
                            onClick = { vm.setThemeMode(mode) },
                            leadingIcon = {
                                Icon(
                                    imageVector = when (mode) {
                                        ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                                        ThemeMode.LIGHT -> Icons.Default.LightMode
                                        ThemeMode.DARK -> Icons.Default.DarkMode
                                    },
                                    contentDescription = null,
                                )
                            },
                            label = { Text(mode.label) },
                        )
                    }
                }
            }
        }

        Card(Modifier.fillMaxWidth().staggeredAppear(1)) {
            Column(Modifier.padding(16.dp)) {
                var fontScale by remember(state.fontScale) { mutableFloatStateOf(state.fontScale) }
                // Apply after a short pause in dragging so the whole app is not
                // re-laid-out on every pixel of the slider.
                LaunchedEffect(fontScale) {
                    if (fontScale != state.fontScale) {
                        delay(160)
                        vm.setFontScale(fontScale)
                    }
                }

                Text("Text size", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Scales every label and paragraph in the app while keeping your system font size.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Torrents, forums and settings scale with your choice.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("A", fontSize = 12.sp)
                    Slider(
                        value = fontScale,
                        onValueChange = { fontScale = it },
                        valueRange = 0.85f..1.35f,
                        steps = 9,
                        modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                    )
                    Text("A", fontSize = 24.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${(fontScale * 100).roundToInt()}% of system text size",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { fontScale = 1f }) { Text("Reset") }
                }
            }
        }

        Card(Modifier.fillMaxWidth().staggeredAppear(2)) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Data saver", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Skips posters and profile pictures in lists to save mobile data.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Switch(
                        checked = state.dataSaver,
                        onCheckedChange = vm::setDataSaver,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Recently viewed and cached reference pages",
                    style = MaterialTheme.typography.labelLarge,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "Stored only on this device; clearing them does not touch your bookmarks or " +
                        "downloads on the site.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = vm::clearLocalData) { Text("Clear local data") }
            }
        }

        Card(Modifier.fillMaxWidth().staggeredAppear(3)) {
            Column(Modifier.padding(16.dp)) {
                Text("Updates", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Checks GitHub releases at most once a day on launch.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = vm::checkForUpdates,
                    enabled = !state.updateChecking,
                ) {
                    if (state.updateChecking) {
                        ExpressiveLoader(size = 16.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (state.updateChecking) "Checking…" else "Check for updates")
                }
            }
        }

        Card(Modifier.fillMaxWidth().staggeredAppear(4)) {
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

        Card(Modifier.fillMaxWidth().staggeredAppear(3)) {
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

        Card(Modifier.fillMaxWidth().staggeredAppear(4)) {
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

        Card(Modifier.fillMaxWidth().staggeredAppear(5)) {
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

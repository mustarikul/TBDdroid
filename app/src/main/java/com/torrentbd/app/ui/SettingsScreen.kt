package com.torrentbd.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.torrentbd.app.AppLanguage
import com.torrentbd.app.BuildConfig
import com.torrentbd.app.LocaleHelper
import com.torrentbd.app.MainViewModel
import com.torrentbd.app.OfflineCache
import com.torrentbd.app.R
import com.torrentbd.app.Tbd
import com.torrentbd.app.ThemeMode
import com.torrentbd.app.UiState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(state: UiState, vm: MainViewModel) {
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    val view = LocalView.current
    val tabLabels = listOf(
        R.string.nav_exclusives,
        R.string.nav_torrents,
        R.string.nav_search,
        R.string.nav_forums,
        R.string.nav_settings,
    )

    fun pickLanguage(language: AppLanguage) {
        if (state.language == language) return
        vm.setLanguage(language)
        LocaleHelper.findActivity(context)?.recreate()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollToTopScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TbdHeroHeader(
            title = stringResource(R.string.nav_settings),
            icon = Icons.Default.Settings,
            badge = "v${BuildConfig.VERSION_NAME}",
            modifier = Modifier.staggeredAppear(0),
        )

        // ------------------------------------------------------------ Appearance
        SettingsCard(Modifier.staggeredAppear(1)) {
            SettingsHeading(
                title = stringResource(R.string.settings_appearance),
                description = stringResource(R.string.settings_appearance_desc),
                icon = Icons.Default.Palette,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.settings_theme),
                style = MaterialTheme.typography.labelLarge,
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.themeMode == mode,
                        onClick = {
                            view.toggleHaptic()
                            vm.setThemeMode(mode)
                        },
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
                        label = {
                            Text(
                                when (mode) {
                                    ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                                    ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                                    ThemeMode.DARK -> stringResource(R.string.theme_dark)
                                },
                            )
                        },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            SwitchSettingRow(
                title = stringResource(R.string.settings_dynamic_color),
                description = stringResource(R.string.settings_dynamic_color_desc),
                checked = state.dynamicColor,
                onCheckedChange = vm::setDynamicColor,
            )
            SwitchSettingRow(
                title = stringResource(R.string.settings_amoled),
                description = stringResource(R.string.settings_amoled_desc),
                checked = state.amoledDark,
                onCheckedChange = vm::setAmoledDark,
            )
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text(
                text = stringResource(R.string.settings_language),
                style = MaterialTheme.typography.labelLarge,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.settings_language_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppLanguage.entries.forEach { language ->
                    FilterChip(
                        selected = state.language == language,
                        onClick = {
                            view.toggleHaptic()
                            pickLanguage(language)
                        },
                        label = {
                            Text(
                                when (language) {
                                    AppLanguage.SYSTEM -> stringResource(R.string.lang_system)
                                    AppLanguage.ENGLISH -> stringResource(R.string.lang_english)
                                    AppLanguage.BENGALI -> stringResource(R.string.lang_bengali)
                                },
                            )
                        },
                    )
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            var fontScale by remember(state.fontScale) { mutableFloatStateOf(state.fontScale) }
            // Apply after a short pause in dragging so the whole app is not
            // re-laid-out on every pixel of the slider.
            LaunchedEffect(fontScale) {
                if (fontScale != state.fontScale) {
                    delay(160)
                    vm.setFontScale(fontScale)
                }
            }
            Text(
                text = stringResource(R.string.settings_text_size),
                style = MaterialTheme.typography.labelLarge,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.settings_text_size_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.settings_text_size_sample),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("A", fontSize = 12.sp)
                Slider(
                    value = fontScale,
                    onValueChange = { fontScale = it },
                    onValueChangeFinished = { view.detentHaptic() },
                    valueRange = 0.85f..1.35f,
                    steps = 9,
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                )
                Text("A", fontSize = 24.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(
                        R.string.settings_text_size_value,
                        (fontScale * 100).roundToInt(),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = {
                        view.tickHaptic()
                        fontScale = 1f
                    },
                ) {
                    Text(stringResource(R.string.settings_reset))
                }
            }
        }

        // ------------------------------------------------------------ Behaviour
        SettingsCard(Modifier.staggeredAppear(2)) {
            SettingsHeading(
                title = stringResource(R.string.settings_behaviour),
                description = null,
                icon = Icons.Default.Tune,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.settings_start_tab),
                style = MaterialTheme.typography.labelLarge,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.settings_start_tab_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tabLabels.forEachIndexed { index, labelRes ->
                    FilterChip(
                        selected = state.startTab == index,
                        onClick = {
                            view.toggleHaptic()
                            vm.setStartTab(index)
                        },
                        label = { Text(stringResource(labelRes)) },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.settings_default_search),
                style = MaterialTheme.typography.labelLarge,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.settings_default_search_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Tbd.SearchScope.entries.forEach { scope ->
                    FilterChip(
                        selected = state.searchScope == scope,
                        onClick = {
                            view.toggleHaptic()
                            vm.setDefaultSearchScope(scope)
                        },
                        label = { Text(scope.label) },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            SwitchSettingRow(
                title = stringResource(R.string.settings_data_saver),
                description = stringResource(R.string.settings_data_saver_desc),
                checked = state.dataSaver,
                onCheckedChange = vm::setDataSaver,
            )
            SwitchSettingRow(
                title = stringResource(R.string.settings_background_checks),
                description = stringResource(R.string.settings_background_desc),
                checked = state.backgroundChecks,
                onCheckedChange = vm::setBackgroundChecks,
            )
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_my_downloads),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.settings_my_downloads_desc) +
                            " (${state.localDownloads.size})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(10.dp))
                OutlinedButton(
                    onClick = {
                        view.tickHaptic()
                        vm.openMyDownloads()
                    },
                ) {
                    Text(stringResource(R.string.settings_open))
                }
            }
        }

        // ------------------------------------------------------------ Privacy & security
        SettingsCard(Modifier.staggeredAppear(3)) {
            SettingsHeading(
                title = stringResource(R.string.settings_privacy),
                description = stringResource(R.string.settings_privacy_desc),
                icon = Icons.Default.Lock,
            )
            Spacer(Modifier.height(8.dp))
            SwitchSettingRow(
                title = stringResource(R.string.settings_app_lock),
                description = stringResource(R.string.settings_app_lock_desc),
                checked = state.appLockEnabled,
                onCheckedChange = vm::setAppLockEnabled,
            )
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text(
                text = stringResource(R.string.settings_clear_cache),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.settings_clear_cache_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    view.tickHaptic()
                    vm.clearCache()
                },
            ) {
                Text(
                    stringResource(
                        R.string.settings_clear_cache_button,
                        OfflineCache.formatSize(state.cacheSize),
                    ),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.settings_clear_local),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.settings_clear_local_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    view.longPressHaptic()
                    vm.clearLocalData()
                },
            ) {
                Text(stringResource(R.string.settings_clear_local_button))
            }
            HorizontalDivider(Modifier.padding(vertical = 10.dp))
            Text(
                text = stringResource(R.string.settings_session),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.settings_session_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    view.longPressHaptic()
                    vm.signOut()
                },
            ) {
                Text(stringResource(R.string.settings_sign_out))
            }
        }

        // ------------------------------------------------------------ Updates
        SettingsCard(Modifier.staggeredAppear(4)) {
            SettingsHeading(
                title = stringResource(R.string.settings_updates),
                description = stringResource(R.string.settings_updates_desc),
                icon = Icons.Default.Refresh,
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = {
                        view.confirmHaptic()
                        vm.checkForUpdates()
                    },
                    enabled = !state.updateChecking,
                ) {
                    if (state.updateChecking) {
                        ExpressiveLoader(size = 16.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        if (state.updateChecking) stringResource(R.string.settings_checking)
                        else stringResource(R.string.settings_check_updates),
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = stringResource(
                        R.string.settings_version,
                        BuildConfig.VERSION_NAME,
                        BuildConfig.VERSION_CODE,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // ------------------------------------------------------------ About
        SettingsCard(Modifier.staggeredAppear(5)) {
            SettingsHeading(
                title = stringResource(R.string.settings_about),
                description = stringResource(R.string.settings_about_desc, BuildConfig.VERSION_NAME),
                icon = Icons.Default.Info,
            )
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = {
                    view.tickHaptic()
                    runCatching { uri.openUri("https://github.com/mustarikul/TBDdroid") }
                },
            ) {
                Text(stringResource(R.string.settings_source))
            }
            HorizontalDivider(Modifier.padding(vertical = 6.dp))
            Text(
                text = stringResource(R.string.settings_private_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.settings_private_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SettingsCard(Modifier.staggeredAppear(6)) {
            SettingsHeading(
                title = stringResource(R.string.settings_site),
                description = stringResource(R.string.settings_site_desc),
                icon = Icons.Default.Public,
            )
            Spacer(Modifier.height(6.dp))
            Text(Tbd.BASE, style = MaterialTheme.typography.bodySmall)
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

@Composable
private fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = TbdInnerShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
        ),
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun SettingsHeading(
    title: String,
    description: String?,
    icon: ImageVector? = null,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            if (!description.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SwitchSettingRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val view = LocalView.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = { value ->
                view.toggleHaptic()
                onCheckedChange(value)
            },
        )
    }
}

package com.torrentbd.app.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF7CC7F5),
    onPrimary = Color(0xFF04263A),
    primaryContainer = Color(0xFF12405C),
    onPrimaryContainer = Color(0xFFCFEBFF),
    secondary = Color(0xFF9BD3B0),
    onSecondary = Color(0xFF0B2B1B),
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFE3E9F2),
    surface = Color(0xFF111A28),
    onSurface = Color(0xFFE3E9F2),
    surfaceVariant = Color(0xFF1C2738),
    onSurfaceVariant = Color(0xFFA9B6C8),
    outline = Color(0xFF3A475C),
    error = Color(0xFFFF8A80),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF0B6EA8),
    primaryContainer = Color(0xFFCFE7F7),
    secondary = Color(0xFF2E7D57),
)

/**
 * Uses the wallpaper-based Material You palette on Android 12+ when the system provides
 * one, and falls back to the app's own blue/green palette elsewhere.
 */
@Composable
fun TbdTheme(
    dark: Boolean = isSystemInDarkTheme(),
    dynamic: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = if (dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (dark) DarkScheme else LightScheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}

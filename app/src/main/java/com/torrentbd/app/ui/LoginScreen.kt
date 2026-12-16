package com.torrentbd.app.ui

import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.torrentbd.app.MainViewModel
import com.torrentbd.app.Tbd
import com.torrentbd.app.UiState
import kotlinx.coroutines.delay

/**
 * Sign-in happens on the site's own page, inside a WebView, because the login form is
 * protected by reCAPTCHA v3, Cloudflare and an email code. The app keeps this screen open
 * until the server confirms a fully signed-in session; a cookie appearing mid-verification
 * only triggers a check, never a jump into the main UI.
 */
@Composable
fun LoginScreen(state: UiState, vm: MainViewModel) {
    val context = LocalContext.current

    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.userAgentString = WebSettings.getDefaultUserAgent(context)
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            webViewClient = WebViewClient()
            loadUrl(Tbd.LOGIN_PAGE)
        }
    }

    DisposableEffect(Unit) {
        onDispose { runCatching { webView.stopLoading() } }
    }

    // Cookies that were already present when this screen opened (often stale ones).
    val baseline = remember { Tbd.sessionCookie() }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            if (state.signedIn || state.verifying) continue
            val now = Tbd.sessionCookie()
            if (now.isNotEmpty() && now != baseline) {
                // A fresh session cookie appeared (or changed): ask the server whether
                // login actually finished before leaving this screen.
                vm.verifyLogin(manual = false)
            }
        }
    }

    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text("Sign in to TorrentBD", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Finish the security check, password and email code on the site's own page " +
                            "below. The app opens only once the site confirms the login is complete.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    (state.error ?: state.authMessage)?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.error != null) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { webView },
            )

            Surface(color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.verifying) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Verifying sign-in…", style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text("Waiting for sign-in", style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { webView.reload() }) { Text("Reload") }
                    Button(onClick = { vm.verifyLogin(manual = true) }, enabled = !state.verifying) {
                        Text("Continue")
                    }
                }
            }
        }
    }
}

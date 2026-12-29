package org.siloserver.admin.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONObject
import org.siloserver.admin.AppContainer
import org.siloserver.admin.ui.components.AdminTopBar
import org.siloserver.admin.ui.components.ErrorState
import org.siloserver.admin.ui.components.ScreenBackground
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Full Silo web admin console, signed in with the native session tokens.
 *
 * Several native screens link here for the deepest editors (policy documents,
 * live TV schedules, request routing, restore review...). The web console reads
 * the refresh token and the selected profile from the server origin's
 * localStorage, restores the session by itself, and then opens the requested
 * /admin page.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebConsoleScreen(
    container: AppContainer,
    title: String,
    path: String,
    onBack: () -> Unit,
) {
    val snapshot = remember { container.store.snapshot() }
    val profileRaw = remember { container.store.readProfileRaw() }
    if (snapshot == null) {
        ScreenBackground {
            Column {
                AdminTopBar(title = title, subtitle = "Console Silo", onBack = onBack)
                ErrorState(
                    message = "La session n'est pas disponible. Reconnectez-vous.",
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        return
    }

    val baseUrl = snapshot.baseUrl.trimEnd('/')
    val host = baseUrl.toHttpUrlOrNull()?.host ?: baseUrl
    val targetPath = if (path.startsWith("/")) path else "/$path"
    val targetUrl = baseUrl + targetPath
    val healthUrl = "$baseUrl/api/v2/health"
    val seedScript = remember(snapshot, profileRaw) {
        buildString {
            append("(function(){try{")
            append("localStorage.setItem('refresh_token',${JSONObject.quote(snapshot.refreshToken)});")
            append("localStorage.setItem('profile_id',${JSONObject.quote(snapshot.profile?.id ?: "")});")
            if (snapshot.profileToken != null) {
                append("localStorage.setItem('profile_token',${JSONObject.quote(snapshot.profileToken)});")
            } else {
                append("localStorage.removeItem('profile_token');")
            }
            if (profileRaw != null && snapshot.profile != null) {
                append("localStorage.setItem('current_profile',${JSONObject.quote(profileRaw)});")
            } else {
                append("localStorage.removeItem('current_profile');")
            }
            append("localStorage.setItem('silo-device-id',${JSONObject.quote(snapshot.deviceId)});")
            append("localStorage.removeItem('access_token');")
            append("}catch(e){}})();")
        }
    }

    var webView by remember { mutableStateOf<WebView?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    val seeded = remember(path) { AtomicBoolean(false) }
    val baseHttpUrl = remember(baseUrl) { baseUrl.toHttpUrlOrNull() }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        val callback = pendingFileCallback
        pendingFileCallback = null
        callback?.onReceiveValue(if (uris.isEmpty()) null else uris.toTypedArray())
    }

    BackHandler {
        val view = webView
        if (view != null && view.canGoBack()) view.goBack() else onBack()
    }

    DisposableEffect(Unit) {
        onDispose {
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
            webView?.stopLoading()
            webView?.destroy()
            webView = null
        }
    }

    ScreenBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    AdminTopBar(
                        title = title,
                        subtitle = host,
                        onBack = onBack,
                        onRefresh = { webView?.reload() },
                    )
                    if (progress in 1..99) {
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            modifier = Modifier.fillMaxWidth(),
                            color = Color(0xFF4B76FF),
                            trackColor = Color.Transparent,
                        )
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        WebView(context).apply {
                            setBackgroundColor(android.graphics.Color.parseColor("#05070D"))
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                                WebView.setWebContentsDebuggingEnabled(false)
                            }
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                databaseEnabled = true
                                loadsImagesAutomatically = true
                                useWideViewPort = true
                                loadWithOverviewMode = false
                                builtInZoomControls = false
                                displayZoomControls = false
                                textZoom = 100
                                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                cacheMode = WebSettings.LOAD_DEFAULT
                                userAgentString = "$userAgentString SiloAdminAndroid/1.0"
                            }
                            CookieManager.getInstance().setAcceptCookie(true)
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    super.onPageStarted(view, url, favicon)
                                }

                                override fun onPageFinished(view: WebView, url: String?) {
                                    super.onPageFinished(view, url)
                                    if (!seeded.get() && url != null && url.startsWith(healthUrl)) {
                                        view.evaluateJavascript(seedScript) {
                                            if (seeded.compareAndSet(false, true)) {
                                                view.loadUrl(targetUrl)
                                            }
                                        }
                                    }
                                }

                                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                    val uri = request.url
                                    val scheme = uri.scheme?.lowercase()
                                    if (scheme != "http" && scheme != "https") {
                                        return try {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                            true
                                        } catch (_: Exception) {
                                            true
                                        }
                                    }
                                    val base = baseHttpUrl
                                    val sameServer = base != null && uri.host == base.host && uri.port == base.port
                                    if (sameServer) return false
                                    return try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                        true
                                    } catch (_: Exception) {
                                        true
                                    }
                                }
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    progress = newProgress
                                }

                                override fun onShowFileChooser(
                                    webView: WebView?,
                                    filePathCallback: ValueCallback<Array<Uri>>?,
                                    fileChooserParams: FileChooserParams?,
                                ): Boolean {
                                    pendingFileCallback?.onReceiveValue(null)
                                    pendingFileCallback = filePathCallback
                                    return try {
                                        filePicker.launch("*/*")
                                        true
                                    } catch (_: Exception) {
                                        pendingFileCallback = null
                                        false
                                    }
                                }
                            }

                            setDownloadListener { url, _, _, _, _ ->
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                } catch (_: Exception) {
                                    // Ignore malformed or unsupported download links.
                                }
                            }

                            loadUrl(healthUrl)
                            webView = this
                        }
                    },
                )
            }
        }
    }
}

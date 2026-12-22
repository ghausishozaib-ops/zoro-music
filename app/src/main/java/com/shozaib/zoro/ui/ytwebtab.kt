package com.shozaib.zoro.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.shozaib.zoro.playback.WebAudioService
import java.io.ByteArrayInputStream

private const val BRAVE_PACKAGE = "com.brave.browser"
private const val YT_MUSIC_URL = "https://music.youtube.com"
private const val MOBILE_UA =
    "Mozilla/5.0 (Linux; Android 15; Nord 5) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

private val AD_HOST_BLOCKLIST = listOf(
    "doubleclick.net",
    "googlesyndication.com",
    "googleadservices.com",
    "google-analytics.com",
    "adservice.google.com",
    "pagead2.googlesyndication.com",
    "youtube.com/api/stats/ads",
    "youtube.com/pagead/",
    "static.doubleclick.net",
    "adnxs.com",
    "taboola.com",
    "outbrain.com",
)

private val AD_SKIP_JS = """
(function() {
    if (window.__zoroAdSkipper) return;
    window.__zoroAdSkipper = setInterval(function() {
        var skipBtn = document.querySelector('.ytp-ad-skip-button, .ytp-ad-skip-button-modern, .ytp-skip-ad-button');
        if (skipBtn) skipBtn.click();
        var overlayClose = document.querySelector('.ytp-ad-overlay-close-button');
        if (overlayClose) overlayClose.click();
    }, 800);
})();
""".trimIndent()

class ZoroWebView(context: Context) : WebView(context) {
    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(View.VISIBLE)
    }
}

object YtWebHolder {
    private var instance: ZoroWebView? = null
    var onProgress: ((Int) -> Unit)? = null
    var onNavChanged: ((canBack: Boolean, canForward: Boolean) -> Unit)? = null

    private fun isBlocked(url: String): Boolean {
        val lower = url.lowercase()
        return AD_HOST_BLOCKLIST.any { lower.contains(it) }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun obtain(context: Context): ZoroWebView {
        instance?.let { existing ->
            (existing.parent as? ViewGroup)?.removeView(existing)
            return existing
        }

        val wv = ZoroWebView(context.applicationContext).apply {
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            setBackgroundColor(android.graphics.Color.parseColor("#070908"))
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false

            val cm = CookieManager.getInstance()
            cm.setAcceptCookie(true)
            cm.setAcceptThirdPartyCookies(this, true)

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                mediaPlaybackRequiresUserGesture = false
                cacheMode = WebSettings.LOAD_DEFAULT
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                useWideViewPort = true
                loadWithOverviewMode = true
                setSupportZoom(false)
                userAgentString = MOBILE_UA
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    onProgress?.invoke(newProgress)
                }
            }

            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): WebResourceResponse? {
                    val url = request?.url?.toString() ?: return null
                    if (isBlocked(url)) {
                        return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val url = request?.url ?: return false
                    val scheme = url.scheme?.lowercase()
                    if (scheme == "http" || scheme == "https") return false
                    return try {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, url).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                        true
                    } catch (_: Exception) {
                        true
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    onNavChanged?.invoke(view?.canGoBack() == true, view?.canGoForward() == true)
                    view?.evaluateJavascript(AD_SKIP_JS, null)
                    CookieManager.getInstance().flush()
                }
            }

            loadUrl(YT_MUSIC_URL)
        }

        instance = wv
        return wv
    }

    fun togglePlayPause() {
        instance?.post {
            instance?.evaluateJavascript(
                """
                (function() {
                    var btn = document.querySelector('#play-pause-button, .play-pause-button, button[aria-label="Play"], button[aria-label="Pause"]');
                    if (btn) { btn.click(); return; }
                    var media = document.querySelector('video, audio');
                    if (media) { if (media.paused) media.play(); else media.pause(); }
                })();
                """.trimIndent(),
                null,
            )
        }
    }

    fun pause() {
        instance?.post {
            instance?.evaluateJavascript(
                """
                (function() {
                    var media = document.querySelector('

package com.shozaib.zoro.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.MotionEvent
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
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import kotlin.math.abs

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

private const val SMART_SKIP_JS =
    "(function(){if(window.__zoroSkip)return;window.__zoroSkip=setInterval(function(){" +
        "var b=document.querySelector('.ytp-ad-skip-button,.ytp-ad-skip-button-modern,.ytp-skip-ad-button,button[aria-label*=\"Skip\"]');" +
        "if(b)b.click();" +
        "var c=document.querySelector('.ytp-ad-overlay-close-button');" +
        "if(c)c.click();" +
        "},1500);})();"

class ZoroWebView(context: Context) : WebView(context) {
    private var downX = 0f
    private var downY = 0f

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = abs(ev.x - downX)
                val dy = abs(ev.y - downY)
                if (dx > dy && dx > 12f) {
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
        return super.onInterceptTouchEvent(ev)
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
    fun obtain(context: Context, forceRecreate: Boolean = false): ZoroWebView {
        if (!forceRecreate) {
            instance?.let { existing ->
                (existing.parent as? ViewGroup)?.removeView(existing)
                existing.onResume()
                existing.resumeTimers()
                return existing
            }
        } else {
            instance?.apply {
                stopLoading()
                (parent as? ViewGroup)?.removeView(this)
                destroy()
            }
            instance = null
        }

        // Use Activity context so GPU/SurfaceView compositing does not turn black on tab switch.
        val wv = ZoroWebView(context).apply {
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            setBackgroundColor(android.graphics.Color.parseColor("#070908"))
            isClickable = true
            isFocusable = true
            isFocusableInTouchMode = true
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
                    view?.evaluateJavascript(SMART_SKIP_JS, null)
                    CookieManager.getInstance().flush()
                }
            }

            loadUrl(YT_MUSIC_URL)
        }

        instance = wv
        return wv
    }

    fun refreshSurface() {
        instance?.post {
            instance?.visibility = View.VISIBLE
            instance?.onResume()
            instance?.resumeTimers()
            instance?.requestLayout()
            instance?.invalidate()
        }
    }

    fun seekBy(seconds: Int) {
        val js =
            "(function(){var m=document.querySelector('video,audio');" +
                "if(m){var t=(m.currentTime||0)+($seconds);" +
                "if(isFinite(m.duration))t=Math.max(0,Math.min(m.duration,t));" +
                "else t=Math.max(0,t);m.currentTime=t;}})();"
        instance?.post { instance?.evaluateJavascript(js, null) }
    }

    fun togglePlayPause() {
        val js =
            "(function(){var b=document.querySelector('#play-pause-button,.play-pause-button,button[aria-label=\"Play\"],button[aria-label=\"Pause\"]');" +
                "if(b){b.click();return;}var m=document.querySelector('video,audio');" +
                "if(m){if(m.paused)m.play();else m.pause();}})();"
        instance?.post { instance?.evaluateJavascript(js, null) }
    }

    fun nextTrack() {
        val js =
            "(function(){var b=document.querySelector('.next-button,button[aria-label*=\"Next\"],button[title*=\"Next\"]');" +
                "if(b){b.click();return;}var m=document.querySelector('video,audio');" +
                "if(m&&isFinite(m.duration)){m.currentTime=Math.min(m.duration,m.currentTime+15);}})();"
        instance?.post { instance?.evaluateJavascript(js, null) }
    }

    fun previousTrack() {
        val js =
            "(function(){var b=document.querySelector('.previous-button,button[aria-label*=\"Previous\"],button[title*=\"Previous\"]');" +
                "if(b){b.click();return;}var m=document.querySelector('video,audio');" +
                "if(m){m.currentTime=Math.max(0,m.currentTime-15);}})();"
        instance?.post { instance?.evaluateJavascript(js, null) }
    }

    fun pause() {
        val js =
            "(function(){var m=document.querySelector('video,audio');if(m&&!m.paused)m.pause();})();"
        instance?.post { instance?.evaluateJavascript(js, null) }
    }

    fun release() {
        instance?.apply {
            stopLoading()
            (parent as? ViewGroup)?.removeView(this)
            destroy()
        }
        instance = null
    }
}

@Composable
fun YtWebScreen(pad: PaddingValues, isActive: Boolean) {
    val context = LocalContext.current
    var progress by remember { mutableIntStateOf(0) }
    var canBack by remember { mutableStateOf(false) }
    var canForward by remember { mutableStateOf(false) }
    var viewKey by remember { mutableIntStateOf(0) }
    val webView = remember(viewKey) { YtWebHolder.obtain(context, forceRecreate = viewKey > 0) }

    LaunchedEffect(isActive) {
        if (isActive) {
            WebAudioService.start(context)
            YtWebHolder.refreshSurface()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            (webView.parent as? ViewGroup)?.removeView(webView)
        }
    }

    YtWebHolder.onProgress = { progress = it }
    YtWebHolder.onNavChanged = { b, f ->
        canBack = b
        canForward = f
    }

    BackHandler(enabled = isActive && canBack) {
        webView.goBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Zoro.Black, Zoro.Black, Zoro.Black),
                ),
            )
            .padding(pad),
    ) {
        Surface(
            color = Zoro.Black,
            shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
            border = BorderStroke(1.dp, Zoro.Line),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                IconButton(onClick = { if (webView.canGoBack()) webView.goBack() }, enabled = canBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        "Back",
                        tint = if (canBack) Zoro.Text else Zoro.Muted.copy(alpha = 0.4f),
                    )
                }
                IconButton(onClick = { if (webView.canGoForward()) webView.goForward() }, enabled = canForward) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        "Forward",
                        tint = if (canForward) Zoro.Text else Zoro.Muted.copy(alpha = 0.4f),
                    )
                }
                IconButton(onClick = { YtWebHolder.seekBy(-15) }) {
                    Icon(Icons.Filled.FastRewind, "Back 15s", tint = Zoro.Green)
                }
                IconButton(onClick = { YtWebHolder.seekBy(15) }) {
                    Icon(Icons.Filled.FastForward, "Forward 15s", tint = Zoro.Green)
                }
                Column(modifier = Modifier.weight(1f).padding(start = 2.dp)) {
                    Text("YT MUSIC", style = MaterialTheme.typography.titleMedium, color = Zoro.Text)
                    Text("SHIELD · 15S SEEK", color = Zoro.Green, fontSize = 10.sp, letterSpacing = 0.9.sp)
                }
                IconButton(onClick = {
                    viewKey += 1
                }) {
                    Icon(Icons.Filled.Refresh, "Reset View", tint = Zoro.Green)
                }
                IconButton(onClick = { openBraveCustomTab(context) }) {
                    Icon(Icons.Filled.OpenInBrowser, "Open in Brave", tint = Zoro.Crimson)
                }
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = Zoro.Green,
                trackColor = Zoro.Line,
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { webView },
                update = {
                    it.visibility = View.VISIBLE
                    it.onResume()
                    it.invalidate()
                    canBack = it.canGoBack()
                    canForward = it.canGoForward()
                },
            )
        }
    }
}

@Composable
fun PoweredByFooter(modifier: Modifier = Modifier) {
    Text(
        text = "Powered by Shozaib Ghausi",
        color = Zoro.Muted,
        fontSize = 11.sp,
        letterSpacing = 0.8.sp,
        modifier = modifier.padding(vertical = 8.dp),
    )
}

fun openBraveCustomTab(context: Context) {
    val uri = Uri.parse(YT_MUSIC_URL)
    val colorParams = CustomTabColorSchemeParams.Builder()
        .setToolbarColor(android.graphics.Color.parseColor("#070908"))
        .setNavigationBarColor(android.graphics.Color.parseColor("#070908"))
        .build()

    val customTabsIntent = CustomTabsIntent.Builder()
        .setDefaultColorSchemeParams(colorParams)
        .setShowTitle(true)
        .setUrlBarHidingEnabled(true)
        .build()

    customTabsIntent.intent.setPackage(BRAVE_PACKAGE)
    try {
        customTabsIntent.launchUrl(context, uri)
    } catch (_: Exception) {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    }
}

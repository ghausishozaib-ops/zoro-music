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
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

private const val SMART_SKIP_AND_REPAINT_JS =
    "(function(){if(!window.__zoroSkip){window.__zoroSkip=setInterval(function(){var b=document.querySelector('.ytp-ad-skip-button,.ytp-ad-skip-button-modern,.ytp-skip-ad-button,button[aria-label*=\"Skip\"]');if(b)b.click();var c=document.querySelector('.ytp-ad-overlay-close-button');if(c)c.click();},1200);}window.__zoroRepaint=function(){document.documentElement.style.backgroundColor='#05070D';if(document.body){document.body.style.backgroundColor='#05070D';}var app=document.querySelector('ytmusic-app,ytmusic-app-layout');if(app){app.style.transform='translateZ(0)';requestAnimationFrame(function(){app.style.transform='';});}var v=document.querySelector('video');if(v){v.style.visibility='visible';v.style.opacity='1';}};window.__zoroRepaint();})();"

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
                if (dx > dy && dx > 10f) {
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

        val wv = ZoroWebView(context).apply {
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            setBackgroundColor(android.graphics.Color.parseColor("#05070D"))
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
                    view?.evaluateJavascript(SMART_SKIP_AND_REPAINT_JS, null)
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
            val wv = instance ?: return@post
            wv.visibility = View.INVISIBLE
            wv.onResume()
            wv.resumeTimers()
            wv.postDelayed({
                wv.visibility = View.VISIBLE
                wv.requestLayout()
                wv.invalidate()
                wv.evaluateJavascript("window.__zoroRepaint&&window.__zoroRepaint();", null)
            }, 60L)
        }
    }

    fun seekBy(seconds: Int) {
        val js =
            "(function(){var m=document.querySelector('video,audio');if(m){var t=(m.currentTime||0)+($seconds);if(isFinite(m.duration))t=Math.max(0,Math.min(m.duration,t));else t=Math.max(0,t);m.currentTime=t;}})();"
        instance?.post { instance?.evaluateJavascript(js, null) }
    }

    fun togglePlayPause() {
        val js =
            "(function(){var b=document.querySelector('#play-pause-button,.play-pause-button,button[aria-label=\"Play\"],button[aria-label=\"Pause\"]');if(b){b.click();return;}var m=document.querySelector('video,audio');if(m){if(m.paused)m.play();else m.pause();}})();"
        instance?.post { instance?.evaluateJavascript(js, null) }
    }

    fun nextTrack() {
        val js =
            "(function(){var b=document.querySelector('.next-button,button[aria-label*=\"Next\"],button[title*=\"Next\"]');if(b){b.click();return;}var m=document.querySelector('video,audio');if(m&&isFinite(m.duration)){m.currentTime=Math.min(m.duration,m.currentTime+15);}})();"
        instance?.post { instance?.evaluateJavascript(js, null) }
    }

    fun previousTrack() {
        val js =
            "(function(){var b=document.querySelector('.previous-button,button[aria-label*=\"Previous\"],button[title*=\"Previous\"]');if(b){b.click();return;}var m=document.querySelector('video,audio');if(m){m.currentTime=Math.max(0,m.currentTime-15);}})();"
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
            

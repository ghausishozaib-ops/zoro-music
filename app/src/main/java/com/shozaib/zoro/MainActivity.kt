package com.shozaib.zoro

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shozaib.zoro.playback.WebAudioService
import com.shozaib.zoro.ui.AppViewModel
import com.shozaib.zoro.ui.HomeScreen
import com.shozaib.zoro.ui.LibraryScreen
import com.shozaib.zoro.ui.MiniPlayer
import com.shozaib.zoro.ui.NowPlayingScreen
import com.shozaib.zoro.ui.PlaylistScreen
import com.shozaib.zoro.ui.YtWebHolder
import com.shozaib.zoro.ui.YtWebScreen
import com.shozaib.zoro.ui.Zoro
import com.shozaib.zoro.ui.ZoroBottomBar
import com.shozaib.zoro.ui.ZoroTheme

class MainActivity : ComponentActivity() {
    private val playback get() = (application as ZoroApplication).playback

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { ZoroTheme { ZoroRoot() } }
    }

    override fun onStart() {
        super.onStart()
        try {
            playback.connect()
        } catch (_: Exception) {
        }
    }

    override fun onStop() {
        try {
            playback.disconnect()
        } catch (_: Exception) {
        }
        super.onStop()
    }

    override fun onDestroy() {
        if (isFinishing) {
            try {
                WebAudioService.stop(this)
            } catch (_: Exception) {
            }
            try {
                YtWebHolder.release()
            } catch (_: Exception) {
            }
        }
        super.onDestroy()
    }
}

@Composable
fun ZoroRoot() {
    val vm: AppViewModel = viewModel()
    val ui by vm.playback.state.collectAsStateWithLifecycle()

    var stack by rememberSaveable { mutableStateOf("home") }
    var ytInitialized by rememberSaveable { mutableStateOf(false) }
    val route = stack.substringAfterLast(',')
    val isYtWeb = route == "ytweb"

    LaunchedEffect(isYtWeb) {
        if (isYtWeb) ytInitialized = true
    }

    fun push(r: String) {
        if (route != r) stack = "$stack,$r"
    }
    fun switchTab(r: String) {
        stack = if (r == "home") "home" else "home,$r"
    }
    fun pop() {
        if (stack.contains(',')) stack = stack.substringBeforeLast(',')
    }
    BackHandler(enabled = stack.contains(',')) { pop() }

    val ctx = LocalContext.current
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    Scaffold(
        containerColor = Zoro.Black,
        bottomBar = {
            if (route != "np") {
                Column {
                    if (ui.hasMedia) MiniPlayer(ui, vm.playback) { push("np") }
                    ZoroBottomBar(currentRoute = route, onSelect = { switchTab(it) })
                }
            }
        },
    ) { pad ->
        Box(Modifier.fillMaxSize()) {
            if (ytInitialized) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .zIndex(if (isYtWeb) 1f else 0f)
                        .alpha(if (isYtWeb) 1f else 0f),
                ) {
                    YtWebScreen(pad = pad, isActive = isYtWeb)
                }
            }

            if (!isYtWeb) {
                Box(Modifier.fillMaxSize().zIndex(2f)) {
                    Crossfade(targetState = route, animationSpec = tween(220), label = "route") { r ->
                        when {
                            r == "home" -> HomeScreen(
                                vm, ui, pad,
                                openPlaylist = { push("pl:$it") },
                                openLibrary = { switchTab("library") },
                                openYtWeb = { switchTab("ytweb") },
                            )
                            r == "library" -> LibraryScreen(vm, ui, pad) { switchTab("home") }
                            r == "np" -> NowPlayingScreen(vm, ui, pad) { pop() }
                            r.startsWith("pl:") -> PlaylistScreen(r.removePrefix("pl:").toLong(), vm, ui, pad) { pop() }
                        }
                    }
                }
            }
        }
    }
}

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
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shozaib.zoro.ui.AppViewModel
import com.shozaib.zoro.ui.HomeScreen
import com.shozaib.zoro.ui.LibraryScreen
import com.shozaib.zoro.ui.MiniPlayer
import com.shozaib.zoro.ui.NowPlayingScreen
import com.shozaib.zoro.ui.PlaylistScreen
import com.shozaib.zoro.ui.Zoro
import com.shozaib.zoro.ui.ZoroTheme
import com.shozaib.zoro.ui.YtWebScreen

class MainActivity : ComponentActivity() {
    private val playback get() = (application as ZoroApplication).playback

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { ZoroTheme { ZoroRoot() } }
    }

    override fun onStart() {
        super.onStart()
        playback.connect()
    }

    override fun onStop() {
        playback.disconnect() // service keeps playing; this just frees the binding
        super.onStop()
    }
}

@Composable
fun ZoroRoot() {
    val vm: AppViewModel = viewModel()
    val ui by vm.playback.state.collectAsStateWithLifecycle()

    // navigation stack encoded as "home,pl:3,np" so it survives rotation
    var stack by rememberSaveable { mutableStateOf("home") }
    val route = stack.substringAfterLast(',')
    fun push(r: String) { stack = "$stack,$r" }
    fun pop() { if (stack.contains(',')) stack = stack.substringBeforeLast(',') }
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
        bottomBar = { if (ui.hasMedia && route != "np") MiniPlayer(ui, vm.playback) { push("np") } },
    ) { pad ->
        Crossfade(targetState = route, animationSpec = tween(220), label = "route") { r ->
            when {
                r == "home" -> HomeScreen(
                    vm, ui, pad,
                    openPlaylist = { push("pl:$it") },
                    openLibrary = { push("library") },
                    openYtWeb = { push("ytweb") },
                )
                r == "library" -> LibraryScreen(vm, ui, pad) { pop() }
                r == "ytweb" -> YtWebScreen(pad) { pop() }
                r == "np" -> NowPlayingScreen(vm, ui, pad) { pop() }
                r.startsWith("pl:") -> PlaylistScreen(r.removePrefix("pl:").toLong(), vm, ui, pad) { pop() }
            }
        }
        }
    }
}

package com.shozaib.zoro.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.shozaib.zoro.data.SongEntity
import com.shozaib.zoro.playback.PlayerUi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf

@Composable
fun NowPlayingScreen(vm: AppViewModel, ui: PlayerUi, pad: PaddingValues, onClose: () -> Unit) {
    val pm = vm.playback
    val song: SongEntity? by remember(ui.mediaId) {
        ui.mediaId?.let { vm.song(it) } ?: flowOf<SongEntity?>(null)
    }.collectAsStateWithLifecycle(initialValue = null)

    var pos by remember { mutableLongStateOf(0L) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(ui.isPlaying, ui.mediaId) {
        while (true) {
            if (!dragging) pos = pm.positionMs()
            delay(500)
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = pad,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(ZIcons.Down, "Close", tint = Zoro.Text) }
                Text(
                    "NOW PLAYING", style = MaterialTheme.typography.labelSmall, color = Zoro.Green,
                    modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Spacer(Modifier.width(48.dp))
            }
        }
        if (!ui.hasMedia) {
            item {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    Text("Nothing playing.", color = Zoro.Muted)
                }
            }
            return@LazyColumn
        }
        item {
            PulseRing(ui.isPlaying, Modifier.fillMaxWidth().padding(horizontal = 12.dp).aspectRatio(1f)) {
                Artwork(ui.artPath, Modifier.fillMaxSize(), RoundedCornerShape(24.dp), maxPx = 1000)
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                    Text(ui.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.headlineMedium, color = Zoro.Text)
                    Text(ui.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge, color = Zoro.Muted)
                }
                val s = song
                IconButton(onClick = { if (s != null) vm.toggleFavourite(s) }) {
                    Icon(
                        if (s?.isFavourite == true) ZIcons.Fav else ZIcons.FavOff, "Favourite",
                        tint = if (s?.isFavourite == true) Zoro.Green else Zoro.Muted,
                    )
                }
            }
        }
        item {
            Slider(
                value = pos.toFloat().coerceIn(0f, ui.durationMs.toFloat().coerceAtLeast(1f)),
                onValueChange = { pos = it.toLong(); dragging = true },
                onValueChangeFinished = { pm.seekTo(pos); dragging = false },
                valueRange = 0f..ui.durationMs.toFloat().coerceAtLeast(1f),
                colors = SliderDefaults.colors(
                    thumbColor = Zoro.Green, activeTrackColor = Zoro.Green, inactiveTrackColor = Zoro.Line,
                ),
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
                Text(formatMs(pos), color = Zoro.Muted, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.weight(1f))
                Text(formatMs(ui.durationMs), color = Zoro.Muted, style = MaterialTheme.typography.bodyMedium)
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { pm.toggleShuffle() }) {
                    Icon(ZIcons.Shuffle, "Shuffle", tint = if (ui.shuffle) Zoro.Green else Zoro.Muted)
                }
                IconButton(onClick = { pm.previous() }, modifier = Modifier.size(56.dp)) {
                    Icon(ZIcons.Prev, "Previous", tint = Zoro.Text, modifier = Modifier.size(36.dp))
                }
                FilledIconButton(
                    onClick = { pm.togglePlay() },
                    modifier = Modifier.size(72.dp),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = Zoro.Green, contentColor = Zoro.Black),
                ) {
                    Icon(if (ui.playWhenReady) ZIcons.Pause else ZIcons.Play, "Play/Pause", modifier = Modifier.size(40.dp))
                }
                IconButton(onClick = { pm.next() }, modifier = Modifier.size(56.dp)) {
                    Icon(ZIcons.Next, "Next", tint = Zoro.Text, modifier = Modifier.size(36.dp))
                }
                IconButton(onClick = { pm.cycleRepeat() }) {
                    Icon(
                        if (ui.repeat == Player.REPEAT_MODE_ONE) ZIcons.RepeatOne else ZIcons.Repeat,
                        "Repeat",
                        tint = if (ui.repeat == Player.REPEAT_MODE_OFF) Zoro.Muted else Zoro.Green,
                    )
                }
            }
        }
        item {
            SectionTitle("Up next")
            Text(
                if (ui.shuffle) "Shuffle: every song plays once before a new random order starts."
                else "Playing in playlist order.",
                color = Zoro.Muted, style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp),
            )
        }
        items(ui.upcoming, key = { it.index }) { q ->
            Row(
                Modifier.fillMaxWidth().clickable { pm.jumpTo(q.index) }.padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(q.artPath, Modifier.size(44.dp), maxPx = 120)
                Spacer(Modifier.width(14.dp))
                androidx.compose.foundation.layout.Column {
                    Text(q.title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Zoro.Text, style = MaterialTheme.typography.titleMedium)
                    Text(q.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Zoro.Muted, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

package com.shozaib.zoro.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shozaib.zoro.data.PlaylistWithCount
import com.shozaib.zoro.data.SongEntity
import com.shozaib.zoro.playback.PlaybackManager
import com.shozaib.zoro.playback.PlayerUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

/** All icons used by the app, imported in one place. */
object ZIcons {
    val Play: ImageVector get() = Icons.Filled.PlayArrow
    val Pause: ImageVector get() = Icons.Filled.Pause
    val Next: ImageVector get() = Icons.Filled.SkipNext
    val Prev: ImageVector get() = Icons.Filled.SkipPrevious
    val Shuffle: ImageVector get() = Icons.Filled.Shuffle
    val Repeat: ImageVector get() = Icons.Filled.Repeat
    val RepeatOne: ImageVector get() = Icons.Filled.RepeatOne
    val Fav: ImageVector get() = Icons.Filled.Favorite
    val FavOff: ImageVector get() = Icons.Filled.FavoriteBorder
    val Add: ImageVector get() = Icons.Filled.Add
    val More: ImageVector get() = Icons.Filled.MoreVert
    val Back: ImageVector get() = Icons.AutoMirrored.Filled.ArrowBack
    val Down: ImageVector get() = Icons.Filled.KeyboardArrowDown
    val Note: ImageVector get() = Icons.Filled.MusicNote
    val Library: ImageVector get() = Icons.Filled.LibraryMusic
}

fun formatMs(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    val m = s / 60
    val h = m / 60
    return if (h > 0) "%d:%02d:%02d".format(h, m % 60, s % 60) else "%d:%02d".format(m, s % 60)
}

// ---------- artwork ----------

object ArtLoader {
    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    fun load(path: String, maxPx: Int): Bitmap? {
        val key = "$path@$maxPx"
        cache.get(key)?.let { return it }
        if (!File(path).exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) sample *= 2
        val bmp = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        cache.put(key, bmp)
        return bmp
    }
}

@Composable
fun Artwork(
    path: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
    maxPx: Int = 400,
) {
    val bmp by produceState<ImageBitmap?>(null, path, maxPx) {
        value = if (path == null) null else withContext(Dispatchers.IO) { ArtLoader.load(path, maxPx)?.asImageBitmap() }
    }
    Box(
        modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(Zoro.Charcoal, Color(0xFF0D1A12)))),
        contentAlignment = Alignment.Center,
    ) {
        val b = bmp
        if (b != null) {
            Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Icon(ZIcons.Note, null, tint = Zoro.Emerald.copy(alpha = 0.6f), modifier = Modifier.fillMaxSize(0.4f))
        }
    }
}

/** Soft green rings that expand from the artwork while music plays. */
@Composable
fun PulseRing(playing: Boolean, modifier: Modifier = Modifier, corner: Dp = 24.dp, content: @Composable () -> Unit) {
    val phase = if (playing) {
        rememberInfiniteTransition(label = "pulse").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Restart),
            label = "phase",
        ).value
    } else 0f
    val pad = 22.dp
    Box(
        modifier
            .drawBehind {
                val p = pad.toPx()
                val r = corner.toPx()
                val half = p / 2f
                drawRoundRect(
                    Zoro.Green.copy(alpha = if (playing) 0.28f else 0.10f),
                    topLeft = Offset(half, half),
                    size = Size(size.width - p, size.height - p),
                    cornerRadius = CornerRadius(r + half),
                    style = Stroke(1.5.dp.toPx()),
                )
                if (playing) {
                    for (k in 0..1) {
                        val t = (phase + k * 0.5f) % 1f
                        val e = t * half
                        drawRoundRect(
                            Zoro.Green.copy(alpha = (1f - t) * 0.40f),
                            topLeft = Offset(half - e, half - e),
                            size = Size(size.width - p + 2 * e, size.height - p + 2 * e),
                            cornerRadius = CornerRadius(r + half + e),
                            style = Stroke(2.dp.toPx()),
                        )
                    }
                }
            }
            .padding(pad),
    ) { content() }
}

// ---------- small building blocks ----------

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(3.dp).height(16.dp).background(Zoro.Green))
        Spacer(Modifier.width(10.dp))
        Text(text.uppercase(), style = MaterialTheme.typography.labelLarge, color = Zoro.Text, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
fun RowMenu(items: List<Pair<String, () -> Unit>>) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(ZIcons.More, "More", tint = Zoro.Muted) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = Zoro.Charcoal) {
            items.forEach { (label, action) ->
                DropdownMenuItem(
                    text = { Text(label, color = Zoro.Text) },
                    onClick = { open = false; action() },
                )
            }
        }
    }
}

@Composable
fun SongRow(
    song: SongEntity,
    isCurrent: Boolean,
    onClick: () -> Unit,
    menu: List<Pair<String, () -> Unit>>,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 20.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(song.artPath, Modifier.size(48.dp), maxPx = 120)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (isCurrent) Zoro.Green else if (song.missing) Zoro.Muted else Zoro.Text,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                if (song.missing) "File missing, moved or deleted" else song.artist,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = Zoro.Muted, style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (song.durationMs > 0 && !song.missing) {
            Text(formatMs(song.durationMs), color = Zoro.Muted, style = MaterialTheme.typography.bodyMedium)
        }
        RowMenu(menu)
    }
}

@Composable
fun SongCard(song: SongEntity, onClick: () -> Unit) {
    Column(Modifier.width(132.dp).clickable(onClick = onClick)) {
        Artwork(song.artPath, Modifier.size(132.dp), maxPx = 300)
        Spacer(Modifier.height(8.dp))
        Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Zoro.Text, style = MaterialTheme.typography.titleMedium)
        Text(song.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Zoro.Muted, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun PlaylistCard(p: PlaylistWithCount, onClick: () -> Unit) {
    Column(Modifier.width(132.dp).clickable(onClick = onClick)) {
        Artwork(p.playlist.coverPath, Modifier.size(132.dp), maxPx = 300)
        Spacer(Modifier.height(8.dp))
        Text(p.playlist.name, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Zoro.Text, style = MaterialTheme.typography.titleMedium)
        Text("${p.songCount} songs", color = Zoro.Muted, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun NewPlaylistCard(onClick: () -> Unit) {
    Column(Modifier.width(132.dp).clickable(onClick = onClick)) {
        Box(
            Modifier.size(132.dp).clip(RoundedCornerShape(10.dp)).background(Zoro.Charcoal),
            contentAlignment = Alignment.Center,
        ) { Icon(ZIcons.Add, null, tint = Zoro.Green, modifier = Modifier.size(36.dp)) }
        Spacer(Modifier.height(8.dp))
        Text("New playlist", color = Zoro.Green, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun MiniPlayer(ui: PlayerUi, pm: PlaybackManager, onOpen: () -> Unit) {
    var pos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(ui.isPlaying, ui.mediaId) {
        while (true) {
            pos = pm.positionMs()
            if (!ui.isPlaying) break
            delay(1000)
        }
    }
    Column(Modifier.fillMaxWidth().background(Zoro.Charcoal).navigationBarsPadding().clickable(onClick = onOpen)) {
        LinearProgressIndicator(
            progress = { if (ui.durationMs > 0) (pos.toFloat() / ui.durationMs).coerceIn(0f, 1f) else 0f },
            modifier = Modifier.fillMaxWidth().height(2.dp),
            color = Zoro.Green,
            trackColor = Zoro.Line,
        )
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Artwork(ui.artPath, Modifier.size(44.dp), maxPx = 120)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(ui.title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Zoro.Text, style = MaterialTheme.typography.titleMedium)
                Text(ui.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Zoro.Muted, style = MaterialTheme.typography.bodyMedium)
            }
            IconButton(onClick = { pm.togglePlay() }) {
                Icon(if (ui.playWhenReady) ZIcons.Pause else ZIcons.Play, "Play/Pause", tint = Zoro.Green)
            }
            IconButton(onClick = { pm.next() }) { Icon(ZIcons.Next, "Next", tint = Zoro.Text) }
        }
    }
}

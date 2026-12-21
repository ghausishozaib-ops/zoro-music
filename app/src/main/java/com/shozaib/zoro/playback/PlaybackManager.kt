@file:OptIn(UnstableApi::class)

package com.shozaib.zoro.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.shozaib.zoro.data.SongEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class QueueEntry(val index: Int, val mediaId: String, val title: String, val artist: String, val artPath: String?)

data class PlayerUi(
    val hasMedia: Boolean = false,
    val mediaId: Long? = null,
    val title: String = "",
    val artist: String = "",
    val artPath: String? = null,
    val isPlaying: Boolean = false,
    val playWhenReady: Boolean = false,
    val durationMs: Long = 0,
    val shuffle: Boolean = false,
    val repeat: Int = Player.REPEAT_MODE_OFF,
    val upcoming: List<QueueEntry> = emptyList(),
)

/** App-side handle on the playback service (a MediaController) exposed as a StateFlow. */
class PlaybackManager(private val context: Context) {
    private var future: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private val _state = MutableStateFlow(PlayerUi())
    val state: StateFlow<PlayerUi> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = refresh()
    }

    fun connect() {
        if (future != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val f = MediaController.Builder(context, token).buildAsync()
        future = f
        f.addListener({
            try {
                val c = f.get()
                controller = c
                c.addListener(listener)
                refresh()
            } catch (e: Exception) {
                future = null
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun disconnect() {
        future?.let { MediaController.releaseFuture(it) }
        future = null
        controller = null
    }

    private fun refresh() {
        val c = controller ?: return
        val item = c.currentMediaItem
        val idx = c.currentMediaItemIndex
        val upcoming = ArrayList<QueueEntry>()
        if (idx != C.INDEX_UNSET) {
            val end = minOf(c.mediaItemCount, idx + 1 + 60)
            for (i in idx + 1 until end) {
                val m = c.getMediaItemAt(i)
                upcoming += QueueEntry(
                    i, m.mediaId,
                    m.mediaMetadata.title?.toString() ?: "",
                    m.mediaMetadata.artist?.toString() ?: "",
                    m.mediaMetadata.artworkUri?.path,
                )
            }
        }
        _state.value = PlayerUi(
            hasMedia = item != null,
            mediaId = item?.mediaId?.toLongOrNull(),
            title = item?.mediaMetadata?.title?.toString() ?: "",
            artist = item?.mediaMetadata?.artist?.toString() ?: "",
            artPath = item?.mediaMetadata?.artworkUri?.path,
            isPlaying = c.isPlaying,
            playWhenReady = c.playWhenReady,
            durationMs = c.duration.takeIf { it != C.TIME_UNSET } ?: 0L,
            shuffle = c.shuffleModeEnabled,
            repeat = c.repeatMode,
            upcoming = upcoming,
        )
    }

    fun positionMs(): Long = controller?.currentPosition ?: 0L

    /**
     * Start a queue. [shuffle] = true -> a random song from [songs] first (or [startSongId] if given),
     * the rest in Fisher-Yates order. Missing files are left out.
     */
    fun play(songs: List<SongEntity>, startSongId: Long?, shuffle: Boolean) {
        val c = controller ?: return
        val playable = songs.filter { !it.missing }
        if (playable.isEmpty()) return
        val items = playable.mapIndexed { i, s -> s.toMediaItem(i) }
        c.shuffleModeEnabled = shuffle
        if (shuffle) {
            val ordered = ShuffleBag.shuffled(items, { it.mediaId }, startWith = startSongId?.toString())
            c.setMediaItems(ordered, 0, 0L)
        } else {
            val idx = startSongId?.let { id -> items.indexOfFirst { it.mediaId == id.toString() } }
                ?.takeIf { it >= 0 } ?: 0
            c.setMediaItems(items, idx, 0L)
        }
        c.prepare()
        c.play()
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else {
            if (c.playbackState == Player.STATE_IDLE) c.prepare()
            c.play()
        }
    }

    fun next() { controller?.seekToNextMediaItem() }
    fun previous() { controller?.seekToPrevious() }
    fun seekTo(ms: Long) { controller?.seekTo(ms) }
    fun jumpTo(index: Int) { controller?.seekToDefaultPosition(index) }
    fun toggleShuffle() { controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } }

    /** OFF -> ALL -> ONE -> OFF */
    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }
}

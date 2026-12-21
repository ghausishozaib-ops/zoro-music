@file:OptIn(UnstableApi::class)

package com.shozaib.zoro.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.shozaib.zoro.MainActivity
import com.shozaib.zoro.R
import com.shozaib.zoro.ZoroApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Foreground media-playback service. Owns the ExoPlayer + MediaSession, which gives us:
 * notification controls, lock-screen controls, Bluetooth/headset buttons, audio focus.
 *
 * Queue model: the ExoPlayer playlist IS the play order. In shuffle mode this service keeps it
 * as consecutive Fisher-Yates "bags" (each bag = every song once), appending a fresh bag when the
 * last song of the current one starts. Previous/Next therefore walk the real shuffle history.
 */
class PlaybackService : MediaSessionService() {

    private var session: MediaSession? = null
    private lateinit var player: ExoPlayer
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val repo get() = (application as ZoroApplication).repository

    override fun onCreate() {
        super.onCreate()
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true) // pause when headphones are unplugged
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        player.setShuffleOrder(IdentityShuffleOrder(0))
        player.addListener(QueueKeeper())

        setMediaNotificationProvider(
            DefaultMediaNotificationProvider(this).also { it.setSmallIcon(R.drawable.ic_notification) },
        )

        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, player)
            .setSessionActivity(open)
            .setCallback(SessionCallback())
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = session?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }

    private class SessionCallback : MediaSession.Callback {
        // Controllers send items with the URI inside requestMetadata; restore it for ExoPlayer.
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> {
            val resolved = mediaItems.map { item ->
                item.buildUpon()
                    .setUri(item.requestMetadata.mediaUri ?: item.localConfiguration?.uri)
                    .build()
            }.toMutableList()
            return Futures.immediateFuture(resolved)
        }
    }

    private inner class QueueKeeper : Player.Listener {
        private val handler = Handler(player.applicationLooper)
        private var errorStreak = 0

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            mediaItem?.mediaId?.toLongOrNull()?.let { id -> scope.launch { repo.markPlayed(id) } }
            handler.post { ensureShuffleTail() }
        }

        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
            handler.post { ensureShuffleTail() }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) errorStreak = 0
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            if (shuffleModeEnabled) applyShuffle() else restoreOrder()
        }

        override fun onPlayerError(error: PlaybackException) {
            // Deleted / moved / no-longer-readable file: flag it and move on instead of dying.
            val id = player.currentMediaItem?.mediaId?.toLongOrNull()
            if (id != null && (error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_NO_PERMISSION)
            ) {
                scope.launch { repo.setMissing(id, true) }
            }
            errorStreak++
            if (errorStreak > maxOf(1, player.mediaItemCount) || !player.hasNextMediaItem()) {
                player.stop()
                return
            }
            player.seekToNextMediaItem()
            player.prepare()
            player.play()
        }

        /** Unique songs currently in the queue (a queue can hold several shuffle bags). */
        private fun pool(): List<MediaItem> {
            val seen = HashSet<String>()
            val out = ArrayList<MediaItem>()
            for (i in 0 until player.mediaItemCount) {
                val item = player.getMediaItemAt(i)
                if (seen.add(item.mediaId)) out += item
            }
            return out
        }

        /** Shuffle on: keep the current song playing, put every other song in a fresh random order. */
        private fun applyShuffle() {
            val count = player.mediaItemCount
            val cur = player.currentMediaItemIndex
            val current = player.currentMediaItem
            if (count == 0 || cur == C.INDEX_UNSET || current == null) return
            val others = pool().filter { it.mediaId != current.mediaId }
            val bag = ShuffleBag.shuffled(others, { it.mediaId })
            if (cur + 1 < count) player.removeMediaItems(cur + 1, count)
            if (cur > 0) player.removeMediaItems(0, cur)
            player.addMediaItems(bag)
        }

        /** Shuffle off: back to the playlist's own order, continuing after the current song. */
        private fun restoreOrder() {
            val count = player.mediaItemCount
            val cur = player.currentMediaItemIndex
            val current = player.currentMediaItem
            if (count == 0 || cur == C.INDEX_UNSET || current == null) return
            val ordered = pool().sortedBy { it.mediaMetadata.extras?.getInt(EXTRA_BASE_POS, 0) ?: 0 }
            val idx = ordered.indexOfFirst { it.mediaId == current.mediaId }
            if (idx < 0) return
            val before = ordered.subList(0, idx).toList()
            val after = ordered.subList(idx + 1, ordered.size).toList()
            if (cur + 1 < count) player.removeMediaItems(cur + 1, count)
            if (cur > 0) player.removeMediaItems(0, cur)
            if (before.isNotEmpty()) player.addMediaItems(0, before)
            if (after.isNotEmpty()) player.addMediaItems(after)
        }

        /** When the last song of the queue starts in shuffle mode, append a fresh bag. */
        private fun ensureShuffleTail() {
            if (!player.shuffleModeEnabled) return
            val count = player.mediaItemCount
            val cur = player.currentMediaItemIndex
            if (count == 0 || cur == C.INDEX_UNSET || cur < count - 1) return
            val songs = pool()
            if (songs.isEmpty()) return
            val bag = ShuffleBag.shuffled(songs, { it.mediaId }, avoidFirst = player.currentMediaItem?.mediaId)
            player.addMediaItems(bag)
            val trim = player.currentMediaItemIndex - songs.size // keep one bag of history for "previous"
            if (trim > 0) player.removeMediaItems(0, trim)
        }
    }
}

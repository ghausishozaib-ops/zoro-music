package com.shozaib.zoro.playback

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.shozaib.zoro.data.SongEntity
import java.io.File

const val EXTRA_BASE_POS = "zoro_pos"

/** [pos] = position in the playlist's own order, used to restore it when shuffle is turned off. */
fun SongEntity.toMediaItem(pos: Int): MediaItem =
    MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(Uri.parse(uri)).build())
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(artPath?.let { Uri.fromFile(File(it)) })
                .setIsPlayable(true)
                .setExtras(Bundle().apply { putInt(EXTRA_BASE_POS, pos) })
                .build(),
        )
        .build()

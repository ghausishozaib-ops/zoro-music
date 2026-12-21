package com.shozaib.zoro.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

object MetadataReader {
    class Meta(
        val title: String,
        val artist: String,
        val album: String,
        val durationMs: Long,
        val art: ByteArray?,
    )

    fun read(context: Context, uri: Uri): Meta {
        val fallbackTitle = displayName(context, uri)
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            fun field(key: Int) = retriever.extractMetadata(key)?.trim()?.takeIf { it.isNotEmpty() }
            Meta(
                title = field(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: fallbackTitle,
                artist = field(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: "Unknown artist",
                album = field(MediaMetadataRetriever.METADATA_KEY_ALBUM) ?: "",
                durationMs = field(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L,
                art = retriever.embeddedPicture,
            )
        } catch (e: Exception) {
            Meta(fallbackTitle, "Unknown artist", "", 0L, null)
        } finally {
            try { retriever.release() } catch (_: Exception) {}
        }
    }

    private fun displayName(context: Context, uri: Uri): String {
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val name = c.getString(0)
                    if (!name.isNullOrBlank()) return name.substringBeforeLast('.')
                }
            }
        } catch (_: Exception) {}
        return uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Unknown track"
    }
}

object ImageUtil {
    /** Decodes [bytes] downsampled so the longest side is roughly [maxPx], writes a JPEG to [out]. */
    fun saveScaled(bytes: ByteArray, out: File, maxPx: Int): Boolean {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) sample *= 2
        val bmp = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample },
        ) ?: return false
        out.parentFile?.mkdirs()
        out.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        bmp.recycle()
        return true
    }
}

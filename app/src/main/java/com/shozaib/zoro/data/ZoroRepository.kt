package com.shozaib.zoro.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class ZoroRepository(private val context: Context, private val dao: ZoroDao) {

    private val artDir get() = File(context.filesDir, "art").apply { mkdirs() }
    private val coverDir get() = File(context.filesDir, "covers").apply { mkdirs() }

    val songs: Flow<List<SongEntity>> = dao.allSongs()
    val recentlyPlayed: Flow<List<SongEntity>> = dao.recentlyPlayed()
    val recentlyAdded: Flow<List<SongEntity>> = dao.recentlyAdded()
    val favourites: Flow<List<SongEntity>> = dao.favourites()
    val playlists: Flow<List<PlaylistWithCount>> = dao.playlists()

    fun song(id: Long) = dao.songFlow(id)
    fun playlist(id: Long) = dao.playlistFlow(id)
    fun playlistSongs(id: Long) = dao.playlistSongs(id)

    /** Imports picked audio files into the library (idempotent per URI). Returns song ids. */
    suspend fun importSongs(uris: List<Uri>): List<Long> = withContext(Dispatchers.IO) {
        val ids = ArrayList<Long>()
        for (uri in uris) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) { /* provider may not offer persistable grants */ }

            val existing = dao.songByUri(uri.toString())
            if (existing != null) {
                if (existing.missing) dao.setMissing(existing.id, false)
                ids += existing.id
                continue
            }
            val meta = MetadataReader.read(context, uri)
            var artPath: String? = null
            meta.art?.let { bytes ->
                val f = File(artDir, "${UUID.randomUUID()}.jpg")
                if (ImageUtil.saveScaled(bytes, f, 600)) artPath = f.absolutePath
            }
            val id = dao.insertSong(
                SongEntity(
                    uri = uri.toString(),
                    title = meta.title,
                    artist = meta.artist,
                    album = meta.album,
                    durationMs = meta.durationMs,
                    artPath = artPath,
                    addedAt = System.currentTimeMillis(),
                ),
            )
            if (id > 0) ids += id else artPath?.let { File(it).delete() }
        }
        ids
    }

    suspend fun createPlaylist(name: String, cover: Uri?): Long = withContext(Dispatchers.IO) {
        val id = dao.insertPlaylist(PlaylistEntity(name = name, createdAt = System.currentTimeMillis()))
        if (cover != null) setPlaylistCover(id, cover)
        id
    }

    suspend fun renamePlaylist(id: Long, name: String) = dao.renamePlaylist(id, name)

    suspend fun deletePlaylist(id: Long) = withContext(Dispatchers.IO) {
        val old = dao.playlistOnce(id)?.coverPath
        dao.deletePlaylist(id)
        old?.let { File(it).delete() }
    }

    suspend fun setPlaylistCover(id: Long, uri: Uri) = withContext(Dispatchers.IO) {
        val bytes = try {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (_: Exception) { null } ?: return@withContext
        val file = File(coverDir, "${UUID.randomUUID()}.jpg")
        if (!ImageUtil.saveScaled(bytes, file, 1024)) return@withContext
        val old = dao.playlistOnce(id)?.coverPath
        dao.setCover(id, file.absolutePath)
        old?.let { File(it).delete() }
    }

    suspend fun addToPlaylist(playlistId: Long, songIds: List<Long>) = withContext(Dispatchers.IO) {
        if (songIds.isEmpty()) return@withContext
        var pos = dao.maxPosition(playlistId)
        dao.addToPlaylist(songIds.distinct().map { PlaylistSongEntity(playlistId, it, ++pos) })
    }

    suspend fun removeFromPlaylist(playlistId: Long, songId: Long) = dao.removeFromPlaylist(playlistId, songId)

    suspend fun setFavourite(id: Long, fav: Boolean) = dao.setFavourite(id, fav)

    suspend fun markPlayed(id: Long) = dao.markPlayed(id, System.currentTimeMillis())

    suspend fun setMissing(id: Long, missing: Boolean) = dao.setMissing(id, missing)

    suspend fun deleteFromLibrary(song: SongEntity) = withContext(Dispatchers.IO) {
        dao.deleteSong(song.id) // membership rows cascade
        song.artPath?.let { File(it).delete() }
        try {
            context.contentResolver.releasePersistableUriPermission(
                Uri.parse(song.uri), Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        } catch (_: Exception) {}
    }

    /** Flags songs whose file was deleted/moved so playback and UI can skip them gracefully. */
    suspend fun refreshMissing() = withContext(Dispatchers.IO) {
        for (s in dao.allSongsOnce()) {
            val ok = try {
                context.contentResolver.openAssetFileDescriptor(Uri.parse(s.uri), "r")?.use { true } ?: false
            } catch (_: Exception) { false }
            if (ok == s.missing) dao.setMissing(s.id, !ok)
        }
    }
}

package com.shozaib.zoro.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ZoroDao {
    // ---- songs ----
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSong(song: SongEntity): Long

    @Query("SELECT * FROM songs WHERE uri = :uri LIMIT 1")
    suspend fun songByUri(uri: String): SongEntity?

    @Query("SELECT * FROM songs WHERE id = :id")
    fun songFlow(id: Long): Flow<SongEntity?>

    @Query("SELECT * FROM songs ORDER BY title COLLATE NOCASE")
    fun allSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs")
    suspend fun allSongsOnce(): List<SongEntity>

    @Query("SELECT * FROM songs WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 20")
    fun recentlyPlayed(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs ORDER BY addedAt DESC LIMIT 20")
    fun recentlyAdded(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE isFavourite = 1 ORDER BY title COLLATE NOCASE")
    fun favourites(): Flow<List<SongEntity>>

    @Query("UPDATE songs SET isFavourite = :fav WHERE id = :id")
    suspend fun setFavourite(id: Long, fav: Boolean)

    @Query("UPDATE songs SET lastPlayedAt = :time WHERE id = :id")
    suspend fun markPlayed(id: Long, time: Long)

    @Query("UPDATE songs SET missing = :missing WHERE id = :id")
    suspend fun setMissing(id: Long, missing: Boolean)

    @Query("DELETE FROM songs WHERE id = :id")
    suspend fun deleteSong(id: Long)

    // ---- playlists ----
    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query(
        "SELECT p.*, (SELECT COUNT(*) FROM playlist_songs ps WHERE ps.playlistId = p.id) AS songCount " +
            "FROM playlists p ORDER BY p.createdAt DESC"
    )
    fun playlists(): Flow<List<PlaylistWithCount>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    fun playlistFlow(id: Long): Flow<PlaylistEntity?>

    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun playlistOnce(id: Long): PlaylistEntity?

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun renamePlaylist(id: Long, name: String)

    @Query("UPDATE playlists SET coverPath = :path WHERE id = :id")
    suspend fun setCover(id: Long, path: String?)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    // ---- membership ----
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addToPlaylist(rows: List<PlaylistSongEntity>)

    @Query("SELECT COALESCE(MAX(position), 0) FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun maxPosition(playlistId: Long): Long

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeFromPlaylist(playlistId: Long, songId: Long)

    @Query(
        "SELECT s.* FROM songs s INNER JOIN playlist_songs ps ON s.id = ps.songId " +
            "WHERE ps.playlistId = :playlistId ORDER BY ps.position"
    )
    fun playlistSongs(playlistId: Long): Flow<List<SongEntity>>
}

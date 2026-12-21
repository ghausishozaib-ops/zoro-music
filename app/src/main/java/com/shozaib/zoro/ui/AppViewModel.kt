package com.shozaib.zoro.ui

import android.app.Application
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shozaib.zoro.ZoroApplication
import com.shozaib.zoro.data.SongEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(private val app: Application) : AndroidViewModel(app) {
    private val z = app as ZoroApplication
    val repo = z.repository
    val playback = z.playback

    private fun <T> kotlinx.coroutines.flow.Flow<T>.hot(initial: T) =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initial)

    val songs = repo.songs.hot(emptyList())
    val favourites = repo.favourites.hot(emptyList())
    val playlists = repo.playlists.hot(emptyList())
    val recentPlayed = repo.recentlyPlayed.hot(emptyList())
    val recentAdded = repo.recentlyAdded.hot(emptyList())

    fun playlist(id: Long) = repo.playlist(id)
    fun playlistSongs(id: Long) = repo.playlistSongs(id)
    fun song(id: Long) = repo.song(id)

    init {
        viewModelScope.launch { repo.refreshMissing() }
    }

    private fun toast(msg: String) = Toast.makeText(app, msg, Toast.LENGTH_SHORT).show()

    fun importToLibrary(uris: List<Uri>) = viewModelScope.launch {
        val ids = repo.importSongs(uris)
        toast("Added ${ids.size} song(s)")
    }

    fun importToPlaylist(playlistId: Long, uris: List<Uri>) = viewModelScope.launch {
        val ids = repo.importSongs(uris)
        repo.addToPlaylist(playlistId, ids)
        toast("Added ${ids.size} song(s) to playlist")
    }

    fun createPlaylist(name: String, cover: Uri?, thenAdd: SongEntity? = null) = viewModelScope.launch {
        val id = repo.createPlaylist(name, cover)
        if (thenAdd != null) repo.addToPlaylist(id, listOf(thenAdd.id))
    }

    fun renamePlaylist(id: Long, name: String) = viewModelScope.launch { repo.renamePlaylist(id, name) }
    fun deletePlaylist(id: Long) = viewModelScope.launch { repo.deletePlaylist(id) }
    fun setCover(id: Long, uri: Uri) = viewModelScope.launch { repo.setPlaylistCover(id, uri) }
    fun addSongToPlaylist(playlistId: Long, song: SongEntity) = viewModelScope.launch {
        repo.addToPlaylist(playlistId, listOf(song.id))
        toast("Added to playlist")
    }
    fun removeFromPlaylist(playlistId: Long, song: SongEntity) =
        viewModelScope.launch { repo.removeFromPlaylist(playlistId, song.id) }
    fun toggleFavourite(song: SongEntity) = viewModelScope.launch { repo.setFavourite(song.id, !song.isFavourite) }
    fun deleteFromLibrary(song: SongEntity) = viewModelScope.launch { repo.deleteFromLibrary(song) }

    fun shuffleAll() {
        val all = songs.value
        if (all.none { !it.missing }) toast("Add some music first") else playback.play(all, null, true)
    }
}

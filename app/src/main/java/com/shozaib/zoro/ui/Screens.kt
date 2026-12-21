package com.shozaib.zoro.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shozaib.zoro.R
import com.shozaib.zoro.data.SongEntity
import com.shozaib.zoro.playback.PlayerUi

@Composable
private fun PrimaryButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Zoro.Green, contentColor = Zoro.Black),
    ) { Text(label.uppercase(), style = MaterialTheme.typography.labelLarge) }
}

@Composable
private fun GhostButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Zoro.Violet.copy(alpha = 0.7f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Zoro.Text),
    ) { Text(label.uppercase(), style = MaterialTheme.typography.labelLarge) }
}

@Composable
private fun SmallTopBar(title: String, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(ZIcons.Back, "Back", tint = Zoro.Text) }
        Text(title, style = MaterialTheme.typography.titleLarge, color = Zoro.Text, modifier = Modifier.weight(1f))
        trailing()
    }
}

// ------------------------------------------------------------------ HOME

@Composable
fun HomeScreen(
    vm: AppViewModel,
    ui: PlayerUi,
    pad: PaddingValues,
    openPlaylist: (Long) -> Unit,
    openLibrary: () -> Unit,
    openYtWeb: () -> Unit,
) {
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val played by vm.recentPlayed.collectAsStateWithLifecycle()
    val added by vm.recentAdded.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(PersistentOpenDocuments()) { uris ->
        if (uris.isNotEmpty()) vm.importToLibrary(uris)
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Zoro.Violet.copy(alpha = 0.14f), Zoro.Black, Zoro.Crimson.copy(alpha = 0.08f)),
                ),
            ),
    ) {
        Image(
            painterResource(R.drawable.zoro_swords), null,
            Modifier.size(300.dp).align(Alignment.TopEnd).offset(x = 80.dp, y = 20.dp),
            alpha = 0.11f,
        )
        LazyColumn(contentPadding = pad, modifier = Modifier.fillMaxSize()) {
            item {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 14.dp)) {
                    Text("ZORO", style = MaterialTheme.typography.displayLarge, color = Zoro.Text)
                    Spacer(Modifier.height(4.dp))
                    Text("THREE SWORDS · ONE SANCTUARY", style = MaterialTheme.typography.labelSmall, color = Zoro.Green)
                }
            }
            item {
                Surface(
                    modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, Zoro.AuraBorder),
                    color = Zoro.Charcoal,
                ) {
                    Column(
                        modifier = Modifier.background(Zoro.AuraSurface).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            if (ui.hasMedia) "NOW PLAYING · ${ui.title}" else "READY FOR PLAYBACK",
                            style = MaterialTheme.typography.labelSmall,
                            color = Zoro.Green,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PrimaryButton("Shuffle all", Modifier.weight(1f)) { vm.shuffleAll() }
                            GhostButton("Add music", Modifier.weight(1f)) { picker.launch(AUDIO_MIME_TYPES) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GhostButton("Library", Modifier.weight(1f)) { openLibrary() }
                            OutlinedButton(
                                onClick = openYtWeb,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Zoro.Crimson.copy(alpha = 0.8f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Zoro.Text),
                            ) { Text("YT WEB", style = MaterialTheme.typography.labelLarge) }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }

            if (played.isNotEmpty()) {
                item { SectionTitle("Recently played") }
                item { SongRowList(played) { vm.playback.play(played, it.id, ui.shuffle) } }
                item { Spacer(Modifier.height(10.dp)) }
            }

            item { SectionTitle("My playlists") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(playlists, key = { it.playlist.id }) { p -> PlaylistCard(p) { openPlaylist(p.playlist.id) } }
                    item { NewPlaylistCard { showCreate = true } }
                }
            }

            if (added.isNotEmpty()) {
                item { Spacer(Modifier.height(14.dp)); SectionTitle("Recently added") }
                item { SongRowList(added) { vm.playback.play(added, it.id, ui.shuffle) } }
            }
            item {
                Spacer(Modifier.height(18.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    PoweredByFooter()
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showCreate) {
        NameDialog(
            title = "New playlist", initial = "", confirmLabel = "Create", withCover = true,
            onDismiss = { showCreate = false },
            onConfirm = { name, cover -> vm.createPlaylist(name, cover); showCreate = false },
        )
    }
}

@Composable
private fun SongRowList(songs: List<SongEntity>, onClick: (SongEntity) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(songs, key = { it.id }) { s -> SongCard(s) { onClick(s) } }
    }
}

// ------------------------------------------------------------------ LIBRARY

@Composable
fun LibraryScreen(vm: AppViewModel, ui: PlayerUi, pad: PaddingValues, onBack: () -> Unit) {
    val all by vm.songs.collectAsStateWithLifecycle()
    val favs by vm.favourites.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    var onlyFav by remember { mutableStateOf(false) }
    var addTarget by remember { mutableStateOf<SongEntity?>(null) }
    var newPlaylistFor by remember { mutableStateOf<SongEntity?>(null) }
    val list = if (onlyFav) favs else all
    val picker = rememberLauncherForActivityResult(PersistentOpenDocuments()) { uris ->
        if (uris.isNotEmpty()) vm.importToLibrary(uris)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Zoro.Violet.copy(alpha = 0.14f), Zoro.Black)))
            .padding(pad),
    ) {
        SmallTopBar("Library", onBack) {
            IconButton(onClick = { picker.launch(AUDIO_MIME_TYPES) }) { Icon(ZIcons.Add, "Add music", tint = Zoro.Green) }
        }
        Row(Modifier.padding(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val chipColors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = Zoro.Violet.copy(alpha = 0.35f),
                selectedLabelColor = Zoro.Text,
                labelColor = Zoro.Muted,
                containerColor = Zoro.Charcoal,
            )
            FilterChip(selected = !onlyFav, onClick = { onlyFav = false }, label = { Text("All (${all.size})") }, colors = chipColors)
            FilterChip(selected = onlyFav, onClick = { onlyFav = true }, label = { Text("Favourites (${favs.size})") }, colors = chipColors)
        }
        if (list.isEmpty()) {
            EmptyState(if (onlyFav) "No favourites yet." else "No music yet. Tap + to import songs from your phone.")
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(list, key = { it.id }) { s ->
                    SongRow(
                        s, ui.mediaId == s.id,
                        onClick = { vm.playback.play(list, s.id, ui.shuffle) },
                        menu = listOf(
                            "Add to playlist" to { addTarget = s },
                            (if (s.isFavourite) "Remove favourite" else "Favourite") to { vm.toggleFavourite(s) },
                            "Remove from library" to { vm.deleteFromLibrary(s) },
                        ),
                    )
                }
            }
        }
    }

    addTarget?.let { song ->
        ChoosePlaylistDialog(
            playlists,
            onPick = { vm.addSongToPlaylist(it, song); addTarget = null },
            onNew = { newPlaylistFor = song; addTarget = null },
            onDismiss = { addTarget = null },
        )
    }
    newPlaylistFor?.let { song ->
        NameDialog(
            "New playlist", "", "Create", true,
            onDismiss = { newPlaylistFor = null },
            onConfirm = { name, cover -> vm.createPlaylist(name, cover, thenAdd = song); newPlaylistFor = null },
        )
    }
}

@Composable
private fun EmptyState(text: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text, color = Zoro.Muted, style = MaterialTheme.typography.bodyLarge)
    }
}

// ------------------------------------------------------------------ PLAYLIST

@Composable
fun PlaylistScreen(id: Long, vm: AppViewModel, ui: PlayerUi, pad: PaddingValues, onBack: () -> Unit) {
    val playlist by remember(id) { vm.playlist(id) }.collectAsStateWithLifecycle(initialValue = null)
    val songs by remember(id) { vm.playlistSongs(id) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    var showRename by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var addTarget by remember { mutableStateOf<SongEntity?>(null) }

    val songPicker = rememberLauncherForActivityResult(PersistentOpenDocuments()) { uris ->
        if (uris.isNotEmpty()) vm.importToPlaylist(id, uris)
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) vm.setCover(id, uri)
    }

    val pl = playlist
    if (pl == null) { Box(Modifier.fillMaxSize()); return }

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Zoro.Crimson.copy(alpha = 0.12f), Zoro.Black)))
            .padding(pad),
    ) {
        SmallTopBar("Playlist", onBack) {
            RowMenu(
                listOf(
                    "Rename" to { showRename = true },
                    "Change cover" to { coverPicker.launch("image/*") },
                    "Delete playlist" to { showDelete = true },
                ),
            )
        }
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Artwork(pl.coverPath, Modifier.size(128.dp), RoundedCornerShape(16.dp), maxPx = 400)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(pl.name, style = MaterialTheme.typography.headlineMedium, color = Zoro.Text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${songs.size} songs", color = Zoro.Muted, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton("Shuffle", Modifier.weight(1f)) { vm.playback.play(songs, null, true) }
                    GhostButton("Play", Modifier.weight(1f)) { vm.playback.play(songs, null, false) }
                }
                GhostButton("Add songs", Modifier.padding(horizontal = 20.dp).fillMaxWidth()) {
                    songPicker.launch(AUDIO_MIME_TYPES)
                }
                Spacer(Modifier.height(8.dp))
            }
            if (songs.isEmpty()) {
                item {
                    Text(
                        "Empty playlist. Tap “Add songs” to import audio from your phone.",
                        color = Zoro.Muted, modifier = Modifier.padding(20.dp),
                    )
                }
            }
            items(songs, key = { it.id }) { s ->
                SongRow(
                    s, ui.mediaId == s.id,
                    onClick = { vm.playback.play(songs, s.id, ui.shuffle) },
                    menu = listOf(
                        "Add to another playlist" to { addTarget = s },
                        (if (s.isFavourite) "Remove favourite" else "Favourite") to { vm.toggleFavourite(s) },
                        "Remove from this playlist" to { vm.removeFromPlaylist(id, s) },
                    ),
                )
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showRename) {
        NameDialog("Rename playlist", pl.name, "Save", false, { showRename = false }) { name, _ ->
            vm.renamePlaylist(id, name); showRename = false
        }
    }
    if (showDelete) {
        ConfirmDialog("Delete playlist?", "“${pl.name}” will be deleted. Your songs stay in the library.", "Delete",
            onDismiss = { showDelete = false }) {
            showDelete = false
            vm.deletePlaylist(id)
            onBack()
        }
    }
    addTarget?.let { song ->
        ChoosePlaylistDialog(
            playlists.filter { it.playlist.id != id },
            onPick = { vm.addSongToPlaylist(it, song); addTarget = null },
            onNew = { addTarget = null },
            onDismiss = { addTarget = null },
        )
    }
}

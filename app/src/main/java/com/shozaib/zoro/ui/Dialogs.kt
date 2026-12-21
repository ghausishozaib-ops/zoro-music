package com.shozaib.zoro.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shozaib.zoro.data.PlaylistWithCount

/** OpenMultipleDocuments + the flags needed to keep read access after a restart. */
class PersistentOpenDocuments : ActivityResultContracts.OpenMultipleDocuments() {
    override fun createIntent(context: Context, input: Array<String>): Intent =
        super.createIntent(context, input).addFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION,
        )
}

val AUDIO_MIME_TYPES = arrayOf("audio/*", "application/ogg")

@Composable
fun NameDialog(
    title: String,
    initial: String,
    confirmLabel: String,
    withCover: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, Uri?) -> Unit,
) {
    var name by remember { mutableStateOf(initial) }
    var cover by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { cover = it ?: cover }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Zoro.Charcoal,
        title = { Text(title, color = Zoro.Text) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text("Name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Zoro.Green,
                        cursorColor = Zoro.Green,
                        focusedLabelColor = Zoro.Green,
                        focusedTextColor = Zoro.Text,
                        unfocusedTextColor = Zoro.Text,
                    ),
                )
                if (withCover) {
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = { picker.launch("image/*") }) {
                        Text(if (cover == null) "Choose cover image (optional)" else "Cover selected", color = Zoro.Green)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onConfirm(name.trim(), cover) }) {
                Text(confirmLabel, color = if (name.isNotBlank()) Zoro.Green else Zoro.Muted)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Zoro.Muted) } },
    )
}

@Composable
fun ChoosePlaylistDialog(
    playlists: List<PlaylistWithCount>,
    onPick: (Long) -> Unit,
    onNew: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Zoro.Charcoal,
        title = { Text("Add to playlist", color = Zoro.Text) },
        text = {
            LazyColumn {
                items(playlists, key = { it.playlist.id }) { p ->
                    TextButton(onClick = { onPick(p.playlist.id) }) {
                        Text("${p.playlist.name}  ·  ${p.songCount}", color = Zoro.Text)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onNew) { Text("New playlist", color = Zoro.Green) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Zoro.Muted) } },
    )
}

@Composable
fun ConfirmDialog(title: String, message: String, confirmLabel: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Zoro.Charcoal,
        title = { Text(title, color = Zoro.Text) },
        text = { Text(message, color = Zoro.Muted) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel, color = Zoro.Green) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Zoro.Muted) } },
    )
}

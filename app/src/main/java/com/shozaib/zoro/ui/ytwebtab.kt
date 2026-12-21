package com.shozaib.zoro.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val BRAVE_PACKAGE = "com.brave.browser"
private const val YT_MUSIC_URL = "https://music.youtube.com"

@Composable
fun YtWebScreen(pad: PaddingValues, onBack: () -> Unit) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Zoro.Black)
            .padding(pad)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(ZIcons.Back, "Back", tint = Zoro.Text) }
            Text("YT Music · Brave", style = MaterialTheme.typography.titleLarge, color = Zoro.Text)
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(
                1.dp,
                Brush.horizontalGradient(listOf(Zoro.Green, Zoro.Violet, Zoro.Crimson)),
            ),
            color = Zoro.Charcoal,
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "BRAVE BRIDGE",
                    color = Zoro.Green,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.6.sp,
                )
                Text(
                    text = "Account login stays in Brave",
                    color = Zoro.Text,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Opening YouTube Music in Brave keeps your Google login, session cookies, and background audio stable—without adding internet permission to ZORO.",
                    color = Zoro.Muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        Button(
            onClick = { openYtMusicInBrave(context) },
            colors = ButtonDefaults.buttonColors(containerColor = Zoro.Green, contentColor = Zoro.Black),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text("OPEN IN BRAVE", style = MaterialTheme.typography.labelLarge)
        }

        OutlinedButton(
            onClick = onBack,
            border = BorderStroke(1.dp, Zoro.Emerald),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Text("BACK TO OFFLINE LIBRARY", color = Zoro.Green, style = MaterialTheme.typography.labelLarge)
        }

        Spacer(Modifier.weight(1f))
        PoweredByFooter(modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
fun PoweredByFooter(modifier: Modifier = Modifier) {
    Text(
        text = "Powered by Shozaib Ghausi",
        color = Zoro.Muted,
        fontSize = 11.sp,
        letterSpacing = 0.8.sp,
        modifier = modifier.padding(vertical = 12.dp),
    )
}

private fun openYtMusicInBrave(context: Context) {
    val uri = Uri.parse(YT_MUSIC_URL)
    val braveIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        setPackage(BRAVE_PACKAGE)
    }
    val targetIntent = if (braveIntent.resolveActivity(context.packageManager) != null) {
        braveIntent
    } else {
        Intent(Intent.ACTION_VIEW, uri)
    }
    context.startActivity(targetIntent)
}

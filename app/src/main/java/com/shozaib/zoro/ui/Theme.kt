package com.shozaib.zoro.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Zoro {
    val Black = Color(0xFF05070D)          // Deep obsidian-blue base
    val Charcoal = Color(0xFF0B1020)       // Elevated midnight navy
    val SurfaceElevated = Color(0xFF10182C)
    val AuraSurface = Color(0xFF141E36)

    val Emerald = Color(0xFF16325B)        // Royal sapphire glow
    val Green = Color(0xFF4EA8FF)          // Electric ice-blue primary accent
    val Violet = Color(0xFF7A5CFF)         // Compatibility alias for existing UI
    val Crimson = Color(0xFFB81D4B)        // Wine red accent

    val Text = Color(0xFFF3F6FC)           // Crisp silver-white
    val Muted = Color(0xFF8E9BB5)          // Cool slate gray
    val Line = Color(0xFF1E2B47)           // Subtle hairline border
    val AuraBorder = Color(0x664EA8FF)     // Soft blue glass border
    val WineGlow = Color(0x4DB81D4B)       // Subtle wine tint
}

private val ZoroDarkScheme = darkColorScheme(
    primary = Zoro.Green,
    onPrimary = Zoro.Black,
    secondary = Zoro.Crimson,
    onSecondary = Zoro.Text,
    tertiary = Zoro.Violet,
    background = Zoro.Black,
    onBackground = Zoro.Text,
    surface = Zoro.Charcoal,
    onSurface = Zoro.Text,
    surfaceVariant = Zoro.SurfaceElevated,
    onSurfaceVariant = Zoro.Muted,
    outline = Zoro.Line,
)

private val ZoroTypography = Typography(
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp,
    ),
    labelLarge = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
    ),
)

@Composable
fun ZoroTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ZoroDarkScheme,
        typography = ZoroTypography,
        content = content,
    )
}

package com.shozaib.zoro.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Zoro {
    // Deep olive-black base
    val Black = Color(0xFF161C0C)
    val Charcoal = Color(0xFF1F2712)
    val SurfaceElevated = Color(0xFF283318)

    // Olive green theme accents
    val Green = Color(0xFF9CCC65)       // Primary bright olive-lime
    val Emerald = Color(0xFF558B2F)     // Deep olive green
    val Jade = Color(0xFF7CB342)        // Mid olive highlight
    val Crimson = Color(0xFFD35D47)     // Warm muted terracotta/crimson (matches olive)
    val Violet = Color(0xFF8FA35A)      // Subtle sage-olive secondary glow

    // Text & dividers
    val Text = Color(0xFFF0F3E8)
    val Muted = Color(0xFF9EA68C)
    val Line = Color(0xFF33401F)

    val AuraBorder: Brush
        get() = Brush.horizontalGradient(listOf(Green, Emerald, Jade))

    val AuraSurface: Brush
        get() = Brush.linearGradient(
            listOf(
                Emerald.copy(alpha = 0.24f),
                Charcoal,
                SurfaceElevated.copy(alpha = 0.90f),
            ),
        )
}

private val Scheme = darkColorScheme(
    primary = Zoro.Green,
    onPrimary = Zoro.Black,
    secondary = Zoro.Emerald,
    onSecondary = Zoro.Text,
    tertiary = Zoro.Crimson,
    background = Zoro.Black,
    onBackground = Zoro.Text,
    surface = Zoro.Charcoal,
    onSurface = Zoro.Text,
    surfaceVariant = Zoro.SurfaceElevated,
    onSurfaceVariant = Zoro.Muted,
    outline = Zoro.Line,
)

private val Sans = FontFamily.SansSerif
private val Type = Typography(
    displayLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Black, fontSize = 44.sp, letterSpacing = 12.sp),
    headlineMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 26.sp, letterSpacing = 0.5.sp),
    titleLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 20.sp, letterSpacing = 0.3.sp),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontSize = 14.sp),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, letterSpacing = 1.sp),
    labelSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 2.sp),
)

@Composable
fun ZoroTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = Scheme, typography = Type, content = content)

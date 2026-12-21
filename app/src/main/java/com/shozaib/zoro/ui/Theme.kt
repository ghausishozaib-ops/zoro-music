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
    val Black = Color(0xFF070908)
    val Charcoal = Color(0xFF111613)
    val SurfaceElevated = Color(0xFF171D1A)
    val Green = Color(0xFF00E676)
    val Emerald = Color(0xFF008F52)
    val Jade = Color(0xFF3DA37A)
    val Crimson = Color(0xFFE53935)
    val Violet = Color(0xFF7C4DFF)
    val Text = Color(0xFFF3F5F3)
    val Muted = Color(0xFF96A099)
    val Line = Color(0xFF232D27)

    val AuraBorder: Brush
        get() = Brush.horizontalGradient(listOf(Green, Violet, Crimson))

    val AuraSurface: Brush
        get() = Brush.linearGradient(
            listOf(
                Violet.copy(alpha = 0.20f),
                Charcoal,
                Crimson.copy(alpha = 0.14f),
            ),
        )
}

private val Scheme = darkColorScheme(
    primary = Zoro.Green,
    onPrimary = Zoro.Black,
    secondary = Zoro.Violet,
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

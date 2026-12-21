package com.shozaib.zoro.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Zoro {
    val Black = Color(0xFF080A09)
    val Charcoal = Color(0xFF121713)
    val Green = Color(0xFF00C853)
    val Emerald = Color(0xFF008F52)
    val Jade = Color(0xFF3DA37A)
    val Crimson = Color(0xFFC62828)
    val Violet = Color(0xFF7C4DFF)
    val Text = Color(0xFFF1F3F1)
    val Muted = Color(0xFF929A94)
    val Line = Color(0xFF1F2822)
}

private val Scheme = darkColorScheme(
    primary = Zoro.Green,
    onPrimary = Zoro.Black,
    secondary = Zoro.Emerald,
    onSecondary = Zoro.Text,
    tertiary = Zoro.Violet,
    background = Zoro.Black,
    onBackground = Zoro.Text,
    surface = Zoro.Charcoal,
    onSurface = Zoro.Text,
    surfaceVariant = Zoro.Charcoal,
    onSurfaceVariant = Zoro.Muted,
    outline = Zoro.Line,
)

private val Sans = FontFamily.SansSerif
private val Type = Typography(
    displayLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Black, fontSize = 46.sp, letterSpacing = 12.sp),
    headlineMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 26.sp, letterSpacing = 0.5.sp),
    titleLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 20.sp, letterSpacing = 0.3.sp),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontSize = 14.sp),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = 1.sp),
    labelSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 2.sp),
)

@Composable
fun ZoroTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = Scheme, typography = Type, content = content)

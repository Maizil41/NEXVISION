package com.mutiarawrt.cekpakettv.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDark = Color(0xFF0A0F1E)
val SurfaceDark = Color(0xFF131B2E)
val SurfaceElevated = Color(0xFF1C2742)
val AccentBlue = Color(0xFF38BDF8)
val AccentPurple = Color(0xFFA78BFA)
val AccentEmerald = Color(0xFF34D399)
val AccentAmber = Color(0xFFFBBF24)
val AccentRose = Color(0xFFFB7185)
val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)

private val AppDarkScheme = darkColorScheme(
    primary = AccentBlue,
    secondary = AccentEmerald,
    tertiary = AccentPurple,
    background = BgDark,
    surface = SurfaceDark,
    surfaceVariant = SurfaceElevated,
    onPrimary = Color(0xFF02101A),
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary,
    error = AccentRose
)

@Composable
fun CekPaketTvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppDarkScheme,
        content = content
    )
}

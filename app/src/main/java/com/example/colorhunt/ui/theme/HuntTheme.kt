package com.example.colorhunt.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color

@Composable
fun HuntTheme(mode: String = "시스템", content: @Composable () -> Unit) {
    val dark = mode == "다크" || (mode == "시스템" && androidx.compose.foundation.isSystemInDarkTheme())
    MaterialTheme(
        colorScheme = if (dark) darkColorScheme(
            background = Color(0xFF121214), surface = Color(0xFF27272B),
            primary = Color.White, onPrimary = HuntPalette.Ink, onSurfaceVariant = Color.LightGray
        ) else lightColorScheme(
            primary = HuntPalette.Ink, onPrimary = HuntPalette.Paper,
            secondary = HuntPalette.Orange, background = HuntPalette.Paper,
            surface = Color.White, onSurface = HuntPalette.Ink, onBackground = HuntPalette.Ink,
            surfaceVariant = HuntPalette.SkyPale, onSurfaceVariant = HuntPalette.Muted
        ), content = content
    )
}

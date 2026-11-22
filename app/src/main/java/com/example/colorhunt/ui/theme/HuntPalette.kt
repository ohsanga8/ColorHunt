package com.example.colorhunt.ui.theme

import androidx.compose.ui.graphics.Color

object HuntPalette {
    val Ink = Color(0xFF111111)
    val Muted = Color(0xFF67656A)
    val Orange = Color(0xFFF47B2A)
    val Sky = Color(0xFF8CCBF1)
    val SkyPale = Color(0xFFEAF2F8)
    val Paper = Color(0xFFF4F4F7)
    val Line = Color(0xFFDCE3EA)
}

// Match the prototype's RGB channel mixing for the daily color.
internal fun Color.withWhite(amount: Float) = Color(
    red + (1f - red) * amount,
    green + (1f - green) * amount,
    blue + (1f - blue) * amount
)

internal fun swatch(hex: String): Color = Color(android.graphics.Color.parseColor(hex))

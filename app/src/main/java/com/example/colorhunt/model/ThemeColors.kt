package com.example.colorhunt.model



internal fun colorsForTheme(theme: ThemeChallenge, colorsById: Map<String, ColorItem>): List<ColorItem> {
    val palette = mutableListOf<ColorItem>()
    for (colorId in theme.targetColorIds) {
        val color = colorsById[colorId]
        if (color != null) {
            palette.add(color)
        }
    }
    return palette
}

internal fun ThemeChallenge.isComplete(found: Set<String>): Boolean =
    targetColorIds.isNotEmpty() && targetColorIds.all { it in found }

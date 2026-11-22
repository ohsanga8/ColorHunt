package com.example.colorhunt.model



/** Stable IDs in colors/themes must still resolve records from earlier seasons. */
internal class ColorCatalog(
    val collectibleColors: List<ColorItem>,
    val colors: List<ColorItem>,
    val themes: List<ThemeChallenge>,
    activeThemeIds: Set<String> = themes.map { it.themeId }.toSet(),
    val basicColors: List<ColorItem> = collectibleColors,
    val dailyCandidates: List<ColorItem> = collectibleColors
) {
    val activeThemes = themes.filter { it.active && it.themeId in activeThemeIds }
}

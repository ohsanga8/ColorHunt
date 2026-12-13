package com.example.colorhunt.model

internal class ColorCatalog(
    val collectibleColors: List<ColorItem>,
    colors: List<ColorItem>,
    val themes: List<ThemeChallenge>,
    activeThemeIds: Set<String> = themes.map { it.themeId }.toSet(),
    val basicColors: List<ColorItem> = collectibleColors,
    val dailyCandidates: List<ColorItem> = collectibleColors
) {
    val colorsById: Map<String, ColorItem> = colors.associateBy { it.colorId }
    val activeThemes = themes.filter { it.active && it.themeId in activeThemeIds }
}

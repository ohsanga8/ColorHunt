package com.example.colorhunt

import com.example.colorhunt.model.ColorCatalog
import com.example.colorhunt.model.ColorItem
import com.example.colorhunt.model.ThemeChallenge
import com.example.colorhunt.repository.mergeCatalog
import org.junit.Assert.assertEquals
import org.junit.Test

class CatalogMergeTest {
    @Test fun designThemesAndServerThemesWithDistinctIdsAppearTogether() {
        val design = listOf(ThemeChallenge("nature", "Nature Colors"), ThemeChallenge("autumn", "Autumn Colors"),
            ThemeChallenge("city", "City Colors"))
        val seed = ColorCatalog(emptyList(), emptyList(), design)
        val samples = listOf(ThemeChallenge("theme_nature", "자연의 싱그러움"),
            ThemeChallenge("theme_autumn", "가을의 정취"), ThemeChallenge("theme_city", "도시의 모던함"))
        val newTheme = ThemeChallenge("theme_mountains", "산의 색")
        val catalog = mergeCatalog(seed, emptyList(), samples + newTheme)
        assertEquals(design + samples + newTheme, catalog.themes)
        assertEquals(design + samples + newTheme, catalog.activeThemes)
    }

    @Test fun serverEditsAndAdditionsKeepSeedOrderAndLegacyReferences() {
        val tomato = ColorItem("tomato", "Tomato", "#E5533D")
        val legacy = ColorItem("old", "이전 색", "#AAAAAA")
        val city = ThemeChallenge("city", "City Colors")
        val seed = ColorCatalog(listOf(tomato), listOf(tomato, legacy), listOf(city))
        val updated = tomato.copy(name = "토마토")
        val blue = ColorItem("blue", "겨울 하늘", "#123456", category = "Blue")
        val mission = ColorItem("snow", "첫눈", "#FFFFFF", collectionGroup = "theme")
        val winter = ThemeChallenge("winter", "겨울", targetColorIds = listOf(blue.colorId, mission.colorId))

        val result = mergeCatalog(seed, listOf(updated, blue, mission, blue.copy(hex = "broken")),
            listOf(city.copy(active = false), winter))

        assertEquals(listOf(updated, blue, mission), result.collectibleColors)
        assertEquals(listOf(updated, blue), result.basicColors)
        assertEquals(legacy, result.colorsById[legacy.colorId])
        assertEquals(updated, result.colorsById[tomato.colorId])
        assertEquals(listOf(winter), result.activeThemes)
        assertEquals(2, result.themes.size)
    }
}

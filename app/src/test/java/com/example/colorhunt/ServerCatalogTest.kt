package com.example.colorhunt

import com.example.colorhunt.model.ColorCatalog
import com.example.colorhunt.model.ColorItem
import com.example.colorhunt.model.ThemeChallenge
import com.example.colorhunt.repository.serverCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerCatalogTest {
    private val tomato = ColorItem("tomato", "Tomato", "#E5533D")
    private val legacy = ColorItem("old", "이전 색", "#AAAAAA")
    private val city = ThemeChallenge("city", "City Colors", targetColorIds = listOf("tomato"))
    private val seed = ColorCatalog(listOf(tomato), listOf(tomato, legacy), listOf(city))

    @Test fun successfulEmptyResponseDoesNotRestoreBundledItems() {
        val result = serverCatalog(seed, emptyList(), emptyList())

        assertTrue(result.collectibleColors.isEmpty())
        assertTrue(result.basicColors.isEmpty())
        assertTrue(result.dailyCandidates.isEmpty())
        assertTrue(result.themes.isEmpty())
        assertEquals(tomato, result.colorsById["tomato"])
        assertEquals(legacy, result.colorsById["old"])
    }

    @Test fun removedColorsStayOutOfChallengesEvenWhenTheSeedKnowsThem() {
        val blue = ColorItem("blue", "Blue", "#123456")
        val winter = ThemeChallenge("winter", "겨울", targetColorIds = listOf("tomato", "blue", "old"))
        val result = serverCatalog(seed, listOf(blue), listOf(winter))

        assertEquals(listOf(blue), result.basicColors)
        assertEquals(listOf(blue), result.dailyCandidates)
        assertEquals(listOf("winter"), result.activeThemes.map { it.themeId })
        assertEquals(listOf("blue"), result.themes.single().targetColorIds)
    }

    @Test fun serverEditsAndAdditionsKeepSeedOrderAndLegacyReferences() {
        val updated = tomato.copy(name = "토마토")
        val blue = ColorItem("blue", "겨울 하늘", "#123456", category = "Blue")
        val mission = ColorItem("snow", "첫눈", "#FFFFFF", collectionGroup = "theme")
        val winter = ThemeChallenge("winter", "겨울", targetColorIds = listOf(blue.colorId, mission.colorId))

        val result = serverCatalog(seed, listOf(blue, updated, mission, blue.copy(hex = "broken")),
            listOf(winter, city.copy(active = false)))

        assertEquals(listOf(updated, blue, mission), result.collectibleColors)
        assertEquals(listOf(updated, blue), result.basicColors)
        assertEquals(legacy, result.colorsById[legacy.colorId])
        assertEquals(updated, result.colorsById[tomato.colorId])
        assertEquals(listOf(winter), result.activeThemes)
        assertEquals(listOf("city", "winter"), result.themes.map { it.themeId })
    }
}

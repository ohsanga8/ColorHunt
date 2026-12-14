package com.example.colorhunt.repository

import android.util.Log
import com.example.colorhunt.model.ColorCatalog
import com.example.colorhunt.model.ColorItem
import com.example.colorhunt.model.ThemeChallenge
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

internal class FirestoreCatalogRepository(
    private val bundled: CatalogRepository,
    private val server: ColorRepository = ColorRepository()
) : CatalogRepository {
    override suspend fun load(): ColorCatalog {
        val seed = bundled.load()
        val result = try {
            withTimeoutOrNull(5000L) {
                coroutineScope {
                    val colors = async { server.getAllColors(Source.SERVER).getOrThrow() }
                    val themes = async { server.getAllThemes(Source.SERVER).getOrThrow() }
                    val remoteColors = colors.await()
                    val remoteThemes = themes.await()
                    Log.d("ColorHuntCatalog", "조회한 색 ${remoteColors.size}개, 테마 ${remoteThemes.size}개")
                    serverCatalog(seed, remoteColors, remoteThemes)
                }
            }.also {
                if (it == null) Log.w("ColorHuntCatalog", "도감 조회 시간 초과. 기본 목록을 표시합니다.")
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w("ColorHuntCatalog", "서버 도감 조회 실패. 기본 목록을 표시합니다.", error)
            null
        }
        return result ?: seed
    }
}

internal fun serverCatalog(
    seed: ColorCatalog,
    serverColors: List<ColorItem>,
    serverThemes: List<ThemeChallenge>
): ColorCatalog {
    val hex = Regex("#[0-9a-fA-F]{6}")
    val colors = serverColors.filter {
        it.colorId.isNotBlank() && it.name.isNotBlank() && hex.matches(it.hex)
    }.associateBy { it.colorId }
    val themes = serverThemes.filter {
        it.themeId.isNotBlank() && it.title.isNotBlank()
    }.associateBy { it.themeId }

    val collectible = inDisplayOrder(colors, seed.collectibleColors.map { it.colorId })
    val challenges = inDisplayOrder(themes, seed.themes.map { it.themeId }).map { theme ->
        theme.copy(targetColorIds = theme.targetColorIds.filter { it in colors }.distinct())
    }

    return ColorCatalog(
        collectibleColors = collectible,
        colors = seed.colorsById.values + collectible,
        themes = challenges,
        basicColors = collectible.filter { it.collectionGroup == "basic" }
    )
}

private fun <T> inDisplayOrder(server: Map<String, T>, order: List<String>): List<T> {
    val remaining = server.toMutableMap()
    val sorted = mutableListOf<T>()
    for (id in order) {
        val item = remaining.remove(id)
        if (item != null) sorted.add(item)
    }
    return sorted + remaining.values
}

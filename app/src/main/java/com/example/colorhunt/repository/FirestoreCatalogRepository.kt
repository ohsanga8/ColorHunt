package com.example.colorhunt.repository

import android.util.Log
import com.example.colorhunt.model.ColorCatalog
import com.example.colorhunt.model.ColorItem
import com.example.colorhunt.model.ThemeChallenge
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
        // 게스트이거나 네트워크가 느린 경우에도 시안의 도감을 열 수 있다.
        val result = try {
            withTimeoutOrNull(5000L) {
                coroutineScope {
                    val colors = async { server.getAllColors().getOrThrow() }
                    val themes = async { server.getAllThemes().getOrThrow() }
                    val remoteColors = colors.await()
                    val remoteThemes = themes.await()
                    Log.d("ColorHuntCatalog", "조회한 색 ${remoteColors.size}개, 테마 ${remoteThemes.size}개")
                    mergeCatalog(seed, remoteColors, remoteThemes)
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

internal fun mergeCatalog(
    seed: ColorCatalog,
    serverColors: List<ColorItem>,
    serverThemes: List<ThemeChallenge>
): ColorCatalog {
    // 같은 ID는 서버 값으로 갱신하고, 새로운 ID는 시안의 순서 뒤에 추가한다.
    val palette = seed.collectibleColors.associateBy { it.colorId }.toMutableMap()
    val hex = Regex("#[0-9a-fA-F]{6}")
    for (color in serverColors) {
        if (color.colorId.isNotBlank() && color.name.isNotBlank() && hex.matches(color.hex)) {
            palette[color.colorId] = color
        }
    }
    val themes = seed.themes.associateBy { it.themeId }.toMutableMap()
    for (theme in serverThemes) {
        if (theme.themeId.isNotBlank() && theme.title.isNotBlank()) themes[theme.themeId] = theme
    }
    val collectible = palette.values.toList()
    val all = seed.colors.associateBy { it.colorId }.toMutableMap()
    all.putAll(palette)
    return ColorCatalog(collectible, all.values.toList(), themes.values.toList(),
        basicColors = collectible.filter { it.collectionGroup == "basic" }, dailyCandidates = serverColors)
}

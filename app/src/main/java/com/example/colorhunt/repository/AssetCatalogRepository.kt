package com.example.colorhunt.repository

import android.content.Context
import com.example.colorhunt.model.ColorCatalog
import com.example.colorhunt.model.ColorItem
import com.example.colorhunt.model.ThemeChallenge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

internal class AssetCatalogRepository(private val context: Context) : CatalogRepository {
    override suspend fun load(): ColorCatalog = withContext(Dispatchers.IO) {
        val collectible = readColors("colors_seed.json")
        val legacy = readColors("legacy_colors.json")
        ColorCatalog(collectible, collectible + legacy, readThemes(),
            basicColors = collectible.filter { it.collectionGroup == "basic" }, dailyCandidates = emptyList())
    }

    private fun readColors(asset: String): List<ColorItem> {
        val array = JSONArray(context.assets.open(asset).bufferedReader().use { it.readText() })
        return List(array.length()) { i ->
            val color = array.getJSONObject(i)
            ColorItem(color.getString("colorId"), color.getString("name"), color.getString("hex"), color.optString("category"),
                color.optString("collectionGroup", "basic"))
        }
    }

    private fun readThemes(): List<ThemeChallenge> {
        val array = JSONArray(context.assets.open("themes_seed.json").bufferedReader().use { it.readText() })
        return List(array.length()) { i ->
            val theme = array.getJSONObject(i)
            val ids = theme.getJSONArray("targetColorIds")
            ThemeChallenge(theme.getString("themeId"), theme.getString("title"), theme.getString("description"),
                theme.optString("thumbnailUrl"), List(ids.length()) { index -> ids.getString(index) },
                subtitle = theme.optString("subtitle"), active = theme.optBoolean("active", true))
        }
    }
}

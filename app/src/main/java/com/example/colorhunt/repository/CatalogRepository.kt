package com.example.colorhunt.repository

import com.example.colorhunt.model.ColorCatalog

internal fun interface CatalogRepository {
    suspend fun load(): ColorCatalog
}

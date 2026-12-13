package com.example.colorhunt.model

import java.time.LocalDate
import kotlin.math.abs

internal fun selectDailyColor(colors: List<ColorItem>, date: LocalDate): ColorItem? {
    val candidates = colors.filter {
        it.colorId.isNotBlank() && it.name.isNotBlank() && dailyHex.matches(it.hex)
    }.sortedBy { it.colorId }
    if (candidates.isEmpty()) return null
    val index = (abs(date.toString().hashCode().toLong()) % candidates.size).toInt()
    return candidates[index]
}

private val dailyHex = Regex("#[0-9a-fA-F]{6}")

package com.example.colorhunt.model

import java.time.LocalDate
import kotlin.math.abs

/** 같은 날짜와 같은 서버 색 목록이면 기기에 관계없이 같은 목표를 선택한다. */
internal fun selectDailyColor(colors: List<ColorItem>, date: LocalDate): ColorItem? {
    val candidates = colors.filter {
        it.colorId.isNotBlank() && it.name.isNotBlank() && dailyHex.matches(it.hex)
    }.sortedBy { it.colorId }
    if (candidates.isEmpty()) return null
    val index = (abs(date.toString().hashCode().toLong()) % candidates.size).toInt()
    return candidates[index]
}

private val dailyHex = Regex("#[0-9a-fA-F]{6}")

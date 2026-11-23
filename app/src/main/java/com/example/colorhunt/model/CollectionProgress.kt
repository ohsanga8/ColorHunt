package com.example.colorhunt.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal fun FindRecord.day() = Instant.ofEpochMilli(createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
internal fun streak(days: Set<LocalDate>, today: LocalDate): Int {
    var date = if (today in days) today else today.minusDays(1)
    var count = 0
    while (date in days) { count++; date = date.minusDays(1) }
    return count
}

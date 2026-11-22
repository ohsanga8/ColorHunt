package com.example.colorhunt

import com.example.colorhunt.model.*
import com.example.colorhunt.repository.calculateHomeStats
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.*
import org.junit.Test

class MissionRulesTest {
    private val monday = LocalDate.of(2026, 11, 23)

    @Test fun dailyTargetUsesTheBackendIndexOnSortedServerColors() {
        val colors = listOf("a", "b", "c", "d", "e").map { ColorItem(it, it, "#112233") }
        fun expected(date: LocalDate) = colors[kotlin.math.abs(date.toString().hashCode()) % colors.size]
        for (date in listOf(monday, monday.plusDays(1))) {
            assertEquals(expected(date), selectDailyColor(colors.reversed(), date))
        }
        assertNull(selectDailyColor(emptyList(), monday))
    }

    @Test fun weeklyCountResetsMondayAndAverageStillIncludesSunday() {
        fun record(date: LocalDate, score: Int) = FindRecord(
            createdAt = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(), similarityScore = score)
        val records = List(10) { record(monday, 100) } + record(monday.minusDays(1), 80)
        val stats = calculateHomeStats(records, monday, ZoneOffset.UTC)
        assertEquals(listOf(10, 0, 0, 0, 0, 0, 0), stats.weeklyCounts)
        assertEquals(10, stats.weeklyTotal)
        assertEquals(98, stats.averageSimilarity)
        assertEquals(2, stats.streakDays)
        assertEquals(0, calculateHomeStats(emptyList(), monday).averageSimilarity)
    }

    @Test fun completionRequiresAtLeastOneTargetAndEveryTargetCollected() {
        val theme = ThemeChallenge(targetColorIds = listOf("a", "b"))
        assertFalse(ThemeChallenge().isComplete(setOf("a", "b")))
        assertFalse(theme.isComplete(setOf("a")))
        assertTrue(theme.isComplete(setOf("b", "a")))
    }
}

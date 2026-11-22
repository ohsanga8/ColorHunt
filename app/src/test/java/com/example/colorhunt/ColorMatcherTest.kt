package com.example.colorhunt

import com.example.colorhunt.util.ColorMatcher
import org.junit.Assert.*
import org.junit.Test

class ColorMatcherTest {
    @Test fun identicalColorsHaveZeroDifferenceAndFullScore() {
        val result = ColorMatcher.compare("#87CEEB", 0x87CEEB)
        assertEquals(0.0, result.deltaE, 1e-9)
        assertEquals(100, result.score)
        assertEquals("#87CEEB", result.foundHex)
        assertTrue(result.passed)
    }
    @Test fun referenceLabCoordinatesAgreeWithD65() {
        assertArrayEquals(doubleArrayOf(0.0, 0.0, 0.0), ColorMatcher.rgbToLab(0x000000), 0.001)
        assertArrayEquals(doubleArrayOf(100.0, 0.0, 0.0), ColorMatcher.rgbToLab(0xFFFFFF), 0.001)
        assertArrayEquals(doubleArrayOf(53.2408, 80.0925, 67.2032), ColorMatcher.rgbToLab(0xFF0000), 0.001)
    }
    @Test fun veryDifferentColorsFailAndScoreIsClamped() {
        assertEquals(0, ColorMatcher.compare("#000000", 0xFFFFFF).score)
        assertFalse(ColorMatcher.compare("#FF0000", 0x0000FF).passed)
        assertEquals(80, ColorMatcher.scoreForDelta(10.0))
        assertEquals(0, ColorMatcher.scoreForDelta(200.0))
    }
    @Test(expected = IllegalArgumentException::class)
    fun malformedTargetIsRejected() { ColorMatcher.compare("sky blue", 0) }
}

package com.example.colorhunt.util

import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Demo policy: CIE76 with D65/sRGB; the score curve must be calibrated with real photos. */
object ColorMatcher {
    const val PASS_SCORE = 80

    data class Match(val foundHex: String, val deltaE: Double, val score: Int) {
        val passed: Boolean get() = score >= PASS_SCORE
    }

    fun compare(targetHex: String, foundRgb: Int): Match {
        require(Regex("#[0-9a-fA-F]{6}").matches(targetHex)) { "목표 색상 형식이 올바르지 않아요." }
        val target = targetHex.drop(1).toInt(16)
        val first = rgbToLab(target)
        val second = rgbToLab(foundRgb)
        val delta = sqrt(first.indices.sumOf { (first[it] - second[it]).pow(2) })
        return Match("#%06X".format(foundRgb and 0xFFFFFF), delta, scoreForDelta(delta))
    }

    fun scoreForDelta(delta: Double): Int {
        require(delta.isFinite() && delta >= 0)
        return (100.0 - 2.0 * delta).roundToInt().coerceIn(0, 100)
    }

    fun rgbToLab(rgb: Int): DoubleArray {
        fun linear(value: Int): Double {
            val v = value / 255.0
            return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        val r = linear((rgb shr 16) and 255)
        val g = linear((rgb shr 8) and 255)
        val b = linear(rgb and 255)
        fun f(v: Double) = if (v > 216.0 / 24389.0) v.pow(1.0 / 3.0) else (24389.0 / 27.0 * v + 16) / 116
        val x = f((0.4124564*r + 0.3575761*g + 0.1804375*b) / 0.95047)
        val y = f(0.2126729*r + 0.7151522*g + 0.0721750*b)
        val z = f((0.0193339*r + 0.1191920*g + 0.9503041*b) / 1.08883)
        return doubleArrayOf(116*y - 16, 500*(x-y), 200*(y-z))
    }
}

package com.example.colorhunt.util

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object ColorPhoto {
    data class Region(val left: Int, val top: Int, val size: Int)

    fun decode(file: File, maxSide: Int = 1200): Bitmap =
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val scale = min(1.0, maxSide.toDouble() / max(info.size.width, info.size.height))
            decoder.setTargetSize(max(1, (info.size.width * scale).roundToInt()), max(1, (info.size.height * scale).roundToInt()))
            decoder.setTargetColorSpace(android.graphics.ColorSpace.get(android.graphics.ColorSpace.Named.SRGB))
        }

    fun region(width: Int, height: Int, x: Float, y: Float): Region {
        val side = max(1, (min(width, height) * 0.16f).roundToInt())
        return Region(
            (width * x - side / 2f).roundToInt().coerceIn(0, width - side),
            (height * y - side / 2f).roundToInt().coerceIn(0, height - side), side
        )
    }

    /** Channel medians make a small selection less sensitive to isolated highlights. */
    fun extract(bitmap: Bitmap, region: Region): Int {
        val red = IntArray(256); val green = IntArray(256); val blue = IntArray(256)
        var count = 0
        val step = max(1, region.size / 80)
        for (y in region.top until region.top + region.size step step) {
            for (x in region.left until region.left + region.size step step) {
                val pixel = bitmap.getPixel(x, y)
                if ((pixel ushr 24) < 128) continue
                red[(pixel shr 16) and 255]++; green[(pixel shr 8) and 255]++; blue[pixel and 255]++
                count++
            }
        }
        require(count > 0) { "불투명한 사진 영역을 선택해 주세요." }
        fun median(histogram: IntArray): Int {
            var seen = 0
            for (i in histogram.indices) { seen += histogram[i]; if (seen > count / 2) return i }
            return 0
        }
        return (median(red) shl 16) or (median(green) shl 8) or median(blue)
    }
}

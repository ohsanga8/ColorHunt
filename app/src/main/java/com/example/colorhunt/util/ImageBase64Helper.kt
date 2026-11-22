package com.example.colorhunt.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream

object ImageBase64Helper {

    private const val PREFIX = "data:image/jpeg;base64,"

    /**
     * Bitmap을 리사이즈 + JPEG 압축 후 Base64 문자열로 변환 (약 50~120KB 수준)
     */
    fun bitmapToBase64(
        bitmap: Bitmap,
        maxDimension: Int = 600,
        quality: Int = 65
    ): String {
        val resized = resizeBitmap(bitmap, maxDimension)
        val outputStream = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
        val bytes = outputStream.toByteArray()
        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        return "$PREFIX$encoded"
    }

    /**
     * 갤러리/카메라 Uri를 바로 Base64 문자열로 변환
     */
    fun uriToBase64(
        context: Context,
        uri: Uri,
        maxDimension: Int = 600,
        quality: Int = 65
    ): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                val original = BitmapFactory.decodeStream(inputStream) ?: return null
                bitmapToBase64(original, maxDimension, quality)
            }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Firestore에서 꺼낸 Base64 문자열을 화면 표시용 Bitmap으로 복원
     */
    fun base64ToBitmap(base64String: String): Bitmap? {
        if (base64String.isBlank()) return null
        return try {
            val pureBase64 = base64String.removePrefix(PREFIX)
            val decodedBytes = Base64.decode(pureBase64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
        } catch (e: Exception) {
            null
        }
    }

    private fun resizeBitmap(source: Bitmap, maxDimension: Int): Bitmap {
        val width = source.width
        val height = source.height
        if (width <= maxDimension && height <= maxDimension) return source

        val ratio = width.toFloat() / height.toFloat()
        val targetWidth: Int
        val targetHeight: Int
        if (width > height) {
            targetWidth = maxDimension
            targetHeight = (maxDimension / ratio).toInt().coerceAtLeast(1)
        } else {
            targetHeight = maxDimension
            targetWidth = (maxDimension * ratio).toInt().coerceAtLeast(1)
        }
        return Bitmap.createScaledBitmap(source, targetWidth, targetHeight, true)
    }
}
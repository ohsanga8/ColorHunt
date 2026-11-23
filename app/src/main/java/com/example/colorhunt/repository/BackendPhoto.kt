package com.example.colorhunt.repository

import android.util.Base64
import java.io.File
import java.io.IOException
import java.security.MessageDigest

/** Materializes the exact JPEG bytes produced by main's ImageBase64Helper. Call on an IO dispatcher. */
internal object BackendPhoto {
    private const val prefix = "data:image/jpeg;base64,"

    fun read(cacheDir: File, photoUrl: String): File {
        if (!photoUrl.startsWith(prefix)) throw IOException("팀 사진 데이터가 없어요.")
        val digest = MessageDigest.getInstance("SHA-256").digest(photoUrl.toByteArray(Charsets.US_ASCII))
        val name = digest.joinToString("") { "%02x".format(it) }
        val directory = File(cacheDir, "find_jpegs")
        val cached = File(directory, "$name.jpg")
        if (cached.isFile) return cached

        val bytes = Base64.decode(photoUrl.substring(prefix.length), Base64.DEFAULT)
        if (bytes.size < 3 || bytes[0] != 0xff.toByte() || bytes[1] != 0xd8.toByte() || bytes[2] != 0xff.toByte()) {
            throw IOException("JPEG 사진을 읽지 못했어요.")
        }
        directory.mkdirs()
        val temp = File.createTempFile("photo-", ".tmp", directory)
        try {
            temp.writeBytes(bytes)
            if (!temp.renameTo(cached) && !cached.isFile) throw IOException("사진을 임시 저장하지 못했어요.")
            return cached
        } finally {
            temp.delete()
        }
    }
}

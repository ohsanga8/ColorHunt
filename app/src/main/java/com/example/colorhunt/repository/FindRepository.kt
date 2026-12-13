package com.example.colorhunt.repository

import com.example.colorhunt.model.FindRecord
import java.io.File

/** One instance owns one collection (device guest or a single signed-in UID). */
interface FindRepository {
    suspend fun read(): List<FindRecord>

    /** Returns a readable photo file; main stores the compressed JPEG in photoUrl as a Base64 data URI. */
    suspend fun photoFile(record: FindRecord): File

    /** Copies the capture and returns its stored record. The caller owns the temporary photo. */
    suspend fun save(photo: File, colorId: String, foundHex: String, score: Int, memo: String): FindRecord

    suspend fun replacePhoto(original: FindRecord, photo: File, foundHex: String, score: Int): FindRecord

    /** Removes one record and returns the current collection, newest first. */
    suspend fun remove(findId: String): List<FindRecord>
}

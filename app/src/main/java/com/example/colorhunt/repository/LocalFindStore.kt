package com.example.colorhunt.repository

import android.content.Context
import android.util.AtomicFile
import com.example.colorhunt.model.FindRecord
import java.io.File
import java.io.FileNotFoundException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class LocalFindStore(context: Context) : FindRepository {
    private val recordsFile = AtomicFile(File(context.filesDir, "local_finds_v1.json"))
    private val cacheDir = context.cacheDir
    private val photosDir = File(context.filesDir, "find_photos")

    private companion object {
        // AtomicFile protects the file replacement, but readers and writers still need one lock.
        val fileLock = Any()
    }

    override suspend fun read(): List<FindRecord> = withContext(Dispatchers.IO) {
        synchronized(fileLock) { readRecords() }
    }

    internal suspend fun readForOwner(uid: String): List<FindRecord> = read().filter { it.uid == uid }

    override suspend fun photoFile(record: FindRecord): File = withContext(Dispatchers.IO) {
        val file = File(record.localPhotoPath)
        if (file.isFile) file else BackendPhoto.read(cacheDir, record.photoUrl)
    }

    override suspend fun save(photo: File, colorId: String, foundHex: String, score: Int, memo: String): FindRecord =
        withContext(Dispatchers.IO) {
            synchronized(fileLock) {
                val existing = readRecords()
                val id = UUID.randomUUID().toString()
                val destination = File(photosDir, "$id.jpg")
                val record = FindRecord(findId = id, colorId = colorId, foundHex = foundHex,
                    similarityScore = score, memo = memo, createdAt = System.currentTimeMillis(),
                    localPhotoPath = destination.absolutePath)
                try {
                    photo.copyTo(destination)
                    writeRecords(listOf(record) + existing)
                } catch (e: Exception) {
                    destination.delete()
                    throw e
                }
                record
            }
        }

    override suspend fun replacePhoto(original: FindRecord, photo: File, foundHex: String, score: Int): FindRecord =
        withContext(Dispatchers.IO) {
            synchronized(fileLock) {
                val existing = readRecords()
                val current = existing.single { it.findId == original.findId }
                check(current == original)
                val destination = File(photosDir, "${UUID.randomUUID()}.jpg")
                val updated = current.copy(localPhotoPath = destination.absolutePath, photoUrl = "",
                    foundHex = foundHex, similarityScore = score)
                val updatedList = existing.map { if (it.findId == current.findId) updated else it }
                try {
                    photo.copyTo(destination)
                    writeRecords(updatedList)
                } catch (error: Exception) {
                    destination.delete()
                    throw error
                }
                deleteUnusedPhoto(current, updatedList)
                updated
            }
        }

    override suspend fun remove(findId: String): List<FindRecord> = removeForOwner(findId, "")

    internal suspend fun removeForOwner(findId: String, uid: String): List<FindRecord> = withContext(Dispatchers.IO) {
        synchronized(fileLock) {
            val existing = readRecords()
            val removed = existing.firstOrNull { it.findId == findId && it.uid == uid }
                ?: return@synchronized existing.filter { it.uid == uid }
            val remaining = existing - removed
            writeRecords(remaining)
            deleteUnusedPhoto(removed, remaining)
            remaining.filter { it.uid == uid }
        }
    }

    private fun deleteUnusedPhoto(record: FindRecord, remaining: List<FindRecord>) {
        val photo = File(record.localPhotoPath)
        if (photo.parentFile == photosDir && remaining.none { it.localPhotoPath == record.localPhotoPath }) {
            photo.delete()
        }
    }

    private fun readRecords(): List<FindRecord> {
        val stream = try {
            recordsFile.openRead()
        } catch (e: FileNotFoundException) {
            if (recordsFile.baseFile.exists()) throw e
            return emptyList()
        }
        val array = JSONArray(stream.bufferedReader().use { it.readText() })
        return List(array.length()) { i ->
            val row = array.getJSONObject(i)
            FindRecord(
                findId = row.getString("findId"), colorId = row.getString("colorId"),
                foundHex = row.getString("foundHex"), similarityScore = row.getInt("similarityScore"),
                localPhotoPath = row.getString("localPhotoPath"), createdAt = row.getLong("createdAt"),
                memo = row.optString("memo"), uid = row.optString("uid"), photoUrl = row.optString("photoUrl"),
                isPublic = row.optBoolean("isPublic")
            )
        }.sortedByDescending { it.createdAt }
    }

    private fun writeRecords(records: List<FindRecord>) {
        val json = JSONArray()
        for (record in records) {
            json.put(JSONObject().apply {
                put("findId", record.findId)
                put("colorId", record.colorId)
                put("foundHex", record.foundHex)
                put("similarityScore", record.similarityScore)
                put("localPhotoPath", record.localPhotoPath)
                put("createdAt", record.createdAt)
                put("memo", record.memo)
                put("uid", record.uid)
                put("photoUrl", record.photoUrl)
                put("isPublic", record.isPublic)
            })
        }
        val stream = recordsFile.startWrite()
        try {
            stream.write(json.toString().toByteArray(Charsets.UTF_8))
            recordsFile.finishWrite(stream)
        } catch (e: Exception) {
            recordsFile.failWrite(stream)
            throw e
        }
    }
}

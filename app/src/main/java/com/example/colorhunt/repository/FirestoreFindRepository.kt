package com.example.colorhunt.repository

import android.content.Context
import android.graphics.BitmapFactory
import android.util.Log
import com.example.colorhunt.model.FindRecord
import com.example.colorhunt.util.ImageBase64Helper
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import com.example.colorhunt.util.ColorPhoto
import kotlinx.coroutines.CancellationException

class FirestoreFindRepository(
    context: Context,
    private val localStore: LocalFindStore,
    private val colorRepo: ColorRepository = ColorRepository(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : FindRepository {

    private val cacheDir = context.cacheDir

    override suspend fun read(): List<FindRecord> = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            return@withContext localStore.read()
        }
        colorRepo.getMyFinds(uid).getOrElse { e ->
            Log.w("ColorHuntFind", "Firestore 조회 실패, 로컬 데이터로 대체합니다.", e)
            localStore.read()
        }
    }

    override suspend fun photoFile(record: FindRecord): File = withContext(Dispatchers.IO) {
        if (record.localPhotoPath.isBlank() && record.photoUrl.isNotBlank()) {
            BackendPhoto.read(cacheDir, record.photoUrl)
        } else {
            localStore.photoFile(record)
        }
    }

    override suspend fun replacePhoto(original: FindRecord, photo: File, foundHex: String, score: Int): FindRecord =
        withContext(Dispatchers.IO) {
            val uid = auth.currentUser?.uid
            if (uid == null) {
                check(original.uid.isBlank())
                return@withContext localStore.replacePhoto(original, photo, foundHex, score)
            }
            check(original.uid == uid)
            val bitmap = ColorPhoto.decode(photo, 600)
            val payload = try { ImageBase64Helper.bitmapToBase64(bitmap) } finally { bitmap.recycle() }
            val updated = colorRepo.replaceFindPhoto(original, payload, foundHex, score)
            try {
                val mirror = localStore.read().firstOrNull { it.findId == original.findId }
                if (mirror != null) localStore.replacePhoto(mirror, photo, foundHex, score)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ColorHuntFind", "교체된 사진의 기기 사본을 갱신하지 못했어요.", e)
            }
            updated
        }

    override suspend fun save(
        photo: File,
        colorId: String,
        foundHex: String,
        score: Int,
        memo: String
    ): FindRecord = withContext(Dispatchers.IO) {
        // 게스트 상태일 때만 공용 로컬 저장소에 기록해 로그아웃 후 계정 간 데이터가 섞이지 않도록 분리
        val uid = auth.currentUser?.uid
            ?: return@withContext localStore.save(photo, colorId, foundHex, score, memo)

        val bitmap = BitmapFactory.decodeFile(photo.absolutePath)
        val pendingRecord = FindRecord(
            uid = uid,
            colorId = colorId,
            foundHex = foundHex,
            similarityScore = score,
            memo = memo,
            createdAt = System.currentTimeMillis()
        )
        colorRepo.saveFindRecord(
            record = pendingRecord,
            capturedBitmap = bitmap
        ).getOrElse { e ->
            Log.w("ColorHuntFind", "Firestore 저장 실패(로컬에 임시 저장)", e)
            localStore.save(photo, colorId, foundHex, score, memo)
        }
    }

    override suspend fun remove(findId: String): List<FindRecord> = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid ?: return@withContext localStore.remove(findId)
        localStore.remove(findId)
        colorRepo.deleteFindRecord(findId, uid).getOrElse { e ->
            Log.w("ColorHuntFind", "Firestore 삭제 실패", e)
            read()
        }
    }
}
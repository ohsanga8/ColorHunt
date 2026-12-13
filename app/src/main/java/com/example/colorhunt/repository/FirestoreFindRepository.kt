package com.example.colorhunt.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.example.colorhunt.model.FindRecord
import com.example.colorhunt.util.ImageBase64Helper
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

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
        val localFile = File(record.localPhotoPath)
        if (localFile.isFile) return@withContext localFile

        // Base64 이미지 문자열인 경우 캐시 파일로 복원
        if (record.photoUrl.startsWith("data:image")) {
            val cached = File(cacheDir, "find_${record.findId}.jpg")
            if (cached.isFile) return@withContext cached
            val bitmap = ImageBase64Helper.base64ToBitmap(record.photoUrl)
            if (bitmap != null) {
                FileOutputStream(cached).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                }
                return@withContext cached
            }
        }
        localStore.photoFile(record)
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
package com.example.colorhunt.repository

import android.content.Context
import android.graphics.Bitmap
import com.example.colorhunt.model.ColorItem
import com.example.colorhunt.model.FindRecord
import com.example.colorhunt.model.ThemeChallenge
import com.example.colorhunt.model.UserProfile
import com.example.colorhunt.model.selectDailyColor
import com.example.colorhunt.model.streak
import com.example.colorhunt.util.ImageBase64Helper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class HomeStats(
    val weeklyCounts: List<Int>,   // 월(0) ~ 일(6) 요일별 수집 횟수
    val weeklyTotal: Int,          // 이번 주 총 수집 장수
    val streakDays: Int,           // 연속 기록 일수
    val averageSimilarity: Int     // 평균 닮은 정도 (%)
)

class ColorRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val colorsCollection = db.collection("colors")
    private val themesCollection = db.collection("themes")
    private val findsCollection = db.collection("finds")
    private val usersCollection = db.collection("users")

    /**
     * 앱 최초 실행 시 assets의 시드 JSON을 Firestore에 등록 (이미 있으면 건너뜀)
     */
    suspend fun seedInitialDataIfNeeded(context: Context): Result<Unit> = runCatching {
        val existingColors = colorsCollection.limit(1).get().await()
        if (existingColors.isEmpty) {
            val colorsJson = context.assets.open("colors_seed.json")
                .bufferedReader().use { it.readText() }
            val colorArray = JSONArray(colorsJson)
            val batch = db.batch()
            for (i in 0 until colorArray.length()) {
                val obj = colorArray.getJSONObject(i)
                val item = ColorItem(
                    colorId = obj.optString("colorId"),
                    name = obj.optString("name"),
                    hex = obj.optString("hex"),
                    category = obj.optString("category"),
                    collectionGroup = obj.optString("collectionGroup", "basic")
                )
                if (item.colorId.isNotBlank()) {
                    batch.set(colorsCollection.document(item.colorId), item)
                }
            }
            batch.commit().await()
        }

        val existingThemes = themesCollection.limit(1).get().await()
        if (existingThemes.isEmpty) {
            val themesJson = context.assets.open("themes_seed.json")
                .bufferedReader().use { it.readText() }
            val themeArray = JSONArray(themesJson)
            val batch = db.batch()
            for (i in 0 until themeArray.length()) {
                val obj = themeArray.getJSONObject(i)
                val targetJson = obj.optJSONArray("targetColorIds") ?: JSONArray()
                val targets = buildList {
                    for (j in 0 until targetJson.length()) {
                        add(targetJson.getString(j))
                    }
                }
                val theme = ThemeChallenge(
                    themeId = obj.optString("themeId"),
                    title = obj.optString("title"),
                    description = obj.optString("description"),
                    thumbnailUrl = obj.optString("thumbnailUrl"),
                    targetColorIds = targets,
                    subtitle = obj.optString("subtitle"),
                    active = obj.optBoolean("active", true)
                )
                if (theme.themeId.isNotBlank()) {
                    batch.set(themesCollection.document(theme.themeId), theme)
                }
            }
            batch.commit().await()
        }
    }

    suspend fun replaceFindPhoto(
        original: FindRecord,
        photoUrl: String,
        foundHex: String,
        score: Int
    ): FindRecord {
        val ref = findsCollection.document(original.findId)
        return db.runTransaction { transaction ->
            val current = checkNotNull(transaction.get(ref).toObject(FindRecord::class.java))
            check(current.uid == auth.currentUser?.uid && current.uid == original.uid)
            check(current.colorId == original.colorId && current.photoUrl == original.photoUrl)
            transaction.update(
                ref, mapOf(
                    "photoUrl" to photoUrl,
                    "localPhotoPath" to "",
                    "foundHex" to foundHex,
                    "similarityScore" to score
                )
            )
            current.copy(
                photoUrl = photoUrl,
                localPhotoPath = "",
                foundHex = foundHex,
                similarityScore = score
            )
        }.await()
    }

    suspend fun getAllColors(source: Source = Source.DEFAULT): Result<List<ColorItem>> = runCatching {
        colorsCollection.get(source).await().toObjects(ColorItem::class.java)
    }

    suspend fun getAllThemes(source: Source = Source.DEFAULT): Result<List<ThemeChallenge>> = runCatching {
        themesCollection.get(source).await().toObjects(ThemeChallenge::class.java)
    }

    /**
     * 날짜(YYYY-MM-DD) 기준 오늘의 색 결정적 조회 (모든 유저가 같은 날 같은 색을 봄)
     */
    suspend fun getDailyColor(date: LocalDate = LocalDate.now()): Result<ColorItem?> = runCatching {
        selectDailyColor(getAllColors().getOrThrow(), date)
    }

    suspend fun saveFindRecord(
        record: FindRecord,
        capturedBitmap: Bitmap? = null
    ): Result<FindRecord> = runCatching {
        val uid = record.uid.ifBlank {
            auth.currentUser?.uid ?: error("로그인이 필요합니다.")
        }
        val docRef = if (record.findId.isBlank()) {
            findsCollection.document()
        } else {
            findsCollection.document(record.findId)
        }

        val imagePayload = if (capturedBitmap != null) {
            ImageBase64Helper.bitmapToBase64(capturedBitmap)
        } else {
            record.photoUrl
        }

        val finalRecord = record.copy(
            findId = docRef.id,
            uid = uid,
            photoUrl = imagePayload,
            createdAt = if (record.createdAt == 0L) System.currentTimeMillis() else record.createdAt
        )

        val userRef = usersCollection.document(uid)
        db.runTransaction { transaction ->
            val userSnap = transaction.get(userRef)
            val profile = userSnap.toObject(UserProfile::class.java)
                ?: UserProfile(uid = uid)

            transaction.set(docRef, finalRecord)

            if (finalRecord.colorId.isNotBlank() &&
                !profile.collectedColorIds.contains(finalRecord.colorId)
            ) {
                val updatedIds = profile.collectedColorIds + finalRecord.colorId
                transaction.update(
                    userRef,
                    mapOf(
                        "collectedColorIds" to updatedIds,
                        "totalCollected" to updatedIds.size
                    )
                )
            }
        }.await()

        finalRecord
    }

    suspend fun deleteFindRecord(
        findId: String,
        uid: String? = auth.currentUser?.uid
    ): Result<List<FindRecord>> = runCatching {
        val targetUid = uid ?: error("로그인이 필요합니다.")
        findsCollection.document(findId).delete().await()

        val remaining = findsCollection.whereEqualTo("uid", targetUid).get().await()
            .toObjects(FindRecord::class.java)
            .sortedByDescending { it.createdAt }

        val updatedIds = remaining
            .map { it.colorId }
            .filter { it.isNotBlank() }
            .distinct()

        usersCollection.document(targetUid).set(
            mapOf(
                "collectedColorIds" to updatedIds,
                "totalCollected" to updatedIds.size
            ),
            SetOptions.merge()
        ).await()

        remaining
    }

    suspend fun getMyFinds(
        uid: String? = auth.currentUser?.uid,
        colorId: String? = null
    ): Result<List<FindRecord>> = runCatching {
        val targetUid = uid ?: error("로그인이 필요합니다.")
        val docs = findsCollection.whereEqualTo("uid", targetUid).get().await()
            .toObjects(FindRecord::class.java)

        docs.filter { colorId.isNullOrBlank() || it.colorId == colorId }
            .sortedByDescending { it.createdAt }
    }

    suspend fun getHomeStats(
        uid: String? = auth.currentUser?.uid
    ): Result<HomeStats> = runCatching {
        calculateHomeStats(getMyFinds(uid).getOrThrow(), LocalDate.now())
    }
}

internal fun calculateHomeStats(
    records: List<FindRecord>,
    today: LocalDate,
    zone: ZoneId = ZoneId.systemDefault()
): HomeStats {
    val monday = today.with(DayOfWeek.MONDAY)
    val sunday = monday.plusDays(6)
    val counts = IntArray(7)
    val collectedDates = mutableSetOf<LocalDate>()
    for (record in records) {
        val date = Instant.ofEpochMilli(record.createdAt).atZone(zone).toLocalDate()
        collectedDates.add(date)
        if (date in monday..sunday) counts[date.dayOfWeek.value - 1]++
    }
    val average = if (records.isEmpty()) 0 else records.map { it.similarityScore }.average().toInt()
    return HomeStats(counts.toList(), counts.sum(), streak(collectedDates, today), average)
}

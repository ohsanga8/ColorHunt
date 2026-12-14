package com.example.colorhunt.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import com.example.colorhunt.util.GalleryImages
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.colorhunt.model.ColorCatalog
import com.example.colorhunt.model.ColorItem
import com.example.colorhunt.model.FindRecord
import com.example.colorhunt.model.ThemeChallenge
import com.example.colorhunt.repository.CatalogRepository
import com.example.colorhunt.repository.FindRepository
import com.example.colorhunt.util.ColorMatcher
import com.example.colorhunt.util.ColorPhoto
import com.example.colorhunt.model.selectDailyColor
import java.time.LocalDate
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HuntViewModel internal constructor(
    application: Application,
    private val catalogRepository: CatalogRepository,
    internal val finds: FindRepository
) : AndroidViewModel(application) {
    private val preferences = application.getSharedPreferences("hunt_profile", 0)
    var nickname by mutableStateOf(preferences.getString("name", "게스트").orEmpty())
        private set
    var screenMode by mutableStateOf(preferences.getString("mode", "시스템") ?: "시스템")
        private set

    var savingToGallery by mutableStateOf(false)
        private set

    fun downloadPhoto(record: FindRecord, mime: String) = saveToGallery {
        val file = finds.photoFile(record)
        GalleryImages.save(getApplication<Application>().contentResolver, mime) { out ->
            file.inputStream().use { it.copyTo(out) }
        }
    }

    fun downloadCard(image: Bitmap) = saveToGallery {
        GalleryImages.save(getApplication<Application>().contentResolver, "image/png") { out ->
            check(image.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
    }

    private fun saveToGallery(write: suspend () -> Unit) {
        if (savingToGallery) return
        savingToGallery = true
        viewModelScope.launch {
            val message = try {
                withContext(Dispatchers.IO) { write() }
                "갤러리의 ColorHunt 앨범에 저장했어요."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "갤러리에 저장하지 못했어요. 다시 시도해 주세요."
            } finally {
                savingToGallery = false
            }
            Toast.makeText(getApplication<Application>(), message, Toast.LENGTH_SHORT).show()
        }
    }

    fun rename(value: String) {
        nickname = value.take(12)
        preferences.edit().putString("name", nickname).apply()
    }

    fun changeScreenMode(mode: String) {
        screenMode = mode
        preferences.edit().putString("mode", mode).apply()
    }

    private var catalog by mutableStateOf(ColorCatalog(emptyList(), emptyList(), emptyList()))
    val colorsById: Map<String, ColorItem> by derivedStateOf {
        val index = catalog.colorsById
        val goal = dailyColor
        if (goal == null || goal.colorId in index) index else index + (goal.colorId to goal)
    }
    val basicColors: List<ColorItem> get() = catalog.basicColors
    val collectibleColors: List<ColorItem> get() = catalog.collectibleColors
    val themes: List<ThemeChallenge> get() = catalog.themes
    val activeThemes: List<ThemeChallenge> get() = catalog.activeThemes
    var records by mutableStateOf<List<FindRecord>>(emptyList()); private set
    val collectedColorIds by derivedStateOf { records.map { it.colorId }.toSet() }
    var loading by mutableStateOf(true); private set
    var error by mutableStateOf<String?>(null); private set
    var dailyColor by mutableStateOf<ColorItem?>(null); private set
    var tab by mutableStateOf(0)
    var captureOriginTab by mutableIntStateOf(0); private set
    var target by mutableStateOf<ColorItem?>(null); private set
    var bitmap by mutableStateOf<Bitmap?>(null); private set
    var sampleX by mutableStateOf(0.5f); private set
    var sampleY by mutableStateOf(0.5f); private set
    var match by mutableStateOf<ColorMatcher.Match?>(null); private set
    var busy by mutableStateOf(false); private set
    var analyzing by mutableStateOf(false); private set
    var memo by mutableStateOf("")
    var message by mutableStateOf<String?>(null); private set
    private var pendingPhoto: File? = null
    private var analysisJob: Job? = null
    private var analysisGeneration = 0

    var dailyHistory: Map<String, String> by mutableStateOf(emptyMap()); private set
    var replacingRecord: FindRecord? by mutableStateOf(null); private set
    var savedRecord: FindRecord? by mutableStateOf(null); private set

    var today by mutableStateOf(LocalDate.now())
        private set
    private val dailyPrefs = application.getSharedPreferences("hunt_daily", 0)
    private val historyPrefs = application.getSharedPreferences("hunt_daily_history", 0)
    private var catalogJob: Job? = null

    init { load() }

    fun load() = loadCatalog(readRecords = true)

    fun reloadRecords() {
        viewModelScope.launch {
            try {
                records = finds.read()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                report("기록을 새로고침하지 못했어요.")
            }
        }
    }

    fun refreshDaily() {
        if (catalogJob?.isActive != true) loadCatalog(readRecords = false)
    }

    internal fun refreshDate(date: LocalDate = LocalDate.now()) {
        if (today == date) return
        today = date
        dailyColor = null
        // An in-flight load uses the current date when its result arrives.
        refreshDaily()
    }

    private fun loadCatalog(readRecords: Boolean) {
        if (catalogJob?.isActive == true) return
        catalogJob = viewModelScope.launch {
            if (readRecords) loading = true
            error = null
            try {
                val loaded = catalogRepository.load()
                if (readRecords) records = finds.read()
                catalog = loaded
                updateDaily()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (readRecords) error = "데이터를 읽지 못했어요. 다시 시도해 주세요."
                else report("오늘의 색을 확인하지 못했어요.")
            } finally {
                if (readRecords) loading = false
            }
        }
    }

    private fun updateDaily() {
        val date = today.toString()
        val common = selectDailyColor(catalog.dailyCandidates, today)
        if (common != null) {
            dailyPrefs.edit().putString("confirmedDate", date).putString("color", common.colorId)
                .putString("name", common.name).putString("hex", common.hex).apply()
            historyPrefs.edit().putString(date, common.colorId).apply()
        }
        dailyColor = common ?: cachedGoal(date)
        dailyHistory = historyPrefs.all.mapNotNull { (day, id) -> (id as? String)?.let { day to it } }.toMap()
    }

    private fun cachedGoal(date: String): ColorItem? {
        if (dailyPrefs.getString("confirmedDate", null) != date) return null
        val id = dailyPrefs.getString("color", null) ?: return null
        val name = dailyPrefs.getString("name", null) ?: return null
        val hex = dailyPrefs.getString("hex", null) ?: return null
        return ColorItem(id, name, hex)
    }

    fun start(color: ColorItem, original: FindRecord? = null) {
        if (busy) return
        discard()
        if (tab != 2) captureOriginTab = tab
        replacingRecord = original
        target = color
        tab = 2
        message = null
    }

    fun closeCapture() {
        if (busy) return
        discard()
        replacingRecord = null
        target = null
    }
    fun retake() { if (!busy) discard() }
    private fun discard() {
        savedRecord = null
        analysisGeneration++; analysisJob?.cancel(); analyzing = false
        pendingPhoto?.delete(); pendingPhoto = null; bitmap = null; match = null; memo = ""
    }
    fun report(message: String) { this.message = message }
    fun clearMessage() { message = null }

    fun acceptPhoto(file: File) {
        if (busy || target == null) { file.delete(); return }
        busy = true
        viewModelScope.launch {
            try {
                val decoded = withContext(Dispatchers.IO) { ColorPhoto.decode(file) }
                discard(); pendingPhoto = file; bitmap = decoded; sample(0.5f, 0.5f)
            } catch (e: Exception) {
                file.delete(); if (e is CancellationException) throw e
                report("사진을 읽지 못했어요. 다른 사진으로 다시 시도해 주세요.")
            } finally { busy = false }
        }
    }

    fun importPhoto(uri: Uri) {
        if (busy || target == null) return
        busy = true
        viewModelScope.launch {
            val file = File(getApplication<Application>().cacheDir, "hunt-${UUID.randomUUID()}.jpg")
            try {
                val decoded = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri).use { input ->
                        requireNotNull(input) { "사진을 열 수 없어요." }
                        file.outputStream().use { input.copyTo(it) }
                    }
                    ColorPhoto.decode(file)
                }
                discard(); pendingPhoto = file; bitmap = decoded; sample(0.5f, 0.5f)
            } catch (e: Exception) {
                file.delete(); if (e is CancellationException) throw e
                report("사진을 읽지 못했어요. 다시 선택해 주세요.")
            } finally { busy = false }
        }
    }

    fun sample(x: Float, y: Float) {
        if (busy && pendingPhoto == null) return
        val photo = bitmap ?: return
        val selected = target ?: return
        sampleX = x.coerceIn(0f, 1f); sampleY = y.coerceIn(0f, 1f)
        val region = ColorPhoto.region(photo.width, photo.height, sampleX, sampleY)
        analysisJob?.cancel(); val generation = ++analysisGeneration
        analyzing = true; match = null
        analysisJob = viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.Default) { ColorMatcher.compare(selected.hex, ColorPhoto.extract(photo, region)) }
                if (generation == analysisGeneration) match = result
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (generation == analysisGeneration) report("이 영역을 분석하지 못했어요. 다른 곳을 눌러 주세요.")
            } finally { if (generation == analysisGeneration) analyzing = false }
        }
    }

    fun removeRecord(record: FindRecord) {
        if (busy || records.none { it.findId == record.findId }) return
        busy = true
        viewModelScope.launch {
            try {
                records = finds.remove(record.findId)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                report("사진을 삭제하지 못했어요.")
            } finally { busy = false }
        }
    }

    fun save() {
        if (savedRecord != null) return
        val color = target ?: return
        val result = match ?: return
        val photo = pendingPhoto ?: return
        if (busy || analyzing || !result.passed) return
        busy = true
        val original = replacingRecord
        val caption = memo.trim()
        viewModelScope.launch {
            try {
                val record = if (original == null) {
                    finds.save(photo, color.colorId, result.foundHex, result.score, caption)
                } else {
                    finds.replacePhoto(original, photo, result.foundHex, result.score)
                }
                records = if (original == null) listOf(record) + records
                    else records.map { if (it.findId == record.findId) record else it }
                discard()
                savedRecord = record
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                report("저장하지 못했어요. 사진은 유지했으니 다시 눌러 주세요.")
            } finally { busy = false }
        }
    }
}
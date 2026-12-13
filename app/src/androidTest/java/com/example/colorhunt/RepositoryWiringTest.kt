package com.example.colorhunt

import android.graphics.Bitmap
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.colorhunt.model.ColorCatalog
import com.example.colorhunt.model.ColorItem
import com.example.colorhunt.model.FindRecord
import com.example.colorhunt.model.ThemeChallenge
import com.example.colorhunt.repository.CatalogRepository
import com.example.colorhunt.repository.FindRepository
import com.example.colorhunt.repository.LocalFindStore
import com.example.colorhunt.ui.ColorHuntApp
import com.example.colorhunt.ui.HuntViewModel
import com.example.colorhunt.ui.theme.HuntTheme
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RepositoryWiringTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun commonGoalSurvivesOfflineLoadAndExpiresAtDateChange() {
        val app = compose.activity.application
        val prefs = listOf("hunt_daily", "hunt_daily_history").associateWith { app.getSharedPreferences(it, 0) }
        val previous = prefs.mapValues { it.value.all.toMap() }
        val remote = ColorItem("server-goal", "공통 목표", "#123456")
        val seed = ColorItem("seed", "기본 색", "#223344")
        var online = true
        val catalog = CatalogRepository {
            val pool = if (online) listOf(remote) else emptyList()
            ColorCatalog(listOf(seed) + pool, listOf(seed) + pool, emptyList(), dailyCandidates = pool)
        }
        lateinit var vm: HuntViewModel
        try {
            compose.setContent {
                vm = viewModel { HuntViewModel(app, catalog, LocalFindStore(app)) }
                HuntTheme { ColorHuntApp(vm) }
            }
            compose.waitUntil(15000) { vm.dailyColor == remote }
            val firstDate = vm.today
            compose.runOnIdle { online = false; vm.refreshDaily() }
            compose.waitUntil(15000) { vm.collectibleColors == listOf(seed) }
            compose.runOnIdle {
                org.junit.Assert.assertEquals(remote.colorId, vm.dailyColor?.colorId)
                org.junit.Assert.assertEquals(remote, vm.colorsById[remote.colorId])
                org.junit.Assert.assertEquals(remote.colorId, vm.dailyHistory[firstDate.toString()])
                vm.refreshDate(firstDate.plusDays(1))
            }
            compose.onNodeWithText("오늘의 공통 색을 아직 확인하지 못했어요.").assertExists()
            compose.runOnIdle { online = true; vm.refreshDaily() }
            compose.waitUntil(15000) { vm.dailyHistory[firstDate.plusDays(1).toString()] == remote.colorId }
        } finally {
            for ((name, pref) in prefs) {
                val edit = pref.edit().clear()
                previous.getValue(name).forEach { (key, value) -> if (value is String) edit.putString(key, value) }
                edit.commit()
            }
        }
    }

    @Test fun injectedSeasonAndAccountPhotoReachTheApp() {
        val app = compose.activity.application
        val active = ColorItem("fresh", "이번 시즌 파랑", "#123456", "Blue")
        val archived = ColorItem("previous", "지난 시즌 초록", "#336633", "Theme")
        val missing = ColorItem("missing", "찾을 주황", "#FF7700", "Theme")
        val spring = ThemeChallenge("new-season", "봄 챌린지", targetColorIds = listOf(active.colorId, missing.colorId), subtitle = "새 테마")
        val winter = ThemeChallenge("old-season", "지난 겨울", targetColorIds = listOf(archived.colorId))
        val catalog = CatalogRepository {
            ColorCatalog(listOf(active, missing), listOf(active, missing, archived), listOf(spring, winter),
                setOf(spring.themeId), basicColors = listOf(active), dailyCandidates = listOf(active))
        }
        val photo = Bitmap.createBitmap(40, 40, Bitmap.Config.ARGB_8888)
        photo.eraseColor(Color.GREEN)
        val output = java.io.ByteArrayOutputStream()
        check(photo.compress(Bitmap.CompressFormat.JPEG, 65, output))
        photo.recycle()
        val data = android.util.Base64.encodeToString(output.toByteArray(), android.util.Base64.NO_WRAP)
        val record = FindRecord(findId = "remote-find", uid = "account-A", colorId = archived.colorId,
            foundHex = archived.hex, similarityScore = 95, photoUrl = "data:image/jpeg;base64,$data", createdAt = 1L)
        val photos = (12 downTo 1).map { day ->
            record.copy(findId = "recent-$day", createdAt = day * 86_400_000L, colorId = active.colorId)
        } + record.copy(memo = "지난 시즌에 찍은 사진")
        val reader = LocalFindStore(app)
        val file = kotlinx.coroutines.runBlocking { reader.photoFile(record) }
        org.junit.Assert.assertArrayEquals(output.toByteArray(), file.readBytes())
        val failPhoto = java.util.concurrent.atomic.AtomicBoolean(true)
        val finds = object : FindRepository {
            override suspend fun read() = photos
            override suspend fun photoFile(record: FindRecord): File {
                check(record.uid == "account-A" && record.photoUrl.isNotBlank() && record.localPhotoPath.isEmpty())
                if (failPhoto.get()) throw java.io.IOException("테스트용 사진 읽기 실패")
                return reader.photoFile(record)
            }
            override suspend fun save(photo: File, colorId: String, foundHex: String, score: Int, memo: String): FindRecord = error("Unexpected save")
            override suspend fun replacePhoto(original: FindRecord, photo: File, foundHex: String, score: Int): FindRecord = error("Unexpected replacement")
            override suspend fun remove(findId: String): List<FindRecord> = error("Unexpected removal")
        }
        val prefs = listOf("hunt_daily", "hunt_daily_history").associateWith {
            app.getSharedPreferences(it, 0).all.toMap()
        }
        try {
            compose.setContent {
                val vm: HuntViewModel = viewModel { HuntViewModel(app, catalog, finds) }
                HuntTheme { ColorHuntApp(vm) }
            }
            compose.waitUntil(15000) { compose.onAllNodesWithTag("daily-color").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText(active.name).assertExists()
            compose.onNodeWithTag("tab-3").performClick()
            compose.onNodeWithText(spring.title).assertExists()
            compose.onNodeWithText(spring.subtitle).assertExists()
            compose.onNodeWithContentDescription(missing.name).performClick()
            compose.waitUntil(15000) { compose.onAllNodesWithText(missing.name).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText("찾는 색").assertExists()
            compose.onNodeWithTag("tab-4").performClick()
            compose.waitUntil(15000) {
                compose.onAllNodesWithText("카드 사진을 불러오지 못했어요.").fetchSemanticsNodes().isNotEmpty()
            }
            failPhoto.set(false)
            compose.onNodeWithText("다시 시도").performClick()
            compose.waitUntil(15000) {
                compose.onAllNodesWithContentDescription("공유 카드 미리보기").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("전체 13장 보기").performClick()
            compose.onNode(hasSetTextAction() and hasText("색 이름으로 검색")).performTextInput("없는 색")
            compose.onNodeWithText("이 색으로 수집한 사진이 없어요.").assertIsDisplayed()
            compose.onNode(hasSetTextAction() and hasText("색 이름으로 검색")).performTextReplacement(archived.name)
            compose.onNodeWithContentDescription(archived.name + ",", substring = true).performClick()
            compose.onNodeWithTag("cards-list").performScrollToNode(hasText("지난 시즌에 찍은 사진"))
            compose.onNodeWithText("지난 시즌에 찍은 사진").assertExists()
            compose.onNodeWithTag("tab-1").performClick()
            compose.onNodeWithText(active.name).assertExists()
            compose.onNodeWithText("1 / 1").assertExists()
            compose.onNodeWithText(missing.name).assertDoesNotExist()
            compose.onNodeWithText(archived.name).assertDoesNotExist()
            compose.onNodeWithTag("tab-3").performClick()
            compose.onNodeWithTag("challenge-list").performScrollToNode(hasText(winter.title))
            compose.onNodeWithText("지난 테마").assertExists()
            compose.onNodeWithTag("challenge-list").performScrollToNode(hasText(archived.name))
            compose.onNodeWithText(archived.name).performClick()
            compose.waitUntil(15000) {
                compose.onAllNodes(hasContentDescription("사진 저장") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithContentDescription("사진 저장").assertIsEnabled()
            compose.onNodeWithText("95점").assertExists()
        } finally {
            file.delete()
            for ((name, values) in prefs) {
                val edit = app.getSharedPreferences(name, 0).edit().clear()
                for ((key, value) in values) if (value is String) edit.putString(key, value)
                edit.commit()
            }
        }
    }
}

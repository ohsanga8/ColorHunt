package com.example.colorhunt

import android.Manifest
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.colorhunt.repository.LocalFindStore
import com.example.colorhunt.ui.HuntViewModel
import com.example.colorhunt.util.ColorCard
import java.io.File
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HuntDemoTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var scenario: ActivityScenario<MainActivity>
    private lateinit var vm: HuntViewModel
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private var originalRecords: ByteArray? = null
    private var originalPhotos = emptySet<String>()
    private var originalDaily: Map<String, *> = emptyMap<String, Any>()

    @Before fun launch() {
        val records = File(context.filesDir, "local_finds_v1.json")
        originalRecords = if (records.exists()) records.readBytes() else null
        originalPhotos = File(context.filesDir, "find_photos").listFiles()?.map { it.name }?.toSet().orEmpty()
        val prefs = context.getSharedPreferences("hunt_daily", 0)
        originalDaily = prefs.all.toMap()
        InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.CAMERA)
        relaunch()
    }

    private fun relaunch() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario.onActivity { vm = ViewModelProvider(it)[HuntViewModel::class.java] }
        compose.waitUntil(15000) { !vm.loading }
        assertNull(vm.error)
        compose.onNodeWithTag("daily-color").assertExists()
    }

    @After fun cleanup() {
        scenario.close()
        val file = File(context.filesDir, "local_finds_v1.json")
        originalRecords?.let { file.writeBytes(it) } ?: file.delete()
        File(context.filesDir, "find_photos").listFiles()?.filter { it.name !in originalPhotos }?.forEach { it.delete() }
        context.getSharedPreferences("hunt_daily",0).edit().clear().apply {
            originalDaily.forEach { (key,value) -> if (value is String) putString(key,value) }
        }.commit()
    }

    @Test fun dailyChoicePersistsAndNavigationWorks() {
        val selected = vm.dailyColor!!.colorId
        compose.onNodeWithTag("tab-1").performClick()
        compose.onNodeWithText("기본 컬러").assertExists()
        compose.onNodeWithTag("tab-3").performClick()
        compose.onNodeWithText("테마 챌린지").assertExists()
        compose.onNodeWithTag("tab-4").performClick()
        compose.onNodeWithText("컬러 카드").assertExists()
        scenario.close()
        relaunch()
        assertEquals(selected, vm.dailyColor!!.colorId)
    }

    @Test fun cameraOpensCapturesAndRetakes() {
        compose.onNodeWithText("찾으러 가기").performClick()
        compose.waitUntil(20000) { compose.onAllNodes(hasContentDescription("촬영하기") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        screenshot("03-camera")
        compose.onNodeWithContentDescription("촬영하기").performClick()
        compose.waitUntil(20000) { vm.bitmap != null && vm.match != null }
        compose.onNodeWithText("사진에서 찾은 색을 눌러주세요").assertExists()
        assertNotNull(vm.match)
        compose.onNodeWithTag("review-list").performScrollToNode(hasText("다시 찍기"))
        compose.onNodeWithText("다시 찍기").performClick()
        compose.waitUntil(20000) { compose.onAllNodes(hasContentDescription("촬영하기") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        assertNull(vm.bitmap)
    }

    @Test fun selectionSavePersistenceAndShareCard() {
        screenshot("01-home")
        compose.onNodeWithTag("tab-1").performClick()
        screenshot("02-collection")
        compose.onNodeWithTag("tab-3").performClick()
        compose.onNodeWithText("테마 챌린지").assertExists()
        screenshot("04-challenges")
        compose.onNodeWithTag("tab-1").performClick()
        val countBefore = vm.records.size
        val fixture = File(context.cacheDir, "test-regions.png")
        val image = Bitmap.createBitmap(400, 1000, Bitmap.Config.ARGB_8888)
        for (y in 0 until image.height) for (x in 0 until image.width) image.setPixel(x, y, if (x < image.width / 2) Color.BLUE else Color.rgb(229,83,61))
        fixture.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }; image.recycle()
        compose.runOnIdle {
            vm.start(vm.colorsById.getValue("v3_e5533d"))
            vm.acceptPhoto(fixture)
        }
        compose.waitUntil(15000) { vm.bitmap != null && vm.match != null && !vm.busy }
        compose.onNodeWithContentDescription("촬영한 사진. 눌러서 분석할 영역을 선택하세요.")
            .performTouchInput { click(androidx.compose.ui.geometry.Offset(width*.25f, height*.5f)) }
        compose.waitUntil(10000) { vm.match?.foundHex == "#0000FF" }
        assertFalse(vm.match!!.passed)
        compose.onNodeWithText("80점부터 수집할 수 있어요.", substring = true).assertIsDisplayed()
        val photoBounds = compose.onNodeWithContentDescription("촬영한 사진. 눌러서 분석할 영역을 선택하세요.").fetchSemanticsNode().boundsInRoot
        val listBounds = compose.onNodeWithTag("review-list").fetchSemanticsNode().boundsInRoot
        assertEquals(0.4f, photoBounds.width / photoBounds.height, 0.01f)
        assertTrue(photoBounds.height <= listBounds.height * 0.5f + 1f)
        val scoreBounds = compose.onNodeWithText("${vm.match!!.score}점").fetchSemanticsNode().boundsInRoot
        assertTrue(scoreBounds.top >= photoBounds.bottom && scoreBounds.bottom <= listBounds.bottom)
        compose.onNodeWithTag("review-list").performScrollToNode(hasTestTag("save-photo"))
        compose.onNodeWithTag("save-photo").assertIsNotEnabled()
        compose.onNodeWithTag("review-list").performScrollToNode(hasContentDescription("촬영한 사진. 눌러서 분석할 영역을 선택하세요."))
        compose.onNodeWithContentDescription("촬영한 사진. 눌러서 분석할 영역을 선택하세요.")
            .performTouchInput { click(androidx.compose.ui.geometry.Offset(width*.75f, height*.5f)) }
        compose.waitUntil(10000) { vm.match?.foundHex == "#E5533D" }
        assertEquals(100, vm.match!!.score)
        screenshot("05-review")
        compose.runOnIdle { vm.memo = "내가 찾은 토마토색" }
        compose.onNodeWithTag("review-list").performScrollToNode(hasTestTag("save-photo"))
        compose.onNodeWithTag("save-photo").performClick()
        compose.waitUntil(10000) { vm.records.size == countBefore+1 && vm.savedRecord != null }
        compose.onNodeWithText("수집 완료", substring = true).assertExists()
        compose.onNodeWithText("도감에서 보기").performClick()
        assertEquals(1, vm.tab)
        val record = vm.records.first()
        assertTrue(File(record.localPhotoPath).exists())
        assertEquals("", record.uid)
        assertEquals("", record.photoUrl)
        assertEquals(countBefore + 1, kotlinx.coroutines.runBlocking { LocalFindStore(context).read() }.size)
        
        compose.onNodeWithText("내가 찾은 토마토색").assertExists()
        compose.onNodeWithText("카드 만들기").performClick()
        compose.waitUntil(15000) { compose.onAllNodesWithContentDescription("공유 카드 미리보기").fetchSemanticsNodes().isNotEmpty() }
        screenshot("06-card-overlay")
        compose.onNodeWithText("다이어리").performClick()
        compose.waitUntil(15000) { compose.onAllNodesWithContentDescription("공유 카드 미리보기").fetchSemanticsNodes().isNotEmpty() }
        screenshot("07-card-separate")
        val color = vm.colorsById.getValue(record.colorId)
        for (overlay in listOf(true, false)) {
            val rendered = ColorCard.render(File(record.localPhotoPath), record, color, overlay, true, "내가 찾은 토마토색")
            assertEquals(1080, rendered.width)
            assertEquals(1350, rendered.height)
            val uri = ColorCard.writeShareFile(context, rendered)
            assertEquals("content", uri.scheme)
            context.contentResolver.openInputStream(uri).use { input ->
                val decoded = BitmapFactory.decodeStream(input)
                assertNotNull(decoded)
                assertEquals(1080, decoded.width)
                assertEquals(1350, decoded.height)
                decoded.recycle()
            }
            File(context.getExternalFilesDir(null), if (overlay) "card-overlay.png" else "card-separate.png").outputStream().use { rendered.compress(Bitmap.CompressFormat.PNG,100,it) }
            context.contentResolver.delete(uri,null,null)
            rendered.recycle()
        }
        scenario.close()
        relaunch()
        assertEquals(countBefore+1, vm.records.size)
        compose.onNodeWithTag("tab-1").performClick()
        compose.onAllNodesWithText("Tomato").onFirst().performClick()
        compose.onNodeWithText("내가 찾은 토마토색").assertExists()
        compose.onNodeWithText("재촬영").performScrollTo().performClick()
        compose.runOnIdle { scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() } }
        compose.onNodeWithText("내가 찾은 토마토색").assertExists()
        assertEquals(record, vm.records.single { it.findId == record.findId })

        compose.onNodeWithText("재촬영").performScrollTo().performClick()
        val replacement = File(context.cacheDir, "replacement.png")
        val newImage = Bitmap.createBitmap(40, 40, Bitmap.Config.ARGB_8888)
        newImage.eraseColor(Color.BLUE)
        for (y in 0 until 40) for (x in 0 until 15) newImage.setPixel(x, y, Color.rgb(229, 83, 61))
        replacement.outputStream().use { newImage.compress(Bitmap.CompressFormat.PNG, 100, it) }
        newImage.recycle()
        compose.runOnIdle { vm.acceptPhoto(replacement) }
        compose.waitUntil(10000) { vm.match?.passed == false && !vm.busy }
        compose.onNodeWithTag("review-list").performScrollToNode(hasText("이 사진으로 교체"))
        compose.onNodeWithText("이 사진으로 교체").assertIsNotEnabled()
        assertEquals(record, vm.records.single { it.findId == record.findId })
        compose.runOnIdle { vm.sample(.2f, .5f) }
        compose.waitUntil(10000) { vm.match?.score == 100 }
        compose.onNodeWithText("이 사진으로 교체").performClick()
        compose.waitUntil(10000) { vm.target == null && !vm.busy }
        compose.onNodeWithText("내가 찾은 토마토색").assertExists()
        val stored = kotlinx.coroutines.runBlocking { LocalFindStore(context).read() }
        assertEquals(countBefore + 1, stored.size)
        val updated = stored.single { it.findId == record.findId }
        assertEquals(record.createdAt, updated.createdAt)
        assertEquals(record.memo, updated.memo)
        assertEquals(record.colorId, updated.colorId)
        val decoded = BitmapFactory.decodeFile(updated.localPhotoPath)
        assertEquals(40, decoded.width)
        assertEquals(Color.BLUE, decoded.getPixel(25, 20))
        decoded.recycle()
    }

    private fun screenshot(name: String) {
        compose.waitForIdle()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(context.getExternalFilesDir(null), "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}

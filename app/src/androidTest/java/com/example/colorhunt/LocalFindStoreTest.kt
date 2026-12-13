package com.example.colorhunt

import android.content.ContextWrapper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.colorhunt.repository.LocalFindStore
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalFindStoreTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext
    private val folder = File(app.cacheDir, "find-store-test-${UUID.randomUUID()}")
    private val context = object : ContextWrapper(app) {
        override fun getFilesDir(): File = folder
    }
    private val source = File(folder, "capture.jpg")

    @Before fun setUp() {
        check(folder.mkdirs())
        source.writeText("test photo contents")
    }

    @After fun cleanUp() {
        folder.deleteRecursively()
    }

    @Test fun concurrentSavesAndRemovalKeepOtherRecords() = runBlocking {
        val original = JSONObject().apply {
            put("findId", "legacy")
            put("colorId", "color_sky_blue")
            put("foundHex", "#112233")
            put("similarityScore", 90)
            put("createdAt", 1L)
            put("localPhotoPath", source.absolutePath)
        }
        val remote = JSONObject(original.toString()).apply {
            put("findId", "with-account")
            put("uid", "user")
            put("photoUrl", "https://example.test/photo")
            put("isPublic", true)
        }
        File(folder, "local_finds_v1.json").writeText(JSONArray().put(original).put(remote).toString())
        val store = LocalFindStore(context)
        val saved = (1..4).map { n ->
            async { LocalFindStore(context).save(source, "v3_e5533d", "#E5533D", 99, "사진 $n") }
        }.awaitAll()
        val all = store.read()
        assertEquals(6, all.size)
        assertEquals("", all.single { it.findId == "legacy" }.uid)
        val accountRecord = all.single { it.findId == "with-account" }
        assertEquals("user", accountRecord.uid)
        assertEquals("https://example.test/photo", accountRecord.photoUrl)
        assertTrue(accountRecord.isPublic)
        assertEquals(listOf(accountRecord), store.readForOwner("user"))
        assertEquals(emptyList<Any>(), store.readForOwner("other"))
        assertEquals(5, store.readForOwner("").size)
        assertEquals(store.readForOwner(""), store.remove("with-account"))
        assertTrue(store.read().contains(accountRecord))
        val removed = saved.first()
        val remaining = store.remove(removed.findId)
        assertEquals(4, remaining.size)
        assertTrue(remaining.all { it.uid.isBlank() })
        assertFalse(File(removed.localPhotoPath).exists())
        assertEquals(remaining, store.remove(removed.findId))
        assertTrue(saved.drop(1).all { File(it.localPhotoPath).isFile })
        store.remove("legacy")
        assertTrue(source.isFile)
    }

    @Test fun failedCopyLeavesPreviousCollectionIntact() = runBlocking {
        val store = LocalFindStore(context)
        val record = store.save(source, "tomato", "#E5533D", 100, "")
        try {
            store.save(File(folder, "missing.jpg"), "tomato", "#E5533D", 100, "")
            fail("Copying a missing photo should fail")
        } catch (_: IOException) {
            assertEquals(listOf(record), store.read())
            assertEquals(1, File(folder, "find_photos").listFiles()!!.size)
        }
    }
}

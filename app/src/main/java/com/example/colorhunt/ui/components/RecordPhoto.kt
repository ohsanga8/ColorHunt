package com.example.colorhunt.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.sp
import com.example.colorhunt.model.FindRecord
import com.example.colorhunt.repository.FindRepository
import com.example.colorhunt.ui.theme.HuntPalette
import com.example.colorhunt.util.ColorPhoto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal val LocalFindPhotos = staticCompositionLocalOf<FindRepository> { error("사진 저장소가 필요해요.") }

@Composable
internal fun RecordPhoto(record: FindRecord, modifier: Modifier) {
    val source = LocalFindPhotos.current
    var loaded by remember(record, source) { mutableStateOf(false) }
    val photo by key(record, source) {
        produceState<Bitmap?>(null) {
            value = try {
                val file = source.photoFile(record)
                withContext(Dispatchers.IO) { ColorPhoto.decode(file, 700) }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                null
            }
            loaded = true
        }
    }
    Box(modifier.background(HuntPalette.SkyPale), contentAlignment = Alignment.Center) {
        val bitmap = photo
        if (bitmap != null) Image(bitmap.asImageBitmap(), "수집한 사진", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text(if (loaded) "사진 없음" else "…", color = HuntPalette.Muted, fontSize = 12.sp)
    }
}

package com.example.colorhunt.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colorhunt.R
import com.example.colorhunt.ui.components.keepInputVisible
import com.example.colorhunt.model.ColorItem
import com.example.colorhunt.ui.HuntViewModel
import com.example.colorhunt.ui.components.CaptureScore
import com.example.colorhunt.util.ColorMatcher
import com.example.colorhunt.util.ColorPhoto

@Composable
internal fun CaptureReviewScreen(vm: HuntViewModel, target: ColorItem) {
    val photo = vm.bitmap ?: return
    val result = vm.match
    val region = ColorPhoto.region(photo.width, photo.height, vm.sampleX, vm.sampleY)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val previewMaxHeight = maxHeight * 0.5f
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("review-list"),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("사진에서 찾은 색을 눌러주세요", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 10.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(Modifier.heightIn(max = previewMaxHeight).aspectRatio(photo.width.toFloat() / photo.height).clip(RoundedCornerShape(8.dp))) {
                        Image(photo.asImageBitmap(), "촬영한 사진. 눌러서 분석할 영역을 선택하세요.", Modifier.fillMaxSize()
                            .pointerInput(photo, vm.busy) { if (!vm.busy) detectTapGestures { vm.sample(it.x/size.width, it.y/size.height) } }, contentScale = ContentScale.FillBounds)
                        Canvas(Modifier.fillMaxSize()) {
                            val left = region.left * size.width / photo.width
                            val top = region.top * size.height / photo.height
                            val rect = Size(region.size * size.width / photo.width, region.size * size.height / photo.height)
                            drawRect(Color.Black.copy(alpha = .4f), Offset(left,top), rect, style = Stroke(5.dp.toPx()))
                            drawRect(Color.White, Offset(left,top), rect, style = Stroke(2.dp.toPx()))
                        }
                    }
                }
            }
            item {
                if (result == null) Text(if (vm.analyzing) "색을 분석하고 있어요…" else "다른 영역을 선택해 주세요.")
                else {
                    CaptureScore(target.hex, result.foundHex, result.score)
                    Text(
                        text = if (result.passed) stringResource(R.string.review_match_success)
                            else stringResource(R.string.review_try_another_area, ColorMatcher.PASS_SCORE),
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
            if (result?.passed == true && vm.replacingRecord == null) item {
                OutlinedTextField(value = vm.memo, onValueChange = { vm.memo = it.take(120) }, enabled = !vm.busy,
                    placeholder = { Text("이 순간의 메모 (선택)") }, modifier = Modifier.fillMaxWidth().keepInputVisible(),
                    shape = RoundedCornerShape(8.dp), maxLines = 3)
            }
            item {
                val gallery = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
                    if (uri != null) vm.importPhoto(uri)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = vm::retake, enabled = !vm.busy, modifier = Modifier.weight(1f), contentPadding = PaddingValues(3.dp)) { Text("다시 찍기") }
                    OutlinedButton(onClick = { gallery.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !vm.busy, modifier = Modifier.weight(1f), contentPadding = PaddingValues(3.dp)) { Text("앨범 선택") }
                    Button(onClick = vm::save, enabled = result?.passed == true && !vm.busy && !vm.analyzing,
                        modifier = Modifier.weight(1.3f).testTag("save-photo"), contentPadding = PaddingValues(3.dp)) {
                        Text(when {
                                vm.busy -> "저장 중…"
                                vm.replacingRecord != null -> stringResource(R.string.replace_photo)
                                vm.records.any { it.colorId == target.colorId } -> "사진 추가"
                                else -> "사진 수집"
                            })
                    }
                }
            }
        }
    }
}

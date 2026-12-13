package com.example.colorhunt.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colorhunt.R
import com.example.colorhunt.ui.HuntViewModel
import com.example.colorhunt.ui.components.EmptyBox
import com.example.colorhunt.ui.components.CardPhotoPicker
import com.example.colorhunt.ui.components.Segments
import com.example.colorhunt.ui.components.TabPage
import com.example.colorhunt.ui.components.tabBodyPadding
import com.example.colorhunt.ui.theme.HuntPalette
import com.example.colorhunt.util.ColorCard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun CardsScreen(vm: HuntViewModel, selectedId: String?, onSelect: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val record = vm.records.find { it.findId == selectedId } ?: vm.records.firstOrNull()
    var overlay by rememberSaveable { mutableStateOf(true) }
    var found by rememberSaveable { mutableStateOf(true) }
    var caption by rememberSaveable(record?.findId) { mutableStateOf(record?.memo.orEmpty().take(24)) }
    var sharing by remember { mutableStateOf(false) }
    var exportCard by remember { mutableStateOf<Bitmap?>(null) }
    val saveCard = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("image/png")) { uri ->
        val image = exportCard
        exportCard = null
        if (uri != null && image != null) scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    requireNotNull(context.contentResolver.openOutputStream(uri)).use { check(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                vm.report("카드 이미지를 저장하지 못했어요.")
            }
        }
    }
    val color = vm.colorsById[record?.colorId]
    var attempt by remember { mutableIntStateOf(0) }
    val previewResult = key(record, color, overlay, found, caption, vm, attempt) {
        produceState<Result<Bitmap>?>(null) {
            if (record == null) return@produceState
            value = try {
                val image = withContext(Dispatchers.Default) {
                    ColorCard.render(vm.finds.photoFile(record), record, requireNotNull(color), overlay, found, caption)
                }
                Result.success(image)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }.value
    }
    val preview = previewResult?.getOrNull()
    TabPage(stringResource(R.string.cards_title), if (record == null) null else "사진을 골라 다이어리 한 장으로 만들어요") {
        LazyColumn(contentPadding = tabBodyPadding, verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.testTag("cards-list")) {
            if (record == null) item {
                EmptyBox("카드로 만들 사진이 아직 없어요.")
                val goal = vm.dailyColor
                Button(onClick = { if (goal == null) vm.tab = 1 else vm.start(goal) },
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                    Text(stringResource(if (goal == null) R.string.choose_collection_color else R.string.first_hunt))
                }
            } else {
                item {
                    CardPhotoPicker(vm.records, record, vm.colorsById, onSelect)
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.weight(1f)) { Segments(listOf("오버레이", "다이어리"), if (overlay) 0 else 1) { overlay = it == 0 } }
                        Box(Modifier.weight(1f)) { Segments(listOf("발견한 색", "목표 색"), if (found) 0 else 1) { found = it == 0 } }
                    }
                }
                item {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp).aspectRatio(.8f).clip(RoundedCornerShape(20.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                        when {
                            preview != null -> Image(
                                preview.asImageBitmap(), "공유 카드 미리보기", Modifier.fillMaxSize().pointerInput(preview) {
                                    detectTapGestures(onLongPress = {
                                        exportCard = preview
                                        saveCard.launch("ColorHunt.png")
                                    })
                                }
                            )
                            previewResult == null -> Text(stringResource(R.string.card_loading), color = HuntPalette.Muted)
                            else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(stringResource(R.string.card_preview_failed), color = HuntPalette.Muted)
                                TextButton(onClick = { attempt++ }) { Text(stringResource(R.string.card_retry)) }
                            }
                        }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextField(value = caption, onValueChange = { caption = it.take(24) },
                            placeholder = { Text("문구를 입력해 보세요", fontSize = 14.sp) }, singleLine = true,
                            modifier = Modifier.weight(1f), colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent))
                        Button(onClick = {
                            val bitmap = preview ?: return@Button
                            sharing = true
                            scope.launch {
                                try {
                                    val uri = withContext(Dispatchers.IO) { ColorCard.writeShareFile(context, bitmap) }
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "image/png"; putExtra(Intent.EXTRA_STREAM, uri)
                                        clipData = android.content.ClipData.newRawUri("ColorHunt 카드", uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(send, "컬러 카드 공유"))
                                } catch (e: Exception) {
                                    if (e is CancellationException) throw e
                                    vm.report("카드를 공유하지 못했어요. 다시 시도해 주세요.")
                                } finally { sharing = false }
                            }
                        }, enabled = preview != null && !sharing, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = HuntPalette.Ink)) {
                            Icon(androidx.compose.ui.res.painterResource(R.drawable.ic_card_share), null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (sharing) "카드 준비 중…" else "공유하기")
                        }
                    }
                    Text("카드 이미지를 길게 눌러 저장하세요", Modifier.fillMaxWidth().padding(top = 10.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
            }
        }
    }
}

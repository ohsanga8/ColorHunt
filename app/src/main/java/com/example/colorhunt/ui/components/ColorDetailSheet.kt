package com.example.colorhunt.ui.components

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colorhunt.R
import com.example.colorhunt.model.ColorItem
import com.example.colorhunt.ui.HuntViewModel
import com.example.colorhunt.ui.theme.swatch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ColorDetailSheet(color: ColorItem, vm: HuntViewModel, onDismiss: () -> Unit,
                             initialFindId: String?, onCard: (String) -> Unit, onCapture: () -> Unit) {
    val records = vm.records.filter { it.colorId == color.colorId }
    val pager = rememberPagerState(initialPage = records.indexOfFirst { it.findId == initialFindId }.coerceAtLeast(0)) { records.size }
    val selected = records.getOrNull(pager.currentPage)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
    var exportId by rememberSaveable { mutableStateOf<String?>(null) }
    val mime by key(selected, vm.finds) {
        produceState<String?>(null) {
            if (selected != null) {
                value = try {
                    val file = vm.finds.photoFile(selected)
                    withContext(Dispatchers.IO) {
                        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(file.path, options)
                        options.outMimeType ?: "image/jpeg"
                    }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    null
                }
            }
        }
    }
    val download = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(mime ?: "image/jpeg")) { uri ->
        val record = records.find { it.findId == exportId }
        exportId = null
        if (uri != null && record != null) scope.launch {
            try {
                val file = vm.finds.photoFile(record)
                withContext(Dispatchers.IO) {
                    file.inputStream().use { input ->
                        requireNotNull(context.contentResolver.openOutputStream(uri)).use { input.copyTo(it) }
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                vm.report("사진을 저장하지 못했어요.")
            }
        }
    }
    val album = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) { onCapture(); vm.importPhoto(uri) }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background) {
        val sheetHeight = if (records.isEmpty()) Modifier.wrapContentHeight() else Modifier.fillMaxHeight(.82f)
        Column(
            modifier = Modifier.fillMaxWidth().then(sheetHeight)
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Spacer(Modifier.size(44.dp).background(swatch(color.hex), RoundedCornerShape(4.dp)))
                Column {
                    Text(if (records.isEmpty()) color.hex else "사진 ${records.size}장 · ${color.hex}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(color.name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (records.isEmpty()) {
                Text("아직 빈 칸이에요.\n닮은 색을 찾아 붙여볼까요?")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onCapture) { Text("사진 찍기") }
                    OutlinedButton(onClick = { album.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("앨범에서 선택") }
                }
            } else {
                HorizontalPager(state = pager, key = { records[it].findId }) { index ->
                    RecordPhoto(records[index], Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(20.dp)))
                }
                if (selected != null) {
                    if (records.size > 1) Text("${pager.currentPage + 1} / ${records.size}", Modifier.align(Alignment.CenterHorizontally), fontSize = 12.sp)
                    val day = Instant.ofEpochMilli(selected.createdAt).atZone(ZoneId.systemDefault())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("발견한 색", fontSize = 12.sp)
                        Spacer(Modifier.size(12.dp).background(swatch(selected.foundHex), RoundedCornerShape(2.dp)))
                        Text("${selected.foundHex} · ${day.format(DateTimeFormatter.ofPattern("yyyy. MM. dd"))}", Modifier.weight(1f), fontSize = 12.sp)
                        Text("${selected.similarityScore}점", fontWeight = FontWeight.Bold)
                    }
                    if (selected.memo.isNotBlank()) Text(selected.memo)
                    OutlinedButton(onClick = {
                        onDismiss()
                        vm.start(color, selected)
                    }, enabled = !vm.busy, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.retake_record))
                    }
                    val buttons = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Button(onClick = { onCard(selected.findId) }, modifier = Modifier.weight(1.2f), colors = buttons, contentPadding = PaddingValues(4.dp)) { Text("카드 만들기", fontSize = 13.sp) }
                        Button(onClick = onCapture, modifier = Modifier.weight(1f), colors = buttons, contentPadding = PaddingValues(4.dp)) { Text("사진 추가", fontSize = 13.sp) }
                        IconButton(onClick = {
                            exportId = selected.findId
                            val ext = android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "jpg"
                            download.launch("${color.name}.$ext")
                        }, enabled = mime != null, modifier = Modifier.background(MaterialTheme.colorScheme.surface, CircleShape)) { Icon(painterResource(R.drawable.ic_photo_download), "사진 저장") }
                        IconButton(onClick = { deleteId = selected.findId }, enabled = !vm.busy,
                            modifier = Modifier.background(MaterialTheme.colorScheme.surface, CircleShape)) { Icon(painterResource(R.drawable.ic_photo_delete), "이 사진 삭제", tint = Color(0xFFD54836)) }
                    }
                }
            }
        }
    }
    val pending = records.find { it.findId == deleteId }
    if (pending != null) AlertDialog(onDismissRequest = { deleteId = null }, text = { Text("이 사진을 삭제할까요?") },
        confirmButton = { TextButton(onClick = { deleteId = null; vm.removeRecord(pending) }) { Text("삭제") } },
        dismissButton = { TextButton(onClick = { deleteId = null }) { Text("취소") } })
}

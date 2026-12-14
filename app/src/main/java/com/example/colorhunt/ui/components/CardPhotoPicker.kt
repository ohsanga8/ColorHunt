package com.example.colorhunt.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.colorhunt.R
import com.example.colorhunt.model.ColorItem
import com.example.colorhunt.model.FindRecord
import com.example.colorhunt.model.day
import java.time.format.DateTimeFormatter

private const val quickPickCount = 4
private val dateFormat = DateTimeFormatter.ofPattern("yyyy. M. d.")

@Composable
internal fun CardPhotoPicker(
    records: List<FindRecord>,
    selected: FindRecord,
    colors: Map<String, ColorItem>,
    onSelect: (String) -> Unit
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val recent = records.take(quickPickCount)
    val visible = if (recent.any { it.findId == selected.findId }) recent
        else listOf(selected) + recent.take(quickPickCount - 1)

    Column {
        if (records.size > quickPickCount) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.card_pick_photo), style = MaterialTheme.typography.titleSmall)
                TextButton(onClick = { open = true }) { Text(stringResource(R.string.card_view_all, records.size)) }
            }
        }
        LazyRow(contentPadding = PaddingValues(4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(visible, key = { it.findId }) { photo ->
                PhotoChoice(photo, selected.findId, colors[photo.colorId]?.name ?: photo.foundHex,
                    modifier = Modifier.size(64.dp), onSelect = onSelect)
            }
        }
    }
    if (open && records.size > quickPickCount) {
        CardPhotoSheet(records, selected.findId, colors, onDismiss = { open = false }) { id ->
            onSelect(id)
            open = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CardPhotoSheet(
    records: List<FindRecord>, selectedId: String, colors: Map<String, ColorItem>,
    onDismiss: () -> Unit, onSelect: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val groups = remember(records, colors, query) {
        val term = query.trim()
        records.filter { (colors[it.colorId]?.name ?: it.foundHex).contains(term, ignoreCase = true) }
            .groupBy { it.day() }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().imePadding().fillMaxHeight(.85f).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.card_pick_photo), style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(value = query, onValueChange = { query = it }, singleLine = true,
                modifier = Modifier.fillMaxWidth().keepInputVisible(), label = { Text(stringResource(R.string.card_search_color)) })
            if (groups.isEmpty()) {
                Text(stringResource(R.string.card_no_matching_photos), Modifier.padding(vertical = 16.dp))
            } else {
                LazyVerticalGrid(columns = GridCells.Adaptive(88.dp), contentPadding = PaddingValues(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((day, photos) in groups) {
                        item(key = "day-$day", span = { GridItemSpan(maxLineSpan) }) {
                            Text(day.format(dateFormat), modifier = Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleSmall)
                        }
                        items(photos, key = { it.findId }) { photo ->
                            val name = colors[photo.colorId]?.name ?: photo.foundHex
                            Column {
                                PhotoChoice(photo, selectedId, name, Modifier.fillMaxWidth().aspectRatio(1f), onSelect)
                                Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoChoice(photo: FindRecord, selectedId: String, name: String, modifier: Modifier, onSelect: (String) -> Unit) {
    val selected = photo.findId == selectedId
    val shape = RoundedCornerShape(6.dp)
    val description = stringResource(R.string.card_photo_description, name, photo.day().format(dateFormat), photo.similarityScore)
    val outline = if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, shape) else Modifier
    RecordPhoto(photo, modifier.clip(shape).then(outline)
        .selectable(selected = selected, onClick = { onSelect(photo.findId) })
        .semantics { contentDescription = description })
}

package com.example.colorhunt.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colorhunt.R
import com.example.colorhunt.model.ColorItem
import com.example.colorhunt.model.FindRecord
import com.example.colorhunt.model.ThemeChallenge
import com.example.colorhunt.model.colorsForTheme
import com.example.colorhunt.model.day
import com.example.colorhunt.ui.HuntViewModel
import com.example.colorhunt.ui.components.ColorGrid
import com.example.colorhunt.ui.components.CollectionProgressMeter
import com.example.colorhunt.ui.components.Panel
import com.example.colorhunt.ui.components.RecordPhoto
import com.example.colorhunt.ui.components.SectionTitle
import com.example.colorhunt.ui.components.TabPage
import com.example.colorhunt.ui.components.tabBodyPadding
import com.example.colorhunt.ui.theme.HuntPalette
import com.example.colorhunt.ui.theme.swatch
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CollectionScreen(vm: HuntViewModel, onColor: (ColorItem) -> Unit) {
    val found = vm.collectedColorIds
    val catalog = vm.collectibleColors
    val basic = vm.basicColors
    val mission = vm.themes.flatMap { it.targetColorIds }.toSet()
    val colorsById = vm.colors.associateBy { it.colorId }
    var showCalendar by rememberSaveable { mutableStateOf(false) }

    TabPage(if (vm.nickname.isBlank() || vm.nickname == "게스트") stringResource(R.string.collection_title) else "${vm.nickname}의 색 도감") {
        LazyColumn(
            Modifier.testTag("records-list"),
            contentPadding = tabBodyPadding,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(stringResource(R.string.collection_total), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        Text("${catalog.count { it.colorId in found }} / ${catalog.size}",
                            fontWeight = FontWeight.ExtraBold, fontSize = 28.sp)
                    }
                    OutlinedButton(onClick = { showCalendar = true }) { Text(stringResource(R.string.collection_calendar)) }
                }
            }
            item {
                Book(stringResource(R.string.basic_colors), basic.count { it.colorId in found }, basic.size, initial = true) {
                    ColorGrid(basic, vm.records, 5, onColor)
                }
            }
            item {
                Book(stringResource(R.string.mission_collection), mission.count { it in found }, mission.size) {
                    ThemeColorGroups(vm.themes, colorsById, vm.records, onColor)
                }
            }
        }

    }

    if (showCalendar) {
        ModalBottomSheet(onDismissRequest = { showCalendar = false }) {
            DailyCalendar(vm.today, vm.dailyHistory, colorsById, vm.records) { color ->
                showCalendar = false
                onColor(color)
            }
        }
    }
}

@Composable
private fun Book(title: String, count: Int, total: Int, initial: Boolean = false, content: @Composable () -> Unit) {
    var open by rememberSaveable { mutableStateOf(initial) }
    Panel {
        Column(Modifier.fillMaxWidth().clickable { open = !open }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Box(Modifier.size(32.dp).background(MaterialTheme.colorScheme.surface, CircleShape), contentAlignment = Alignment.Center) { Text(if (open) "⌃" else "⌄") }
            }
            CollectionProgressMeter(count,total)
        }
        if (open) content()
    }
}

@Composable
private fun DailyCalendar(
    today: LocalDate,
    history: Map<String, String>,
    colorsById: Map<String, ColorItem>,
    records: List<FindRecord>,
    onColor: (ColorItem) -> Unit
) {
    var month by rememberSaveable { mutableStateOf(today.withDayOfMonth(1).toString()) }
    var selected by rememberSaveable { mutableStateOf(today.toString()) }
    val first = LocalDate.parse(month)
    val selectedColor = colorsById[history[selected]]
    val hits = records.filter { record -> history[record.day().toString()] == record.colorId }
    val hitDays = hits.map { it.day().toString() }.toSet()
    val photos = hits.filter { it.day().toString() == selected }

    fun changeMonth(offset: Long) {
        val next = first.plusMonths(offset)
        month = next.toString()
        selected = if (next == today.withDayOfMonth(1)) today.toString() else next.toString()
    }
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            SectionTitle(stringResource(R.string.collection_calendar))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { changeMonth(-1) }) { Text(stringResource(R.string.previous_month)) }
                Text(stringResource(R.string.calendar_month, first.year, first.monthValue), fontWeight = FontWeight.Bold)
                TextButton(onClick = { changeMonth(1) }, enabled = first < today.withDayOfMonth(1)) {
                    Text(stringResource(R.string.next_month))
                }
            }
            val offset = first.dayOfWeek.value - 1
            Row {
                for (weekday in "월화수목금토일") {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Text(weekday.toString(), fontSize = 12.sp) }
                }
            }
            repeat((offset + first.lengthOfMonth() + 6) / 7) { week ->
                Row {
                    repeat(7) { weekday ->
                        val number = week * 7 + weekday - offset + 1
                        if (number !in 1..first.lengthOfMonth()) {
                            Spacer(Modifier.weight(1f))
                        } else {
                            val date = first.withDayOfMonth(number)
                            val key = date.toString()
                            val color = colorsById[history[key]]
                            val active = key == selected
                            Box(Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(10.dp))
                                .background(if (active) HuntPalette.Ink else Color.Transparent)
                                .clickable(enabled = date <= today) { selected = key },
                                contentAlignment = Alignment.Center) {
                                Text(number.toString(), color = if (active) Color.White else HuntPalette.Muted)
                                if (key in hitDays && color != null) {
                                    Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp)
                                        .size(6.dp).clip(CircleShape).background(swatch(color.hex)))
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            HorizontalDivider()
            Text(selected, modifier = Modifier.padding(top = 10.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (selectedColor == null) {
                Text(stringResource(R.string.calendar_no_target))
            } else {
                TextButton(onClick = { onColor(selectedColor) }) {
                    Text(stringResource(R.string.calendar_target, selectedColor.name))
                }
                if (photos.isEmpty()) Text(stringResource(R.string.calendar_no_hit))
            }
        }
        items(photos, key = { it.findId }) { photo ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                RecordPhoto(photo, Modifier.size(68.dp).clip(RoundedCornerShape(10.dp)))
                Column {
                    Text(stringResource(R.string.collection_score, photo.foundHex, photo.similarityScore))
                    if (photo.memo.isNotBlank()) Text(photo.memo)
                }
            }
        }
    }
}

@Composable
private fun ThemeColorGroups(
    themes: List<ThemeChallenge>,
    colorsById: Map<String, ColorItem>,
    records: List<FindRecord>,
    onColor: (ColorItem) -> Unit
) {
    for (theme in themes) {
        val palette = colorsForTheme(theme, colorsById)
        if (palette.isNotEmpty()) {
            Column(Modifier.fillMaxWidth().padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(theme.subtitle.ifBlank { theme.title }, fontWeight = FontWeight.SemiBold)
                ColorGrid(palette, records, 5, onColor)
            }
        }
    }
}

package com.example.colorhunt.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colorhunt.R
import com.example.colorhunt.model.ColorItem
import com.example.colorhunt.model.FindRecord
import com.example.colorhunt.model.day
import com.example.colorhunt.repository.calculateHomeStats
import com.example.colorhunt.ui.HuntViewModel
import com.example.colorhunt.ui.components.Panel
import com.example.colorhunt.ui.components.RecordPhoto
import com.example.colorhunt.ui.components.SectionTitle
import com.example.colorhunt.ui.components.TabPage
import com.example.colorhunt.ui.components.tabBodyPadding
import com.example.colorhunt.ui.theme.HuntPalette
import com.example.colorhunt.ui.theme.swatch
import com.example.colorhunt.ui.theme.withWhite
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
internal fun HomeScreen(vm: HuntViewModel, onColor: (ColorItem) -> Unit) {
    val today = vm.today
    val dates = (6 downTo 0).map { today.minusDays(it.toLong()) }
    var selected by rememberSaveable(today.toString()) { mutableStateOf(today.toString()) }
    val grouped = vm.records.groupBy { it.day() }
    val selectedDate = LocalDate.parse(selected)
    val day = if (selectedDate in dates && selectedDate in grouped) selectedDate else today
    val target = vm.dailyColor
    val hit = grouped[today]?.firstOrNull { it.colorId == target?.colorId }
    val stats = calculateHomeStats(vm.records, today)
    val counts = stats.weeklyCounts
    val accent = target?.let { swatch(it.hex) } ?: HuntPalette.Ink
    val title = if (day != today) stringResource(R.string.home_day_title, day.monthValue, day.dayOfMonth)
        else if (hit == null) "오늘의 색을\n찾아볼까요" else "오늘의 색을\n찾았어요"
    TabPage(title, home = true) {
        LazyColumn(contentPadding = tabBodyPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                HomeDates(dates, day, grouped) { selected = it.toString() }
            }
            if (day != today) {
                val records = grouped[day].orEmpty().sortedByDescending { it.createdAt }
                item { SectionTitle(stringResource(R.string.home_day_photos, records.size)) }
                items(records, key = { it.findId }) { record ->
                    val time = Instant.ofEpochMilli(record.createdAt).atZone(ZoneId.systemDefault()).toLocalTime()
                    val clock = time.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                    HomeRecordRow(record, vm.colorsById[record.colorId], clock, onColor)
                }
                return@LazyColumn
            }
            if (target == null) item {
                Panel {
                    Text(stringResource(R.string.daily_unavailable))
                    TextButton(onClick = vm::refreshDaily) { Text(stringResource(R.string.retry)) }
                }
            } else item {
                Column(Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 210.dp).clip(RoundedCornerShape(22.dp)).background(accent.withWhite(.50f))
                    .clickable { if (hit == null) vm.start(target) else onColor(target) }
                    .padding(16.dp).testTag("daily-color"), verticalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("오늘의 색 · ${target.hex}", color = HuntPalette.Ink, fontSize = 12.sp)
                        Text(target.name, color = HuntPalette.Ink, fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (hit != null) RecordPhoto(hit, Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)))
                        else Box(Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(accent))
                        Column(Modifier.weight(1f)) {
                            Text(if (hit != null) "찾았어요" else "아직 못 찾았어요", color = HuntPalette.Ink, fontWeight = FontWeight.Bold)
                            Text(if (hit != null) "닮은 정도 ${hit.similarityScore}%" else "찾으러 가기", color = HuntPalette.Ink, fontSize = 12.sp)
                        }
                        Box(Modifier.size(40.dp).background(HuntPalette.Ink, CircleShape), contentAlignment = Alignment.Center) { Text("↗", color = Color.White) }
                    }
                }
            }
            item { Panel {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    DashboardLabel("이번 주 수집", accent)
                    DashboardValue(stats.weeklyTotal, "장")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                    counts.forEachIndexed { i, count ->
                        val isToday = i == today.dayOfWeek.value - 1
                        val height = maxOf(8, 110 * count / maxOf(1, counts.max()))
                        Column(Modifier.weight(1f).height(130.dp), verticalArrangement = Arrangement.Bottom,
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            val shape = RoundedCornerShape(9.dp)
                            val bar = Modifier.fillMaxWidth().height(height.dp)
                            Spacer(if (isToday) bar.background(HuntPalette.Ink, shape) else
                                bar.background(Color.White.copy(alpha = .35f), shape).border(1.dp, Color.Black.copy(alpha = .12f), shape))
                            Text("월화수목금토일"[i].toString(), fontSize = 11.sp,
                                color = if (isToday) HuntPalette.Ink else HuntPalette.Muted)
                        }
                    }
                }
            } }
            item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashboardStat("연속 기록", HuntPalette.Orange, stats.streakDays, "일", Modifier.weight(1f))
                DashboardStat("평균 닮은 정도", HuntPalette.Sky, stats.averageSimilarity, "%", Modifier.weight(1f))
            } }
            item { Panel(Modifier.clickable { vm.tab = 1 }) {
                val catalog = vm.basicColors
                val found = vm.collectedColorIds
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    DashboardLabel("도감", Color(0xFF8AB55A))
                    DashboardValue(catalog.count { it.colorId in found }, "/ ${catalog.size}색")
                }
                val basicIds = catalog.map { it.colorId }.toSet()
                val recentColors = vm.records.filter { it.colorId in basicIds }.distinctBy { it.colorId }.take(6)
                if (recentColors.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (record in recentColors) {
                        Spacer(Modifier.weight(1f).height(14.dp).background(swatch(record.foundHex), RoundedCornerShape(4.dp)))
                    }
                }
            } }
            if (vm.records.isNotEmpty()) item {
                val recent = vm.records.take(4)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${stringResource(R.string.recent_finds)} (${recent.size})",
                        Modifier.background(MaterialTheme.colorScheme.surface, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("전체 ${vm.records.size}장", Modifier.padding(8.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
                    .padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for ((index, record) in recent.withIndex()) {
                        val color = vm.colorsById[record.colorId]
                        val at = Instant.ofEpochMilli(record.createdAt).atZone(ZoneId.systemDefault())
                        val group = vm.themes.firstOrNull { record.colorId in it.targetColorIds }
                        val label = if (group == null || vm.basicColors.any { it.colorId == record.colorId }) "기본 컬러" else group.title
                        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(Modifier.width(34.dp).padding(top = 4.dp)) {
                                Text(at.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(at.format(java.time.format.DateTimeFormatter.ofPattern("MM.dd")), fontSize = 11.sp)
                            }
                            Spacer(Modifier.width(2.dp).fillMaxHeight().background(if (index == 0) HuntPalette.Ink else HuntPalette.Line))
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                                .background(if (index == 0) swatch(record.foundHex).withWhite(.55f) else MaterialTheme.colorScheme.background)
                                .clickable(enabled = color != null) { color?.let(onColor) }.padding(14.dp)) {
                                val ink = if (index == 0) HuntPalette.Ink else MaterialTheme.colorScheme.onBackground
                                Text("${record.foundHex} · ${record.similarityScore}%", color = ink, fontSize = 11.sp)
                                Text(color?.name ?: record.foundHex, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ink)
                                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    RecordPhoto(record, Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)))
                                    Column(Modifier.weight(1f)) {
                                        Text(at.format(java.time.format.DateTimeFormatter.ofPattern("yyyy. M. d")), color = ink, fontSize = 13.sp)
                                        Text(label, color = ink, fontSize = 11.sp)
                                    }
                                    Text("↗", Modifier.background(HuntPalette.Ink, CircleShape).padding(7.dp), color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardLabel(text: String, dot: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.size(10.dp).background(dot, CircleShape))
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun DashboardValue(value: Int, unit: String) {
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(value.toString(), fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 34.sp)
        Text(unit, Modifier.padding(bottom = 4.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DashboardStat(label: String, dot: Color, count: Int, unit: String, modifier: Modifier) {
    Panel(modifier) {
        DashboardLabel(label, dot)
        Spacer(Modifier.height(12.dp))
        DashboardValue(count, unit)
    }
}

@Composable
private fun HomeDates(dates: List<LocalDate>, day: LocalDate, grouped: Map<LocalDate, List<FindRecord>>, onSelect: (LocalDate) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = 6.dp
        val available = maxWidth - gap * 4
        // The V3 strip shows four regular dates (50 each) and one selected date (118).
        val dateWidth = available * (50f / (4 * 50f + 118f))
        val selectedWidth = available - dateWidth * 4
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState(), reverseScrolling = true).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(gap)) {
            for (date in dates) {
                val active = date == day
                val latest = grouped[date]?.maxByOrNull { it.createdAt }
                val isToday = date == dates.last()
                val enabled = latest != null || isToday
                Box(
                    Modifier.width(if (active) selectedWidth else dateWidth).heightIn(min = 60.dp)
                        .alpha(if (enabled) 1f else .52f).clip(CircleShape)
                        .background(if (active) HuntPalette.Ink else Color.White.copy(alpha = .62f))
                        .selectable(selected = active, enabled = enabled, role = Role.Tab) { onSelect(date) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(Modifier.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(10.dp), contentAlignment = Alignment.Center) {
                            if (latest != null) {
                                Spacer(Modifier.size(8.dp).background(swatch(latest.foundHex), CircleShape)
                                    .border(1.dp, Color.White, CircleShape))
                            }
                        }
                        Text(date.dayOfMonth.toString(), color = if (active) Color.White else HuntPalette.Ink,
                            fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium)
                        Text(if (isToday) "오늘" else "월화수목금토일"[date.dayOfWeek.value - 1].toString(),
                            fontSize = 11.sp, lineHeight = 14.sp, color = if (active) Color.LightGray else HuntPalette.Muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeRecordRow(record: FindRecord, color: ColorItem?, dateOrTime: String, onColor: (ColorItem) -> Unit) {
    val action = if (color == null) Modifier else Modifier.clickable { onColor(color) }
    Panel(action) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            RecordPhoto(record, Modifier.size(60.dp).clip(RoundedCornerShape(10.dp)))
            Column {
                Text(color?.name ?: record.foundHex, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.collection_score, dateOrTime, record.similarityScore), fontSize = 12.sp)
            }
        }
    }
}

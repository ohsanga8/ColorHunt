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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colorhunt.R
import com.example.colorhunt.model.ColorItem
import com.example.colorhunt.model.colorsForTheme
import com.example.colorhunt.model.isComplete
import com.example.colorhunt.ui.HuntViewModel
import com.example.colorhunt.ui.components.ColorGrid
import com.example.colorhunt.ui.components.CollectionProgressMeter
import com.example.colorhunt.ui.components.Panel
import com.example.colorhunt.ui.components.TabPage
import com.example.colorhunt.ui.components.tabBodyPadding
import com.example.colorhunt.ui.theme.swatch

@Composable
internal fun ChallengesScreen(vm: HuntViewModel, onColor: (ColorItem) -> Unit) {
    val found = vm.collectedColorIds
    val colorsById = vm.colorsById
    val active = vm.activeThemes
    val activeIds = active.map { it.themeId }.toSet()
    val archived = vm.themes.filter { theme ->
        theme.themeId !in activeIds && theme.targetColorIds.any { it in found }
    }
    fun selectColor(color: ColorItem) {
        if (color.colorId in found) onColor(color) else vm.start(color)
    }
    val groups = active.groupBy { theme ->
        when {
            theme.isComplete(found) -> "완료"
            theme.targetColorIds.any { it in found } -> "진행 중"
            else -> "진행 전"
        }
    }
    TabPage(stringResource(R.string.challenges_title), "테마는 목표 색을 정할 뿐, 무엇을 찍을지는 자유예요") {
        LazyColumn(modifier = Modifier.testTag("challenge-list"), contentPadding = tabBodyPadding, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            listOf("진행 중","진행 전","완료").forEach { state ->
                val themes = groups[state].orEmpty()
                if (themes.isNotEmpty()) item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(state, fontWeight = FontWeight.Bold)
                        Text("${themes.size}개", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                }
                items(themes,key = { it.themeId }) { theme ->
                    val palette = colorsForTheme(theme, colorsById)
                    Panel {
                        var open by rememberSaveable { mutableStateOf(state == "진행 중" && theme == themes.first()) }
                        Row(Modifier.fillMaxWidth().clickable { open = !open }, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(theme.title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                if (theme.subtitle.isNotBlank()) Text(theme.subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Box(Modifier.size(32.dp).background(MaterialTheme.colorScheme.surface, CircleShape), contentAlignment = Alignment.Center) { Text(if (open) "⌃" else "⌄") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            palette.forEach { color ->
                                val tile = swatch(color.hex).copy(alpha = if (color.colorId in found) 1f else .32f)
                                Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(4.dp)).background(tile).clickable { selectColor(color) }
                                    .semantics { contentDescription = color.name }, contentAlignment = Alignment.Center) {
                                    if (color.colorId in found) Text("✓", color = Color.White)
                                }
                            }
                        }
                        val total = theme.targetColorIds.size
                        val count = theme.targetColorIds.count { it in found }
                        val left = total - count
                        CollectionProgressMeter(count, total)
                        if (count > 0) Text(when {
                            left == 0 -> "완료! 이 테마의 색을 전부 모았어요."
                            left == 1 -> "딱 하나만 더 찾으면 완료!"
                            count >= left -> "절반 넘었어요! ${left}개만 더 찾아요."
                            else -> "좋은 출발이에요! ${left}개 남았어요."
                        }, fontSize = 13.sp)
                        if (open) { Text(theme.description, fontSize = 13.sp); ColorGrid(palette, vm.records, 5, ::selectColor) }
                    }
                }
            }
            if (archived.isNotEmpty()) {
                item { Text(stringResource(R.string.past_themes), fontWeight = FontWeight.Bold) }
                items(archived, key = { it.themeId }) { theme ->
                    Panel {
                        Text(theme.title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        val collected = colorsForTheme(theme, colorsById).filter { it.colorId in found }
                        ColorGrid(collected, vm.records, 5, onColor)
                    }
                }
            }
        }
    }
}

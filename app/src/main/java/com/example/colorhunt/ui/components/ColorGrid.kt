package com.example.colorhunt.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colorhunt.model.ColorItem
import com.example.colorhunt.model.FindRecord
import com.example.colorhunt.ui.theme.swatch

@Composable
internal fun ColorGrid(colors: List<ColorItem>, records: List<FindRecord>, columns: Int, onColor: (ColorItem) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        colors.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                row.forEach { color ->
                    val record = records.firstOrNull { it.colorId == color.colorId }
                    Column(Modifier.weight(1f).clickable { onColor(color) }) {
                        val shape = RoundedCornerShape(10.dp)
                        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(shape).background(swatch(color.hex))) {
                            if (record != null) {
                                RecordPhoto(record, Modifier.fillMaxSize())
                                Box(Modifier.fillMaxSize().border(2.dp, swatch(color.hex), shape))
                            }
                        }
                        Column(Modifier.padding(top = 4.dp)) {
                            Text(color.name, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(color.hex, fontSize = 9.sp, lineHeight = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

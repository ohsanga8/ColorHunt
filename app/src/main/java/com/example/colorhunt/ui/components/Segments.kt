package com.example.colorhunt.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colorhunt.ui.theme.HuntPalette

@Composable
internal fun Segments(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(CircleShape).background(Color.White.copy(alpha = .46f)).border(1.dp, Color.White, CircleShape).padding(3.dp)) {
        labels.forEachIndexed { index, text ->
            Box(Modifier.weight(1f).height(34.dp).clip(CircleShape).background(if (selected == index) Color.White else Color.Transparent).clickable { onSelect(index) }, contentAlignment = Alignment.Center) {
                Text(text, fontSize = 12.sp, maxLines = 1, fontWeight = FontWeight.Bold, color = if (selected == index) HuntPalette.Ink else HuntPalette.Muted)
            }
        }
    }
}

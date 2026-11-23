package com.example.colorhunt.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colorhunt.ui.theme.HuntPalette
import com.example.colorhunt.ui.theme.swatch

@Composable
internal fun CaptureScore(target: String, found: String, score: Int) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        for ((label, hex) in listOf("목표" to target, "발견" to found)) {
            Surface(Modifier.weight(1f), color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(8.dp)) {
                Column(Modifier.padding(8.dp)) {
                    Spacer(Modifier.fillMaxWidth().height(46.dp).background(swatch(hex), RoundedCornerShape(4.dp)))
                    Text(label, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(hex, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                }
            }
        }
        Box(Modifier.size(62.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(progress = { score / 100f }, modifier = Modifier.fillMaxSize(),
                strokeWidth = 5.dp, color = MaterialTheme.colorScheme.onSurface, trackColor = HuntPalette.Line)
            Text("${score}점", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

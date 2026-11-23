package com.example.colorhunt.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.colorhunt.model.ColorItem
import com.example.colorhunt.ui.theme.HuntPalette
import com.example.colorhunt.ui.theme.swatch

@Composable
internal fun HuntNavigationBar(selectedTab: Int, dailyColor: ColorItem?, enabled: Boolean, onSelect: (Int) -> Unit) {
    Row(Modifier.navigationBarsPadding().fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)
        .clip(CircleShape).background(HuntPalette.Ink).height(62.dp).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        listOf("홈", "도감", "헌트", "챌린지", "카드").forEachIndexed { index, label ->
            val active = index == selectedTab
            Box(Modifier.weight(1f).fillMaxHeight().testTag("tab-$index")
                .semantics { contentDescription = label }.clickable(enabled = enabled) { onSelect(index) },
                contentAlignment = Alignment.Center) {
                NavIcon(index, if (active) Color.White else Color.White.copy(alpha = .5f))
                if (index == 2 && dailyColor != null) {
                    Box(Modifier.offset(x = 10.dp, y = (-12).dp).size(8.dp)
                        .background(swatch(dailyColor.hex), CircleShape).border(1.dp, HuntPalette.Ink, CircleShape))
                }
                if (active) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 7.dp)
                    .size(4.dp).clip(CircleShape).background(Color.White))
            }
        }
    }
}

@Composable
private fun NavIcon(index: Int, color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val s = size.width / 24
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(color, Offset(x1*s,y1*s), Offset(x2*s,y2*s), 1.8f*s)
        fun rect(x: Float, y: Float, w: Float, h: Float) = drawRoundRect(color, Offset(x*s,y*s), Size(w*s,h*s),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.4f*s), style = Stroke(1.8f*s))
        when (index) {
            0 -> { line(3f,11f,12f,4f); line(12f,4f,21f,11f); line(5f,10f,5f,21f); line(19f,10f,19f,21f); line(5f,21f,19f,21f); rect(10f,14f,4f,7f) }
            1 -> { rect(3f,4f,7f,17f); line(14f,5f,19f,4f); line(19f,4f,22f,20f); line(22f,20f,16f,21f); line(16f,21f,13f,6f) }
            2 -> { rect(3f,7f,18f,14f); line(7f,7f,9f,3f); line(9f,3f,15f,3f); line(15f,3f,17f,7f); drawCircle(color,4*s,Offset(12*s,14*s),style=Stroke(1.8f*s)) }
            3 -> { line(5f,3f,5f,22f); line(5f,4f,20f,4f); line(20f,4f,16f,9f); line(16f,9f,20f,14f); line(20f,14f,5f,14f) }
            else -> { rect(5f,3f,14f,19f); line(5f,16f,19f,16f) }
        }
    }
}

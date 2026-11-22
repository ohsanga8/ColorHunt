package com.example.colorhunt.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colorhunt.ui.theme.HuntPalette

internal val LocalOpenProfile = compositionLocalOf<() -> Unit> { {} }

@Composable
internal fun TabPage(title: String, subtitle: String? = null, home: Boolean = false, body: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 24.dp).heightIn(min = 48.dp)) {
            Column(Modifier.padding(top = 6.dp, end = 56.dp)) {
                Text(title, Modifier.testTag("tab-title"), fontSize = if (home) 34.sp else 28.sp,
                    lineHeight = if (home) 38.sp else 34.sp, letterSpacing = (-1).sp, fontWeight = FontWeight.Bold)
                if (subtitle != null) Text(subtitle, Modifier.padding(top = 4.dp), fontSize = 12.sp,
                    lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = LocalOpenProfile.current, modifier = Modifier.align(Alignment.TopEnd)
                .size(48.dp).background(Color.White, CircleShape).semantics { contentDescription = "프로필" }) {
                ProfileIcon(HuntPalette.Ink)
            }
        }
        body()
    }
}

internal val tabBodyPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 20.dp)

@Composable
internal fun ProfileIcon(color: Color) {
    Canvas(Modifier.size(22.dp)) {
        drawCircle(color, size.width * .16f, Offset(center.x, size.height * .32f), style = Stroke(1.6.dp.toPx()))
        drawArc(color, 180f, 180f, false, Offset(size.width*.16f,size.height*.56f),
            Size(size.width*.68f,size.height*.54f), style = Stroke(1.6.dp.toPx()))
    }
}

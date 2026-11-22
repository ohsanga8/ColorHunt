package com.example.colorhunt.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colorhunt.ui.theme.HuntPalette

@Composable
internal fun EmptyBox(text: String) { Text(text, Modifier.fillMaxWidth().border(1.dp, HuntPalette.Line, RoundedCornerShape(8.dp)).padding(22.dp), fontSize = 14.sp, color = HuntPalette.Muted) }

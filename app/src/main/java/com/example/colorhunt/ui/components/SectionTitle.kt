package com.example.colorhunt.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun SectionTitle(text: String) { Text(text, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 10.dp), letterSpacing = (-.6).sp) }

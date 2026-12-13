package com.example.colorhunt.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.colorhunt.R
import com.example.colorhunt.model.ColorItem
import com.example.colorhunt.model.FindRecord
import com.example.colorhunt.ui.components.CaptureScore
import com.example.colorhunt.ui.components.RecordPhoto
import com.example.colorhunt.ui.theme.HuntPalette

@Composable
internal fun CollectionCompleteScreen(
    target: ColorItem,
    saved: FindRecord,
    photoCount: Int,
    inChallenge: Boolean,
    onContinue: () -> Unit,
    onViewCollection: () -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Box(contentAlignment = Alignment.BottomCenter) {
                RecordPhoto(saved, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)))
                Text(stringResource(R.string.collection_complete), Modifier.padding(bottom = 14.dp)
                    .background(HuntPalette.Ink, CircleShape).padding(horizontal = 16.dp, vertical = 8.dp), color = Color.White)
            }
        }
        item { CaptureScore(target.hex, saved.foundHex, saved.similarityScore) }
        item { Text("${target.name}의 ${photoCount}번째 사진이에요.") }
        item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onContinue) { Text(stringResource(R.string.continue_capture)) }
            Button(onClick = onViewCollection) { Text(stringResource(if (inChallenge) R.string.view_in_challenges else R.string.view_in_collection)) }
        } }
    }
}

package com.example.colorhunt.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import com.example.colorhunt.ui.components.keepInputVisible
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colorhunt.model.UserProfile
import com.example.colorhunt.model.day
import com.example.colorhunt.model.isComplete
import com.example.colorhunt.model.streak
import com.example.colorhunt.repository.AuthRepository
import com.example.colorhunt.ui.HuntViewModel
import com.example.colorhunt.ui.components.Panel
import com.example.colorhunt.ui.components.ProfileIcon
import com.example.colorhunt.ui.components.Segments
import com.example.colorhunt.ui.theme.swatch

@Composable
internal fun ProfileScreen(vm: HuntViewModel, back: () -> Unit) {
    val authRepo = remember { AuthRepository() }
    var accountInfo by rememberSaveable { mutableStateOf(false) }
    var isLoggedIn by remember { mutableStateOf(authRepo.isLoggedIn()) }
    var currentProfile by remember { mutableStateOf<UserProfile?>(null) }

    LaunchedEffect(accountInfo) {
        if (!accountInfo) {
            isLoggedIn = authRepo.isLoggedIn()
            currentProfile = if (isLoggedIn) {
                authRepo.getCurrentUserProfile().getOrNull()
            } else {
                null
            }
        }
    }

    if (accountInfo) {
        ProfileAccountScreen(
            accent = swatch(vm.dailyColor?.hex ?: "#E5533D"),
            onBack = { accountInfo = false },
            onAuthChanged = { vm.reloadRecords() }
        )
        return
    }

    val ids = vm.collectedColorIds
    val done = vm.themes.count { t -> t.isComplete(ids) }
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = back) { Text("‹", fontSize = 28.sp) }
                Text("프로필", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
        }
        item {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(
                        Modifier.size(64.dp).background(swatch(vm.dailyColor?.hex ?: "#E5533D"), CircleShape),
                        contentAlignment = Alignment.Center
                    ) { ProfileIcon(Color.White) }
                    Column {
                        if (isLoggedIn) {
                            Text(
                                text = currentProfile?.nickname?.ifBlank { "컬러 헌터" } ?: "불러오는 중...",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            androidx.compose.foundation.text.BasicTextField(
                                value = vm.nickname,
                                onValueChange = vm::rename,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().keepInputVisible().semantics { contentDescription = "닉네임" },
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                        Text(
                            text = if (isLoggedIn) {
                                val emailPrefix = currentProfile?.email?.takeIf { it.isNotBlank() }?.let { "$it · " } ?: ""
                                "${emailPrefix}클라우드에 기록이 안전하게 저장돼요"
                            } else {
                                "게스트로 둘러보는 중 · 기록은 이 기기에만 저장돼요"
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ProfileStat("모은 색", ids.size, Modifier.weight(1f))
                ProfileStat("사진", vm.records.size, Modifier.weight(1f))
                ProfileStat("연속 일수", streak(vm.records.map { it.day() }.toSet(), vm.today), Modifier.weight(1f))
                ProfileStat("완료 테마", done, Modifier.weight(1f))
            }
        }
        item {
            FilledTonalButton(
                onClick = { accountInfo = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Text(if (isLoggedIn) "내 계정 관리" else "회원가입 · 로그인")
            }
        }
        item {
            Panel {
                Text("화면 모드", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                val modes = listOf("시스템", "라이트", "다크")
                Segments(modes, modes.indexOf(vm.screenMode)) { vm.changeScreenMode(modes[it]) }
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("버전", fontSize = 13.sp)
                    val context = androidx.compose.ui.platform.LocalContext.current
                    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
                    Text(version, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ProfileStat(label: String, value: Int, modifier: Modifier) {
    Surface(
        modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = .60f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surface.copy(alpha = .85f))
    ) {
        Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value.toString(), fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
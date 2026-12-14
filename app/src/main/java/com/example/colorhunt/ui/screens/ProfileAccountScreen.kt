package com.example.colorhunt.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import com.example.colorhunt.ui.components.keepInputVisible
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colorhunt.model.UserProfile
import com.example.colorhunt.repository.AuthRepository
import com.example.colorhunt.ui.theme.HuntPalette
import kotlinx.coroutines.launch

@Composable
internal fun ProfileAccountScreen(
    accent: Color,
    onBack: () -> Unit,
    onAuthChanged: () -> Unit = {}
) {
    val authRepo = remember { AuthRepository() }
    val scope = rememberCoroutineScope()

    var currentProfile by remember { mutableStateOf<UserProfile?>(null) }
    var isCheckingSession by remember { mutableStateOf(authRepo.isLoggedIn()) }
    var page by rememberSaveable { mutableStateOf("welcome") }

    LaunchedEffect(Unit) {
        if (authRepo.isLoggedIn()) {
            currentProfile = authRepo.getCurrentUserProfile().getOrNull()
        }
        isCheckingSession = false
    }

    fun back() {
        if (page == "welcome" || currentProfile != null) onBack() else page = "welcome"
    }
    BackHandler { back() }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = ::back) { Text("‹", fontSize = 28.sp) }
            val title = when {
                currentProfile != null -> "내 계정"
                page == "signup" -> "회원가입"
                page == "login" -> "로그인"
                else -> ""
            }
            if (title.isNotEmpty()) {
                Text(title, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (isCheckingSession) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (currentProfile != null) {
            val profile = currentProfile!!
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        profile.nickname.ifBlank { "컬러 헌터" },
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(profile.email, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text("수집한 고유 색상: ${profile.totalCollected}색", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
            OutlinedButton(
                onClick = {
                    authRepo.signOut()
                    currentProfile = null
                    page = "welcome"
                    onAuthChanged()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("로그아웃")
            }
        } else if (page == "welcome") {
            Box(Modifier.fillMaxWidth().height(132.dp), contentAlignment = Alignment.Center) {
                for ((i, color) in listOf(accent, HuntPalette.Sky, Color(0xFFE9B97A)).withIndex()) {
                    val x = listOf(-60, 60, 0)[i]
                    Box(
                        Modifier
                            .offset(x = x.dp)
                            .rotate(listOf(-8f, 4f, -2f)[i])
                            .background(Color.White, RoundedCornerShape(4.dp))
                            .padding(start = 5.dp, end = 5.dp, top = 5.dp, bottom = 14.dp)
                    ) {
                        Spacer(Modifier.size(64.dp).background(color))
                    }
                }
            }
            Text("일상의 색을\n모아 보세요", fontSize = 32.sp, lineHeight = 37.sp, fontWeight = FontWeight.Bold)
            Text("계정을 연결하면 수집 기록이 클라우드에 안전하게 저장돼요.", fontSize = 13.sp)
            OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) { Text("Google로 계속하기 (준비 중)") }
            Button(onClick = { page = "signup" }, modifier = Modifier.fillMaxWidth()) { Text("이메일로 가입하기") }
            TextButton(onClick = { page = "login" }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("이미 계정이 있나요?  로그인") }
            TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("먼저 둘러볼게요") }
        } else key(page) {
            val signup = page == "signup"
            var name by remember { mutableStateOf("") }
            var email by remember { mutableStateOf("") }
            var password by remember { mutableStateOf("") }
            var isLoading by remember { mutableStateOf(false) }
            var errorMessage by remember { mutableStateOf<String?>(null) }

            val isValid = email.isNotBlank() &&
                    password.length >= 6 &&
                    (!signup || name.isNotBlank()) &&
                    !isLoading

            if (signup) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(12); errorMessage = null },
                    label = { Text("닉네임") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().keepInputVisible()
                )
            }
            OutlinedTextField(
                value = email,
                onValueChange = { email = it; errorMessage = null },
                label = { Text("이메일") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().keepInputVisible()
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; errorMessage = null },
                label = { Text("비밀번호 (6자 이상)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().keepInputVisible(),
                visualTransformation = PasswordVisualTransformation()
            )

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp
                )
            }

            Button(
                onClick = {
                    scope.launch {
                        isLoading = true
                        errorMessage = null
                        val result = if (signup) {
                            authRepo.signUp(email, password, name)
                        } else {
                            authRepo.signIn(email, password)
                        }
                        isLoading = false
                        result.onSuccess { profile ->
                            currentProfile = profile
                            onAuthChanged()
                        }.onFailure { e ->
                            errorMessage = e.localizedMessage ?: "요청에 실패했습니다."
                        }
                    }
                },
                enabled = isValid,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (signup) "가입하고 시작하기" else "로그인")
            }

            TextButton(onClick = { page = if (signup) "login" else "signup" }) {
                Text(if (signup) "이미 계정이 있나요?  로그인" else "아직 계정이 없나요?  가입하기")
            }
        }
    }
}
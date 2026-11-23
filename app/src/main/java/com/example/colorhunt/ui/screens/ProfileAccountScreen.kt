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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colorhunt.ui.theme.HuntPalette

@Composable
internal fun ProfileAccountScreen(accent: Color, onBack: () -> Unit) {
    var page by rememberSaveable { mutableStateOf("welcome") }
    fun back() { if (page == "welcome") onBack() else page = "welcome" }
    BackHandler { back() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = ::back) { Text("‹", fontSize = 28.sp) }
            if (page != "welcome") Text(if (page == "signup") "회원가입" else "로그인", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
        if (page == "welcome") {
            Box(Modifier.fillMaxWidth().height(132.dp), contentAlignment = Alignment.Center) {
                for ((i, color) in listOf(accent, HuntPalette.Sky, Color(0xFFE9B97A)).withIndex()) {
                    val x = listOf(-60, 60, 0)[i]
                    Box(Modifier.offset(x = x.dp).rotate(listOf(-8f, 4f, -2f)[i]).background(Color.White, RoundedCornerShape(4.dp))
                        .padding(start = 5.dp, end = 5.dp, top = 5.dp, bottom = 14.dp)) {
                        Spacer(Modifier.size(64.dp).background(color))
                    }
                }
            }
            Text("일상의 색을\n모아 보세요", fontSize = 32.sp, lineHeight = 37.sp, fontWeight = FontWeight.Bold)
            Text("계정 연동을 준비하고 있어요. 현재 기록은 이 기기에 저장돼요.", fontSize = 13.sp)
            OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) { Text("Google로 계속하기") }
            Button(onClick = { page = "signup" }, modifier = Modifier.fillMaxWidth()) { Text("이메일로 가입하기") }
            TextButton(onClick = { page = "login" }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("이미 계정이 있나요?  로그인") }
            TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("먼저 둘러볼게요") }
        } else key(page) {
            val signup = page == "signup"
            var name by remember { mutableStateOf("") }
            var email by remember { mutableStateOf("") }
            var password by remember { mutableStateOf("") }
            if (signup) OutlinedTextField(name, { name = it.take(12) }, label = { Text("닉네임") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(email, { email = it }, label = { Text("이메일") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(password, { password = it }, label = { Text("비밀번호") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                visualTransformation = PasswordVisualTransformation())
            Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) { Text(if (signup) "가입하고 시작하기" else "로그인") }
            Text("계정 연동 준비 중", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = { page = if (signup) "login" else "signup" }) { Text(if (signup) "이미 계정이 있나요?  로그인" else "아직 계정이 없나요?  가입하기") }
        }
    }
}

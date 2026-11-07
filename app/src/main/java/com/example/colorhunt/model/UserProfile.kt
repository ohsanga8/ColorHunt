package com.example.colorhunt.model

data class UserProfile(
    val uid: String = "",                   // Firebase Auth UID
    val email: String = "",                 // 로그인 이메일
    val nickname: String = "",              // 닉네임
    val totalCollected: Int = 0,            // 총 수집한 고유 색상 수
    val collectedColorIds: List<String> = emptyList() // 수집 완료한 colorId 목록 (도감/테마 달성률 계산용)
)
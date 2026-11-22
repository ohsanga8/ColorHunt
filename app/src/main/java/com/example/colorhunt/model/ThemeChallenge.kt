package com.example.colorhunt.model

data class ThemeChallenge(
    val themeId: String = "",               // 테마 고유 ID (예: "theme_nature")
    val title: String = "",                 // 테마 제목 (예: "Nature Colors")
    val description: String = "",           // 테마 설명
    val thumbnailUrl: String = "",          // 테마 대표 배너 이미지 URL 또는 리소스명
    val targetColorIds: List<String> = emptyList(), // 포함된 목표 colorId 목록
    val subtitle: String = "",
    val active: Boolean = true
)
package com.example.colorhunt.model

data class ColorItem(
    val colorId: String = "",       // 고유 식별자 (예: "sky_blue")
    val name: String = "",          // 표시 이름 (예: "Sky Blue" / "스카이 블루")
    val hex: String = "",           // 목표 색상 HEX 코드 (예: "#87CEEB")
    val category: String = "",      // 색 계열 (예: Red, Blue)
    val collectionGroup: String = "basic" // basic 또는 theme
)
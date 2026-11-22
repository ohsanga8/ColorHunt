package com.example.colorhunt.model

data class FindRecord(
    val findId: String = "",                // 수집 기록 고유 ID (Firestore 문서 ID)
    val uid: String = "",                   // 수집한 사용자 UID
    val colorId: String = "",               // 매칭된 도감 컬러 ID (예: "sky_blue")
    val foundHex: String = "",              // 실제 사진에서 추출된 HEX 코드 (예: "#82CBE8")
    val similarityScore: Int = 0,           // 유사도 점수 (0 ~ 100)
    val localPhotoPath: String = "",        // 기기 내부 캐시/저장소 경로 (오프라인 렌더링용)
    val photoUrl: String = "",              // 팀 서버가 저장한 압축 JPEG 사진 데이터 (Base64)
    val memo: String = "",                  // 사용자 한줄 메모 (공유 카드 캡션용)
    val isPublic: Boolean = false,          // 발견 갤러리 공개 여부
    val createdAt: Long = 0L                // 수집 일시 (System.currentTimeMillis())
)
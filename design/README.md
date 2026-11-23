# ColorHunt 디자인 (Healthcare V3)

프론트엔드 구현용 디자인 자료입니다. 앱 코드(`app/`)와는 별개이며 빌드에 포함되지 않습니다.

## 파일

| 파일 | 내용 |
| --- | --- |
| `ColorHunt_prototype.html` | 실제로 눌러볼 수 있는 웹 프로토타입. 브라우저로 열면 됩니다. |
| `screens/01_home.png` | 홈: 날짜 칩, 오늘의 색 카드, 이번 주 수집, 최근 발견 |
| `screens/02_collection.png` | 색 도감: 모든 / 일일 / 미션 컬렉션 |
| `screens/03_challenges.png` | 테마 챌린지 (테마당 10색) |
| `screens/04_photo.png` | 사진 보기 시트: 카드 만들기 · 사진 추가 · 저장 · 삭제 |
| `screens/05_card.png` | 컬러 카드 만들기 / 공유 |
| `screens/06_camera.png` | 촬영: 닮은 정도 실시간 표시 |
| `screens/07_profile.png` | 프로필 · 설정 |

Figma: https://www.figma.com/design/33hH1Ao4nXJH31i6gYauoO

## 디자인 규칙

- **글꼴**: Noto Sans KR (400 / 500 / 600 / 700 / 800)
- **배경**: 오늘의 색에서 시작해 아래로 연해지는 세로 그라디언트 → `#F4F4F6`
  (날짜 칩을 누르면 그날의 색으로 바뀜)
- **글자색**: 기본 `#111111`, 보조 `#6B6B70`
- **카드**: 반투명 흰색 (흰색 55%) + 흰색 1px 테두리, 모서리 22
- **버튼 · 선택 버튼**: 반투명 흰색 알약 모양 (흰색 72~92%), 테두리 없음.
  선택된 쪽만 흰색 95%. 삭제는 아이콘만 빨간색
- **하단 탭 바**: 검정 알약(`#111111`), 아이콘 5개. 현재 탭은 흰색 + 아래 점
- **진행 바**: 트랙 검정 8%, 채움 `#111111`
- **색 일치 기준**: CIELAB ΔE 기반 닮은 정도 80점 이상이면 수집

## 데이터 모델과 연결

| 화면 요소 | 모델 |
| --- | --- |
| 오늘의 색 | `ColorRepository.getDailyColor()` → `ColorItem` |
| 수집한 사진 · 닮은 정도 | `FindRecord` (`foundHex`, `similarityScore`, `photoUrl`, `memo`) |
| 테마 챌린지 | `ThemeChallenge` |
| 프로필 · 통계 | `UserProfile`, `ColorRepository.getHomeStats()` |

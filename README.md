# PlanIt (플랜잇)

AI 기반 스마트 할 일 관리 Android 앱

## 소개

플랜잇은 AI 기술을 활용한 스마트 할 일 관리 앱입니다. 단순한 할 일 목록 관리를 넘어, 자연어 입력을 통한 일정 자동 생성, 복잡한 일정의 자동 세분화, 우선순위 추천 등 AI 기반의 생산성 향상 기능을 제공합니다.

## 주요 기능

### 기본 기능
- 할 일 추가/수정/삭제
- 캘린더 뷰 (월간/주간)
- 타임라인 뷰
- 카테고리 관리 (색상별 분류)
- 마감일 및 D-day 표시
- 루틴 (반복 일정)
- 집중 타이머
- 일기 기능
- 완료 후기 (별점)
- 통계 (완료율, 연속 달성일)

### AI 기능
- **AI 메모**: 자연어 입력으로 할 일 자동 생성
  - 예: "내일 3시 치과, 금요일까지 보고서 제출" 입력 시 자동 파싱
- **스마트 세분화**: 복잡한 일정을 세부 할 일로 자동 분해
  - 예: "여행 준비"를 항공권 예매, 숙소 예약, 짐 싸기 등으로 분해
- **AI 우선순위 추천**: 오늘의 할 일 최적 순서 추천
- **AI 하루 요약**: 완료 현황 분석 및 격려 메시지

## 기술 스택

| 항목 | 기술 |
|------|------|
| 플랫폼 | Android |
| 언어 | Java |
| 최소 SDK | API 24 (Android 7.0) |
| 타겟 SDK | API 36 |
| 데이터베이스 | Room |
| 네트워크 | Retrofit |
| UI | Material Design 3 |
| AI | Google Gemini 2.5 Flash |

## 프로젝트 구조

```
app/src/main/java/com/example/planit/
├── MainActivity.java
├── TimerActivity.java
├── adapter/
├── api/
├── database/
├── fragment/
├── model/
├── notification/
└── util/
```

## 설정

1. `local.properties` 파일에 Gemini API 키 추가:
```
GEMINI_API_KEY=your_api_key_here
```

2. Android Studio에서 프로젝트 열기

3. Gradle Sync 실행

4. 빌드 및 실행

## 라이선스

MIT License

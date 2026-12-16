# zipkr — 한국 우편번호 찾기

> 도로명, 지번, 건물명으로 우편번호를 찾거나 우편번호로 주소를 조회하는 Android 앱입니다. 한국어와 영어를 지원합니다.

[![개인정보 처리방침](https://img.shields.io/badge/Privacy-Policy-blue)](https://jewan100.github.io/privacy/zipkr/)
[![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](#)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)](#)
[![Jetpack Compose](https://img.shields.io/badge/Compose-Material3-4285F4?logo=jetpackcompose&logoColor=white)](#)

---

## 핵심 기능

| 기능 | 설명 | 관련 ADR |
|---|---|---|
| 한국어 주소 검색 | 도로명, 지번, 건물명을 행정안전부 도로명주소 API로 조회 | — |
| 우편번호 검색 | 다섯 자리 우편번호로 전국에서 주소를 조회하고 도로명과 건물 번호를 크게 표시 | [ADR-0003](docs/decisions/0003-postal-reverse-search-native.md) |
| 최근 본 주소 | 최근 5건을 기기에 저장하고 한 건씩 삭제하거나 삭제 취소 | [ADR-0004](docs/decisions/0004-search-history-favorites-datastore.md) |
| 즐겨찾기 | 목록에서 우편번호를 복사하고 별명을 수정. 별명은 기기에만 저장하며 복사·공유할 때 제외 | [ADR-0004](docs/decisions/0004-search-history-favorites-datastore.md) |
| 앱 언어 | 기기 언어에 맞춰 한국어 또는 영어로 표시. Android 13부터 앱별 언어 설정 지원 | [ADR-0005](docs/decisions/0005-i18n-per-app-language.md) |
| 영문 검색 | 카카오에서 영문 건물명이나 역 이름을 찾은 뒤 행정안전부 API로 주소 조회 | [ADR-0002](docs/decisions/0002-kakao-local-api-en-search.md) |
| 주소 상세 | 우편번호와 도로명주소 복사·공유, 해외 배송용 영문주소 복사, 카카오 지도와 외부 지도 앱 연결 | — |
| 검색어 강조 | 띄어쓰기가 다른 경우에도 주소에서 검색어를 찾아 표시 | — |

---

## 기술 스택

| 영역 | 선택 |
|---|---|
| 언어/UI | Kotlin · Jetpack Compose (Material 3) |
| minSdk / target | 24 (Android 7.0) / 37 (Android 17) |
| DI | Hilt |
| 네트워크 | Retrofit + OkHttp + kotlinx-serialization |
| 영속 저장 | Jetpack DataStore Preferences |
| 분석/안정성 | Firebase Crashlytics + Analytics, Timber |
| 광고 | Google Play Services Ads (AdMob 배너) |
| 외부 API | 행안부 도로명주소 검색 API · Kakao Local API · KakaoMap WebView |

라이브러리 스택의 전체 선정 근거는 [ADR-0001](docs/decisions/0001-android-library-stack.md) 참조.

---

## Provider 아키텍처

```
┌──────────────────┐    한글 keyword     ┌──────────────────────┐
│  SearchViewModel │ ──────────────────► │  JusoAddressProvider │
└────────┬─────────┘                     │  (행안부 API)         │
         │                               └──────────────────────┘
         │ 영문 keyword
         ▼
┌──────────────────────┐  road_address_name  ┌──────────────────────┐
│  KakaoLocalProvider  │ ──────────────────► │  JusoAddressProvider │
│  (POI 매핑)           │                     │  (한글 도로명 → 우편) │
└──────────────────────┘                     └──────────────────────┘
         ▲
         │ 5자리 숫자
         │ (sido 합성 skip)
         │
   raw query
```

- 모든 외부 API는 `Provider` interface로 추상화돼있다 (헌법 §2.2 기술 교체 가능성).
- 영문 검색은 Kakao → 행안부 2-step chain. 한글 입력과 우편번호는 행안부 단독 호출.
- Repository 계층(`SearchAddressUseCase`, `SearchHistoryRepository`)이 UI와 Provider 사이를 매개한다.

---

## 빌드

Android SDK 37.1과 JDK 21에서 검증했다.

### 사전 준비

루트의 `local.properties`에 아래 키들을 채운다. 파일은 `.gitignore`에 등록돼있어 커밋되지 않는다.

```properties
# 필수 — 검색 동작
juso.api.key=YOUR_HAENGAN_KEY
kakao.rest.api.key=YOUR_KAKAO_REST_KEY
kakao.js.api.key=YOUR_KAKAO_JS_KEY

# release 빌드 필수. Play에 연결된 우편번호 앱과 그 앱의 배너 단위를 함께 사용 (debug는 Google 테스트 ID)
admob.app.id=ca-app-pub-...~...
admob.banner.unit.id=ca-app-pub-.../...
```

| 키 | 발급처 | 용도 |
|---|---|---|
| `juso.api.key` | [행정안전부 도로명주소 개발센터](https://business.juso.go.kr/) | 도로명·지번·우편번호 검색 |
| `kakao.rest.api.key` | [Kakao Developers](https://developers.kakao.com/) | 영문 POI keyword 검색 |
| `kakao.js.api.key` | Kakao Developers | 상세 시트 KakaoMap WebView |
| `admob.app.id` / `admob.banner.unit.id` | [AdMob](https://admob.google.com/) | release 배너 광고 |

AdMob에서 Google Play의 `com.inkcat.zipkr`에 연결된 **우편번호** 앱과 **ZIPKR 검색 하단 배너**를 선택한다. 이전 `우편번호(zipkr)` 항목은 기존 설치본에서 사용한다. 출시 빌드는 검색·지도 키 3개가 모두 있어야 하며, 앱 ID와 배너 ID가 승인된 조합과 일치해야 한다. 광고 단위를 교체할 때는 AdMob에서 소속 앱을 확인한 뒤 두 ID를 줄바꿈 하나로 연결한 값(마지막 줄바꿈 제외)의 SHA-256을 `app/build.gradle.kts`에 갱신한다. 디버그 빌드에서 `-Pzipkr.showAds=false`는 광고만 끈다. 스토어 촬영에는 `-Pzipkr.storeScreenshots=true`를 사용해 광고와 시스템 표시줄을 숨기고 자동으로 키보드가 열리지 않게 한다.

### 출시 패키지

Play Console에 등록한 출시 패키지는 `com.inkcat.zipkr`이다. Kotlin 소스의 namespace는 기존 `com.jewan.zipkr`를 유지하지만, 스토어에 올라가는 `applicationId`는 Gradle 기본값으로 `com.inkcat.zipkr`를 사용한다.

Firebase/Crashlytics/Analytics를 쓰려면 Firebase 콘솔에서 Android 앱 패키지 `com.inkcat.zipkr`를 추가하고 새 `app/google-services.json`을 내려받아야 한다. 아직 기존 Firebase 설정으로 로컬 검증을 해야 할 때만 아래처럼 임시 override를 사용한다.

```bash
./gradlew :app:testDebugUnitTest -Pzipkr.applicationId=com.jewan.zipkr
```

### 실행

```bash
# debug 빌드 + 실기기 설치 (헌법 §13.1.5 강제 검증 단계)
./gradlew installDebug

# release 빌드 (서명 키 필요)
./gradlew assembleRelease

# 단위 테스트
./gradlew :app:testDebugUnitTest
```

---

## 프로젝트 구조

```
app/src/main/kotlin/com/jewan/zipkr/
├── data/             # Address, Sido, Repository interface/구현, Provider
│   ├── DataStoreSearchHistoryRepository.kt
│   ├── SearchHistoryRepository.kt
│   └── ...
├── di/               # Hilt 모듈
│   ├── NetworkModule.kt
│   ├── DataModule.kt
│   └── PersistenceModule.kt
├── ui/
│   ├── search/       # SearchScreen, SearchViewModel, SearchUiState
│   ├── detail/       # DetailSheet, DetailHeader, DetailViewModel
│   └── components/   # 재사용 컴포넌트 (HistoryFavoritesPanel, SidoLabels, ...)
└── ...

docs/
├── decisions/        # ADR (의사결정 기록)
├── superpowers/      # 설계 spec + 구현 plan
└── release/          # 출시 준비물 (로컬 보관, gitignore)
```

---

## 문서

- [개발 헌법](../JEWAN_DEV_CONSTITUTION.md) — 코딩 스타일·아키텍처·문서화·테스트·Git/PR 룰
- [ADR (의사결정 기록)](docs/decisions/) — 0001~0005
- [개인정보 처리방침](https://jewan100.github.io/privacy/zipkr/) — Play Console 등록 URL

---

## 라이선스

이 저장소는 형 개인의 인디 앱 양산 공장 표준 적용 사례이며, 별도 오픈소스 라이선스를 부여하지 않는다. 코드 참고는 자유, 재배포 전 [이메일 문의](mailto:hawaii1468@gmail.com).

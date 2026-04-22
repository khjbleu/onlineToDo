# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

---

# OnlineToDo 프로젝트 - Claude Code 설정

## 개발 환경

### 필수 도구
- **JDK**: Java 17 (Windows: `C:\Program Files\Microsoft\jdk-17.0.18.8-hotspot`)
- **Android SDK**: compileSdk 35, minSdk 26, targetSdk 35
- **Docker**: MariaDB 10.11 컨테이너 실행용
- **Shell**: Git Bash (Windows에서 실행)

### 백엔드 (Spring Boot + Kotlin)

**빌드:**
```bash
cd backend
./gradlew build                    # 전체 빌드 (테스트 포함)
./gradlew compileKotlin            # 컴파일만 (테스트 제외)
./gradlew bootJar                  # 실행 가능한 JAR 생성
```

**실행:**
```bash
cd backend
./gradlew bootRun                  # 개발 서버 실행 (src/main/resources에서 application.yml 자동 로드)
docker-compose up -d               # MariaDB 컨테이너 시작 (bootRun 전에 실행)
docker-compose down                # MariaDB 컨테이너 종료
```

**테스트:**
```bash
cd backend
./gradlew test                     # 전체 테스트 실행
./gradlew test --tests "ClassName" # 특정 클래스 테스트
```

**린트/포맷:**
```bash
cd backend
./gradlew ktlintFormat             # Kotlin 코드 포맷팅 (대부분의 스타일 자동 수정)
```

**API 문서:**
- Swagger UI: `http://localhost:8080/swagger-ui.html` (bootRun 실행 중)

### Android (Jetpack Compose + 멀티모듈)

**빌드:**
```bash
cd android
./gradlew build                    # 전체 빌드 (테스트 포함)
./gradlew assembleDebug            # Debug APK 생성
./gradlew assembleRelease          # Release APK 생성 (서명 필요)
```

**실행 (에뮬레이터/실기기):**
```bash
cd android
./gradlew :app:installDebug        # Debug APK 설치 및 실행
```

**테스트:**
```bash
cd android
./gradlew test                     # 단위 테스트 실행
./gradlew connectedAndroidTest     # 기기/에뮬레이터 테스트 (Instrumented tests)
```

**린트/정적 분석:**
```bash
cd android
./gradlew lint                     # Android Lint 분석
./gradlew ktlintCheck              # Kotlin 코드 스타일 검사
./gradlew ktlintFormat             # 코드 자동 포맷팅
```

---

## 고수준 아키텍처

### 프로젝트 구조

```
onlineToDo/
├── backend/                        # Spring Boot + Kotlin + MariaDB
│   ├── src/main/kotlin/com/onlinetodo/
│   │   ├── auth/                  # 인증 (JWT, 소셜 로그인)
│   │   ├── todo/                  # Todo CRUD
│   │   ├── team/                  # 팀 협업 기능
│   │   ├── notification/          # FCM 푸시 알림
│   │   └── file/                  # 파일 업로드
│   ├── src/main/resources/
│   │   ├── application.yml        # 데이터베이스, JWT, 파일 업로드 설정
│   │   └── schema.sql             # MariaDB 스키마
│   └── docker-compose.yml         # MariaDB 컨테이너 설정
│
├── android/                        # Jetpack Compose + 12개 모듈 구조
│   ├── app/                       # 메인 앱 (Navigation, Notification, Sync)
│   ├── core/
│   │   ├── model/                 # 데이터 클래스 (공유)
│   │   ├── data/                  # Repository 패턴 구현
│   │   ├── database/              # Room 로컬 캐시
│   │   ├── network/               # Retrofit HTTP 클라이언트
│   │   └── common/                # 유틸리티, 상수, 확장 함수
│   ├── feature/                   # 기능별 독립 모듈
│   │   ├── auth/                  # 로그인, 회원가입, 소셜 로그인
│   │   ├── home/                  # Todo 목록
│   │   ├── tododetail/            # Todo 상세, 편집, 삭제
│   │   ├── calendar/              # 캘린더 뷰
│   │   ├── team/                  # 팀 관리
│   │   └── settings/              # 사용자 설정
│   └── widget/                    # Android App Widget (홈화면 Todo 위젯)
│
└── docs/                          # 설계, 분석 문서
```

### 핵심 아키텍처 패턴

#### Backend (Spring Boot)
- **Authentication**: JWT (Access 30분, Refresh 14일)
- **Database**: MariaDB (schema.sql로 자동 초기화)
- **API**: RESTful endpoints (OpenAPI/Swagger 문서화)
- **Layering**: Controller → Service → Repository → JPA Entity
- **Social Login**: Google, Naver, Kakao (스텁 구현 완료, 검증 로직 미완성)

#### Android (Compose)
- **DI**: Hilt (Module, ViewModel, Repository 주입)
- **UI Framework**: Jetpack Compose (선언형 UI)
- **Navigation**: Compose Navigation (app/ui/OnlineToDoNavHost.kt)
- **Data Layer**:
  - Repository 패턴 (core/data에서 API + 로컬 캐시 통합)
  - Room 데이터베이스 (오프라인 지원)
  - Retrofit HTTP 클라이언트
- **State Management**: ViewModel + StateFlow
- **Notifications**:
  - FCM (Firebase Cloud Messaging)
  - AlarmReceiver (로컬 알림 스케줄)
  - WorkManager (백그라운드 동기화)
- **App Widget**: 홈화면 Todo 위젯 (TodoWidget.kt, TodoWidgetUpdater.kt)

### 데이터 흐름

**API 요청 흐름:**
```
Compose UI → ViewModel → Repository → Retrofit/API → Backend
                      ↓
                   Room DB (캐시)
```

**푸시 알림 흐름:**
```
Backend → FCM → TodoFirebaseMessagingService →
  NotificationScheduler (AlarmReceiver) → 사용자 알림
```

**App Widget 업데이트:**
```
백그라운드 동기화 (SyncWorker) → TodoWidgetUpdater → 홈화면 위젯 새로고침
```

---

## 주요 파일 및 설정

### Backend 설정
- `application.yml`: 데이터베이스 URL, JWT 키, 파일 업로드 경로
  - `jwt.secret`: 기본값은 개발용 (프로덕션에서는 환경 변수로 교체)
  - `file.upload-dir`: 파일 업로드 저장 위치 (기본값: `./uploads`)

### Android 설정
- **BASE_URL** (backend 서버 주소):
  - `android/core/network/src/main/kotlin/.../di/NetworkModule.kt`에서 설정
  - 에뮬레이터: `http://10.0.2.2:8080/`
  - 실기기: `http://{YOUR_PC_IP}:8080/`
  - 자동 감지 로직 포함 (emulator 감지 후 자동 선택)

- **Firebase 설정**:
  - `app/google-services.json`: 플레이스홀더 파일 (Firebase 콘솔에서 실제 파일 다운로드 필요)
  - FCM 토큰 자동 수집 (TodoFirebaseMessagingService.kt)

- **알림 권한**: Android 13+ API 33 이상에서 `POST_NOTIFICATIONS` 권한 요청 필요

---

## MCP Servers (Model Context Protocol)

### NotebookLM MCP
NotebookLM과의 통합으로 문서 분석, 요약, 인사이트 추출 기능 제공

```
[mcp]
notebooklm = "npx notebooklm-mcp@latest"
```

**설치 상태:** ✅ 이미 설치됨 (v1.1.0)

**인증:** 자동 처리됨 (Chrome 브라우저 프로필 사용)
- Chrome에 Google 계정 로그인 필요
- 저장 위치: `%APPDATA%\notebooklm-mcp` (자동 관리)

**수동 인증 (필요시):**
```bash
# 첫 설정 또는 문제 발생 시
npx notebooklm-mcp@latest --setup-auth

# 다른 Google 계정으로 전환
npx notebooklm-mcp@latest --re-auth
```

---

## NotebookLM MCP 활용 방안

### 🎯 주요 활용 시나리오

#### 1️⃣ **API 문서 분석 & 설계**
- **용도**: Backend API 명세서 자동 분석, 엔드포인트 목록 추출, 데이터 모델 파악
- **실행 예**:
  ```
  "노트북LM으로 schema.sql을 분석해서 데이터베이스 구조를 요약해줘"
  "TodoDto와 Todo 엔티티의 필드 매핑을 NotebookLM으로 검증해"
  ```

#### 2️⃣ **요구사항 & 설계 문서 종합**
- **용도**: 분산된 문서들을 한곳에 모아 전체 프로젝트 구조 파악
- **실행 예**:
  ```
  "현재 docs/ 폴더의 모든 설계 문서를 NotebookLM으로 종합해서 아키텍처 개요를 만들어"
  "백엔드와 안드로이드의 인터페이스 정의 문서를 NotebookLM으로 매칭시켜"
  ```

#### 3️⃣ **코드 리뷰 & 품질 검증**
- **용도**: 대규모 코드 변경사항 분석, 일관성 검증, 리팩토링 제안
- **실행 예**:
  ```
  "안드로이드 12개 모듈의 의존성 구조를 NotebookLM으로 분석해"
  "현재 코드의 네이밍 컨벤션을 NotebookLM으로 검증하고 불일치 항목 찾아"
  ```

#### 4️⃣ **테스트 케이스 전략 수립**
- **용도**: 비즈니스 요구사항과 코드를 분석해 테스트 시나리오 생성
- **실행 예**:
  ```
  "사용자 인증 흐름(JWT, Social 로그인) 관련 문서를 NotebookLM으로 분석해서 테스트 케이스 제안해"
  "Team 기능의 협업 로직을 NotebookLM으로 분석하고 엣지 케이스 찾아"
  ```

#### 5️⃣ **기술 부채 & 마이그레이션 계획**
- **용도**: 레거시 코드, 미완성 기능, TODO 항목들을 전체 맥락에서 분석
- **실행 예**:
  ```
  "백엔드 소셜 로그인 검증 로직과 안드로이드 구현의 차이를 NotebookLM으로 분석해"
  "DataStore 저장 미완성 항목들을 NotebookLM으로 종합해서 우선순위 매겨"
  ```

#### 6️⃣ **프로젝트 온보딩 & 문서화**
- **용도**: 신규 팀원이나 컨텍스트 손실 시 전체 프로젝트 이해도 빠르게 회복
- **실행 예**:
  ```
  "이 프로젝트의 전체 구조를 NotebookLM으로 분석해서 신규 개발자 온보딩 문서 작성해"
  "6개월 뒤 돌아왔을 때를 대비해 현재 상태를 NotebookLM으로 스냅샷 만들어"
  ```

---

## 🛠️ 주요 도구 (16개 활성화)

### 핵심 도구
| 도구 | 설명 |
|------|------|
| **ask_question** | NotebookLM + Gemini 2.5로 질문 응답 (RAG 기반) |
| **add_notebook** | 웹/파일을 NotebookLM 노트북으로 생성 |
| **list_notebooks** | 라이브러리의 모든 노트북 목록 |
| **search_notebooks** | 키워드로 노트북 검색 |
| **select_notebook** | 기본 노트북 설정 |

### 관리 도구
| 도구 | 설명 |
|------|------|
| **list_sessions** | 활성 세션 목록 (최대 10개, 15분 타임아웃) |
| **reset_session** | 세션 초기화 (새로운 대화 시작) |
| **close_session** | 세션 종료 |
| **get_health** | 서버 상태 & 인증 상태 확인 |

---

## 📋 사용 가이드

### 기본 사용법
```bash
# 단일 파일 분석
claude ... "schema.sql을 NotebookLM으로 분석해서..."

# 다중 파일 분석
claude ... "MainActivity.kt, HomeViewModel.kt, HomeScreen.kt를 NotebookLM으로 종합 분석해"

# 폴더 단위 분석
claude ... "android/core/data 모듈의 모든 파일을 NotebookLM으로 분석해"
```

### 🚀 언제 사용할까?
✅ **좋은 경우**:
- 100+ 줄 이상 긴 문서/코드 분석
- 3개 이상 파일의 연관성 파악
- 전체 아키텍처/설계 이해 필요
- 패턴/일관성 검증

❌ **피해야 할 경우**:
- 간단한 버그 수정 (과도함)
- 단일 함수 이해 (직접 읽기가 빠름)
- 실시간 상호작용 필요 (일회성 분석)

---

## 🔧 설정 환경

| 항목 | 값 |
|------|-----|
| **OS** | Windows 11 |
| **Shell** | Git Bash |
| **Node.js** | 기본값 (npx 사용) |
| **프로젝트** | Android 멀티모듈 + Spring Boot Backend |

---

## 📝 프로젝트 특이사항

### 분석 대상 주요 디렉토리
```
onlineToDo/
├── android/
│   ├── app/                    # 메인 앱
│   └── core/, feature/, widget/  # 12개 모듈
├── backend/                    # Spring Boot + Kotlin
├── docs/                       # 설계/분석 문서
└── CLAUDE.md                   # 이 파일
```

### NotebookLM과 잘 어울리는 문서들
- `docs/02-design/` - 설계 문서
- `backend/src/main/resources/schema.sql` - DB 스키마
- `android/settings.gradle.kts` - 모듈 구조
- 주요 비즈니스 로직 파일들 (ViewModel, Service, Repository)

---

## 💡 팁

1. **첫 번째 사용**: `"이 프로젝트 전체를 NotebookLM으로 분석해줄래? 구조, 기술스택, 진행상황 포함"`
2. **정기적 스냅샷**: 주/월 단위로 `"현재 진행 상황을 NotebookLM으로 요약해줘"`
3. **협업 문서화**: PR/커밋 전에 `"변경사항을 NotebookLM으로 문서화해"`
4. **아키텍처 검증**: 큰 리팩토링 전에 `"현재 구조를 NotebookLM으로 분석하고 개선안 제시해"`

---

## 향후 MCP 추가 계획
- Google Drive MCP (설계 문서 통합)
- GitHub MCP (PR/Issue 자동 분석)
- Firebase MCP (로그 분석)

---

**마지막 업데이트**: 2026-03-04
**NotebookLM MCP 버전**: latest (npx에서 자동 관리)

---

## 일반적인 개발 워크플로우

### 1. 새 기능 개발 (Backend)
```bash
# 1. DB 스키마 변경 필요시 schema.sql 수정
# 2. JPA Entity 및 Repository 추가
# 3. Service 로직 구현
# 4. Controller 엔드포인트 추가
# 5. 테스트
cd backend
docker-compose up -d            # DB 시작
./gradlew bootRun              # 개발 서버 실행
./gradlew test                 # 테스트 실행
```

### 2. 새 기능 개발 (Android)
```bash
# 1. core/model에 데이터 클래스 추가 (필요시)
# 2. core/network에서 API 인터페이스 정의 (Retrofit)
# 3. core/data에서 Repository 구현 (API + Room DB)
# 4. feature/*/에서 ViewModel 및 Compose UI 구현
# 5. 테스트
cd android
./gradlew :app:installDebug    # 빌드 및 설치
./gradlew test                 # 단위 테스트
./gradlew connectedAndroidTest # 기기 테스트 (에뮬레이터/실기기 필요)
```

### 3. 모듈 간 의존성 추가
- feature 모듈은 core 모듈만 의존
- core 모듈들은 서로 의존 가능하나 순환 의존 금지
- app 모듈은 모든 core, feature, widget 의존

### 4. API 통합 (Backend ↔ Android)
```bash
# 1. Backend: application.yml의 포트 확인 (기본 8080)
# 2. Android: NetworkModule에서 BASE_URL 설정
# 3. Backend: ./gradlew bootRun
# 4. Android: ./gradlew :app:installDebug
# 5. Logcat에서 API 호출 로그 확인
```

---

## 디버깅 팁

### Backend
- **Swagger UI**: `http://localhost:8080/swagger-ui.html`에서 API 테스트
- **Logback**: `application.yml`에서 로그 레벨 조정 가능
- **Database**: MariaDB 컨테이너에 접속
  ```bash
  docker exec -it onlinetodo-mariadb mysql -u todouser -p onlinetodo
  ```
- **JPA Query Log**: `spring.jpa.properties.hibernate.format_sql: true`로 SQL 로깅

### Android
- **Logcat**: Android Studio 또는 `adb logcat` 명령어
- **Database 확인**: `adb shell` → `sqlite3` (Room DB)
- **Shared Preferences**: DevTools 또는 Android Studio 내 Database Inspector
- **Network Interceptor**: Retrofit 로깅 설정 (NetworkModule)
- **Firebase 테스트**: Firebase Console → Cloud Messaging에서 푸시 테스트

---

## 알려진 미완성 항목

- **소셜 로그인**: 인증 흐름 구현 완료, 백엔드 검증 로직 미완성
  - `backend/src/main/.../auth/service/AuthService.kt`: `verifyGoogleToken`, `verifyNaverToken`, `verifyKakaoToken` 스텁
- **Firebase**: `app/google-services.json` 플레이스홀더 (실제 Firebase 프로젝트 필요)
- **알림 설정 저장**: SettingsViewModel의 토글이 메모리만 변경 (DataStore 저장 미구현)

# OnlineToDo 프로젝트 - Claude Code 설정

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

**마지막 업데이트**: 2026-03-02
**NotebookLM MCP 버전**: latest (npx에서 자동 관리)

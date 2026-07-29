# 출퇴근 관리 앱 기획 및 설계서

> 작성일: 2026-07-29
> 버전: v0.1 (초안)
> 대상 플랫폼: Android, iOS (크로스플랫폼)

---

## 1. 개요

### 1.1 배경 및 목적
여러 사업장(사이트)을 운영하는 조직에서, 직원이 별도의 조작 없이 **위치 기반으로 자동 출퇴근이 기록**되고, 관리자는 **사업장별 근무 조건을 설정**하며, 직원의 **출장 신청을 승인/반려**할 수 있는 근태관리 앱을 만든다.

### 1.2 핵심 요구사항 요약
| # | 요구사항 |
|---|---|
| 1 | 관리자가 여러 사업장(사이트)을 등록/관리하며, 직원마다 소속 사이트가 다를 수 있다 |
| 2 | 직원이 소속 사이트 근처에 접근하면 자동으로 **출근**이 기록된다 |
| 3 | 직원이 퇴근 반경을 벗어나면 자동으로 **퇴근**이 기록된다 (퇴근 반경은 출근 반경보다 커야 함) |
| 4 | 직원이 **출장 신청**을 하면 관리자가 **결재(승인/반려)**할 수 있다 |
| 5 | 출퇴근 인정 시간(근무시간, 지각/조퇴 기준 등)은 **사이트별로 설정**할 수 있다 |
| 6 | Android, iOS 양쪽에서 모두 동작해야 한다 |

### 1.3 용어 정의
- **사이트(Site)**: 사업장/근무지 1곳. 위경도 좌표 + 출근/퇴근 반경 + 근무시간 정책을 가짐
- **지오펜스(Geofence)**: 특정 좌표를 중심으로 한 가상의 경계. 진입(Enter)/이탈(Exit) 이벤트 발생
- **출근 반경(Check-in radius)**: 이 반경에 진입하면 출근으로 인정하는 좁은 반경 (예: 100~150m)
- **퇴근 반경(Check-out radius)**: 이 반경을 벗어나야 퇴근으로 인정하는 넓은 반경 (예: 250~400m). 출근 반경보다 커야 GPS 오차로 인한 오탐(반경 경계에서 왔다갔다) 방지 가능
- **출장(Business Trip)**: 사전 신청 후 관리자 승인 시, 해당 기간 동안 지오펜스 기반 결근/지각 판정을 적용하지 않음

### 1.4 개발 범위(Scope)

시중 근태관리 SaaS(예: 리스너 등)는 휴가/급여/전자계약/메시지/마감관리/리포트/데스크탑앱/보안 등 매우 넓은 관리자 기능을 포함하지만, 본 프로젝트는 **1차적으로 "출퇴근" 도메인에만 집중**한다.

**포함 (In Scope)**
- 사이트(사업장) 등록/관리 및 사이트별 출근·퇴근 반경, 근무시간 설정
- 직원-사이트 배정
- 지오펜스 기반 자동 출퇴근 기록
- 수동 출퇴근 요청/승인 (예외 보정용)
- 출장 신청 및 결재(승인/반려)
- 근태 이력 조회(직원용) / 근태 현황 조회(관리자용) — 조회와 출퇴근 기록 확정에 필요한 최소 범위

**제외 (Out of Scope, 추후 별도 논의)**
- 휴가 관리(연차/반차 신청, 휴가 발생 규칙 등)
- 급여 관리
- 전자계약
- 사내 메시지 기능
- 마감 관리(급여/근태 마감 프로세스)
- 리포트 고도화(스냅샷 템플릿, 표준화 규칙 등)
- 데스크탑(PC) 앱, SSO/보안 고급 옵션

> 관리자 화면도 위 "포함" 범위에 필요한 최소 기능(사이트 관리, 직원 배정, 출장 결재, 근태 현황 조회)만 우선 구현한다. 이후 필요 시 별도 기획을 거쳐 확장한다.

---

## 2. 사용자 역할

### 2.1 직원 (Employee)
- 앱을 백그라운드에 두면 자동으로 출퇴근 기록
- 근태 이력 조회 (본인 것만)
- 출장 신청, 신청 상태 확인
- 자동 인식 실패 시 수동 출퇴근 요청(사유 입력 → 관리자 승인 필요)

### 2.2 관리자 (Admin)
- 사업장(사이트) 등록/수정/삭제, 사이트별 근무 정책 설정
- 직원-사이트 배정 (직원별 소속 사이트 지정, 겸직/임시 배정 지원)
- 출장 신청 승인/반려
- 전 직원 근태 현황 조회, 통계/리포트, 엑셀 내보내기
- 수동 출퇴근 요청 승인/반려
- 근태 기록 직접 수정 (감사 로그 남김)

### 2.3 (선택) 조직 구조 확장
- 회사(Company) > 사이트(Site) > 부서(Department) > 직원(Employee) 계층을 두면 다중 법인/다중 지사 SaaS로 확장 가능. MVP에서는 단일 회사 + 다중 사이트로 시작.

---

## 3. 핵심 기능 명세

### 3.1 사업장(사이트) 관리
관리자가 사이트를 등록할 때 설정하는 항목:

| 필드 | 설명 | 예시 |
|---|---|---|
| 이름/주소 | 사이트 식별 정보 | "본사", "판교 지사" |
| 위도/경도 | 지도에서 핀 찍기 또는 주소 검색으로 지정 | 37.xxx, 127.xxx |
| 출근 반경 (m) | 자동 출근 판정 반경 | 100m |
| 퇴근 반경 (m) | 자동 퇴근 판정 반경 (출근 반경보다 커야 함, 저장 시 서버에서 검증) | 300m |
| 근무 요일 | 월~금 등 요일별 근무 여부 | 월,화,수,목,금 |
| 근무 시작/종료 시각 | 사이트별 표준 근무시간 | 09:00 ~ 18:00 |
| 지각 인정 유예시간 | 몇 분까지 지각 처리 안 할지 | 10분 |
| 조기퇴근 기준 | 몇 분 일찍 나가면 조퇴 처리할지 | 30분 |
| 시간대(Timezone) | 해외 사이트 대비 | Asia/Seoul |
| 사용 여부 | 비활성화 시 신규 배정 불가 | on/off |

- 사이트는 여러 개 등록 가능하며, 직원은 **1개 이상의 소속 사이트**를 가질 수 있음 (기본은 1개, 파견/겸직 대비 N:M 관계로 설계).
- 앱은 로그인 시 자신에게 배정된 사이트 목록만 받아 지오펜스를 등록한다 (전체 사이트를 다 감시하지 않음 → 배터리/iOS 지오펜스 개수 제한 대응, 3.3절 참고).

### 3.2 지오펜스 기반 자동 출퇴근

**동작 원리**
1. 직원 로그인 시, 배정된 사이트들의 좌표 + 출근/퇴근 반경을 서버에서 받아 OS 지오펜스 API에 등록
2. 출근 반경 진입(Enter) 이벤트 발생 → "출근 확인 중" 상태로 전환 → 일정 시간(dwell, 예: 3분) 이상 반경 내 체류 확인 후 서버에 출근 기록 전송
3. 이미 출근한 직원이 퇴근 반경 이탈(Exit) 이벤트 발생 → 일정 시간(예: 5분) 이상 반경 밖에 머무는 것을 확인 후 퇴근 기록 전송
4. 출근/퇴근 반경 사이 영역은 "정상 근무 중"으로 간주 (출근 반경을 벗어나도 퇴근 반경 안이면 이벤트 없음) → 건물 내 이동, 반경 경계 근처에서의 GPS 흔들림으로 인한 오탐 방지

**반경 이력(Hysteresis) 설계 근거**
- GPS는 실외에서도 수십 m 오차가 흔함. 출근/퇴근 반경을 동일하게 두면 경계선에서 진입/이탈이 반복되며 출퇴근이 여러 번 찍히는 문제 발생
- 출근 반경(좁게) < 퇴근 반경(넓게) 구조 + dwell time(체류 확정 시간) 조합으로 오탐률을 낮춤
- 서버 측에서도 "직전 이벤트와 5분 이내 반대 이벤트"는 노이즈로 판단해 자동 보정하는 로직을 둠 (디바운스)

**예외 처리**
- GPS 신호가 약한 실내(지하 사무실 등): 관리자가 사이트에 Wi-Fi SSID 또는 BLE 비콘을 보조 신호로 추가 등록 가능(2차 옵션, MVP 이후)
- 지오펜스 이벤트가 아예 발생하지 않은 경우(권한 거부, 위치 꺼짐 등): 근태 상태 "미확인"으로 남고, 직원이 수동 출퇴근 신청 → 관리자 승인 절차로 보정
- 하루 동안 여러 번 진입/이탈이 발생해도, 그날의 "최초 출근"과 "최종 퇴근"만 근태 기록으로 확정

### 3.3 지오펜싱 플랫폼별 제약과 전략 (중요)

| 항목 | Android | iOS |
|---|---|---|
| API | `GeofencingClient` (Fused Location) | `CLLocationManager` region monitoring |
| 동시 모니터링 가능 지오펜스 수 | 앱당 100개 | 앱당 **20개** (전체 앱 합산 아님, 앱 단위) |
| 백그라운드 정확도 | 비교적 자유로움(포그라운드 서비스 병행 시 안정적) | OS가 배터리 절약을 위해 이벤트 지연시키는 경우 있음 |
| 필요 권한 | `ACCESS_FINE_LOCATION` + `ACCESS_BACKGROUND_LOCATION` (Android 10+) | `Always` 위치 권한 (`NSLocationAlwaysAndWhenInUseUsageDescription`) |
| 재부팅/앱 종료 후 지속성 | `BOOT_COMPLETED` 리시버로 재등록 필요 | OS가 자동으로 재등록 유지 (region monitoring은 앱 종료돼도 유지됨) |

**대응 전략**
- 직원 1인당 배정 사이트 수는 통상 소수(1~3개)이므로 20개 제한은 실사용에서는 문제되지 않음. 다만 "여러 사이트 겸직 가능"이라는 요구사항이 있으므로, 만약 한 직원이 매우 많은 사이트에 배정되는 예외 케이스를 대비해 **"현재 위치 기준 가까운 N개 사이트만 동적으로 모니터링"**하는 로직을 앱에 둔다.
- 출근 반경과 퇴근 반경은 **서로 다른 두 개의 지오펜스로 등록**한다 (같은 좌표, 다른 반경). iOS 20개 제한을 고려하면 사이트 1곳당 지오펜스 2개(출근/퇴근) 소비 → 겸직 사이트는 최대 10곳까지 안전하게 커버 가능.
- Android는 지오펜스 안정성을 높이기 위해 Foreground Service(포그라운드 알림 상시 표시)를 병행 권장. 단, 이는 사용자에게 상시 알림이 뜨는 트레이드오프가 있으므로 UX상 "출퇴근 자동 인식이 켜져 있습니다" 형태의 저자극 알림으로 설계.
- iOS는 region monitoring이 앱이 종료되어도 OS 레벨에서 유지되고, 이벤트 발생 시 앱을 백그라운드로 깨워주므로 별도 상시 프로세스가 필요 없음. 다만 이벤트 도착이 수 분 지연될 수 있음을 감안해 dwell time 로직에 여유를 둔다.

### 3.4 출장 신청 / 결재

**상태 흐름**
```
[작성] → [승인대기] → [승인] or [반려]
```

- 직원이 출장 신청: 기간(시작일~종료일), 목적지, 사유 입력
- 관리자에게 푸시 알림 발송 → 승인/반려 처리 (반려 시 사유 입력)
- 승인된 출장 기간에는:
  - 해당 직원의 지오펜스 판정을 "출장 모드"로 전환 (사이트 밖에 있어도 결근/지각으로 표시하지 않음)
  - 근태 이력에는 "출장"으로 표시
  - 출장 중에도 다른 사이트 지오펜스에 진입하면 정상 출근으로 별도 인식 가능(예: 출장 중 본사 잠시 방문)
- 결재선은 MVP에서는 "직속 관리자 1인 승인"으로 단순화, 추후 다단계 결재로 확장 가능하도록 데이터 모델에 결재자 목록을 배열로 설계

### 3.5 근태 조회 및 리포트
- 직원: 캘린더 뷰로 본인의 출근/퇴근 시각, 지각/조퇴/결근/출장 상태 확인
- 관리자: 사이트별/직원별 근태 현황 대시보드, 기간별 통계(지각 횟수, 총 근무시간 등), 엑셀/CSV 내보내기
- 모든 자동 기록은 원본 GPS 로그(위경도, 정확도, 이벤트 시각)를 함께 저장해 관리자가 필요 시 근태 기록 수정 시 근거로 활용 (수정 시 감사 로그 필수)

### 3.6 알림
- 직원: 출근/퇴근 자동 인식 완료, 출장 신청 승인/반려 결과, 근태 이상(예: 미체크아웃) 알림
- 관리자: 출장 신청 접수, 수동 출퇴근 승인 요청, 특정 직원 장시간 미출근 알림

---

## 4. 비기능 요구사항

| 항목 | 내용 |
|---|---|
| 배터리 | 지오펜싱 API는 OS 저전력 위치 배치 처리를 사용하므로 상시 GPS 폴링 대비 배터리 소모 적음. 폴링 방식(주기적 위치 조회) 대신 반드시 OS geofence 이벤트 기반으로 구현 |
| 오프라인 대응 | 이벤트 발생 시 네트워크가 없으면 로컬 큐에 저장 후 재연결 시 서버 동기화 |
| 정확도 | 출근 반경 최소 50m 이상 권장 (도심 GPS 오차 감안), 반경은 사이트별로 관리자가 조정 가능 |
| 개인정보/보안 | 위치정보는 최소 수집 원칙, 근무시간 외 위치는 수집하지 않음(지오펜스 이벤트만 트리거, 상시 위치 추적 아님) |
| 다국어/시간대 | 사이트별 timezone 저장, 해외 사업장 대비 |
| 가용성 | 백엔드는 기존 조직 인프라(Spring Boot + MariaDB/PostgreSQL) 재사용 가능하도록 설계 |

---

## 5. 시스템 아키텍처

### 5.1 전체 구성

```mermaid
flowchart LR
    subgraph Client["모바일 앱 (Android/iOS)"]
        UI[UI 화면]
        GEO[지오펜스 매니저]
        LOCAL[(로컬 캐시/큐)]
    end

    subgraph OS["OS 위치 서비스"]
        AND[Android Geofencing API]
        IOS[iOS CoreLocation Region Monitoring]
    end

    subgraph Server["백엔드 서버"]
        API[REST API]
        DB[(RDBMS)]
        PUSH[푸시 알림 서비스]
    end

    UI --> GEO
    GEO --> AND
    GEO --> IOS
    AND -- Enter/Exit 이벤트 --> GEO
    IOS -- Enter/Exit 이벤트 --> GEO
    GEO -- 출퇴근 기록 전송 --> LOCAL
    LOCAL -- 동기화 --> API
    API --> DB
    API --> PUSH
    PUSH -- FCM/APNs --> Client
```

### 5.2 클라이언트 기술 스택

Android/iOS 동시 지원이 핵심 조건이므로 아래 옵션을 비교한다.

| 옵션 | 장점 | 단점 | 비고 |
|---|---|---|---|
| **Flutter** (권장) | 단일 코드베이스로 UI 100% 공유, 지오펜스는 플랫폼 채널로 각 OS 네이티브 API 직접 제어 가능, 생산성 높음 | 지오펜싱은 서드파티 플러그인 품질 편차 있어 직접 플랫폼 채널 구현 권장 | 신규 앱이므로 처음부터 단일 스택 선택이 유리 |
| React Native | 생태계 크고 인력 확보 쉬움 | 지오펜싱 네이티브 모듈 연동 복잡도는 Flutter와 유사 | |
| Kotlin Multiplatform (KMP) | 비즈니스 로직만 공유, UI는 각 플랫폼 네이티브(Compose/SwiftUI)로 최고 품질 UX 가능 | 개발 리소스 2배(양쪽 UI 별도), 팀에 iOS 네이티브 인력 필요 | 기존 onlineToDo가 Kotlin 기반이라 코드 재사용 여지는 있으나 신규 앱 성격상 과함 |
| 완전 네이티브(Kotlin+Swift 각각) | 최고의 안정성/성능, 지오펜스 API 제약 대응 가장 정교함 | 개발/유지보수 비용 2배 | 팀 규모가 크지 않다면 비권장 |

**결론(권장안): Flutter**
- UI/비즈니스 로직 단일화로 초기 개발 속도와 유지보수성 확보
- 지오펜스처럼 OS 의존도가 높은 기능은 `MethodChannel`로 Android(Kotlin)/iOS(Swift) 네이티브 코드를 직접 작성해 안정성 확보 (순수 크로스플랫폼 플러그인에만 의존하지 않음)

### 5.3 백엔드
- `onlineToDo`와는 완전히 분리된 **신규 프로젝트/저장소**로 구성한다 (코드, DB, 배포 단위 모두 별도). 다만 팀에 익숙한 스택을 그대로 쓰기 위해 언어/프레임워크는 동일하게 **Spring Boot(Kotlin)** 을 채택 — 코드 재사용이 아니라 "익숙한 스택 재선택"의 의미
- Spring Boot(Kotlin) + PostgreSQL(또는 MariaDB) + Redis(세션/캐시, 선택)
- 인증: JWT 기반, 관리자/직원 역할(Role) 분리
- 알림: FCM(Android) + APNs(iOS) — Firebase Cloud Messaging을 iOS까지 통합 채널로 사용하면 서버는 FCM 하나만 연동하면 됨(FCM이 내부적으로 APNs 브릿지 제공)
- 배포: Docker Compose(소규모) → 추후 Kubernetes 확장 가능

---

## 6. 데이터 모델 (ERD)

```mermaid
erDiagram
    COMPANY ||--o{ SITE : has
    SITE ||--o{ USER_SITE : assigned
    USER ||--o{ USER_SITE : assigned
    USER ||--o{ ATTENDANCE_RECORD : records
    SITE ||--o{ ATTENDANCE_RECORD : at
    USER ||--o{ BUSINESS_TRIP_REQUEST : requests
    USER ||--o{ BUSINESS_TRIP_REQUEST : approves
    USER ||--o{ GEOFENCE_EVENT : triggers
    SITE ||--o{ GEOFENCE_EVENT : at

    COMPANY {
        bigint id PK
        string name
    }
    SITE {
        bigint id PK
        bigint company_id FK
        string name
        string address
        double latitude
        double longitude
        int checkin_radius_m
        int checkout_radius_m
        time work_start_time
        time work_end_time
        int late_grace_min
        int early_leave_threshold_min
        string work_days
        string timezone
        boolean active
    }
    USER {
        bigint id PK
        string name
        string email
        string role "ADMIN or EMPLOYEE"
        bigint primary_site_id FK
    }
    USER_SITE {
        bigint id PK
        bigint user_id FK
        bigint site_id FK
        boolean is_primary
    }
    ATTENDANCE_RECORD {
        bigint id PK
        bigint user_id FK
        bigint site_id FK
        date work_date
        datetime check_in_at
        string check_in_type "AUTO or MANUAL"
        datetime check_out_at
        string check_out_type "AUTO or MANUAL"
        string status "NORMAL, LATE, EARLY_LEAVE, ABSENT, BUSINESS_TRIP"
    }
    BUSINESS_TRIP_REQUEST {
        bigint id PK
        bigint user_id FK
        date start_date
        date end_date
        string destination
        string reason
        string status "PENDING, APPROVED, REJECTED"
        bigint approver_id FK
        datetime approved_at
        string approver_comment
    }
    GEOFENCE_EVENT {
        bigint id PK
        bigint user_id FK
        bigint site_id FK
        string event_type "ENTER or EXIT"
        string boundary_type "CHECKIN or CHECKOUT"
        datetime occurred_at
        double raw_latitude
        double raw_longitude
        float accuracy_m
    }
```

- `GEOFENCE_EVENT`는 감사(audit)/디버깅용 원본 로그이며, 실제 근태 확정 값은 `ATTENDANCE_RECORD`에 저장
- 사이트 저장/수정 시 서버는 `checkout_radius_m > checkin_radius_m` 검증을 반드시 수행

---

## 7. 근태 상태 머신

```mermaid
stateDiagram-v2
    [*] --> 출근전
    출근전 --> 출근확인중: 출근반경 진입
    출근확인중 --> 출근전: dwell 시간 내 재이탈(노이즈)
    출근확인중 --> 출근됨: dwell 시간 충족
    출근됨 --> 퇴근확인중: 퇴근반경 이탈
    퇴근확인중 --> 출근됨: dwell 시간 내 재진입(노이즈)
    퇴근확인중 --> 퇴근완료: dwell 시간 충족
    출근전 --> 출장중: 출장 승인 기간 시작
    출근됨 --> 출장중: 출장 승인 기간 시작
    출장중 --> 출근전: 출장 기간 종료
    퇴근완료 --> [*]
```

---

## 8. 주요 API 설계 (요약)

| Method | Endpoint | 설명 | 권한 |
|---|---|---|---|
| POST | `/api/auth/login` | 로그인 | 공통 |
| GET | `/api/sites` | 사이트 목록 조회 | 관리자(전체)/직원(배정된 것만) |
| POST | `/api/sites` | 사이트 등록 | 관리자 |
| PUT | `/api/sites/{id}` | 사이트 수정(반경, 근무시간 등) | 관리자 |
| POST | `/api/sites/{id}/assignees` | 직원 배정 | 관리자 |
| GET | `/api/me/geofences` | 내 배정 사이트의 지오펜스 좌표/반경 목록 (앱이 로그인/동기화 시 호출해 OS에 등록) | 직원 |
| POST | `/api/attendance/geofence-event` | 지오펜스 진입/이탈 이벤트 업로드 | 직원(본인 단말) |
| GET | `/api/attendance/me` | 내 근태 이력 조회 | 직원 |
| GET | `/api/attendance` | 전체/조건별 근태 조회 | 관리자 |
| PUT | `/api/attendance/{id}` | 근태 기록 수동 수정(감사로그 기록) | 관리자 |
| POST | `/api/attendance/manual-request` | 수동 출퇴근 신청 | 직원 |
| POST | `/api/trips` | 출장 신청 | 직원 |
| GET | `/api/trips` | 출장 신청 목록(본인 또는 관리자용 전체) | 공통 |
| PATCH | `/api/trips/{id}/approve` | 출장 승인 | 관리자 |
| PATCH | `/api/trips/{id}/reject` | 출장 반려 | 관리자 |

---

## 9. 주요 화면 (Information Architecture)

**직원 앱**
- 홈: 오늘 출퇴근 상태(출근 전/근무 중/퇴근 완료/출장 중), 현재 위치가 사이트 반경 내인지 표시
- 근태 이력(캘린더)
- 출장 신청 / 신청 내역
- 수동 출퇴근 요청
- 알림함
- 내 정보 / 소속 사이트 확인

**관리자 앱(또는 관리자 웹 콘솔 겸용)**
- 대시보드: 오늘 출근 현황 요약(사이트별)
- 사이트 관리: 목록/등록/수정(지도에서 반경 시각화)
- 직원 관리: 사이트 배정
- 근태 관리: 전체 조회, 수동 수정
- 출장 결재함
- 통계/리포트

> 관리자 기능은 초기에는 모바일 앱보다 **반응형 웹 콘솔**로 먼저 제공하는 것도 고려할 만함 (지도에서 반경 설정 등은 큰 화면이 유리). MVP 범위 논의 필요.

---

## 10. 보안 및 개인정보 보호

- 위치정보는 "지오펜스 경계 통과 이벤트" 단위로만 수집(상시 위치 추적 아님) → 개인정보 최소 수집 원칙 준수
- 앱 최초 실행 시 위치정보 수집 목적, 보관 기간, 제3자 제공 여부를 명시한 동의 화면 필수 (한국 개인정보보호법 및 위치정보법 대응)
- 위치 원본 로그(`GEOFENCE_EVENT`)는 보관기간을 정책으로 설정(예: 1년) 후 자동 파기
- 관리자의 근태 기록 수동 수정은 반드시 감사 로그(수정자, 수정 전/후 값, 시각) 기록
- 통신 구간 TLS 필수, 서버 저장 시 민감정보 암호화 검토

---

## 11. MVP 로드맵

| Phase | 범위 |
|---|---|
| Phase 1 | 인증, 사이트 CRUD(관리자), 직원 배정, 수동 출퇴근 체크(버튼 방식)로 우선 근태 흐름 검증 |
| Phase 2 | Android/iOS 지오펜스 기반 자동 출퇴근(출근/퇴근 반경 분리 + dwell 로직) |
| Phase 3 | 출장 신청/결재 워크플로우, 알림(FCM/APNs) |
| Phase 4 | 근태 통계/리포트, 엑셀 내보내기, 관리자 웹 콘솔 |
| Phase 5(고도화) | Wi-Fi/BLE 비콘 보조 인식, 다단계 결재, 다중 회사(멀티테넌시) |

---

## 12. 오픈 이슈 (의사결정 필요)

1. 관리자 전용 기능을 모바일 앱에 함께 넣을지, 별도 웹 관리자 콘솔로 분리할지
2. 한 직원이 동시에 여러 사이트에 배정(겸직)되는 경우를 실제로 지원할지, 아니면 1인 1사이트로 단순화할지
3. 출퇴근 인정 반경의 기본값(예: 출근 100m / 퇴근 300m)을 전사 공통값으로 둘지, 사이트마다 관리자가 완전히 자유롭게 설정하게 할지
4. 출장 결재를 1단계 승인으로 시작할지, 처음부터 다단계 결재 구조로 설계할지
5. ~~기존 `onlineToDo` 백엔드(Spring Boot/Kotlin) 인프라를 그대로 재사용할지, 완전히 새 프로젝트로 분리할지~~ → **결정: 완전히 별도의 신규 프로젝트로 분리한다.** `onlineToDo`(할일 관리 앱)와 코드/저장소를 공유하지 않고, 독립된 프로젝트로 처음부터 구성한다.

> 별도 프로젝트로 분리하기로 함에 따라, 소스 저장소를 어떻게 구성할지(신규 GitHub 레포 vs. 현재 레포 내 별도 최상위 폴더)는 별도로 확정이 필요하다.

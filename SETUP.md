# OnlineToDo 설정 가이드

## 1. Firebase 설정 (FCM 푸시 알림)

1. [Firebase Console](https://console.firebase.google.com/)에서 새 프로젝트 생성
2. Android 앱 추가 → 패키지명: `com.onlinetodo`
3. `google-services.json` 다운로드 → `android/app/google-services.json`으로 교체
4. **현재 파일은 플레이스홀더임** — 실제 값으로 교체 전에는 빌드되지 않음

## 2. 백엔드 설정

### Docker Compose로 MariaDB + 백엔드 실행
```bash
cd backend
./gradlew bootJar
docker-compose up -d
```

### application.yml 설정 확인
- `spring.datasource.url`: MariaDB 연결 (기본값: `jdbc:mariadb://localhost:3306/online_todo`)
- `jwt.secret`: 랜덤 256비트 키로 교체 필요
- `app.file-upload-dir`: 파일 업로드 경로 (기본값: `./uploads`)

## 3. Android 빌드

### 전제 조건
- Android Studio (2025.3.1 이상) 또는 JDK 17 + Android SDK

### 에뮬레이터/기기 실행
```bash
cd android
./gradlew :app:assembleDebug
```

### 개발 시 백엔드 IP 설정
`android/core/network/src/main/java/.../di/NetworkModule.kt`에서
`BASE_URL`을 실제 백엔드 IP로 변경:
- 에뮬레이터: `http://10.0.2.2:8080/`
- 실기기: `http://YOUR_PC_IP:8080/`

## 4. 소셜 로그인 설정 (선택)

### Google
- [Google Cloud Console](https://console.cloud.google.com/)에서 OAuth 클라이언트 ID 생성
- `android/feature/auth/...LoginScreen.kt`의 Google 로그인 TODO 완성

### 네이버
- [Naver Developers](https://developers.naver.com/)에서 앱 등록
- Naver Login SDK 추가 및 TODO 완성

### 카카오
- [Kakao Developers](https://developers.kakao.com/)에서 앱 등록
- Kakao SDK 추가 및 TODO 완성

## 5. 알림 권한

Android 13+ (API 33+)에서 알림을 받으려면 권한 요청이 필요합니다.
앱 첫 실행 시 `POST_NOTIFICATIONS` 권한을 요청하는 코드를 `MainActivity`에 추가하세요.

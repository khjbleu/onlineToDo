# Code Quality Analysis Results

## Analysis Target
- **Project**: OnlineToDo (Backend + Android)
- **File count**: 16 files analyzed (9 primary + 7 supporting)
- **Analysis date**: 2026-03-02
- **Branch**: fix/test-issues-quality

## Quality Score: 68/100

**Breakdown**:
- Security: 14/25
- Error Handling: 17/20
- Performance: 15/20
- Architecture Compliance: 15/20
- Code Quality (naming, structure, DRY): 7/15

---

## Issues Found

### CRITICAL (Immediate Fix Required)

| # | File | Line | Issue | Category | Recommended Action |
|---|------|------|-------|----------|-------------------|
| C1 | `backend/src/main/kotlin/com/onlinetodo/common/service/FileStorageService.kt` | 30-32 | **Path Traversal vulnerability**: `originalFilename` is used to extract extension without sanitization. A crafted filename like `../../etc/passwd.jpg` or one containing `../` sequences could escape the upload directory. The `resolve()` call on line 39 does not guard against traversal. | Security | Validate that `targetPath.normalize().startsWith(uploadPath.normalize())` before writing. Also sanitize the extension by stripping anything except alphanumeric characters. |
| C2 | `backend/src/main/resources/application.yml` | 30 | **Hardcoded JWT secret in default**: `myDefaultSecretKeyForDevelopmentOnlyChangeInProduction2024!@#$` is committed to source control as the fallback value. If `JWT_SECRET` env var is not set in production, this weak default will be used silently. | Security | Remove the default value entirely so the application fails to start if `JWT_SECRET` is not configured. Use `${JWT_SECRET}` without a fallback. |
| C3 | `backend/src/main/resources/application.yml` | 7-8 | **Database credentials hardcoded**: `username: todouser` and `password: todopassword` are committed in plain text. These should be environment variables. | Security | Change to `${DB_USERNAME}` and `${DB_PASSWORD}`. Add `.env.example` documenting required variables. |
| C4 | `backend/src/main/kotlin/com/onlinetodo/common/config/WebConfig.kt` | 12 | **CORS allows all origins**: `.allowedOrigins("*")` allows any domain to make requests to the API. This is acceptable for a mobile-only API but becomes dangerous if any browser-based client is added. Combined with CSRF disabled, this creates an exposure. | Security | Restrict to known origins or use `allowedOriginPatterns` with specific patterns. For mobile-only APIs, consider removing CORS config entirely. |
| C5 | `backend/src/main/kotlin/com/onlinetodo/common/service/FileStorageService.kt` | 49-51 | **Silent exception swallowing**: `deleteFile()` catches all exceptions and discards them. This hides disk I/O failures, permission errors, and potential security issues. The comment says "log only" but no logging actually happens. | Security/Reliability | Add actual logging: `log.warn("Failed to delete file: $fileName", e)`. Add a logger to the class. |

### WARNING (Improvement Recommended)

| # | File | Line | Issue | Category | Recommended Action |
|---|------|------|-------|----------|-------------------|
| W1 | `backend/src/main/kotlin/com/onlinetodo/auth/service/AuthService.kt` | 70-91 | **Social login account linking silently overwrites provider**: When an email exists with a different provider, the existing account's `provider` and `providerId` are silently overwritten. A malicious actor who controls a social account with the same email could take over a local account. | Security | Require explicit user consent before linking accounts. Or at minimum, do not overwrite LOCAL provider accounts with social provider credentials. |
| W2 | `backend/src/main/kotlin/com/onlinetodo/todo/controller/TodoController.kt` | 29-30 | **No pagination limit**: `page` and `size` params have defaults but no maximum bound. A client can request `size=1000000` causing excessive memory usage and potential OOM. | Performance | Add a `size` parameter constraint: `@Max(100)` or coerce `size` to `min(size, 100)` in the controller. |
| W3 | Backend (all endpoints) | -- | **No Rate Limiting**: There is no rate-limiting mechanism on auth endpoints (`/api/auth/login`, `/api/auth/register`). Brute-force attacks on login and abuse of registration are possible. | Security | Add Spring Boot rate limiting via `bucket4j`, `resilience4j`, or a servlet filter. At minimum, rate-limit `/api/auth/login` and `/api/auth/register`. |
| W4 | `backend/src/main/kotlin/com/onlinetodo/common/service/FileStorageService.kt` | 26-28 | **Content-Type validation is insufficient**: MIME type from `multipart.contentType` is provided by the client and can be spoofed. A malicious file (e.g., executable) can be uploaded with `image/jpeg` content type. | Security | Additionally validate the file by reading magic bytes (file signature) or use a library like Apache Tika for content detection. |
| W5 | `android/feature/home/src/main/java/com/onlinetodo/feature/home/screen/HomeScreen.kt` | 296-479 | **AddTodoDialog is 183 lines**: The dialog composable within HomeScreen is excessively long, making the file 480 lines total. This violates the 300-line file limit and 50-line function limit recommendations. | Code Quality | Extract `AddTodoDialog` into a separate file `AddTodoDialog.kt`. |
| W6 | `android/feature/team/src/main/java/com/onlinetodo/feature/team/screen/TeamScreen.kt` | 188-375 | **AddTeamTodoDialog is 187 lines**: Nearly identical structure to `AddTodoDialog` in HomeScreen, with the addition of assignee selection and removal of category selection. | Code Quality / DRY | Extract a shared `TodoFormDialog` composable that both HomeScreen and TeamScreen can use with different configuration parameters. |
| W7 | `android/feature/team/src/main/java/com/onlinetodo/feature/team/screen/TeamScreen.kt` | 24-25 | **Unused imports**: `LocalDateTime` (line 24) and `LocalTime` (line 25) are imported but never used in the file body. | Code Quality | Remove unused imports. |
| W8 | `android/feature/home/src/main/java/com/onlinetodo/feature/home/screen/HomeScreen.kt` | 25-26 | **Unused import**: `LocalDateTime` (line 25) is imported but not used directly (only used as string). `DateTimeFormatter` (line 26) is used but only inside `AddTodoDialog` which should be extracted. | Code Quality | Remove or consolidate after extracting AddTodoDialog. |
| W9 | `android/feature/tododetail/src/main/java/com/onlinetodo/feature/tododetail/screen/TodoDetailScreen.kt` | 53-57 | **Error auto-dismissed immediately**: The `LaunchedEffect(error)` block calls `viewModel.clearError()` instantly upon receiving an error. The user never sees the error in a snackbar or UI element because it is cleared immediately. | UX/Error Handling | Show error in a `SnackbarHost` with a duration before clearing, or remove the auto-clear and let the user dismiss. |
| W10 | `android/feature/calendar/src/main/java/com/onlinetodo/feature/calendar/screen/CalendarScreen.kt` | 254-258 | **Redundant todo filtering**: The `remainingCount` calculation on lines 254-258 re-filters `todos` with the exact same logic used on lines 201-205 for `weekTodos`. This iterates the full todo list twice per week row. | Performance | Cache the count from the first filter or compute both in a single pass: `val weekTodosAll = todos.filter {...}; val weekTodos = weekTodosAll.take(3); val remainingCount = weekTodosAll.size - 3`. |
| W11 | `android/feature/home/src/main/java/com/onlinetodo/feature/home/viewmodel/HomeViewModel.kt` | 93-104 | **No error handling in createTodo**: `createTodo()` does not handle failures from `todoRepository.createTodo()`. If the network call fails, the user sees loading finish but no error feedback. | Error Handling | Wrap in try-catch and set `error` state on failure, or check the return type of `createTodo()`. |
| W12 | `android/feature/team/src/main/java/com/onlinetodo/feature/team/viewmodel/TeamViewModel.kt` | 38-44 | **No error handling for createTeam, joinTeam, leaveTeam**: All three functions launch coroutines without any error handling. Network failures are silently ignored. | Error Handling | Add try-catch blocks and surface errors to UI state. |
| W13 | `android/feature/tododetail/src/main/java/com/onlinetodo/feature/tododetail/viewmodel/TodoDetailViewModel.kt` | 61-65 | **No error handling for addComment/deleteComment**: Similar to W12, these functions have no error handling. | Error Handling | Add error handling and show feedback to the user. |
| W14 | `backend/src/main/kotlin/com/onlinetodo/todo/service/TodoService.kt` | 110 | **syncVersion increment in multiple places**: `syncVersion++` is done manually in `updateTodo`, `updateStatus`, `addAttachment`, and `removeAttachment`. The `complete()` method in `Todo.kt` also increments it. This is error-prone -- forgetting `syncVersion++` in a new method will cause sync issues. | Architecture | Use a JPA `@PreUpdate` listener or centralize versioning in the entity so it auto-increments on any change. |
| W15 | `backend/src/main/kotlin/com/onlinetodo/auth/service/AuthService.kt` | 180-188 | **Naver/Kakao token verification throws UnsupportedOperationException**: These methods throw runtime exceptions for unimplemented features. If the Android client or any client sends a Naver/Kakao request, the user gets an opaque 500 error (caught by GlobalExceptionHandler's general handler). | Error Handling | Throw `InvalidRequestException("Naver login is not yet supported")` instead, so the client gets a 400 with a clear message. |

### INFO (Reference)

| # | Observation |
|---|-------------|
| I1 | **Naming conventions are consistent**: Backend uses Kotlin conventions (camelCase properties, PascalCase classes). Android follows the same. No inconsistencies found. |
| I2 | **MVVM pattern correctly applied**: All Android feature screens use `ViewModel` -> `StateFlow` -> `collectAsStateWithLifecycle()` pattern consistently. |
| I3 | **Clean Architecture layers respected**: Presentation (Screen) -> ViewModel -> Repository -> API/DAO chain is maintained. No direct API calls from composables. |
| I4 | **RESTful API design is well-structured**: Resource-based URLs (`/api/todos`, `/api/todos/{id}/attachments`), proper HTTP methods (GET/POST/PUT/PATCH/DELETE), and standard status codes (201 for creation, 200 for reads/updates). |
| I5 | **Consistent API response format**: All responses use `ApiResponse<T>` wrapper with `success`, `data`, and `error` fields. Pagination uses `PagedResponse<T>`. |
| I6 | **Global exception handler is comprehensive**: Covers NotFoundException (404), DuplicateException (409), UnauthorizedException (401), ForbiddenException (403), InvalidRequestException (400), validation errors, max upload size, and generic fallback (500). |
| I7 | **Google Sign-In uses Credential Manager API**: The Android implementation correctly uses the modern `CredentialManager` API with `GoogleIdTokenCredential`, which is the recommended approach over the deprecated Google Sign-In SDK. |
| I8 | **Backend Google token verification is properly implemented**: Uses Google's official `GoogleIdTokenVerifier` library with audience validation. |
| I9 | **JPA fetch strategy is correct**: All `@ManyToOne` relationships use `FetchType.LAZY`, preventing N+1 query issues at the entity level. |
| I10 | **File upload validation is present**: Content type check, size limit, and file extension extraction are all implemented in `FileStorageService`. |
| I11 | **No `.env` file committed to repository**: The `.gitignore` correctly excludes `.env`, `.env.local`, and `.env.*.local`. |
| I12 | **No .env.example file exists**: While .env is gitignored, there is no `.env.example` template documenting required environment variables (`JWT_SECRET`, `GOOGLE_CLIENT_ID`, `DB_USERNAME`, `DB_PASSWORD`, `FILE_UPLOAD_DIR`). This hurts onboarding. |

---

## Duplicate Code Analysis

### Duplicates Found

| Type | Location 1 | Location 2 | Similarity | Recommended Action |
|------|------------|------------|------------|-------------------|
| Structural | `HomeScreen.kt` AddTodoDialog (lines 296-479) | `TeamScreen.kt` AddTeamTodoDialog (lines 188-375) | ~80% | Extract shared `TodoFormDialog` composable to `core/common` or a shared UI module |
| Structural | `HomeScreen.kt` DatePickerDialog (lines 444-478) | `TeamScreen.kt` DatePickerDialog (lines 336-374) | ~95% | Extract shared `DatePickerField` composable |
| Structural | `HomeScreen.kt` priority dropdown (lines 339-359) | `TeamScreen.kt` priority dropdown (lines 232-256) | ~90% | Extract shared `PrioritySelector` composable |
| Structural | `CalendarScreen.kt` priority color mapping (lines 288-293) | `CalendarScreen.kt` CalendarTodoItem priority color (lines 337-342) | 100% (exact) | Extract `Todo.priorityColor()` extension function |
| Structural | `CalendarScreen.kt` date range filter (lines 201-204) | `CalendarScreen.kt` remaining count filter (lines 254-257) | 100% (exact) | Compute once, reuse result |
| Structural | `HomeScreen.kt` priority color/label when-block (lines 235-246) | `CalendarScreen.kt` priority color when-block (lines 288-293) | ~85% | Extract shared priority utility to `core/common` |

### Reuse Opportunities

| Function/Component | Current Location | Suggestion | Reason |
|-------------------|-----------------|------------|--------|
| Date formatting (`it.toString().replace("T", " ").take(10)`) | `HomeScreen.kt:260-262`, `TodoDetailScreen.kt:146-149` | Move to `core/common/util/DateFormatUtil.kt` | Used in 3+ places with same pattern |
| DatePickerDialog wrapper | Duplicated in HomeScreen, TeamScreen | Create `common/ui/DatePickerField.kt` | Nearly identical code in 2 places |
| Priority color mapping | CalendarScreen, HomeScreen | Create `core/common/util/PriorityUiUtil.kt` or extension | Same when-block in 3+ places |
| Todo form (title, description, priority, dates) | HomeScreen, TeamScreen | Create shared `TodoFormContent` composable | ~80% shared structure |

---

## Extensibility Analysis

### Hardcoding Found

| File | Line | Code | Suggestion |
|------|------|------|------------|
| `FileStorageService.kt` | 25 | `"파일 크기가 10MB를 초과합니다"` | Use the actual `maxSize` value in the message: `"파일 크기가 ${maxSize / 1024 / 1024}MB를 초과합니다"` |
| `TodoController.kt` | 36 | `Sort.by("deadline").ascending()` | Make sort field/direction configurable via request params |
| `CalendarScreen.kt` | 205 | `.take(3)` | Extract to constant: `MAX_VISIBLE_EVENTS_PER_WEEK = 3` |
| `HomeScreen.kt` | 312 | `listOf("LOW" to "낮음", "MEDIUM" to "보통", "HIGH" to "높음", "URGENT" to "긴급")` | Extract to shared constant or enum extension |
| `application.yml` | 31-32 | `1800000`, `1209600000` | Already has comments, but consider naming these via config properties class (already done with `JwtProperties`) |

### Extensibility Improvement Needed

| File | Pattern | Problem | Suggestion |
|------|---------|---------|------------|
| `AuthService.kt` | when (provider) 4 branches | Adding a new social provider requires modifying this function | Use a `SocialTokenVerifier` interface with implementations registered per provider (Strategy pattern) |
| `HomeScreen.kt` / `CalendarScreen.kt` | Repeated priority color when-blocks | Adding a new priority level requires changes in 3+ files | Add `color` and `label` properties to the enum or create an extension function in a shared module |

---

## Architecture Compliance

### Clean Architecture Dependency Direction

| Check | Status | Notes |
|-------|--------|-------|
| Presentation -> Application, Domain only | PASS | Screens depend on ViewModels, ViewModels depend on Repositories |
| Application -> Domain, Infrastructure only | PASS | ViewModels depend on Repository interfaces (in data layer) |
| Domain -> none (independent) | PASS | Model classes have no external dependencies |
| Infrastructure -> Domain only | PASS | Network/DB layers map to domain models |

### Layer Separation

| Check | Status | Notes |
|-------|--------|-------|
| API -> Service -> Repository | PASS | `TodoController` -> `TodoService` -> `TodoRepository` |
| DTO <-> Entity conversion at service layer | PASS | `Todo.toResponse()` is called in `TodoService` |
| No business logic in controllers | PASS | Controllers are thin, delegate to services |
| No UI logic in ViewModels | PASS | ViewModels manage state, Screens render UI |

### MVVM Pattern (Android)

| Check | Status | Notes |
|-------|--------|-------|
| State exposed as StateFlow | PASS | All ViewModels use `StateFlow<UiState>` |
| collectAsStateWithLifecycle used | PASS | All Screens use lifecycle-aware collection |
| No Android framework references in ViewModel | PARTIAL | `AuthViewModel.googleSignIn()` takes `Context` parameter (line 71). This is acceptable for `CredentialManager` but can be improved with an abstraction. |
| Hilt dependency injection | PASS | All ViewModels use `@HiltViewModel` with `@Inject` |

### API Consistency

| Check | Status | Notes |
|-------|--------|-------|
| Resource-based URLs | PASS | `/api/todos`, `/api/teams`, `/api/auth/*` |
| HTTP method appropriateness | PASS | GET for reads, POST for creates, PUT/PATCH for updates, DELETE for deletes |
| Response format standard | PASS | `ApiResponse<T>` with `success`, `data`, `error`, `timestamp` |
| Error code consistency | PASS | `NOT_FOUND`, `UNAUTHORIZED`, `FORBIDDEN`, `VALIDATION_ERROR`, `DUPLICATE`, `INVALID_REQUEST`, `INTERNAL_ERROR` |
| Pagination format | PASS | `PagedResponse<T>` with `content`, `page`, `size`, `totalElements`, `totalPages`, `last` |

---

## Security Summary

| Check | Status | Notes |
|-------|--------|-------|
| SQL Injection | SAFE | Uses JPA/Hibernate parameterized queries |
| XSS | SAFE | Backend is API-only (JSON), no HTML rendering |
| CSRF | N/A | Disabled (stateless JWT auth for mobile API) |
| Authentication bypass | SAFE | JWT filter applied to all non-public endpoints |
| Path Traversal | **VULNERABLE** | `FileStorageService.storeFile()` does not validate resolved path (C1) |
| Hardcoded secrets | **WARNING** | JWT secret default, DB credentials in application.yml (C2, C3) |
| CORS misconfiguration | **WARNING** | `allowedOrigins("*")` (C4) |
| Rate Limiting | **MISSING** | No rate limiting on any endpoints (W3) |
| Input validation (server-side) | PARTIAL | `@Valid` on request bodies, but no pagination size limit (W2) |
| Sensitive info in error messages | SAFE | `GlobalExceptionHandler` returns generic messages for 500 errors |

---

## Improvement Recommendations

### Priority 1 -- Security Fixes (Deploy Blockers)

1. **Fix Path Traversal in FileStorageService** (C1): Add path normalization check:
   ```kotlin
   val targetPath = uploadPath.resolve(storedFileName).normalize()
   if (!targetPath.startsWith(uploadPath.normalize())) {
       throw InvalidRequestException("Invalid file name")
   }
   ```

2. **Remove hardcoded JWT secret default** (C2): Change `application.yml` line 30 to:
   ```yaml
   secret: ${JWT_SECRET}
   ```
   Add a `@PostConstruct` validation in `JwtProperties` to fail fast if secret is missing.

3. **Externalize DB credentials** (C3): Change `application.yml`:
   ```yaml
   username: ${DB_USERNAME}
   password: ${DB_PASSWORD}
   ```

### Priority 2 -- Security Hardening

4. **Add Rate Limiting** (W3) on auth endpoints.
5. **Add pagination size limit** (W2): `val safeSize = size.coerceIn(1, 100)`.
6. **Restrict CORS origins** (C4) to specific domains or remove for mobile-only API.
7. **Fix social login account takeover risk** (W1): Do not overwrite LOCAL account provider silently.
8. **Add file content validation** (W4): Validate file magic bytes in addition to MIME type.
9. **Add logging to deleteFile** (C5): Replace empty catch block with actual logger call.

### Priority 3 -- Error Handling

10. **Fix error auto-dismiss in TodoDetailScreen** (W9): Show snackbar with duration.
11. **Add error handling in HomeViewModel.createTodo** (W11).
12. **Add error handling in TeamViewModel** (W12) for createTeam, joinTeam, leaveTeam.
13. **Use InvalidRequestException for unsupported social providers** (W15) instead of `UnsupportedOperationException`.

### Priority 4 -- Code Quality / DRY

14. **Extract shared TodoFormDialog** (W5, W6): Create a reusable composable for the todo creation form.
15. **Extract shared DatePickerField** composable to eliminate duplication.
16. **Extract priority color/label utilities** to `core/common`.
17. **Extract date formatting utility** (`formatDateShort`, `formatDateRange`) to `core/common`.
18. **Remove unused imports** (W7, W8) in TeamScreen and HomeScreen.

### Priority 5 -- Architecture Improvements

19. **Centralize syncVersion management** (W14): Use JPA `@PreUpdate` or a base method.
20. **Apply Strategy pattern for social token verification** in AuthService.
21. **Create `.env.example`** documenting all required environment variables.

---

## Deployment Decision

```
Status: BLOCKED -- Critical issues found (C1-C5)

Action Required:
  - Fix C1 (Path Traversal) before any deployment
  - Fix C2 (JWT secret default) before production deployment
  - Fix C3 (DB credentials) before production deployment
  - Fix C5 (Silent exception swallowing) to prevent undetected failures

After fixing Critical issues:
  - Warning-level issues should be addressed but do not block deployment
  - Schedule Priority 2-5 items for next sprint
```

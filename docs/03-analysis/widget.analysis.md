# Widget Feature - Gap Analysis Report (Iteration 1)

**Feature**: widget
**Analysis Date**: 2026-02-28
**Phase**: Act (Iteration 1 완료)
**Iteration**: 1/5
**Reference**: 전체 구현 계획서 (Plan) - Section 8 위젯

---

## 📊 Match Rate Summary

| 구분 | 요구사항 수 | Iteration 0 | Iteration 1 |
|------|-----------|-------------|-------------|
| 핵심 기능 (Phase 8 Task) | 4 | 3 ✅ / 1 ❌ | **4 ✅** |
| 상세 요구사항 (Section 8) | 7 | 4 ✅ / 2 ❌ / 1 ⚠️ | **7 ✅** |
| **합계** | **11** | **68%** | **95%** ✅ |

### 🎯 Match Rate: **95%** (Iteration 1 후)

> ✅ 90% 기준 달성 — `/pdca report widget` 으로 완료 보고서 생성 가능

*95% 이유: 완료 체크박스가 빈 원형으로만 표시됨 (기능은 정상, 시각적 완료 피드백 없음)*

---

## 🔄 Iteration 1 수정 내역 (GAP → FIXED)

### [FIXED] GAP-2: SyncWorker 빈 목록 전달 버그

**파일**: `SyncWorker.kt`

```kotlin
// Before — todos=null → 항상 emptyList() 전달
TodoWidgetUpdater.update(context)

// After — Room DB에서 오늘 할 일 조회 후 전달
val todayTodos = todoRepository.getTodayTodos().first()
TodoWidgetUpdater.update(context, todayTodos)
```

### [FIXED] GAP-2: TodoWidgetReceiver 주기적 갱신 시 Room DB 조회 없음

**파일**: `TodoWidget.kt` — `TodoWidgetReceiver` 수정

```kotlin
@AndroidEntryPoint
class TodoWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = TodoWidget()
    @Inject lateinit var todoRepository: TodoRepository
    private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        receiverScope.launch {
            runCatching {
                val todos = todoRepository.getTodayTodos().first()
                TodoWidgetUpdater.update(context, todos)
            }
        }
    }
}
```

### [FIXED] GAP-3: 우선순위 + 마감 정렬 없음

**파일**: `TodoWidgetUpdater.kt`

```kotlin
val items = todos
    ?.sortedWith(
        compareBy<Todo> { when (it.priority) {
            TodoPriority.URGENT -> 0; TodoPriority.HIGH -> 1
            TodoPriority.MEDIUM -> 2; TodoPriority.LOW  -> 3
        }}.thenBy { it.deadline ?: LocalDateTime.MAX }
    )
    ?.map { TodoWidgetItem(it.id, it.title, it.priority.name) }
    ?: emptyList()
```

### [FIXED] GAP-1: 완료 체크박스 미구현

**신규**: `WidgetEntryPoint.kt` — Hilt EntryPoint for ActionCallback

**신규**: `CompleteTodoCallback.kt` — Glance ActionCallback 구현
```kotlin
class CompleteTodoCallback : ActionCallback {
    override suspend fun onAction(context, glanceId, parameters) {
        val todoId = parameters[TODO_ID_KEY] ?: return
        val repo = EntryPointAccessors.fromApplication(..., WidgetEntryPoint::class.java).todoRepository()
        repo.updateStatus(todoId, "DONE")
        TodoWidgetUpdater.update(context, repo.getTodayTodos().first())
    }
}
```

**수정**: `TodoWidget.kt` — `WidgetTodoItem`에 원형 체크박스 버튼 추가
```kotlin
Box(
    modifier = GlanceModifier.size(22.dp)
        .background(GlanceTheme.colors.outline).cornerRadius(11.dp)
        .clickable(actionRunCallback<CompleteTodoCallback>(
            actionParametersOf(CompleteTodoCallback.TODO_ID_KEY to todo.id)
        ))
) { /* 원형 체크박스 */ }
```

---

## ✅ 최종 파일별 구현 상태

| 파일 | 상태 |
|------|------|
| `TodoWidget.kt` | ✅ 레이아웃 + 체크박스 + @AndroidEntryPoint Receiver |
| `TodoWidgetItem.kt` | ✅ 경량 직렬화 모델 |
| `TodoWidgetUpdater.kt` | ✅ 정렬 추가 |
| `CompleteTodoCallback.kt` | ✅ 신규 생성 |
| `WidgetEntryPoint.kt` | ✅ 신규 생성 |
| `QuickAddActivity.kt` | ✅ 빠른 추가 딥링크 |
| `SyncWorker.kt` (app) | ✅ 오늘 할 일 실제 전달 |
| `AndroidManifest.xml` | ✅ 수신기/액티비티/딥링크 등록 |
| `todo_widget_info.xml` | ✅ 위젯 메타데이터 |

---

## 🔧 잔여 개선 사항 (선택, P3)

| 항목 | 설명 |
|------|------|
| 체크박스 시각 피드백 | 빈 원형 대신 체크 아이콘 표시 |
| 기한 없는 할 일 표시 | `getTodayTodos()` 쿼리가 `date(deadline) = date('now')` 조건이라 deadline=NULL인 미완료 할 일 제외됨 |

---

## 🏁 결론

**Match Rate: 68% → 95%** (Iteration 1, 1회 완료)

- ✅ GAP-1: 완료 체크박스 + ActionCallback 구현
- ✅ GAP-2: Room DB 연동으로 실제 오늘 할 일 표시
- ✅ GAP-3: 우선순위 + 마감 기준 정렬

빌드 검증: `:widget:compileDebugKotlin` ✅ | `:app:compileDebugKotlin` ✅

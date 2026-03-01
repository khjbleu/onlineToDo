package com.onlinetodo.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.onlinetodo.core.model.Todo
import com.onlinetodo.core.model.TodoPriority
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDateTime

/**
 * Room DB의 오늘 할 일 목록으로 위젯 상태를 갱신하는 유틸리티.
 * PreferencesGlanceStateDefinition을 사용해 JSON 문자열로 저장한다 (Glance 1.1.x 호환).
 *
 * 호출자(SyncWorker, TodoWidgetReceiver)가 필터링된 오늘 할 일을 전달해야 한다.
 * 내부에서 우선순위 내림차순 → 마감 오름차순으로 정렬 후 위젯에 반영한다.
 */
object TodoWidgetUpdater {

    suspend fun update(context: Context, todos: List<Todo>? = null) {
        val manager = GlanceAppWidgetManager(context)
        val glanceIds = manager.getGlanceIds(TodoWidget::class.java)

        // GAP-3: 우선순위 내림차순(URGENT→LOW), 마감 오름차순 정렬 후 경량 모델로 변환
        val items: List<TodoWidgetItem> = todos
            ?.sortedWith(
                compareBy<Todo> {
                    when (it.priority) {
                        TodoPriority.URGENT -> 0
                        TodoPriority.HIGH   -> 1
                        TodoPriority.MEDIUM -> 2
                        TodoPriority.LOW    -> 3
                    }
                }.thenBy { it.deadline ?: LocalDateTime.MAX }
            )
            ?.map { TodoWidgetItem(it.id, it.title, it.priority.name) }
            ?: emptyList()
        val todosJson = Json.encodeToString(items)

        glanceIds.forEach { glanceId ->
            updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                prefs.toMutablePreferences().apply {
                    this[TodoWidget.TODOS_JSON_KEY] = todosJson
                }
            }
            TodoWidget().update(context, glanceId)
        }
    }
}

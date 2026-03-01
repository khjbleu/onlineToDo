package com.onlinetodo.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.*
import androidx.glance.action.*
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.layout.*
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.*
import com.onlinetodo.core.data.repository.TodoRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import javax.inject.Inject

class TodoWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val todosJson = prefs[TODOS_JSON_KEY] ?: "[]"
            val todos = try {
                Json.decodeFromString<List<TodoWidgetItem>>(todosJson)
            } catch (e: Exception) {
                emptyList()
            }
            GlanceTheme {
                AppWidgetColumn(todos = todos)
            }
        }
    }

    companion object {
        val TODOS_JSON_KEY = stringPreferencesKey("widget_todos_json")
    }
}

@Composable
private fun AppWidgetColumn(todos: List<TodoWidgetItem>) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .padding(12.dp)
            .appWidgetBackground()
            .cornerRadius(16.dp)
    ) {
        // Header
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "오늘 할 일 (${todos.size})",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = GlanceModifier.defaultWeight()
            )

            // 빠른 추가 버튼
            Box(
                modifier = GlanceModifier
                    .size(28.dp)
                    .clickable(actionStartActivity<QuickAddActivity>())
                    .background(GlanceTheme.colors.primary)
                    .cornerRadius(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+",
                    style = TextStyle(
                        color = GlanceTheme.colors.onPrimary,
                        fontSize = 18.sp
                    )
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        if (todos.isEmpty()) {
            Box(
                modifier = GlanceModifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "오늘 할 일이 없습니다",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                )
            }
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                items(todos.take(5)) { todo ->
                    WidgetTodoItem(todo = todo)
                }
                if (todos.size > 5) {
                    item {
                        Text(
                            text = "외 ${todos.size - 5}개 더...",
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 11.sp
                            ),
                            modifier = GlanceModifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetTodoItem(todo: TodoWidgetItem) {
    val priorityIndicator = when (todo.priority) {
        "URGENT" -> "🔴"
        "HIGH"   -> "🟠"
        "MEDIUM" -> "🟡"
        else     -> "⚪"
    }

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // GAP-1: 완료 체크 버튼 — 탭하면 CompleteTodoCallback 실행 후 DONE 처리
        Box(
            modifier = GlanceModifier
                .size(22.dp)
                .background(GlanceTheme.colors.outline)
                .cornerRadius(11.dp)
                .clickable(
                    actionRunCallback<CompleteTodoCallback>(
                        actionParametersOf(CompleteTodoCallback.TODO_ID_KEY to todo.id)
                    )
                ),
            contentAlignment = Alignment.Center
        ) { /* 빈 원형 체크박스 */ }

        Spacer(modifier = GlanceModifier.width(6.dp))

        // 우선순위 이모지
        Text(
            text = priorityIndicator,
            modifier = GlanceModifier.padding(end = 4.dp)
        )

        // 할 일 제목 — 탭하면 상세 화면으로 이동
        Text(
            text = todo.title,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 13.sp
            ),
            maxLines = 1,
            modifier = GlanceModifier
                .defaultWeight()
                .clickable(
                    actionStartActivity(
                        Intent().apply {
                            action = "com.onlinetodo.OPEN_TODO"
                            putExtra("todo_id", todo.id)
                        }
                    )
                )
        )
    }
}

/**
 * GAP-2: @AndroidEntryPoint를 통해 TodoRepository를 주입받아,
 * 위젯의 주기적 갱신(updatePeriodMillis) 시에도 Room DB에서 오늘 할 일을 직접 조회해 표시한다.
 */
@AndroidEntryPoint
class TodoWidgetReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = TodoWidget()

    @Inject lateinit var todoRepository: TodoRepository

    /** 수신기는 단명(short-lived)이므로 SupervisorJob + IO로 독립 스코프 사용 */
    private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        // Room DB에서 오늘 미완료 할 일을 가져와 위젯 갱신
        receiverScope.launch {
            runCatching {
                val todos = todoRepository.getTodayTodos().first()
                TodoWidgetUpdater.update(context, todos)
            }
        }
    }
}

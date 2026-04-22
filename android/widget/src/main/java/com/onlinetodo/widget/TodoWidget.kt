package com.onlinetodo.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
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

    override val sizeMode = SizeMode.Responsive(
        setOf(SMALL, MEDIUM, LARGE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val todosJson = prefs[TODOS_JSON_KEY] ?: "[]"
            val todos = try {
                Json.decodeFromString<List<TodoWidgetItem>>(todosJson)
            } catch (e: Exception) {
                emptyList()
            }
            val size = LocalSize.current
            GlanceTheme {
                when {
                    size.width < MEDIUM.width -> SmallWidgetLayout(todos = todos)
                    size.width < LARGE.width -> MediumWidgetLayout(todos = todos)
                    else -> LargeWidgetLayout(todos = todos)
                }
            }
        }
    }

    companion object {
        val TODOS_JSON_KEY = stringPreferencesKey("widget_todos_json")

        // 2×1: 컴팩트 한 줄 요약
        val SMALL = DpSize(110.dp, 40.dp)
        // 3×2: 헤더 + 할 일 2~3개
        val MEDIUM = DpSize(180.dp, 100.dp)
        // 4×3+: 전체 목록
        val LARGE = DpSize(250.dp, 140.dp)
    }
}

/**
 * Small (2×1): 한 줄에 할 일 개수 + 빠른 추가 버튼
 */
@Composable
private fun SmallWidgetLayout(todos: List<TodoWidgetItem>) {
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .appWidgetBackground()
            .cornerRadius(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = "할 일",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = "${todos.size}개",
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }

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
}

/**
 * Medium (3×2): 헤더 + 할 일 최대 3개
 */
@Composable
private fun MediumWidgetLayout(todos: List<TodoWidgetItem>) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .padding(10.dp)
            .appWidgetBackground()
            .cornerRadius(16.dp)
    ) {
        // Header
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "할 일 (${todos.size})",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = GlanceModifier.defaultWeight()
            )
            Box(
                modifier = GlanceModifier
                    .size(24.dp)
                    .clickable(actionStartActivity<QuickAddActivity>())
                    .background(GlanceTheme.colors.primary)
                    .cornerRadius(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+",
                    style = TextStyle(
                        color = GlanceTheme.colors.onPrimary,
                        fontSize = 16.sp
                    )
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(4.dp))

        if (todos.isEmpty()) {
            Box(
                modifier = GlanceModifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "할 일 없음",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                )
            }
        } else {
            todos.take(3).forEach { todo ->
                CompactTodoItem(todo = todo)
            }
            if (todos.size > 3) {
                Text(
                    text = "+${todos.size - 3}개 더",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 10.sp
                    ),
                    modifier = GlanceModifier.padding(top = 2.dp)
                )
            }
        }
    }
}

/**
 * Large (4×3+): 기존 전체 레이아웃 — 헤더 + 스크롤 가능한 할 일 최대 5개
 */
@Composable
private fun LargeWidgetLayout(todos: List<TodoWidgetItem>) {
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

/**
 * Medium용 컴팩트 할 일 아이템 (체크박스 없이 우선순위 + 제목만)
 */
@Composable
private fun CompactTodoItem(todo: TodoWidgetItem) {
    val priorityIndicator = when (todo.priority) {
        "URGENT" -> "🔴"
        "HIGH"   -> "🟠"
        "MEDIUM" -> "🟡"
        else     -> "⚪"
    }
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = priorityIndicator, modifier = GlanceModifier.padding(end = 4.dp))
        Text(
            text = todo.title,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 12.sp
            ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight()
        )
    }
}

/**
 * Large용 할 일 아이템 — 체크 버튼 + 우선순위 + 제목 (탭 시 상세 화면 이동)
 */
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

        Text(
            text = priorityIndicator,
            modifier = GlanceModifier.padding(end = 4.dp)
        )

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

@AndroidEntryPoint
class TodoWidgetReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = TodoWidget()

    @Inject lateinit var todoRepository: TodoRepository

    private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        receiverScope.launch {
            runCatching {
                val todos = todoRepository.getTodayTodos().first()
                TodoWidgetUpdater.update(context, todos)
            }
        }
    }
}

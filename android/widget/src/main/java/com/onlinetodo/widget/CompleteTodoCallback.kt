package com.onlinetodo.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first

/**
 * 위젯에서 할 일 완료 체크 버튼을 탭할 때 실행되는 Glance ActionCallback.
 *
 * Glance ActionCallback은 Hilt 주입을 직접 지원하지 않으므로,
 * EntryPointAccessors를 통해 TodoRepository를 수동으로 가져온다.
 */
class CompleteTodoCallback : ActionCallback {

    companion object {
        /** 완료 처리할 Todo의 ID를 전달하는 파라미터 키 */
        val TODO_ID_KEY = ActionParameters.Key<Long>("todo_id")
    }

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val todoId = parameters[TODO_ID_KEY] ?: return

        // EntryPoint를 통해 Hilt SingletonComponent에서 TodoRepository 획득
        val todoRepository = EntryPointAccessors
            .fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
            .todoRepository()

        // 1. 해당 할 일을 DONE 상태로 변경 (네트워크 실패 시 로컬 반영)
        todoRepository.updateStatus(todoId, "DONE")

        // 2. 갱신된 오늘 할 일 목록으로 위젯 새로 고침
        val updatedTodos = todoRepository.getTodayTodos().first()
        TodoWidgetUpdater.update(context, updatedTodos)
    }
}

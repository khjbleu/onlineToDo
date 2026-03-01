package com.onlinetodo.widget

import kotlinx.serialization.Serializable

/**
 * 위젯에 표시할 할 일 항목의 경량 모델.
 * 전체 Todo 모델 대신 위젯에 필요한 최소 데이터만 포함한다.
 * PreferencesGlanceStateDefinition을 통해 JSON으로 직렬화/역직렬화된다.
 */
@Serializable
data class TodoWidgetItem(
    val id: Long,
    val title: String,
    val priority: String   // TodoPriority.name (LOW/MEDIUM/HIGH/URGENT)
)

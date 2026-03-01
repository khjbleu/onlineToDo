package com.onlinetodo.widget

import com.onlinetodo.core.data.repository.TodoRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Glance ActionCallback 등 Hilt 주입이 불가한 컴포넌트에서
 * SingletonComponent의 빈(Bean)에 접근하기 위한 EntryPoint.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun todoRepository(): TodoRepository
}

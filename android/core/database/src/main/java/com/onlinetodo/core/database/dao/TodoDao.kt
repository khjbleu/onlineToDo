package com.onlinetodo.core.database.dao

import androidx.room.*
import com.onlinetodo.core.database.entity.TodoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {
    @Query("SELECT * FROM todos WHERE teamId IS NULL ORDER BY deadline ASC, CASE priority WHEN 'URGENT' THEN 0 WHEN 'HIGH' THEN 1 WHEN 'MEDIUM' THEN 2 ELSE 3 END")
    fun getMyTodos(): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todos WHERE teamId = :teamId ORDER BY deadline ASC")
    fun getTeamTodos(teamId: Long): Flow<List<TodoEntity>>

    @Query("""
        SELECT * FROM todos
        WHERE (:categoryId IS NULL OR categoryId = :categoryId)
          AND (:status IS NULL OR status = :status)
          AND (:teamId IS NULL OR teamId = :teamId)
        ORDER BY
            CASE status WHEN 'DONE' THEN 1 ELSE 0 END ASC,
            CASE priority WHEN 'URGENT' THEN 0 WHEN 'HIGH' THEN 1 WHEN 'MEDIUM' THEN 2 ELSE 3 END ASC,
            deadline ASC,
            createdAt DESC
    """)
    fun getFilteredTodos(categoryId: Long?, status: String?, teamId: Long?): Flow<List<TodoEntity>>

    @Query("""
        SELECT * FROM todos WHERE
            (deadline BETWEEN :start AND :end)
            OR (startDate BETWEEN :start AND :end)
            OR (startDate <= :start AND deadline >= :end)
            OR (startDate IS NULL AND deadline BETWEEN :start AND :end)
    """)
    fun getTodosForDateRange(start: String, end: String): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todos WHERE id = :id")
    suspend fun getTodoById(id: Long): TodoEntity?

    @Query("SELECT * FROM todos WHERE status != 'DONE' AND date(deadline) = date('now')")
    fun getTodayTodos(): Flow<List<TodoEntity>>

    @Upsert
    suspend fun upsertTodo(todo: TodoEntity)

    @Upsert
    suspend fun upsertTodos(todos: List<TodoEntity>)

    @Query("DELETE FROM todos WHERE id = :id")
    suspend fun deleteTodo(id: Long)

    @Query("SELECT * FROM todos WHERE pendingSync = 1")
    suspend fun getPendingSyncTodos(): List<TodoEntity>

    @Query("UPDATE todos SET pendingSync = 0 WHERE id = :id")
    suspend fun markSynced(id: Long)
}

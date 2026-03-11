package com.onlinetodo.core.database.dao

import androidx.room.*
import com.onlinetodo.core.database.entity.AttachmentEntity
import com.onlinetodo.core.database.entity.TodoEntity
import kotlinx.coroutines.flow.Flow

/** TodoEntity + attachments 결합 — @Relation으로 자동 로드 */
data class TodoWithAttachments(
    @Embedded val todo: TodoEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "todoId"
    )
    val attachments: List<AttachmentEntity>
)

@Dao
interface TodoDao {
    /** 내 개인 할 일 (팀 없음) — userId로 격리 */
    @Query("""
        SELECT * FROM todos
        WHERE userId = :userId AND teamId IS NULL
        ORDER BY
            CASE status WHEN 'DONE' THEN 1 ELSE 0 END ASC,
            CASE priority WHEN 'URGENT' THEN 0 WHEN 'HIGH' THEN 1 WHEN 'MEDIUM' THEN 2 ELSE 3 END ASC,
            deadline ASC
    """)
    fun getMyTodos(userId: Long): Flow<List<TodoEntity>>

    /** 팀 할 일 — teamId로 조회 (팀 멤버십은 서버에서 검증) */
    @Query("SELECT * FROM todos WHERE teamId = :teamId ORDER BY deadline ASC")
    fun getTeamTodos(teamId: Long): Flow<List<TodoEntity>>

    /**
     * 필터 조회 + 첨부파일 포함
     * - teamId 없음: 현재 사용자의 개인 할 일만
     * - teamId 있음: 해당 팀 할 일 (작성자 무관 — 팀 내 공유)
     */
    @Transaction
    @Query("""
        SELECT * FROM todos
        WHERE ((:teamId IS NULL AND userId = :userId) OR (:teamId IS NOT NULL AND teamId = :teamId))
        AND (:categoryId IS NULL OR categoryId = :categoryId)
        AND (:status IS NULL OR status = :status)
        ORDER BY
            CASE status WHEN 'DONE' THEN 1 ELSE 0 END ASC,
            CASE priority WHEN 'URGENT' THEN 0 WHEN 'HIGH' THEN 1 WHEN 'MEDIUM' THEN 2 ELSE 3 END ASC,
            deadline ASC,
            createdAt DESC
    """)
    fun getFilteredTodosWithAttachments(userId: Long, categoryId: Long?, status: String?, teamId: Long?): Flow<List<TodoWithAttachments>>

    /** 하위 호환성 유지용 (위젯 등에서 사용) */
    @Query("""
        SELECT * FROM todos
        WHERE ((:teamId IS NULL AND userId = :userId) OR (:teamId IS NOT NULL AND teamId = :teamId))
        AND (:categoryId IS NULL OR categoryId = :categoryId)
        AND (:status IS NULL OR status = :status)
        ORDER BY
            CASE status WHEN 'DONE' THEN 1 ELSE 0 END ASC,
            CASE priority WHEN 'URGENT' THEN 0 WHEN 'HIGH' THEN 1 WHEN 'MEDIUM' THEN 2 ELSE 3 END ASC,
            deadline ASC,
            createdAt DESC
    """)
    fun getFilteredTodos(userId: Long, categoryId: Long?, status: String?, teamId: Long?): Flow<List<TodoEntity>>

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

    /** 단일 할 일 + 첨부파일 포함 조회 (상세 페이지용) */
    @Transaction
    @Query("SELECT * FROM todos WHERE id = :id")
    suspend fun getTodoByIdWithAttachments(id: Long): TodoWithAttachments?

    @Query("SELECT * FROM todos WHERE status != 'DONE' AND date(deadline) = date('now')")
    fun getTodayTodos(): Flow<List<TodoEntity>>

    @Upsert
    suspend fun upsertTodo(todo: TodoEntity)

    @Upsert
    suspend fun upsertTodos(todos: List<TodoEntity>)

    @Query("DELETE FROM todos WHERE id = :id")
    suspend fun deleteTodo(id: Long)

    /** 로그아웃 / 계정 전환 시 전체 삭제 */
    @Query("DELETE FROM todos")
    suspend fun deleteAllTodos()

    @Query("SELECT * FROM todos WHERE pendingSync = 1")
    suspend fun getPendingSyncTodos(): List<TodoEntity>

    @Query("UPDATE todos SET pendingSync = 0 WHERE id = :id")
    suspend fun markSynced(id: Long)
}

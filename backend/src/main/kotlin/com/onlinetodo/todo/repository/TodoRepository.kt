package com.onlinetodo.todo.repository

import com.onlinetodo.todo.entity.Todo
import com.onlinetodo.todo.entity.TodoStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.LocalDateTime

interface TodoRepository : JpaRepository<Todo, Long> {

    fun findByUserIdAndTeamIsNull(userId: Long, pageable: Pageable): Page<Todo>

    fun findByTeamId(teamId: Long, pageable: Pageable): Page<Todo>

    @Query("""
        SELECT t FROM Todo t
        WHERE t.user.id = :userId
        AND t.team IS NULL
        AND (:categoryId IS NULL OR t.category.id = :categoryId)
        AND (:status IS NULL OR t.status = :status)
        ORDER BY t.deadline ASC NULLS LAST, t.priority DESC
    """)
    fun findByUserWithFilters(
        @Param("userId") userId: Long,
        @Param("categoryId") categoryId: Long?,
        @Param("status") status: TodoStatus?,
        pageable: Pageable
    ): Page<Todo>

    /**
     * 사용자가 접근 가능한 모든 할일 반환:
     * - 개인 할일 (team IS NULL, user.id = userId)
     * - 팀 할일 (해당 팀의 멤버인 경우)
     */
    @Query("""
        SELECT DISTINCT t FROM Todo t
        WHERE (
            (t.user.id = :userId AND t.team IS NULL)
            OR (t.team IS NOT NULL AND EXISTS (
                SELECT 1 FROM TeamMember tm WHERE tm.team.id = t.team.id AND tm.user.id = :userId
            ))
        )
        AND (:categoryId IS NULL OR t.category.id = :categoryId)
        AND (:status IS NULL OR t.status = :status)
        ORDER BY t.deadline ASC NULLS LAST, t.priority DESC
    """)
    fun findAllAccessibleByUser(
        @Param("userId") userId: Long,
        @Param("categoryId") categoryId: Long?,
        @Param("status") status: TodoStatus?,
        pageable: Pageable
    ): Page<Todo>

    @Query("""
        SELECT t FROM Todo t
        WHERE t.user.id = :userId
        AND t.team IS NULL
        AND t.deadline BETWEEN :start AND :end
    """)
    fun findByUserIdAndDeadlineBetween(
        @Param("userId") userId: Long,
        @Param("start") start: LocalDateTime,
        @Param("end") end: LocalDateTime
    ): List<Todo>

    @Query("""
        SELECT t FROM Todo t
        WHERE (t.user.id = :userId OR t.team.id IN :teamIds)
        AND t.updatedAt > :since
    """)
    fun findModifiedSince(
        @Param("userId") userId: Long,
        @Param("teamIds") teamIds: List<Long>,
        @Param("since") since: LocalDateTime
    ): List<Todo>
}

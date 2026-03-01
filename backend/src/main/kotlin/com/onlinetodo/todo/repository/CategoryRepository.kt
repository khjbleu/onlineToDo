package com.onlinetodo.todo.repository

import com.onlinetodo.todo.entity.Category
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface CategoryRepository : JpaRepository<Category, Long> {

    fun findByUserIdOrderBySortOrder(userId: Long): List<Category>

    fun findByTeamIdOrderBySortOrder(teamId: Long): List<Category>

    @Query("""
        SELECT c FROM Category c
        WHERE (c.user.id = :userId AND c.team IS NULL)
        OR c.team.id IN :teamIds
        ORDER BY c.sortOrder
    """)
    fun findAllAccessible(
        @Param("userId") userId: Long,
        @Param("teamIds") teamIds: List<Long>
    ): List<Category>
}

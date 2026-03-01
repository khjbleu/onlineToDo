package com.onlinetodo.todo.repository

import com.onlinetodo.todo.entity.Comment
import org.springframework.data.jpa.repository.JpaRepository

interface CommentRepository : JpaRepository<Comment, Long> {
    fun findByTodoIdOrderByCreatedAtDesc(todoId: Long): List<Comment>
}

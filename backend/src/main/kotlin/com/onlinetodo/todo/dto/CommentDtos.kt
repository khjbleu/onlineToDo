package com.onlinetodo.todo.dto

import com.onlinetodo.todo.entity.Comment
import jakarta.validation.constraints.NotBlank
import java.time.LocalDateTime

data class CreateCommentRequest(
    @field:NotBlank
    val content: String
)

data class CommentResponse(
    val id: Long,
    val todoId: Long,
    val userId: Long,
    val userName: String,
    val userProfileImageUrl: String?,
    val content: String,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
)

fun Comment.toResponse() = CommentResponse(
    id = id,
    todoId = todo.id,
    userId = user.id,
    userName = user.name,
    userProfileImageUrl = user.profileImageUrl,
    content = content,
    createdAt = createdAt,
    updatedAt = updatedAt
)

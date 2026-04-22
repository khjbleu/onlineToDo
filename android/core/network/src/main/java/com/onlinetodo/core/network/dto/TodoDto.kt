package com.onlinetodo.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class TodoDto(
    val id: Long,
    val title: String,
    val description: String? = null,
    val categoryId: Long? = null,
    val categoryName: String? = null,
    val userId: Long,
    val userName: String,
    val teamId: Long? = null,
    val assigneeId: Long? = null,
    val assigneeName: String? = null,
    val status: String,
    val priority: String,
    val startDate: String? = null,
    val deadline: String? = null,
    val completedAt: String? = null,
    val attachments: List<AttachmentDto> = emptyList(),
    val commentCount: Int = 0,
    val syncVersion: Long = 0,
    val createdAt: String,
    val updatedAt: String
)

@Serializable
data class AttachmentDto(
    val id: Long,
    val type: String,
    val url: String,
    val fileName: String? = null
)

@Serializable
data class CreateTodoRequest(
    val title: String,
    val description: String? = null,
    val categoryId: Long? = null,
    val teamId: Long? = null,
    val assigneeId: Long? = null,
    val priority: String = "MEDIUM",
    val startDate: String? = null,
    val deadline: String? = null,
    val links: List<String>? = null
)

@Serializable
data class UpdateTodoRequest(
    val title: String? = null,
    val description: String? = null,
    val categoryId: Long? = null,
    val assigneeId: Long? = null,
    val priority: String? = null,
    val status: String? = null,
    val startDate: String? = null,
    val deadline: String? = null
)

@Serializable
data class UpdateStatusRequest(
    val status: String
)

@Serializable
data class CategoryDto(
    val id: Long,
    val name: String,
    val color: String? = null,
    val icon: String? = null,
    val userId: Long? = null,
    val teamId: Long? = null,
    val sortOrder: Int = 0
)

@Serializable
data class CreateCategoryRequest(
    val name: String,
    val color: String? = null,
    val icon: String? = null,
    val teamId: Long? = null,
    val sortOrder: Int = 0
)

@Serializable
data class CommentDto(
    val id: Long,
    val todoId: Long,
    val userId: Long,
    val userName: String,
    val userProfileImageUrl: String? = null,
    val content: String,
    val createdAt: String,
    val updatedAt: String
)

@Serializable
data class CreateCommentRequest(
    val content: String
)

package com.onlinetodo.todo.dto

import com.onlinetodo.todo.entity.*
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.LocalDateTime

data class CreateTodoRequest(
    @field:NotBlank
    @field:Size(max = 300)
    val title: String,

    val description: String? = null,
    val categoryId: Long? = null,
    val teamId: Long? = null,
    val assigneeId: Long? = null,
    val priority: TodoPriority = TodoPriority.MEDIUM,
    val startDate: LocalDateTime? = null,
    val deadline: LocalDateTime? = null,
    val links: List<String>? = null
)

data class UpdateTodoRequest(
    @field:Size(max = 300)
    val title: String? = null,

    val description: String? = null,
    val categoryId: Long? = null,
    val assigneeId: Long? = null,
    val priority: TodoPriority? = null,
    val status: TodoStatus? = null,
    val startDate: LocalDateTime? = null,
    val deadline: LocalDateTime? = null
)

data class UpdateStatusRequest(
    val status: TodoStatus
)

data class TodoResponse(
    val id: Long,
    val title: String,
    val description: String?,
    val categoryId: Long?,
    val categoryName: String?,
    val userId: Long,
    val userName: String,
    val teamId: Long?,
    val assigneeId: Long?,
    val assigneeName: String?,
    val status: TodoStatus,
    val priority: TodoPriority,
    val startDate: LocalDateTime?,
    val deadline: LocalDateTime?,
    val completedAt: LocalDateTime?,
    val attachments: List<AttachmentResponse>,
    val commentCount: Int,
    val syncVersion: Long,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
)

data class AttachmentResponse(
    val id: Long,
    val type: AttachmentType,
    val url: String,
    val fileName: String?
)

data class TodoFilterParams(
    val categoryId: Long? = null,
    val status: TodoStatus? = null,
    val teamId: Long? = null,
    val startDate: LocalDateTime? = null,
    val endDate: LocalDateTime? = null
)

fun Todo.toResponse() = TodoResponse(
    id = id,
    title = title,
    description = description,
    categoryId = category?.id,
    categoryName = category?.name,
    userId = user.id,
    userName = user.name,
    teamId = team?.id,
    assigneeId = assignee?.id,
    assigneeName = assignee?.name,
    status = status,
    priority = priority,
    startDate = startDate,
    deadline = deadline,
    completedAt = completedAt,
    attachments = attachments.map { it.toResponse() },
    commentCount = comments.size,
    syncVersion = syncVersion,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun TodoAttachment.toResponse() = AttachmentResponse(
    id = id,
    type = type,
    url = url,
    fileName = fileName
)

package com.onlinetodo.core.model

import kotlinx.serialization.Serializable
import java.time.LocalDateTime

data class Todo(
    val id: Long = 0,
    val title: String,
    val description: String? = null,
    val categoryId: Long? = null,
    val categoryName: String? = null,
    val userId: Long = 0,
    val userName: String = "",
    val teamId: Long? = null,
    val assigneeId: Long? = null,
    val assigneeName: String? = null,
    val status: TodoStatus = TodoStatus.TODO,
    val priority: TodoPriority = TodoPriority.MEDIUM,
    val startDate: LocalDateTime? = null,
    val deadline: LocalDateTime? = null,
    val completedAt: LocalDateTime? = null,
    val attachments: List<Attachment> = emptyList(),
    val commentCount: Int = 0,
    val syncVersion: Long = 0,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val updatedAt: LocalDateTime = LocalDateTime.now()
)

enum class TodoStatus { TODO, IN_PROGRESS, DONE }
enum class TodoPriority { LOW, MEDIUM, HIGH, URGENT }

data class Attachment(
    val id: Long = 0,
    val type: AttachmentType,
    val url: String,
    val fileName: String? = null,
    val localFilePath: String? = null
)

enum class AttachmentType { LINK, IMAGE }

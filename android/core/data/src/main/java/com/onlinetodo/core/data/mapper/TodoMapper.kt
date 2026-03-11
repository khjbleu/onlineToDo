package com.onlinetodo.core.data.mapper

import com.onlinetodo.core.database.dao.TodoWithAttachments
import com.onlinetodo.core.database.entity.*
import com.onlinetodo.core.model.*
import com.onlinetodo.core.network.dto.AttachmentDto
import com.onlinetodo.core.network.dto.TodoDto
import com.onlinetodo.core.network.dto.CategoryDto
import com.onlinetodo.core.network.dto.CommentDto
import com.onlinetodo.core.network.dto.TeamDto
import java.time.LocalDateTime

// DTO → Entity
fun TodoDto.toEntity() = TodoEntity(
    id = id,
    title = title,
    description = description,
    categoryId = categoryId,
    categoryName = categoryName,
    userId = userId,
    userName = userName,
    teamId = teamId,
    assigneeId = assigneeId,
    assigneeName = assigneeName,
    status = status,
    priority = priority,
    startDate = startDate,
    deadline = deadline,
    completedAt = completedAt,
    commentCount = commentCount,
    syncVersion = syncVersion,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun CategoryDto.toEntity() = CategoryEntity(
    id = id,
    name = name,
    color = color,
    icon = icon,
    userId = userId,
    teamId = teamId,
    sortOrder = sortOrder
)

fun CommentDto.toEntity() = CommentEntity(
    id = id,
    todoId = todoId,
    userId = userId,
    userName = userName,
    userProfileImageUrl = userProfileImageUrl,
    content = content,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun TeamDto.toEntity() = TeamEntity(
    id = id,
    name = name,
    description = description,
    inviteCode = inviteCode,
    createdById = createdById,
    memberCount = memberCount,
    createdAt = createdAt
)

/** AttachmentDto → AttachmentEntity (todoId 필요) */
fun AttachmentDto.toEntity(todoId: Long) = AttachmentEntity(
    id = id,
    todoId = todoId,
    type = type,
    url = url,
    fileName = fileName
)

// ISO datetime 문자열 → LocalDateTime 안전 파싱
private fun parseDateTime(value: String?): LocalDateTime? =
    value?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }

// Entity → Model
fun TodoEntity.toModel() = Todo(
    id = id,
    title = title,
    description = description,
    categoryId = categoryId,
    categoryName = categoryName,
    userId = userId,
    userName = userName,
    teamId = teamId,
    assigneeId = assigneeId,
    assigneeName = assigneeName,
    status = TodoStatus.valueOf(status),
    priority = TodoPriority.valueOf(priority),
    startDate = parseDateTime(startDate),
    deadline = parseDateTime(deadline),
    completedAt = parseDateTime(completedAt),
    syncVersion = syncVersion,
    commentCount = commentCount,
    createdAt = parseDateTime(createdAt) ?: LocalDateTime.now(),
    updatedAt = parseDateTime(updatedAt) ?: LocalDateTime.now()
)

/** TodoWithAttachments → Todo (첨부파일 포함) */
fun TodoWithAttachments.toModel() = todo.toModel().copy(
    attachments = attachments.map {
        Attachment(
            id = it.id,
            type = AttachmentType.valueOf(it.type),
            url = it.url,
            fileName = it.fileName,
            localFilePath = it.localFilePath
        )
    }
)

fun CategoryEntity.toModel() = Category(
    id = id,
    name = name,
    color = color,
    icon = icon,
    userId = userId,
    teamId = teamId,
    sortOrder = sortOrder
)

fun CommentEntity.toModel() = Comment(
    id = id,
    todoId = todoId,
    userId = userId,
    userName = userName,
    userProfileImageUrl = userProfileImageUrl,
    content = content,
    createdAt = parseDateTime(createdAt) ?: LocalDateTime.now(),
    updatedAt = parseDateTime(updatedAt) ?: LocalDateTime.now()
)

fun TeamEntity.toModel() = Team(
    id = id,
    name = name,
    description = description,
    inviteCode = inviteCode,
    createdById = createdById,
    memberCount = memberCount
)

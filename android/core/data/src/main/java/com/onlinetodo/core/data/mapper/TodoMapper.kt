package com.onlinetodo.core.data.mapper

import com.onlinetodo.core.database.entity.*
import com.onlinetodo.core.model.*
import com.onlinetodo.core.network.dto.TodoDto
import com.onlinetodo.core.network.dto.CategoryDto
import com.onlinetodo.core.network.dto.CommentDto
import com.onlinetodo.core.network.dto.TeamDto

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
    syncVersion = syncVersion,
    commentCount = commentCount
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
    content = content
)

fun TeamEntity.toModel() = Team(
    id = id,
    name = name,
    description = description,
    inviteCode = inviteCode,
    createdById = createdById,
    memberCount = memberCount
)

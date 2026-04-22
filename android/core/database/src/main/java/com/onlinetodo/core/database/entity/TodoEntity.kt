package com.onlinetodo.core.database.entity

import androidx.room.*
import java.time.LocalDateTime

@Entity(tableName = "todos")
data class TodoEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val description: String?,
    val categoryId: Long?,
    val categoryName: String?,
    val userId: Long,
    val userName: String,
    val teamId: Long?,
    val assigneeId: Long?,
    val assigneeName: String?,
    val status: String,          // TODO, IN_PROGRESS, DONE
    val priority: String,        // LOW, MEDIUM, HIGH, URGENT
    val startDate: String?,      // ISO datetime string
    val deadline: String?,       // ISO datetime string
    val completedAt: String?,
    val commentCount: Int,
    val syncVersion: Long,
    val createdAt: String,
    val updatedAt: String,
    val pendingSync: Boolean = false,  // 오프라인 변경사항 동기화 대기
    val pendingAction: String? = null  // CREATE, UPDATE, DELETE
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val color: String?,
    val icon: String?,
    val userId: Long?,
    val teamId: Long?,
    val sortOrder: Int
)

@Entity(tableName = "attachments")
data class AttachmentEntity(
    @PrimaryKey val id: Long,
    val todoId: Long,
    val type: String,   // LINK, IMAGE
    val url: String,
    val fileName: String?,
    val localFilePath: String? = null,   // 로컬 파일 경로 (오프라인 표시용)
    val pendingSync: Boolean = false     // 서버 업로드 대기 플래그
)

@Entity(tableName = "comments")
data class CommentEntity(
    @PrimaryKey val id: Long,
    val todoId: Long,
    val userId: Long,
    val userName: String,
    val userProfileImageUrl: String?,
    val content: String,
    val createdAt: String,
    val updatedAt: String
)

@Entity(tableName = "teams")
data class TeamEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val description: String?,
    val inviteCode: String,
    val createdById: Long,
    val memberCount: Int,
    val createdAt: String
)

// 오프라인 대기 큐
@Entity(tableName = "pending_sync_queue")
data class PendingSyncEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entityType: String,  // TODO, CATEGORY, COMMENT
    val entityId: Long,
    val action: String,      // CREATE, UPDATE, DELETE
    val payload: String,     // JSON
    val createdAt: Long = System.currentTimeMillis()
)

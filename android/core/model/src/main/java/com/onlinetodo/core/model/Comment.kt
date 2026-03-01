package com.onlinetodo.core.model

import java.time.LocalDateTime

data class Comment(
    val id: Long = 0,
    val todoId: Long,
    val userId: Long,
    val userName: String,
    val userProfileImageUrl: String? = null,
    val content: String,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val updatedAt: LocalDateTime = LocalDateTime.now()
)

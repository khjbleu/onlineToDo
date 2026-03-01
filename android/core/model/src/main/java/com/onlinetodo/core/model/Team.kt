package com.onlinetodo.core.model

import java.time.LocalDateTime

data class Team(
    val id: Long = 0,
    val name: String,
    val description: String? = null,
    val inviteCode: String = "",
    val createdById: Long = 0,
    val memberCount: Int = 0,
    val createdAt: LocalDateTime = LocalDateTime.now()
)

data class TeamMember(
    val id: Long = 0,
    val userId: Long,
    val userName: String,
    val userProfileImageUrl: String? = null,
    val role: TeamRole,
    val joinedAt: LocalDateTime = LocalDateTime.now()
)

enum class TeamRole { OWNER, ADMIN, MEMBER }

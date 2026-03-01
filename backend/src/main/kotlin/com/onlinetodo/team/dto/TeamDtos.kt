package com.onlinetodo.team.dto

import com.onlinetodo.team.entity.Team
import com.onlinetodo.team.entity.TeamMember
import com.onlinetodo.team.entity.TeamRole
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.LocalDateTime

data class CreateTeamRequest(
    @field:NotBlank
    @field:Size(max = 100)
    val name: String,

    @field:Size(max = 500)
    val description: String? = null
)

data class JoinTeamRequest(
    @field:NotBlank
    val inviteCode: String
)

data class TeamResponse(
    val id: Long,
    val name: String,
    val description: String?,
    val inviteCode: String,
    val createdById: Long,
    val memberCount: Int,
    val createdAt: LocalDateTime
)

data class TeamMemberResponse(
    val id: Long,
    val userId: Long,
    val userName: String,
    val userProfileImageUrl: String?,
    val role: TeamRole,
    val joinedAt: LocalDateTime
)

fun Team.toResponse() = TeamResponse(
    id = id,
    name = name,
    description = description,
    inviteCode = inviteCode,
    createdById = createdBy.id,
    memberCount = members.size,
    createdAt = createdAt
)

fun TeamMember.toResponse() = TeamMemberResponse(
    id = id,
    userId = user.id,
    userName = user.name,
    userProfileImageUrl = user.profileImageUrl,
    role = role,
    joinedAt = createdAt
)

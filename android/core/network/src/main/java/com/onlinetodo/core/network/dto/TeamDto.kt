package com.onlinetodo.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class TeamDto(
    val id: Long,
    val name: String,
    val description: String? = null,
    val inviteCode: String,
    val createdById: Long,
    val memberCount: Int,
    val createdAt: String
)

@Serializable
data class TeamMemberDto(
    val id: Long,
    val userId: Long,
    val userName: String,
    val userProfileImageUrl: String? = null,
    val role: String,
    val joinedAt: String
)

@Serializable
data class CreateTeamRequest(
    val name: String,
    val description: String? = null
)

@Serializable
data class JoinTeamRequest(
    val inviteCode: String
)

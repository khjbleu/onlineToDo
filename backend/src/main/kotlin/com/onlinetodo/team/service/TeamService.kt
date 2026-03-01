package com.onlinetodo.team.service

import com.onlinetodo.auth.repository.UserRepository
import com.onlinetodo.common.exception.DuplicateException
import com.onlinetodo.common.exception.ForbiddenException
import com.onlinetodo.common.exception.NotFoundException
import com.onlinetodo.team.dto.*
import com.onlinetodo.team.entity.Team
import com.onlinetodo.team.entity.TeamRole
import com.onlinetodo.team.repository.TeamMemberRepository
import com.onlinetodo.team.repository.TeamRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
@Transactional
class TeamService(
    private val teamRepository: TeamRepository,
    private val teamMemberRepository: TeamMemberRepository,
    private val userRepository: UserRepository
) {

    @Transactional(readOnly = true)
    fun getMyTeams(userId: Long): List<TeamResponse> {
        return teamMemberRepository.findByUserId(userId)
            .map { it.team.toResponse() }
    }

    @Transactional(readOnly = true)
    fun getTeamMembers(userId: Long, teamId: Long): List<TeamMemberResponse> {
        if (!teamMemberRepository.existsByTeamIdAndUserId(teamId, userId)) {
            throw ForbiddenException("You are not a member of this team")
        }
        val team = teamRepository.findById(teamId)
            .orElseThrow { NotFoundException("Team", teamId) }
        return team.members.map { it.toResponse() }
    }

    fun createTeam(userId: Long, request: CreateTeamRequest): TeamResponse {
        val user = userRepository.findById(userId)
            .orElseThrow { NotFoundException("User", userId) }

        val inviteCode = generateInviteCode()

        val team = Team(
            name = request.name,
            description = request.description,
            inviteCode = inviteCode,
            createdBy = user
        )
        team.addMember(user, TeamRole.OWNER)

        return teamRepository.save(team).toResponse()
    }

    fun joinTeam(userId: Long, request: JoinTeamRequest): TeamResponse {
        val user = userRepository.findById(userId)
            .orElseThrow { NotFoundException("User", userId) }

        val team = teamRepository.findByInviteCode(request.inviteCode)
            .orElseThrow { NotFoundException("Team", "invite code: ${request.inviteCode}") }

        if (teamMemberRepository.existsByTeamIdAndUserId(team.id, userId)) {
            throw DuplicateException("team member", "You are already a member of this team")
        }

        team.addMember(user, TeamRole.MEMBER)
        return teamRepository.save(team).toResponse()
    }

    fun leaveTeam(userId: Long, teamId: Long) {
        val member = teamMemberRepository.findByTeamIdAndUserId(teamId, userId)
            .orElseThrow { NotFoundException("TeamMember", "team: $teamId, user: $userId") }

        if (member.role == TeamRole.OWNER) {
            throw ForbiddenException("Team owner cannot leave. Transfer ownership first or delete the team.")
        }

        teamMemberRepository.delete(member)
    }

    private fun generateInviteCode(): String {
        return UUID.randomUUID().toString().take(8).uppercase()
    }
}

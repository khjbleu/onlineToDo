package com.onlinetodo.team.repository

import com.onlinetodo.team.entity.TeamMember
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface TeamMemberRepository : JpaRepository<TeamMember, Long> {
    fun findByUserId(userId: Long): List<TeamMember>
    fun findByTeamIdAndUserId(teamId: Long, userId: Long): Optional<TeamMember>
    fun existsByTeamIdAndUserId(teamId: Long, userId: Long): Boolean
}

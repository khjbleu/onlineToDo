package com.onlinetodo.team.repository

import com.onlinetodo.team.entity.Team
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface TeamRepository : JpaRepository<Team, Long> {
    fun findByInviteCode(inviteCode: String): Optional<Team>
}

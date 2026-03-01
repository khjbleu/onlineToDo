package com.onlinetodo.team.entity

import com.onlinetodo.auth.entity.User
import com.onlinetodo.common.entity.BaseEntity
import jakarta.persistence.*

@Entity
@Table(
    name = "team_members",
    uniqueConstraints = [UniqueConstraint(columnNames = ["team_id", "user_id"])]
)
class TeamMember(

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    val team: Team,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    val user: User,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var role: TeamRole = TeamRole.MEMBER

) : BaseEntity()

enum class TeamRole {
    OWNER, ADMIN, MEMBER
}

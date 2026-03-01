package com.onlinetodo.team.entity

import com.onlinetodo.auth.entity.User
import com.onlinetodo.common.entity.BaseEntity
import jakarta.persistence.*

@Entity
@Table(name = "teams")
class Team(

    @Column(nullable = false, length = 100)
    var name: String,

    @Column(length = 500)
    var description: String? = null,

    @Column(name = "invite_code", unique = true, length = 20)
    var inviteCode: String,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    val createdBy: User,

    @OneToMany(mappedBy = "team", cascade = [CascadeType.ALL], orphanRemoval = true)
    val members: MutableList<TeamMember> = mutableListOf()

) : BaseEntity() {

    fun addMember(user: User, role: TeamRole = TeamRole.MEMBER): TeamMember {
        val member = TeamMember(team = this, user = user, role = role)
        members.add(member)
        return member
    }
}

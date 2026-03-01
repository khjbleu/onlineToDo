package com.onlinetodo.todo.entity

import com.onlinetodo.auth.entity.User
import com.onlinetodo.common.entity.BaseEntity
import com.onlinetodo.team.entity.Team
import jakarta.persistence.*

@Entity
@Table(name = "categories")
class Category(

    @Column(nullable = false, length = 100)
    var name: String,

    @Column(length = 7)
    var color: String? = null,

    @Column(length = 50)
    var icon: String? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    val user: User? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id")
    val team: Team? = null,

    @Column(name = "sort_order")
    var sortOrder: Int = 0

) : BaseEntity()

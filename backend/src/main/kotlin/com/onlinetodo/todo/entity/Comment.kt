package com.onlinetodo.todo.entity

import com.onlinetodo.auth.entity.User
import com.onlinetodo.common.entity.BaseTimeEntity
import jakarta.persistence.*

@Entity
@Table(name = "comments")
class Comment(

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "todo_id", nullable = false)
    val todo: Todo,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    val user: User,

    @Column(nullable = false, columnDefinition = "TEXT")
    var content: String

) : BaseTimeEntity()

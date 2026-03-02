package com.onlinetodo.todo.entity

import com.onlinetodo.auth.entity.User
import com.onlinetodo.common.entity.BaseTimeEntity
import com.onlinetodo.team.entity.Team
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "todos")
class Todo(

    @Column(nullable = false, length = 300)
    var title: String,

    @Column(columnDefinition = "TEXT")
    var description: String? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    var category: Category? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    val user: User,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id")
    val team: Team? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignee_id")
    var assignee: User? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: TodoStatus = TodoStatus.TODO,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var priority: TodoPriority = TodoPriority.MEDIUM,

    @Column(name = "start_date")
    var startDate: LocalDateTime? = null,

    @Column
    var deadline: LocalDateTime? = null,

    @Column(name = "completed_at")
    var completedAt: LocalDateTime? = null,

    @Column(name = "sync_version")
    var syncVersion: Long = 0,

    @OneToMany(mappedBy = "todo", cascade = [CascadeType.ALL], orphanRemoval = true)
    val attachments: MutableList<TodoAttachment> = mutableListOf(),

    @OneToMany(mappedBy = "todo", cascade = [CascadeType.ALL], orphanRemoval = true)
    val comments: MutableList<Comment> = mutableListOf()

) : BaseTimeEntity() {

    fun complete() {
        status = TodoStatus.DONE
        completedAt = LocalDateTime.now()
        syncVersion++
    }

    fun addAttachment(type: AttachmentType, url: String, fileName: String? = null): TodoAttachment {
        val attachment = TodoAttachment(todo = this, type = type, url = url, fileName = fileName)
        attachments.add(attachment)
        return attachment
    }
}

enum class TodoStatus {
    TODO, IN_PROGRESS, DONE
}

enum class TodoPriority {
    LOW, MEDIUM, HIGH, URGENT
}

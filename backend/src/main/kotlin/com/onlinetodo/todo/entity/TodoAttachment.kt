package com.onlinetodo.todo.entity

import com.onlinetodo.common.entity.BaseEntity
import jakarta.persistence.*

@Entity
@Table(name = "todo_attachments")
class TodoAttachment(

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "todo_id", nullable = false)
    val todo: Todo,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    val type: AttachmentType,

    @Column(nullable = false, length = 1000)
    val url: String,

    @Column(name = "file_name", length = 255)
    val fileName: String? = null

) : BaseEntity()

enum class AttachmentType {
    LINK, IMAGE
}

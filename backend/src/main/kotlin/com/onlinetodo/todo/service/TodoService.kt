package com.onlinetodo.todo.service

import com.onlinetodo.auth.repository.UserRepository
import com.onlinetodo.common.exception.ForbiddenException
import com.onlinetodo.common.exception.NotFoundException
import com.onlinetodo.team.repository.TeamMemberRepository
import com.onlinetodo.todo.dto.*
import com.onlinetodo.todo.entity.AttachmentType
import com.onlinetodo.todo.entity.Todo
import com.onlinetodo.todo.entity.TodoStatus
import com.onlinetodo.todo.repository.CategoryRepository
import com.onlinetodo.todo.repository.TodoRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class TodoService(
    private val todoRepository: TodoRepository,
    private val categoryRepository: CategoryRepository,
    private val userRepository: UserRepository,
    private val teamMemberRepository: TeamMemberRepository
) {

    @Transactional(readOnly = true)
    fun getTodos(userId: Long, filter: TodoFilterParams, pageable: Pageable): Page<TodoResponse> {
        return if (filter.teamId != null) {
            // 특정 팀 할일 조회 (팀 멤버십 검증 포함)
            verifyTeamAccess(userId, filter.teamId)
            todoRepository.findByTeamId(filter.teamId, pageable).map { it.toResponse() }
        } else {
            // 개인 할일 + 팀 할일(멤버인 팀) 통합 반환
            todoRepository.findAllAccessibleByUser(
                userId = userId,
                categoryId = filter.categoryId,
                status = filter.status,
                pageable = pageable
            ).map { it.toResponse() }
        }
    }

    @Transactional(readOnly = true)
    fun getTodo(userId: Long, todoId: Long): TodoResponse {
        val todo = findTodoWithAccess(userId, todoId)
        return todo.toResponse()
    }

    fun createTodo(userId: Long, request: CreateTodoRequest): TodoResponse {
        val user = userRepository.findById(userId)
            .orElseThrow { NotFoundException("User", userId) }

        val category = request.categoryId?.let {
            categoryRepository.findById(it)
                .orElseThrow { NotFoundException("Category", it) }
        }

        val team = request.teamId?.let {
            verifyTeamAccess(userId, it)
            val member = teamMemberRepository.findByUserId(userId)
                .first { m -> m.team.id == it }
            member.team
        }

        val assignee = request.assigneeId?.let {
            userRepository.findById(it)
                .orElseThrow { NotFoundException("User", it) }
        }

        val todo = Todo(
            title = request.title,
            description = request.description,
            category = category,
            user = user,
            team = team,
            assignee = assignee,
            priority = request.priority,
            startDate = request.startDate,
            deadline = request.deadline
        )

        // Add link attachments
        request.links?.forEach { link ->
            todo.addAttachment(AttachmentType.LINK, link)
        }

        return todoRepository.save(todo).toResponse()
    }

    fun updateTodo(userId: Long, todoId: Long, request: UpdateTodoRequest): TodoResponse {
        val todo = findTodoWithAccess(userId, todoId)

        request.title?.let { todo.title = it }
        request.description?.let { todo.description = it }
        request.priority?.let { todo.priority = it }
        request.startDate?.let { todo.startDate = it }
        request.deadline?.let { todo.deadline = it }
        request.status?.let {
            todo.status = it
            if (it == TodoStatus.DONE) todo.complete()
        }
        request.categoryId?.let { catId ->
            todo.category = categoryRepository.findById(catId)
                .orElseThrow { NotFoundException("Category", catId) }
        }
        request.assigneeId?.let { assigneeId ->
            todo.assignee = userRepository.findById(assigneeId)
                .orElseThrow { NotFoundException("User", assigneeId) }
        }

        todo.syncVersion++
        return todoRepository.save(todo).toResponse()
    }

    fun updateStatus(userId: Long, todoId: Long, request: UpdateStatusRequest): TodoResponse {
        val todo = findTodoWithAccess(userId, todoId)
        todo.status = request.status
        if (request.status == TodoStatus.DONE) {
            todo.complete()
        } else {
            todo.completedAt = null
        }
        todo.syncVersion++
        return todoRepository.save(todo).toResponse()
    }

    fun deleteTodo(userId: Long, todoId: Long) {
        val todo = findTodoWithAccess(userId, todoId)
        todoRepository.delete(todo)
    }

    fun addAttachment(userId: Long, todoId: Long, url: String, originalFileName: String?): AttachmentResponse {
        val todo = findTodoWithAccess(userId, todoId)
        val attachment = todo.addAttachment(AttachmentType.IMAGE, url, originalFileName)
        todo.syncVersion++
        todoRepository.save(todo)
        return attachment.toResponse()
    }

    fun removeAttachment(userId: Long, todoId: Long, attachmentId: Long): String {
        val todo = findTodoWithAccess(userId, todoId)
        val attachment = todo.attachments.find { it.id == attachmentId }
            ?: throw NotFoundException("Attachment", attachmentId)
        val url = attachment.url
        todo.attachments.remove(attachment)
        todo.syncVersion++
        todoRepository.save(todo)
        return url
    }

    private fun findTodoWithAccess(userId: Long, todoId: Long): Todo {
        val todo = todoRepository.findById(todoId)
            .orElseThrow { NotFoundException("Todo", todoId) }

        // Check access: owner, assignee, or team member
        val hasAccess = todo.user.id == userId
            || todo.assignee?.id == userId
            || (todo.team != null && teamMemberRepository.existsByTeamIdAndUserId(todo.team!!.id, userId))

        if (!hasAccess) throw ForbiddenException("You don't have access to this todo")
        return todo
    }

    private fun verifyTeamAccess(userId: Long, teamId: Long) {
        if (!teamMemberRepository.existsByTeamIdAndUserId(teamId, userId)) {
            throw ForbiddenException("You are not a member of this team")
        }
    }
}

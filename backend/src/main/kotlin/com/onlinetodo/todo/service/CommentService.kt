package com.onlinetodo.todo.service

import com.onlinetodo.auth.repository.UserRepository
import com.onlinetodo.common.exception.ForbiddenException
import com.onlinetodo.common.exception.NotFoundException
import com.onlinetodo.team.repository.TeamMemberRepository
import com.onlinetodo.todo.dto.*
import com.onlinetodo.todo.entity.Comment
import com.onlinetodo.todo.repository.CommentRepository
import com.onlinetodo.todo.repository.TodoRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class CommentService(
    private val commentRepository: CommentRepository,
    private val todoRepository: TodoRepository,
    private val userRepository: UserRepository,
    private val teamMemberRepository: TeamMemberRepository
) {

    @Transactional(readOnly = true)
    fun getComments(userId: Long, todoId: Long): List<CommentResponse> {
        verifyTodoAccess(userId, todoId)
        return commentRepository.findByTodoIdOrderByCreatedAtDesc(todoId).map { it.toResponse() }
    }

    fun createComment(userId: Long, todoId: Long, request: CreateCommentRequest): CommentResponse {
        verifyTodoAccess(userId, todoId)

        val todo = todoRepository.findById(todoId)
            .orElseThrow { NotFoundException("Todo", todoId) }
        val user = userRepository.findById(userId)
            .orElseThrow { NotFoundException("User", userId) }

        val comment = Comment(
            todo = todo,
            user = user,
            content = request.content
        )

        return commentRepository.save(comment).toResponse()
    }

    fun deleteComment(userId: Long, commentId: Long) {
        val comment = commentRepository.findById(commentId)
            .orElseThrow { NotFoundException("Comment", commentId) }

        if (comment.user.id != userId) {
            throw ForbiddenException("You can only delete your own comments")
        }

        commentRepository.delete(comment)
    }

    private fun verifyTodoAccess(userId: Long, todoId: Long) {
        val todo = todoRepository.findById(todoId)
            .orElseThrow { NotFoundException("Todo", todoId) }

        val hasAccess = todo.user.id == userId
            || todo.assignee?.id == userId
            || (todo.team != null && teamMemberRepository.existsByTeamIdAndUserId(todo.team!!.id, userId))

        if (!hasAccess) throw ForbiddenException("You don't have access to this todo")
    }
}

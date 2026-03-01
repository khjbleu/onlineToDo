package com.onlinetodo.todo.controller

import com.onlinetodo.common.dto.ApiResponse
import com.onlinetodo.todo.dto.CommentResponse
import com.onlinetodo.todo.dto.CreateCommentRequest
import com.onlinetodo.todo.service.CommentService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
class CommentController(
    private val commentService: CommentService
) {

    @GetMapping("/api/todos/{todoId}/comments")
    fun getComments(
        authentication: Authentication,
        @PathVariable todoId: Long
    ): ResponseEntity<ApiResponse<List<CommentResponse>>> {
        val userId = authentication.principal as Long
        return ResponseEntity.ok(ApiResponse.ok(commentService.getComments(userId, todoId)))
    }

    @PostMapping("/api/todos/{todoId}/comments")
    fun createComment(
        authentication: Authentication,
        @PathVariable todoId: Long,
        @Valid @RequestBody request: CreateCommentRequest
    ): ResponseEntity<ApiResponse<CommentResponse>> {
        val userId = authentication.principal as Long
        val response = commentService.createComment(userId, todoId, request)
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response))
    }

    @DeleteMapping("/api/comments/{id}")
    fun deleteComment(
        authentication: Authentication,
        @PathVariable id: Long
    ): ResponseEntity<ApiResponse<Unit>> {
        val userId = authentication.principal as Long
        commentService.deleteComment(userId, id)
        return ResponseEntity.ok(ApiResponse.ok())
    }
}

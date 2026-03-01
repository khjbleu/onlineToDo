package com.onlinetodo.todo.controller

import com.onlinetodo.common.dto.ApiResponse
import com.onlinetodo.common.dto.PagedResponse
import com.onlinetodo.todo.dto.*
import com.onlinetodo.todo.entity.TodoStatus
import com.onlinetodo.todo.service.TodoService
import jakarta.validation.Valid
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/todos")
class TodoController(
    private val todoService: TodoService
) {

    @GetMapping
    fun getTodos(
        authentication: Authentication,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
        @RequestParam(required = false) categoryId: Long?,
        @RequestParam(required = false) status: TodoStatus?,
        @RequestParam(required = false) teamId: Long?
    ): ResponseEntity<ApiResponse<PagedResponse<TodoResponse>>> {
        val userId = authentication.principal as Long
        val pageable = PageRequest.of(page, size, Sort.by("deadline").ascending())
        val filter = TodoFilterParams(categoryId = categoryId, status = status, teamId = teamId)
        val result = todoService.getTodos(userId, filter, pageable)

        val pagedResponse = PagedResponse(
            content = result.content,
            page = result.number,
            size = result.size,
            totalElements = result.totalElements,
            totalPages = result.totalPages,
            last = result.isLast
        )
        return ResponseEntity.ok(ApiResponse.ok(pagedResponse))
    }

    @GetMapping("/{id}")
    fun getTodo(
        authentication: Authentication,
        @PathVariable id: Long
    ): ResponseEntity<ApiResponse<TodoResponse>> {
        val userId = authentication.principal as Long
        return ResponseEntity.ok(ApiResponse.ok(todoService.getTodo(userId, id)))
    }

    @PostMapping
    fun createTodo(
        authentication: Authentication,
        @Valid @RequestBody request: CreateTodoRequest
    ): ResponseEntity<ApiResponse<TodoResponse>> {
        val userId = authentication.principal as Long
        val response = todoService.createTodo(userId, request)
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response))
    }

    @PutMapping("/{id}")
    fun updateTodo(
        authentication: Authentication,
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateTodoRequest
    ): ResponseEntity<ApiResponse<TodoResponse>> {
        val userId = authentication.principal as Long
        return ResponseEntity.ok(ApiResponse.ok(todoService.updateTodo(userId, id, request)))
    }

    @PatchMapping("/{id}/status")
    fun updateStatus(
        authentication: Authentication,
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateStatusRequest
    ): ResponseEntity<ApiResponse<TodoResponse>> {
        val userId = authentication.principal as Long
        return ResponseEntity.ok(ApiResponse.ok(todoService.updateStatus(userId, id, request)))
    }

    @DeleteMapping("/{id}")
    fun deleteTodo(
        authentication: Authentication,
        @PathVariable id: Long
    ): ResponseEntity<ApiResponse<Unit>> {
        val userId = authentication.principal as Long
        todoService.deleteTodo(userId, id)
        return ResponseEntity.ok(ApiResponse.ok())
    }
}

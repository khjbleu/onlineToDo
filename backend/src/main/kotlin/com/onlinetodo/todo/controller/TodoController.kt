package com.onlinetodo.todo.controller

import com.onlinetodo.common.dto.ApiResponse
import com.onlinetodo.common.dto.PagedResponse
import com.onlinetodo.common.service.FileStorageService
import com.onlinetodo.todo.dto.*
import com.onlinetodo.todo.entity.TodoStatus
import com.onlinetodo.todo.service.TodoService
import jakarta.validation.Valid
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile

@RestController
@RequestMapping("/api/todos")
class TodoController(
    private val todoService: TodoService,
    private val fileStorageService: FileStorageService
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

    @PostMapping("/{id}/attachments", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun uploadAttachment(
        authentication: Authentication,
        @PathVariable id: Long,
        @RequestPart("file") file: MultipartFile
    ): ResponseEntity<ApiResponse<AttachmentResponse>> {
        val userId = authentication.principal as Long
        val storedFileName = fileStorageService.storeFile(file)
        val url = "/uploads/$storedFileName"
        val response = todoService.addAttachment(userId, id, url, file.originalFilename)
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response))
    }

    @DeleteMapping("/{todoId}/attachments/{attachmentId}")
    fun deleteAttachment(
        authentication: Authentication,
        @PathVariable todoId: Long,
        @PathVariable attachmentId: Long
    ): ResponseEntity<ApiResponse<Unit>> {
        val userId = authentication.principal as Long
        val deletedUrl = todoService.removeAttachment(userId, todoId, attachmentId)
        // /uploads/ 경로의 파일만 삭제
        if (deletedUrl.startsWith("/uploads/")) {
            fileStorageService.deleteFile(deletedUrl.removePrefix("/uploads/"))
        }
        return ResponseEntity.ok(ApiResponse.ok())
    }
}

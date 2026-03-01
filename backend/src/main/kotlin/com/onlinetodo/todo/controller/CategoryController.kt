package com.onlinetodo.todo.controller

import com.onlinetodo.common.dto.ApiResponse
import com.onlinetodo.todo.dto.*
import com.onlinetodo.todo.service.CategoryService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/categories")
class CategoryController(
    private val categoryService: CategoryService
) {

    @GetMapping
    fun getCategories(authentication: Authentication): ResponseEntity<ApiResponse<List<CategoryResponse>>> {
        val userId = authentication.principal as Long
        return ResponseEntity.ok(ApiResponse.ok(categoryService.getCategories(userId)))
    }

    @PostMapping
    fun createCategory(
        authentication: Authentication,
        @Valid @RequestBody request: CreateCategoryRequest
    ): ResponseEntity<ApiResponse<CategoryResponse>> {
        val userId = authentication.principal as Long
        val response = categoryService.createCategory(userId, request)
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response))
    }

    @PutMapping("/{id}")
    fun updateCategory(
        authentication: Authentication,
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateCategoryRequest
    ): ResponseEntity<ApiResponse<CategoryResponse>> {
        val userId = authentication.principal as Long
        return ResponseEntity.ok(ApiResponse.ok(categoryService.updateCategory(userId, id, request)))
    }

    @DeleteMapping("/{id}")
    fun deleteCategory(
        authentication: Authentication,
        @PathVariable id: Long
    ): ResponseEntity<ApiResponse<Unit>> {
        val userId = authentication.principal as Long
        categoryService.deleteCategory(userId, id)
        return ResponseEntity.ok(ApiResponse.ok())
    }
}

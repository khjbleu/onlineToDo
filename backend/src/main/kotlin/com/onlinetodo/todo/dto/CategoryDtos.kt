package com.onlinetodo.todo.dto

import com.onlinetodo.todo.entity.Category
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class CreateCategoryRequest(
    @field:NotBlank
    @field:Size(max = 100)
    val name: String,

    val color: String? = null,
    val icon: String? = null,
    val teamId: Long? = null,
    val sortOrder: Int = 0
)

data class UpdateCategoryRequest(
    @field:Size(max = 100)
    val name: String? = null,

    val color: String? = null,
    val icon: String? = null,
    val sortOrder: Int? = null
)

data class CategoryResponse(
    val id: Long,
    val name: String,
    val color: String?,
    val icon: String?,
    val userId: Long?,
    val teamId: Long?,
    val sortOrder: Int
)

fun Category.toResponse() = CategoryResponse(
    id = id,
    name = name,
    color = color,
    icon = icon,
    userId = user?.id,
    teamId = team?.id,
    sortOrder = sortOrder
)

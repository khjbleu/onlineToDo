package com.onlinetodo.todo.service

import com.onlinetodo.auth.repository.UserRepository
import com.onlinetodo.common.exception.ForbiddenException
import com.onlinetodo.common.exception.NotFoundException
import com.onlinetodo.team.repository.TeamMemberRepository
import com.onlinetodo.team.repository.TeamRepository
import com.onlinetodo.todo.dto.*
import com.onlinetodo.todo.entity.Category
import com.onlinetodo.todo.repository.CategoryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class CategoryService(
    private val categoryRepository: CategoryRepository,
    private val userRepository: UserRepository,
    private val teamRepository: TeamRepository,
    private val teamMemberRepository: TeamMemberRepository
) {

    @Transactional(readOnly = true)
    fun getCategories(userId: Long): List<CategoryResponse> {
        val teamIds = teamMemberRepository.findByUserId(userId).map { it.team.id }
        return categoryRepository.findAllAccessible(userId, teamIds).map { it.toResponse() }
    }

    fun createCategory(userId: Long, request: CreateCategoryRequest): CategoryResponse {
        val user = userRepository.findById(userId)
            .orElseThrow { NotFoundException("User", userId) }

        val team = request.teamId?.let {
            if (!teamMemberRepository.existsByTeamIdAndUserId(it, userId)) {
                throw ForbiddenException("You are not a member of this team")
            }
            teamRepository.findById(it).orElseThrow { NotFoundException("Team", it) }
        }

        val category = Category(
            name = request.name,
            color = request.color,
            icon = request.icon,
            user = if (team == null) user else null,
            team = team,
            sortOrder = request.sortOrder
        )

        return categoryRepository.save(category).toResponse()
    }

    fun updateCategory(userId: Long, categoryId: Long, request: UpdateCategoryRequest): CategoryResponse {
        val category = categoryRepository.findById(categoryId)
            .orElseThrow { NotFoundException("Category", categoryId) }

        verifyAccess(userId, category)

        request.name?.let { category.name = it }
        request.color?.let { category.color = it }
        request.icon?.let { category.icon = it }
        request.sortOrder?.let { category.sortOrder = it }

        return categoryRepository.save(category).toResponse()
    }

    fun deleteCategory(userId: Long, categoryId: Long) {
        val category = categoryRepository.findById(categoryId)
            .orElseThrow { NotFoundException("Category", categoryId) }

        verifyAccess(userId, category)
        categoryRepository.delete(category)
    }

    private fun verifyAccess(userId: Long, category: Category) {
        val hasAccess = category.user?.id == userId
            || (category.team != null && teamMemberRepository.existsByTeamIdAndUserId(category.team!!.id, userId))
        if (!hasAccess) throw ForbiddenException("You don't have access to this category")
    }
}

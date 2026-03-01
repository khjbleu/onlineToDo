package com.onlinetodo.team.controller

import com.onlinetodo.common.dto.ApiResponse
import com.onlinetodo.common.dto.PagedResponse
import com.onlinetodo.team.dto.*
import com.onlinetodo.team.service.TeamService
import com.onlinetodo.todo.dto.TodoFilterParams
import com.onlinetodo.todo.dto.TodoResponse
import com.onlinetodo.todo.service.TodoService
import jakarta.validation.Valid
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/teams")
class TeamController(
    private val teamService: TeamService,
    private val todoService: TodoService
) {

    @GetMapping
    fun getMyTeams(authentication: Authentication): ResponseEntity<ApiResponse<List<TeamResponse>>> {
        val userId = authentication.principal as Long
        return ResponseEntity.ok(ApiResponse.ok(teamService.getMyTeams(userId)))
    }

    @GetMapping("/{id}/members")
    fun getTeamMembers(
        authentication: Authentication,
        @PathVariable id: Long
    ): ResponseEntity<ApiResponse<List<TeamMemberResponse>>> {
        val userId = authentication.principal as Long
        return ResponseEntity.ok(ApiResponse.ok(teamService.getTeamMembers(userId, id)))
    }

    /**
     * 팀의 할 일 목록 조회
     * GET /api/teams/{id}/todos?page=0&size=20
     * 팀 멤버만 접근 가능 (TodoService 내부에서 멤버 검증)
     */
    @GetMapping("/{id}/todos")
    fun getTeamTodos(
        authentication: Authentication,
        @PathVariable id: Long,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): ResponseEntity<ApiResponse<PagedResponse<TodoResponse>>> {
        val userId = authentication.principal as Long
        // DoS 방지: 최대 100건으로 제한
        val safeSize = size.coerceIn(1, 100)
        val pageable = PageRequest.of(
            page, safeSize,
            Sort.by(Sort.Direction.ASC, "deadline")
        )
        val result = todoService.getTodos(userId, TodoFilterParams(teamId = id), pageable)
        val pagedResponse = PagedResponse(
            content     = result.content,
            page        = result.number,
            size        = result.size,
            totalElements = result.totalElements,
            totalPages  = result.totalPages,
            last        = result.isLast
        )
        return ResponseEntity.ok(ApiResponse.ok(pagedResponse))
    }

    @PostMapping
    fun createTeam(
        authentication: Authentication,
        @Valid @RequestBody request: CreateTeamRequest
    ): ResponseEntity<ApiResponse<TeamResponse>> {
        val userId = authentication.principal as Long
        val response = teamService.createTeam(userId, request)
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response))
    }

    @PostMapping("/{id}/join")
    fun joinTeam(
        authentication: Authentication,
        @Valid @RequestBody request: JoinTeamRequest
    ): ResponseEntity<ApiResponse<TeamResponse>> {
        val userId = authentication.principal as Long
        return ResponseEntity.ok(ApiResponse.ok(teamService.joinTeam(userId, request)))
    }

    @DeleteMapping("/{id}/leave")
    fun leaveTeam(
        authentication: Authentication,
        @PathVariable id: Long
    ): ResponseEntity<ApiResponse<Unit>> {
        val userId = authentication.principal as Long
        teamService.leaveTeam(userId, id)
        return ResponseEntity.ok(ApiResponse.ok())
    }
}

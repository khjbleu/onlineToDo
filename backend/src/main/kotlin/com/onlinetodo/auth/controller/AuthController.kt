package com.onlinetodo.auth.controller

import com.onlinetodo.auth.dto.*
import com.onlinetodo.auth.service.AuthService
import com.onlinetodo.common.dto.ApiResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val authService: AuthService
) {

    @PostMapping("/register")
    fun register(@Valid @RequestBody request: RegisterRequest): ResponseEntity<ApiResponse<TokenResponse>> {
        val response = authService.register(request)
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response))
    }

    @PostMapping("/login")
    fun login(@Valid @RequestBody request: LoginRequest): ResponseEntity<ApiResponse<TokenResponse>> {
        return ResponseEntity.ok(ApiResponse.ok(authService.login(request)))
    }

    @PostMapping("/social")
    fun socialLogin(@Valid @RequestBody request: SocialLoginRequest): ResponseEntity<ApiResponse<TokenResponse>> {
        return ResponseEntity.ok(ApiResponse.ok(authService.socialLogin(request)))
    }

    @PostMapping("/refresh")
    fun refreshToken(@Valid @RequestBody request: RefreshTokenRequest): ResponseEntity<ApiResponse<TokenResponse>> {
        return ResponseEntity.ok(ApiResponse.ok(authService.refreshToken(request)))
    }

    @DeleteMapping("/account")
    fun deleteAccount(authentication: Authentication): ResponseEntity<ApiResponse<Unit>> {
        val userId = authentication.principal as Long
        authService.deleteAccount(userId)
        return ResponseEntity.ok(ApiResponse.ok())
    }
}

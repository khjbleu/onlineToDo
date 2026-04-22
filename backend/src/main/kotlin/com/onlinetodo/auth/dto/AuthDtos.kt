package com.onlinetodo.auth.dto

import com.onlinetodo.auth.entity.AuthProvider
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size

data class RegisterRequest(
    @field:Email
    @field:NotBlank
    val email: String,

    @field:NotBlank
    @field:Size(min = 8, max = 100)
    val password: String,

    @field:NotBlank
    @field:Size(max = 100)
    val name: String
)

data class LoginRequest(
    @field:Email
    @field:NotBlank
    val email: String,

    @field:NotBlank
    val password: String
)

data class SocialLoginRequest(
    @field:NotNull
    val provider: AuthProvider,

    @field:NotBlank
    val token: String
)

data class RefreshTokenRequest(
    @field:NotBlank
    val refreshToken: String
)

data class TokenResponse(
    val accessToken: String,
    val refreshToken: String,
    val user: UserResponse
)

data class UserResponse(
    val id: Long,
    val email: String,
    val name: String,
    val profileImageUrl: String?,
    val provider: AuthProvider
)

data class UpdateFcmTokenRequest(
    @field:NotBlank
    val fcmToken: String
)

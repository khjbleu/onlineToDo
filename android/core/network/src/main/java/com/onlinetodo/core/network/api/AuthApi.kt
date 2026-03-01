package com.onlinetodo.core.network.api

import com.onlinetodo.core.network.dto.*
import retrofit2.Response
import retrofit2.http.*

interface AuthApi {
    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<ApiResponse<TokenResponse>>

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<ApiResponse<TokenResponse>>

    @POST("api/auth/social")
    suspend fun socialLogin(@Body request: SocialLoginRequest): Response<ApiResponse<TokenResponse>>

    @POST("api/auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): Response<ApiResponse<TokenResponse>>

    @DELETE("api/auth/account")
    suspend fun deleteAccount(): Response<ApiResponse<Unit>>

    @PUT("api/notifications/fcm-token")
    suspend fun updateFcmToken(@Body request: UpdateFcmTokenRequest): Response<ApiResponse<Unit>>
}

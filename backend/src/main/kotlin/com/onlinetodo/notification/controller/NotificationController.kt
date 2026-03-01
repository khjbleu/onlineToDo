package com.onlinetodo.notification.controller

import com.onlinetodo.auth.dto.UpdateFcmTokenRequest
import com.onlinetodo.auth.service.AuthService
import com.onlinetodo.common.dto.ApiResponse
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/notifications")
class NotificationController(
    private val authService: AuthService
) {

    @PutMapping("/fcm-token")
    fun updateFcmToken(
        authentication: Authentication,
        @Valid @RequestBody request: UpdateFcmTokenRequest
    ): ResponseEntity<ApiResponse<Unit>> {
        val userId = authentication.principal as Long
        authService.updateFcmToken(userId, request.fcmToken)
        return ResponseEntity.ok(ApiResponse.ok())
    }
}

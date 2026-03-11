package com.onlinetodo.auth.service

import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.onlinetodo.auth.config.JwtProperties
import com.onlinetodo.auth.config.JwtTokenProvider
import com.onlinetodo.auth.dto.*
import com.onlinetodo.auth.entity.AuthProvider
import com.onlinetodo.auth.entity.RefreshToken
import com.onlinetodo.auth.entity.User
import com.onlinetodo.auth.repository.RefreshTokenRepository
import com.onlinetodo.auth.repository.UserRepository
import com.onlinetodo.common.exception.DuplicateException
import com.onlinetodo.common.exception.NotFoundException
import com.onlinetodo.common.exception.UnauthorizedException
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
@Transactional
class AuthService(
    private val userRepository: UserRepository,
    private val refreshTokenRepository: RefreshTokenRepository,
    private val jwtTokenProvider: JwtTokenProvider,
    private val jwtProperties: JwtProperties,
    private val passwordEncoder: PasswordEncoder,
    @Value("\${google.client-id}") private val googleClientId: String
) {

    fun register(request: RegisterRequest): TokenResponse {
        if (userRepository.existsByEmailAndDeletedAtIsNull(request.email)) {
            throw DuplicateException("email", request.email)
        }

        val user = User(
            email = request.email,
            password = passwordEncoder.encode(request.password),
            name = request.name,
            provider = AuthProvider.LOCAL
        )
        val savedUser = userRepository.save(user)
        return generateTokenResponse(savedUser)
    }

    fun login(request: LoginRequest): TokenResponse {
        val user = userRepository.findByEmailAndDeletedAtIsNull(request.email)
            .orElseThrow { UnauthorizedException("Invalid email or password") }

        if (user.provider != AuthProvider.LOCAL || user.password == null) {
            throw UnauthorizedException("This account uses social login")
        }

        if (!passwordEncoder.matches(request.password, user.password)) {
            throw UnauthorizedException("Invalid email or password")
        }

        return generateTokenResponse(user)
    }

    fun socialLogin(request: SocialLoginRequest): TokenResponse {
        val socialUserInfo = verifySocialToken(request.provider, request.token)

        val user = userRepository.findByProviderAndProviderIdAndDeletedAtIsNull(
            request.provider, socialUserInfo.providerId
        ).orElseGet {
            // Check if email already exists with different provider
            userRepository.findByEmailAndDeletedAtIsNull(socialUserInfo.email)
                .map { existingUser ->
                    // Link social account to existing user
                    existingUser.provider = request.provider
                    existingUser.providerId = socialUserInfo.providerId
                    existingUser.profileImageUrl = socialUserInfo.profileImageUrl
                    userRepository.save(existingUser)
                }
                .orElseGet {
                    // Create new user
                    userRepository.save(
                        User(
                            email = socialUserInfo.email,
                            name = socialUserInfo.name,
                            provider = request.provider,
                            providerId = socialUserInfo.providerId,
                            profileImageUrl = socialUserInfo.profileImageUrl
                        )
                    )
                }
        }

        return generateTokenResponse(user)
    }

    fun refreshToken(request: RefreshTokenRequest): TokenResponse {
        val storedToken = refreshTokenRepository.findByToken(request.refreshToken)
            .orElseThrow { UnauthorizedException("Invalid refresh token") }

        if (storedToken.isExpired()) {
            refreshTokenRepository.delete(storedToken)
            throw UnauthorizedException("Refresh token expired")
        }

        if (!jwtTokenProvider.validateToken(request.refreshToken)) {
            throw UnauthorizedException("Invalid refresh token")
        }

        val user = storedToken.user
        refreshTokenRepository.delete(storedToken)
        return generateTokenResponse(user)
    }

    fun deleteAccount(userId: Long) {
        val user = userRepository.findById(userId)
            .orElseThrow { NotFoundException("User", userId) }

        refreshTokenRepository.deleteByUserId(userId)
        user.softDelete()
        userRepository.save(user)
    }

    fun updateFcmToken(userId: Long, fcmToken: String) {
        val user = userRepository.findById(userId)
            .orElseThrow { NotFoundException("User", userId) }
        user.fcmToken = fcmToken
        userRepository.save(user)
    }

    private fun generateTokenResponse(user: User): TokenResponse {
        val accessToken = jwtTokenProvider.generateAccessToken(user.id, user.email)
        val refreshTokenStr = jwtTokenProvider.generateRefreshToken(user.id, user.email)

        // 기존 리프레시 토큰 삭제 (로그인/가입 시 중복 토큰 방지)
        refreshTokenRepository.deleteByUserId(user.id)

        // Store refresh token
        val refreshToken = RefreshToken(
            user = user,
            token = refreshTokenStr,
            expiresAt = LocalDateTime.now().plusSeconds(jwtProperties.refreshTokenExpiry / 1000)
        )
        refreshTokenRepository.save(refreshToken)

        return TokenResponse(
            accessToken = accessToken,
            refreshToken = refreshTokenStr,
            user = user.toResponse()
        )
    }

    private fun verifySocialToken(provider: AuthProvider, token: String): SocialUserInfo {
        // TODO: Implement actual social token verification for each provider
        // For now, return a placeholder - this should call Google/Naver/Kakao APIs
        return when (provider) {
            AuthProvider.GOOGLE -> verifyGoogleToken(token)
            AuthProvider.NAVER -> verifyNaverToken(token)
            AuthProvider.KAKAO -> verifyKakaoToken(token)
            AuthProvider.LOCAL -> throw UnauthorizedException("Invalid provider")
        }
    }

    private fun verifyGoogleToken(token: String): SocialUserInfo {
        val verifier = GoogleIdTokenVerifier.Builder(
            NetHttpTransport(),
            GsonFactory.getDefaultInstance()
        )
            .setAudience(listOf(googleClientId))
            .build()

        val idToken = verifier.verify(token)
            ?: throw UnauthorizedException("Invalid Google ID token")

        val payload = idToken.payload
        return SocialUserInfo(
            providerId = payload.subject,
            email = payload.email,
            name = (payload["name"] as? String) ?: payload.email.substringBefore("@"),
            profileImageUrl = payload["picture"] as? String
        )
    }

    private fun verifyNaverToken(token: String): SocialUserInfo {
        // TODO: Use Naver API to verify access token
        throw UnsupportedOperationException("Naver token verification not yet implemented")
    }

    private fun verifyKakaoToken(token: String): SocialUserInfo {
        // TODO: Use Kakao API to verify access token
        throw UnsupportedOperationException("Kakao token verification not yet implemented")
    }
}

data class SocialUserInfo(
    val providerId: String,
    val email: String,
    val name: String,
    val profileImageUrl: String?
)

fun User.toResponse() = UserResponse(
    id = id,
    email = email,
    name = name,
    profileImageUrl = profileImageUrl,
    provider = provider
)

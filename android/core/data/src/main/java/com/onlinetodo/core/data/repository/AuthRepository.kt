package com.onlinetodo.core.data.repository

import com.onlinetodo.core.common.datastore.UserPreferencesDataStore
import com.onlinetodo.core.common.util.NetworkResult
import com.onlinetodo.core.model.AuthProvider
import com.onlinetodo.core.model.User
import com.onlinetodo.core.network.api.AuthApi
import com.onlinetodo.core.network.dto.LoginRequest
import com.onlinetodo.core.network.dto.RegisterRequest
import com.onlinetodo.core.network.dto.SocialLoginRequest
import com.onlinetodo.core.network.dto.UpdateFcmTokenRequest
import com.onlinetodo.core.network.dto.UserDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val authApi: AuthApi,
    private val userPrefs: UserPreferencesDataStore
) {
    val isLoggedIn: Flow<Boolean> = userPrefs.isLoggedIn
    val currentUserId: Flow<Long?> = userPrefs.userId

    suspend fun login(email: String, password: String): NetworkResult<User> {
        return try {
            val response = authApi.login(LoginRequest(email, password))
            if (response.isSuccessful && response.body()?.success == true) {
                val tokenResponse = response.body()!!.data!!
                saveSession(tokenResponse.accessToken, tokenResponse.refreshToken, tokenResponse.user)
                NetworkResult.Success(tokenResponse.user.toModel())
            } else {
                NetworkResult.Error(
                    response.code(),
                    response.body()?.error?.message ?: "Login failed"
                )
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "Network error")
        }
    }

    suspend fun register(email: String, password: String, name: String): NetworkResult<User> {
        return try {
            val response = authApi.register(RegisterRequest(email, password, name))
            if (response.isSuccessful && response.body()?.success == true) {
                val tokenResponse = response.body()!!.data!!
                saveSession(tokenResponse.accessToken, tokenResponse.refreshToken, tokenResponse.user)
                NetworkResult.Success(tokenResponse.user.toModel())
            } else {
                NetworkResult.Error(
                    response.code(),
                    response.body()?.error?.message ?: "Register failed"
                )
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "Network error")
        }
    }

    suspend fun socialLogin(provider: String, token: String): NetworkResult<User> {
        return try {
            val response = authApi.socialLogin(SocialLoginRequest(provider, token))
            if (response.isSuccessful && response.body()?.success == true) {
                val tokenResponse = response.body()!!.data!!
                saveSession(tokenResponse.accessToken, tokenResponse.refreshToken, tokenResponse.user)
                NetworkResult.Success(tokenResponse.user.toModel())
            } else {
                NetworkResult.Error(
                    response.code(),
                    response.body()?.error?.message ?: "Social login failed"
                )
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "Network error")
        }
    }

    // FCM 토큰 서버 등록
    // retrofit2.Response를 Repository 레이어 내부에서만 사용 → app 모듈에 노출 방지
    suspend fun updateFcmToken(token: String) {
        try {
            authApi.updateFcmToken(UpdateFcmTokenRequest(token))
        } catch (_: Exception) {
            // 미로그인 상태(401)나 네트워크 오류는 무시 (다음 앱 실행 시 재시도)
        }
    }

    // 로그아웃: 인증 데이터만 삭제 → 알림 설정은 보존됨
    suspend fun logout() {
        userPrefs.clearAuthData()
    }

    // 회원 탈퇴: 모든 데이터 완전 삭제
    suspend fun deleteAccount(): NetworkResult<Unit> {
        return try {
            val response = authApi.deleteAccount()
            if (response.isSuccessful) {
                userPrefs.clearAll()
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.code(), "Delete account failed")
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "Network error")
        }
    }

    private suspend fun saveSession(accessToken: String, refreshToken: String, user: UserDto) {
        userPrefs.saveTokens(accessToken, refreshToken)
        userPrefs.saveUserInfo(user.id, user.name, user.email)
    }
}

fun UserDto.toModel() = User(
    id = id,
    email = email,
    name = name,
    profileImageUrl = profileImageUrl,
    provider = AuthProvider.valueOf(provider)
)

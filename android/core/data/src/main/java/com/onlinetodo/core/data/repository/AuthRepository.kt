package com.onlinetodo.core.data.repository

import com.onlinetodo.core.common.datastore.UserPreferencesDataStore
import com.onlinetodo.core.common.util.NetworkResult
import com.onlinetodo.core.database.AppDatabase
import com.onlinetodo.core.model.AuthProvider
import com.onlinetodo.core.model.User
import com.onlinetodo.core.network.api.AuthApi
import com.onlinetodo.core.network.dto.LoginRequest
import com.onlinetodo.core.network.dto.RegisterRequest
import com.onlinetodo.core.network.dto.SocialLoginRequest
import com.onlinetodo.core.network.dto.UpdateFcmTokenRequest
import com.onlinetodo.core.network.dto.UserDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val authApi: AuthApi,
    private val userPrefs: UserPreferencesDataStore,
    private val appDatabase: AppDatabase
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
                NetworkResult.Error(response.code(), parseErrorBody(response, "로그인에 실패했습니다"))
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "네트워크 오류가 발생했습니다")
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
                NetworkResult.Error(response.code(), parseErrorBody(response, "회원가입에 실패했습니다"))
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "네트워크 오류가 발생했습니다")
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
                NetworkResult.Error(response.code(), parseErrorBody(response, "소셜 로그인에 실패했습니다"))
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "네트워크 오류가 발생했습니다")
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

    /**
     * 로그아웃: 인증 데이터 삭제 + Room DB 전체 초기화
     * 계정 전환 시 이전 사용자의 할 일/카테고리 등이 남지 않도록 보장
     */
    suspend fun logout() {
        // clearAllTables()는 blocking 함수 → IO 스레드에서 실행
        withContext(Dispatchers.IO) { appDatabase.clearAllTables() }
        userPrefs.clearAuthData()
    }

    // 회원 탈퇴: 모든 데이터 완전 삭제
    suspend fun deleteAccount(): NetworkResult<Unit> {
        return try {
            val response = authApi.deleteAccount()
            if (response.isSuccessful) {
                withContext(Dispatchers.IO) { appDatabase.clearAllTables() }
                userPrefs.clearAll()
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.code(), parseErrorBody(response, "계정 삭제에 실패했습니다"))
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "네트워크 오류가 발생했습니다")
        }
    }

    private suspend fun saveSession(accessToken: String, refreshToken: String, user: UserDto) {
        userPrefs.saveTokens(accessToken, refreshToken)
        userPrefs.saveUserInfo(user.id, user.name, user.email)
    }

    /** 비-2xx 응답에서 errorBody의 message 필드 추출. body()는 비-2xx 시 항상 null. */
    private fun parseErrorBody(response: retrofit2.Response<*>, fallback: String): String {
        return try {
            val errorBody = response.errorBody()?.string()
                ?: return codeError(response.code(), fallback)
            val match = """"message"\s*:\s*"([^"]+)"""".toRegex().find(errorBody)
            match?.groupValues?.get(1) ?: codeError(response.code(), fallback)
        } catch (e: Exception) {
            codeError(response.code(), fallback)
        }
    }

    private fun codeError(code: Int, fallback: String) = when (code) {
        401 -> "인증 정보가 올바르지 않습니다"
        403 -> "접근 권한이 없습니다"
        404 -> "데이터를 찾을 수 없습니다"
        409 -> "이미 사용 중인 이메일입니다"
        in 500..599 -> "서버 오류가 발생했습니다"
        else -> fallback
    }
}

fun UserDto.toModel() = User(
    id = id,
    email = email,
    name = name,
    profileImageUrl = profileImageUrl,
    provider = AuthProvider.valueOf(provider)
)

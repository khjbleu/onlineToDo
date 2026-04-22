package com.onlinetodo.core.network.interceptor

import android.os.Build
import com.onlinetodo.core.common.datastore.UserPreferencesDataStore
import com.onlinetodo.core.network.BuildConfig
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class TokenAuthenticator @Inject constructor(
    private val userPrefs: UserPreferencesDataStore
) : Authenticator {

    // refresh 호출 전용 plain OkHttpClient (순환 의존 방지)
    private val refreshClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    @Synchronized
    override fun authenticate(route: Route?, response: Response): Request? {
        // 무한 루프 방지: 이미 재시도한 요청이면 포기
        if (response.request.header("X-Retry-With-Refresh") != null) {
            runBlocking { userPrefs.clearAuthData() }
            return null
        }

        // 현재 저장된 토큰과 요청에 사용된 토큰 비교
        // 다른 스레드에서 이미 갱신했으면 새 토큰으로 재시도만 하면 됨
        val currentAccessToken = runBlocking { userPrefs.accessToken.firstOrNull() }
        val requestToken = response.request.header("Authorization")?.removePrefix("Bearer ")

        if (currentAccessToken != null && currentAccessToken != requestToken) {
            // 다른 스레드에서 이미 갱신됨 → 새 토큰으로 재시도
            return response.request.newBuilder()
                .header("Authorization", "Bearer $currentAccessToken")
                .header("X-Retry-With-Refresh", "true")
                .build()
        }

        // Refresh Token으로 새 Access Token 발급
        val refreshToken = runBlocking { userPrefs.getRefreshToken() } ?: run {
            runBlocking { userPrefs.clearAuthData() }
            return null
        }

        val requestBody = """{"refreshToken":"$refreshToken"}"""
            .toRequestBody("application/json".toMediaType())

        // NetworkModule과 동일한 에뮬레이터 감지 로직 적용
        val isEmulator = Build.FINGERPRINT.contains("generic", ignoreCase = true)
                || Build.MODEL.contains("Emulator", ignoreCase = true)
                || Build.MODEL.contains("SDK", ignoreCase = true)
        val baseUrl = if (isEmulator) BuildConfig.BASE_URL else BuildConfig.BASE_URL_DEVICE

        val refreshRequest = Request.Builder()
            .url(baseUrl + "api/auth/refresh")
            .post(requestBody)
            .build()

        return try {
            val refreshResponse = refreshClient.newCall(refreshRequest).execute()

            if (refreshResponse.isSuccessful) {
                val body = refreshResponse.body?.string() ?: run {
                    runBlocking { userPrefs.clearAuthData() }
                    return null
                }

                // ApiResponse<TokenResponse> 파싱: { "success": true, "data": { "accessToken": "...", "refreshToken": "..." } }
                val root = json.parseToJsonElement(body).jsonObject
                val data = root["data"]?.jsonObject ?: run {
                    runBlocking { userPrefs.clearAuthData() }
                    return null
                }

                val newAccessToken = data["accessToken"]?.jsonPrimitive?.content ?: run {
                    runBlocking { userPrefs.clearAuthData() }
                    return null
                }
                val newRefreshToken = data["refreshToken"]?.jsonPrimitive?.content ?: run {
                    runBlocking { userPrefs.clearAuthData() }
                    return null
                }

                // 새 토큰 저장
                runBlocking { userPrefs.saveTokens(newAccessToken, newRefreshToken) }

                // 원래 요청을 새 토큰으로 재시도
                response.request.newBuilder()
                    .header("Authorization", "Bearer $newAccessToken")
                    .header("X-Retry-With-Refresh", "true")
                    .build()
            } else {
                // Refresh 실패 → 로그아웃
                runBlocking { userPrefs.clearAuthData() }
                null
            }
        } catch (e: Exception) {
            // 네트워크 오류 등 → 로그아웃
            runBlocking { userPrefs.clearAuthData() }
            null
        }
    }
}

package com.onlinetodo.core.common.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

@Singleton
class UserPreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataStore = context.dataStore

    companion object {
        val ACCESS_TOKEN_KEY  = stringPreferencesKey("access_token")
        val REFRESH_TOKEN_KEY = stringPreferencesKey("refresh_token")
        val USER_ID_KEY       = longPreferencesKey("user_id")
        val USER_NAME_KEY     = stringPreferencesKey("user_name")
        val USER_EMAIL_KEY    = stringPreferencesKey("user_email")

        // 알림 설정 키
        val DAILY_NOTIFICATION_KEY    = booleanPreferencesKey("notification_daily")
        val DEADLINE_NOTIFICATION_KEY = booleanPreferencesKey("notification_deadline")
        val TEAM_NOTIFICATION_KEY     = booleanPreferencesKey("notification_team")
    }

    // 인증 관련 Flow
    val accessToken: Flow<String?>  = dataStore.data.map { it[ACCESS_TOKEN_KEY] }
    val userId: Flow<Long?>         = dataStore.data.map { it[USER_ID_KEY] }
    val userName: Flow<String?>     = dataStore.data.map { it[USER_NAME_KEY] }
    val isLoggedIn: Flow<Boolean>   = dataStore.data.map { it[ACCESS_TOKEN_KEY] != null }

    // 알림 설정 Flow (기본값 true)
    val dailyNotificationEnabled: Flow<Boolean>    = dataStore.data.map { it[DAILY_NOTIFICATION_KEY]    ?: true }
    val deadlineNotificationEnabled: Flow<Boolean> = dataStore.data.map { it[DEADLINE_NOTIFICATION_KEY] ?: true }
    val teamNotificationEnabled: Flow<Boolean>     = dataStore.data.map { it[TEAM_NOTIFICATION_KEY]     ?: true }

    // 토큰 저장
    suspend fun saveTokens(accessToken: String, refreshToken: String) {
        dataStore.edit {
            it[ACCESS_TOKEN_KEY]  = accessToken
            it[REFRESH_TOKEN_KEY] = refreshToken
        }
    }

    // 사용자 정보 저장
    suspend fun saveUserInfo(id: Long, name: String, email: String) {
        dataStore.edit {
            it[USER_ID_KEY]    = id
            it[USER_NAME_KEY]  = name
            it[USER_EMAIL_KEY] = email
        }
    }

    // 읽기 전용: edit 대신 first() 사용으로 불필요한 쓰기 잠금 방지
    suspend fun getRefreshToken(): String? =
        dataStore.data.first()[REFRESH_TOKEN_KEY]

    // 알림 설정 저장
    suspend fun setDailyNotification(enabled: Boolean) {
        dataStore.edit { it[DAILY_NOTIFICATION_KEY] = enabled }
    }

    suspend fun setDeadlineNotification(enabled: Boolean) {
        dataStore.edit { it[DEADLINE_NOTIFICATION_KEY] = enabled }
    }

    suspend fun setTeamNotification(enabled: Boolean) {
        dataStore.edit { it[TEAM_NOTIFICATION_KEY] = enabled }
    }

    // 로그아웃: 인증 데이터만 삭제 (알림 설정 보존)
    suspend fun clearAuthData() {
        dataStore.edit {
            it.remove(ACCESS_TOKEN_KEY)
            it.remove(REFRESH_TOKEN_KEY)
            it.remove(USER_ID_KEY)
            it.remove(USER_NAME_KEY)
            it.remove(USER_EMAIL_KEY)
        }
    }

    // 완전 초기화 (회원 탈퇴 등)
    suspend fun clearAll() {
        dataStore.edit { it.clear() }
    }
}

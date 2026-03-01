package com.onlinetodo.feature.settings.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onlinetodo.core.common.datastore.UserPreferencesDataStore
import com.onlinetodo.core.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val userName: String? = null,
    val userEmail: String? = null,
    val dailyNotificationEnabled: Boolean = true,
    val deadlineNotificationEnabled: Boolean = true,
    val teamNotificationEnabled: Boolean = true,
    val isLoggedOut: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userPrefs: UserPreferencesDataStore
) : ViewModel() {

    private val _isLoggedOut = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        userPrefs.userName,
        userPrefs.dailyNotificationEnabled,
        userPrefs.deadlineNotificationEnabled,
        userPrefs.teamNotificationEnabled,
        _isLoggedOut
    ) { name, daily, deadline, team, loggedOut ->
        SettingsUiState(
            userName = name,
            userEmail = null,
            dailyNotificationEnabled = daily,
            deadlineNotificationEnabled = deadline,
            teamNotificationEnabled = team,
            isLoggedOut = loggedOut
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _isLoggedOut.value = true
        }
    }

    fun deleteAccount() {
        viewModelScope.launch {
            authRepository.deleteAccount()
            _isLoggedOut.value = true
        }
    }

    // 알림 설정을 DataStore에 영구 저장
    fun setDailyNotification(enabled: Boolean) {
        viewModelScope.launch {
            userPrefs.setDailyNotification(enabled)
        }
    }

    fun setDeadlineNotification(enabled: Boolean) {
        viewModelScope.launch {
            userPrefs.setDeadlineNotification(enabled)
        }
    }

    fun setTeamNotification(enabled: Boolean) {
        viewModelScope.launch {
            userPrefs.setTeamNotification(enabled)
        }
    }
}

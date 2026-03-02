package com.onlinetodo.feature.auth.viewmodel

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.onlinetodo.core.common.util.NetworkResult
import com.onlinetodo.core.data.repository.AuthRepository
import com.onlinetodo.core.network.BuildConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSuccess: Boolean = false
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState(error = "이메일과 비밀번호를 입력해주세요")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            when (val result = authRepository.login(email, password)) {
                is NetworkResult.Success -> _uiState.value = AuthUiState(isSuccess = true)
                is NetworkResult.Error -> _uiState.value = AuthUiState(error = result.message)
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun register(email: String, password: String, name: String) {
        if (email.isBlank() || password.isBlank() || name.isBlank()) {
            _uiState.value = AuthUiState(error = "모든 항목을 입력해주세요")
            return
        }
        if (password.length < 8) {
            _uiState.value = AuthUiState(error = "비밀번호는 8자 이상이어야 합니다")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            when (val result = authRepository.register(email, password, name)) {
                is NetworkResult.Success -> _uiState.value = AuthUiState(isSuccess = true)
                is NetworkResult.Error -> _uiState.value = AuthUiState(error = result.message)
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun googleSignIn(context: Context) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            try {
                val credentialManager = CredentialManager.create(context)

                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(BuildConfig.GOOGLE_CLIENT_ID)
                    .setAutoSelectEnabled(true)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val result = credentialManager.getCredential(context, request)
                val credential = result.credential

                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val idToken = googleIdTokenCredential.idToken

                // 백엔드로 ID Token 전송
                when (val loginResult = authRepository.socialLogin("GOOGLE", idToken)) {
                    is NetworkResult.Success -> _uiState.value = AuthUiState(isSuccess = true)
                    is NetworkResult.Error -> _uiState.value = AuthUiState(error = loginResult.message)
                    is NetworkResult.Loading -> {}
                }
            } catch (e: GetCredentialCancellationException) {
                _uiState.value = AuthUiState(error = null) // 사용자가 취소 → 에러 표시 안 함
            } catch (e: NoCredentialException) {
                _uiState.value = AuthUiState(error = "Google 계정을 찾을 수 없습니다")
            } catch (e: GetCredentialException) {
                _uiState.value = AuthUiState(error = "Google 로그인 실패: ${e.message}")
            } catch (e: Exception) {
                _uiState.value = AuthUiState(error = "로그인 중 오류가 발생했습니다")
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}

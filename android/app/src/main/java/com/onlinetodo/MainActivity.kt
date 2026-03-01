package com.onlinetodo

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.google.firebase.messaging.FirebaseMessaging
import com.onlinetodo.core.common.datastore.UserPreferencesDataStore
import com.onlinetodo.core.network.api.AuthApi
import com.onlinetodo.core.network.dto.UpdateFcmTokenRequest
import com.onlinetodo.sync.SyncManager
import com.onlinetodo.ui.OnlineToDoNavHost
import com.onlinetodo.ui.navigation.Screen
import com.onlinetodo.ui.theme.OnlineToDoTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var syncManager: SyncManager
    @Inject lateinit var authApi: AuthApi
    @Inject lateinit var userPrefs: UserPreferencesDataStore

    // 딥링크로 열릴 todo ID (위젯 또는 알림 탭 시)
    // mutableStateOf: onNewIntent에서 값 갱신 시 Composable 리컴포지션 유도
    private var pendingTodoId: Long? by mutableStateOf(null)
    // 위젯 + 버튼 탭으로 열릴 때 true
    private var pendingQuickAdd: Boolean by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        setContent {
            OnlineToDoTheme {
                // null = 확인 중, true = 로그인됨, false = 비로그인
                // null일 때는 화면 표시를 잠시 보류해 로그인 화면 깜빡임 방지
                val isLoggedIn by userPrefs.isLoggedIn.collectAsState(initial = null)

                if (isLoggedIn != null) {
                    val startDestination: Screen = if (isLoggedIn == true) Screen.Home else Screen.Login
                    OnlineToDoNavHost(
                        startDestination = startDestination,
                        initialTodoId = pendingTodoId,
                        initialQuickAdd = pendingQuickAdd
                    )
                }
            }
        }

        // 앱 시작 시 즉시 동기화
        syncManager.requestImmediateSync()

        // FCM 토큰 갱신
        refreshFcmToken()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent ?: return
        when (intent.action) {
            "com.onlinetodo.OPEN_TODO" -> {
                pendingTodoId = intent.getLongExtra("todo_id", -1L).takeIf { it != -1L }
            }
            Intent.ACTION_MAIN -> {
                if (intent.getStringExtra("action") == "quick_add") {
                    pendingQuickAdd = true
                }
            }
        }
    }

    private fun refreshFcmToken() {
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            lifecycleScope.launch {
                try {
                    authApi.updateFcmToken(UpdateFcmTokenRequest(token))
                } catch (e: Exception) {
                    // 로그인 전이면 무시
                }
            }
        }
    }
}

package com.onlinetodo.notification

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.onlinetodo.MainActivity
import com.onlinetodo.OnlineToDoApp
import com.onlinetodo.R
import com.onlinetodo.core.common.datastore.UserPreferencesDataStore
import com.onlinetodo.core.network.api.AuthApi
import com.onlinetodo.core.network.dto.UpdateFcmTokenRequest
import com.onlinetodo.sync.SyncManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * FCM 푸시 메시지 수신 서비스.
 * - 팀원의 할 일 변경, 코멘트 작성 등의 이벤트를 수신한다.
 * - 새 FCM 토큰 발급 시 서버에 자동으로 갱신한다.
 */
@AndroidEntryPoint
class TodoFirebaseMessagingService : FirebaseMessagingService() {

    @Inject lateinit var syncManager: SyncManager
    @Inject lateinit var userPreferencesDataStore: UserPreferencesDataStore
    @Inject lateinit var authApi: AuthApi

    private val scope = CoroutineScope(Dispatchers.IO)

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        val data = remoteMessage.data
        val notification = remoteMessage.notification

        val title = data["title"] ?: notification?.title ?: "새 알림"
        val body = data["body"] ?: notification?.body ?: ""
        val todoId = data["todo_id"]?.toLongOrNull()
        val type = data["type"] ?: "general"

        // FCM 수신 후 데이터 동기화
        syncManager.requestImmediateSync()

        showPushNotification(title, body, todoId, type)
    }

    override fun onNewToken(token: String) {
        // 새 FCM 토큰을 서버에 등록
        scope.launch {
            try {
                val accessToken = userPreferencesDataStore.accessToken.first()
                if (!accessToken.isNullOrBlank()) {
                    authApi.updateFcmToken(UpdateFcmTokenRequest(token))
                }
            } catch (e: Exception) {
                // 로그인 전이거나 네트워크 오류 시 무시 (다음 로그인 시 갱신됨)
            }
        }
    }

    private fun showPushNotification(title: String, body: String, todoId: Long?, type: String) {
        val notificationId = System.currentTimeMillis().toInt()

        val openIntent = Intent(this, MainActivity::class.java).apply {
            action = "com.onlinetodo.OPEN_TODO"
            todoId?.let { putExtra("todo_id", it) }
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            this, notificationId, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, OnlineToDoApp.CHANNEL_PUSH)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(notificationId, notification)
    }
}

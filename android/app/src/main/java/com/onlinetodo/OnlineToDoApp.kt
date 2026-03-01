package com.onlinetodo

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.onlinetodo.sync.SyncManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class OnlineToDoApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var syncManager: SyncManager

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        syncManager.schedulePeriodicSync()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            // 팀/코멘트 Push 알림 채널
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_PUSH,
                    "팀 알림",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "팀원의 할 일 변경 및 코멘트 알림" }
            )

            // 할 일 리마인더 채널
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_REMINDER,
                    "할 일 리마인더",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "오늘 할 일 및 데드라인 알림" }
            )
        }
    }

    companion object {
        const val CHANNEL_PUSH = "channel_push"
        const val CHANNEL_REMINDER = "channel_reminder"
    }
}

package com.onlinetodo.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.onlinetodo.sync.SyncManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * 기기 재부팅 시 AlarmManager 알림과 WorkManager 동기화를 재등록하는 수신기.
 * AlarmManager 알림은 재부팅 시 사라지므로 재등록이 필요하다.
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var notificationScheduler: NotificationScheduler
    @Inject lateinit var syncManager: SyncManager

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {

            // 알림 설정은 DataStore에서 읽어야 하나, 기본값(활성화)으로 재등록
            notificationScheduler.scheduleDailyReminder(enabled = true)

            // WorkManager 주기적 동기화 재등록
            syncManager.schedulePeriodicSync()
        }
    }
}

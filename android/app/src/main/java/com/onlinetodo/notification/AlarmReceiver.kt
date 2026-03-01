package com.onlinetodo.notification

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.onlinetodo.MainActivity
import com.onlinetodo.OnlineToDoApp
import com.onlinetodo.R

/**
 * AlarmManager가 발사하는 알림 수신기.
 * 오늘 할 일 리마인더 / 데드라인 임박 알림을 처리한다.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra(EXTRA_TYPE) ?: return
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "할 일 알림"
        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: ""
        val todoId = intent.getLongExtra(EXTRA_TODO_ID, -1L)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            action = "com.onlinetodo.OPEN_TODO"
            if (todoId != -1L) putExtra("todo_id", todoId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, OnlineToDoApp.CHANNEL_REMINDER)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.notify(notificationId, notification)
    }

    companion object {
        const val EXTRA_TYPE = "extra_type"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
        const val EXTRA_TODO_ID = "extra_todo_id"

        const val TYPE_DAILY_REMINDER = "daily_reminder"
        const val TYPE_DEADLINE = "deadline"
    }
}

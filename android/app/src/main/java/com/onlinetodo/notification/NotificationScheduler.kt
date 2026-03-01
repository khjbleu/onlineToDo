package com.onlinetodo.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.onlinetodo.core.model.Todo
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    /**
     * 매일 아침 8시에 오늘 할 일 리마인더 설정.
     * 부팅 시 재등록 필요 (BootReceiver 참고).
     */
    fun scheduleDailyReminder(enabled: Boolean) {
        val requestCode = 10000
        if (!enabled) {
            cancelAlarm(requestCode)
            return
        }

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_TYPE, AlarmReceiver.TYPE_DAILY_REMINDER)
            putExtra(AlarmReceiver.EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(AlarmReceiver.EXTRA_TITLE, "오늘 할 일")
            putExtra(AlarmReceiver.EXTRA_MESSAGE, "오늘 처리해야 할 할 일을 확인하세요!")
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // 오늘 오전 8시, 지났으면 내일 오전 8시
        val now = LocalDateTime.now()
        var alarmTime = LocalDateTime.of(LocalDate.now(), LocalTime.of(8, 0))
        if (now >= alarmTime) alarmTime = alarmTime.plusDays(1)

        val triggerAtMillis = alarmTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
            alarmManager.setRepeating(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
        } else {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
        }
    }

    /**
     * 특정 할 일의 데드라인 1시간 전 알림 설정.
     */
    fun scheduleDeadlineAlarm(todo: Todo) {
        val deadline = todo.deadline ?: return
        val requestCode = (todo.id % Int.MAX_VALUE).toInt() + 20000

        // deadline은 이미 LocalDateTime 타입이므로 직접 사용
        val deadlineTime = deadline

        val alarmTime = deadlineTime.minusHours(1)
        if (alarmTime.isBefore(LocalDateTime.now())) return

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_TYPE, AlarmReceiver.TYPE_DEADLINE)
            putExtra(AlarmReceiver.EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(AlarmReceiver.EXTRA_TITLE, "데드라인 임박!")
            putExtra(AlarmReceiver.EXTRA_MESSAGE, "「${todo.title}」의 마감이 1시간 남았습니다.")
            putExtra(AlarmReceiver.EXTRA_TODO_ID, todo.id)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAtMillis = alarmTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    /** 데드라인 알림 취소 */
    fun cancelDeadlineAlarm(todoId: Long) {
        val requestCode = (todoId % Int.MAX_VALUE).toInt() + 20000
        cancelAlarm(requestCode)
    }

    private fun cancelAlarm(requestCode: Int) {
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pendingIntent?.let { alarmManager.cancel(it) }
    }
}

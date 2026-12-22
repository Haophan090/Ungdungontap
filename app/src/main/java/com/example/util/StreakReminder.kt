package com.example.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppPreferencesAndStats
import java.util.Calendar

object StreakReminderScheduler {

    const val CHANNEL_ID = "onthi_daily_streak"
    private const val NOTIFICATION_ID = 7001
    private const val REQUEST_CODE = 7002

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Nhắc nhở chuỗi học tập 7:00 sáng",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Thông báo hằng ngày lúc 7:00 sáng để duy trì chuỗi ngày ôn thi."
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun scheduleDaily7Am(context: Context) {
        val appCtx = context.applicationContext
        ensureChannel(appCtx)
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(appCtx)

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 7)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 60_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        // Compliant inexact repeating daily alarm at 07:00 AM without requiring exact alarm permissions.
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    fun cancelDaily(context: Context) {
        val appCtx = context.applicationContext
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(appCtx))
    }

    fun postStreakNotification(context: Context, streakDays: Int, studiedToday: Boolean) {
        val appCtx = context.applicationContext
        if (!hasNotificationPermission(appCtx)) return
        ensureChannel(appCtx)

        val launchIntent = Intent(appCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            appCtx,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when {
            streakDays > 0 && !studiedToday -> "🔥 Giữ chuỗi $streakDays ngày học hôm nay!"
            streakDays > 0 -> "🔥 Chuỗi $streakDays ngày học tuyệt vời!"
            else -> "☀️ 7:00 sáng rồi – Bắt đầu chuỗi ôn thi hôm nay!"
        }
        val body = when {
            streakDays > 0 && !studiedToday ->
                "Chào buổi sáng! Chỉ cần làm 1 bài luyện ngắn hoặc ôn vài thẻ Flashcard để nối dài chuỗi $streakDays ngày nhé."
            else ->
                "Ngày mới đã sẵn sàng! Vào Ôn Tập luyện vài câu trắc nghiệm hoặc xem Bảng tuần hoàn & Công thức ngay."
        }

        val notification = NotificationCompat.Builder(appCtx, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(appCtx).notify(NOTIFICATION_ID, notification)
        }
        runCatching {
            AppPreferencesAndStats(appCtx).addStreakNotification(title = title, body = body)
        }
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, StreakReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class StreakReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val stats = AppPreferencesAndStats(context.applicationContext)
        if (!stats.streakReminderEnabled.value) return
        StreakReminderScheduler.postStreakNotification(
            context = context.applicationContext,
            streakDays = stats.currentStreakDays.value,
            studiedToday = stats.studiedToday.value
        )
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val stats = AppPreferencesAndStats(context.applicationContext)
        if (stats.streakReminderEnabled.value) {
            StreakReminderScheduler.scheduleDaily7Am(context.applicationContext)
        }
    }
}

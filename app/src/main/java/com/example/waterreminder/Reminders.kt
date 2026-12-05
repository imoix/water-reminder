package com.example.waterreminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.time.LocalDateTime
import java.time.ZoneId

object Reminders {
    const val ACTION_REMIND = "com.example.waterreminder.REMIND"
    const val ACTION_DRINK = "com.example.waterreminder.DRINK"
    const val NOTIFICATION_ID = 1
    private const val CHANNEL_ID = "water_reminders"

    // Настройки напоминаний: можно менять
    const val START_HOUR = 9
    const val END_HOUR = 21
    const val INTERVAL_MINUTES = 90L

    fun scheduleNext(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).setAction(ACTION_REMIND)
        val pending = PendingIntent.getBroadcast(
            context, 10, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val now = LocalDateTime.now()
        val candidate = now.plusMinutes(INTERVAL_MINUTES)
        val next = when {
            candidate.hour in START_HOUR until END_HOUR -> candidate
            candidate.hour < START_HOUR && candidate.toLocalDate() == now.toLocalDate() ->
                now.toLocalDate().atTime(START_HOUR, 0)
            else -> now.toLocalDate().plusDays(1).atTime(START_HOUR, 0)
        }
        val triggerAt = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    }

    fun showNotification(context: Context) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val store = Store(context)
        val profile = store.loadProfile() ?: return
        val target = Hydration.dailyGlasses(profile)
        val glasses = store.glassesToday()
        if (glasses >= target) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Напоминания о воде", NotificationManager.IMPORTANCE_DEFAULT)
        )

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val drinkIntent = Intent(context, ReminderReceiver::class.java).setAction(ACTION_DRINK)
        val drinkPending = PendingIntent.getBroadcast(context, 11, drinkIntent, flags)
        val openPending = PendingIntent.getActivity(
            context, 12, Intent(context, MainActivity::class.java), flags
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Пора попить воды 💧")
            .setContentText("Выпито $glasses из $target стаканов")
            .setContentIntent(openPending)
            .addAction(0, "Выпил", drinkPending)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }
}
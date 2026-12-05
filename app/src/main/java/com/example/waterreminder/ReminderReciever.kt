package com.example.waterreminder

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Reminders.ACTION_REMIND -> {
                Reminders.showNotification(context)
                Reminders.scheduleNext(context)
            }
            Reminders.ACTION_DRINK -> {
                val store = Store(context)
                store.setGlassesToday(store.glassesToday() + 1)
                WaterWidget.updateAll(context)
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.cancel(Reminders.NOTIFICATION_ID)
            }
        }
    }
}
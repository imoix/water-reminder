package com.example.waterreminder

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class WaterWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { manager.updateAppWidget(it, buildViews(context)) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_ADD) {
            val store = Store(context)
            store.setGlassesToday(store.glassesToday() + 1)
            updateAll(context)
        }
    }

    companion object {
        const val ACTION_ADD = "com.example.waterreminder.ADD_GLASS"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, WaterWidget::class.java))
            ids.forEach { manager.updateAppWidget(it, buildViews(context)) }
        }

        private fun buildViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_water)
            val store = Store(context)
            val profile = store.loadProfile()
            val glasses = store.glassesToday()

            if (profile == null) {
                views.setTextViewText(R.id.water_title, "Откройте приложение")
                views.setTextViewText(R.id.water_count, "")
                views.setTextViewText(R.id.water_ml, "и заполните профиль")
                views.setProgressBar(R.id.water_progress, 100, 0, false)
            } else {
                val target = Hydration.dailyGlasses(profile)
                views.setTextViewText(R.id.water_title, "Вода · ${profile.name}")
                views.setTextViewText(R.id.water_count, "$glasses / $target")
                views.setTextViewText(
                    R.id.water_ml,
                    "${glasses * profile.glassMl} из ${Hydration.dailyNormMl(profile)} мл"
                )
                views.setProgressBar(R.id.water_progress, target, glasses.coerceAtMost(target), false)
            }

            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

            val addIntent = Intent(context, WaterWidget::class.java).setAction(ACTION_ADD)
            views.setOnClickPendingIntent(
                R.id.water_add,
                PendingIntent.getBroadcast(context, 0, addIntent, flags)
            )

            val openIntent = Intent(context, MainActivity::class.java)
            views.setOnClickPendingIntent(
                R.id.water_root,
                PendingIntent.getActivity(context, 1, openIntent, flags)
            )
            return views
        }
    }
}
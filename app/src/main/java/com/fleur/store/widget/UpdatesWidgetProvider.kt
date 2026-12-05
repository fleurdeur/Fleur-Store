package com.fleur.store.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.fleur.store.FleurApp
import com.fleur.store.MainActivity
import com.fleur.store.R

class UpdatesWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val count = (context.applicationContext as? FleurApp)?.container?.library?.value?.pendingUpdateCount ?: 0
        appWidgetIds.forEach { id ->
            appWidgetManager.updateAppWidget(id, buildViews(context, count))
        }
    }

    companion object {
        fun refresh(context: Context, count: Int) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, UpdatesWidgetProvider::class.java)
            manager.getAppWidgetIds(component).forEach { id ->
                manager.updateAppWidget(id, buildViews(context, count))
            }
        }

        private fun buildViews(context: Context, count: Int): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_updates)
            views.setTextViewText(R.id.widget_title, "Fleur Store")
            views.setTextViewText(
                R.id.widget_subtitle,
                if (count == 0) "Everything is up to date" else "Updates are ready",
            )
            views.setTextViewText(
                R.id.widget_count,
                if (count == 0) "No pending updates" else "$count ${if (count == 1) "update" else "updates"} pending",
            )
            val intent = Intent(context, MainActivity::class.java).apply {
                putExtra("destination", "updates")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val pending = PendingIntent.getActivity(
                context, 21, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_title, pending)
            views.setOnClickPendingIntent(R.id.widget_count, pending)
            return views
        }
    }
}
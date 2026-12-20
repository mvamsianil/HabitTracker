package com.habittracker.app

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews

class HabitWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            val analyzer = UsageAnalyzer(context)
            val report = analyzer.analyze(1)
            val views = RemoteViews(context.packageName, R.layout.habit_widget).apply {
                setTextViewText(R.id.widget_title, "Habit Tracker")
                setTextViewText(R.id.widget_screen_time, fmt(report.totalMs))
                setTextViewText(R.id.widget_unlocks, "${report.unlocks} unlocks")
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    private fun fmt(ms: Long): String {
        val m = ms / 60_000
        return when {
            m >= 60 -> "${m / 60}h ${m % 60}m"
            m >= 1 -> "${m}m"
            else -> "${ms / 1000}s"
        }
    }
}

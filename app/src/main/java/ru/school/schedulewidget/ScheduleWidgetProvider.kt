package ru.school.schedulewidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.util.Locale

class ScheduleWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val data = ScheduleStore.load(context)
        val today = ScheduleStore.todayIndex()
        val lessons = data[today] ?: mutableListOf()
        val calendar = java.util.Calendar.getInstance()
        val now = calendar.get(java.util.Calendar.HOUR_OF_DAY) * 60 + calendar.get(java.util.Calendar.MINUTE)
        val current = lessons.firstOrNull {
            val s = ScheduleStore.minutes(it.start) ?: -1
            val e = ScheduleStore.minutes(it.end) ?: -1
            now in s until e
        }
        val next = lessons.firstOrNull { (ScheduleStore.minutes(it.start) ?: -1) > now }
        val views = RemoteViews(context.packageName, R.layout.widget_schedule)
        views.setTextViewText(R.id.widget_day, ScheduleStore.days[today].uppercase(Locale.getDefault()))
        views.setTextViewText(R.id.widget_current, when {
            current != null -> current.subject
            next != null -> "Далее: ${next.subject}"
            lessons.isEmpty() -> "Расписание не заполнено"
            else -> "Уроки на сегодня закончились"
        })
        views.setTextViewText(R.id.widget_next, when {
            current != null -> "Сейчас идёт · ${current.start}–${current.end}"
            next != null -> "Следующий урок в ${next.start}"
            else -> "Откройте приложение, чтобы изменить расписание"
        })
        views.setTextViewText(R.id.widget_list, lessons.take(5).joinToString("\n") { "${it.start}  ${it.subject}" })
        val intent = Intent(context, MainActivity::class.java)
        val pending = PendingIntent.getActivity(context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.widget_root, pending)
        ids.forEach { manager.updateAppWidget(it, views) }
    }
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_DATE_CHANGED || intent.action == Intent.ACTION_TIME_CHANGED) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ScheduleWidgetProvider::class.java))
            onUpdate(context, manager, ids)
        }
    }
}

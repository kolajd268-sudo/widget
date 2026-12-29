package ru.school.schedulewidget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object ScheduleStore {
    val days = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")
    private const val PREFS = "school_schedule"
    private const val KEY = "schedule_json"

    fun load(context: Context): MutableMap<Int, MutableList<Lesson>> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        val result = mutableMapOf<Int, MutableList<Lesson>>()
        for (day in 0..6) result[day] = mutableListOf()
        if (raw.isNullOrBlank()) return result
        return try {
            val root = JSONObject(raw)
            for (day in 0..6) {
                val arr = root.optJSONArray(day.toString()) ?: JSONArray()
                val list = mutableListOf<Lesson>()
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    list.add(Lesson(item.optString("subject"), item.optString("start"), item.optString("end")))
                }
                result[day] = list
            }
            result
        } catch (_: Exception) { result }
    }

    fun save(context: Context, data: Map<Int, List<Lesson>>) {
        val root = JSONObject()
        for (day in 0..6) {
            val arr = JSONArray()
            (data[day] ?: emptyList()).forEach { lesson ->
                arr.put(JSONObject().put("subject", lesson.subject).put("start", lesson.start).put("end", lesson.end))
            }
            root.put(day.toString(), arr)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, root.toString()).apply()
    }

    fun todayIndex(): Int = (java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7
    fun minutes(value: String): Int? = try {
        val parts = value.split(":")
        if (parts.size != 2) null else parts[0].toInt() * 60 + parts[1].toInt()
    } catch (_: Exception) { null }
    fun validTime(value: String): Boolean = Regex("^(?:[01]\\d|2[0-3]):[0-5]\\d$").matches(value)
}

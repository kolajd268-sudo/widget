package ru.school.schedulewidget

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private lateinit var daySpinner: Spinner
    private lateinit var lessonContainer: LinearLayout
    private lateinit var data: MutableMap<Int, MutableList<Lesson>>
    private var selectedDay = ScheduleStore.todayIndex()
    private val blue = Color.rgb(67, 130, 255)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        data = ScheduleStore.load(this)
        buildScreen()
        renderLessons()
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(20))
            setBackgroundColor(Color.rgb(15, 23, 18))
        }
        root.addView(TextView(this).apply {
            text = "РАСПИСАНИЕ"; setTextColor(blue); textSize = 14f
            setTypeface(null, Typeface.BOLD)
        })
        root.addView(TextView(this).apply {
            text = "Моё расписание"; textSize = 30f; setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD); setPadding(0, dp(8), 0, dp(16))
        })
        daySpinner = Spinner(this)
        daySpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, ScheduleStore.days)
        daySpinner.setSelection(selectedDay)
        daySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedDay = position
                renderLessons()
            }
        }
        root.addView(daySpinner)

        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        controls.addView(Button(this).apply {
            text = "+ Добавить урок"; setTextColor(Color.WHITE)
            backgroundTintList = android.content.res.ColorStateList.valueOf(blue)
            setOnClickListener { editLesson(null) }
        }, LinearLayout.LayoutParams(0, dp(52), 1f))
        controls.addView(Button(this).apply {
            text = "Очистить день"
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity).setMessage("Удалить все уроки за этот день?")
                    .setNegativeButton("Отмена", null).setPositiveButton("Удалить") { _, _ ->
                        data[selectedDay]?.clear(); persist(); renderLessons()
                    }.show()
            }
        })
        root.addView(controls)
        lessonContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(12), 0, 0) }
        root.addView(ScrollView(this).apply { addView(lessonContainer) }, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this).apply {
            text = "После сохранения виджет обновится. Добавьте его на главный экран через меню «Виджеты» Android."
            textSize = 12f; setTextColor(Color.LTGRAY); setPadding(0, dp(12), 0, 0)
        })
        setContentView(root)
    }

    private fun renderLessons() {
        if (!::lessonContainer.isInitialized) return
        lessonContainer.removeAllViews()
        val lessons = data[selectedDay] ?: mutableListOf()
        if (lessons.isEmpty()) lessonContainer.addView(TextView(this).apply {
            text = "На этот день уроков пока нет.\nНажмите «Добавить урок»."
            setTextColor(Color.LTGRAY); textSize = 16f; setPadding(dp(8), dp(20), dp(8), dp(20))
        })
        lessons.forEachIndexed { index, lesson ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(10), dp(8), dp(10)); setBackgroundColor(Color.rgb(27, 29, 30))
            }
            val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            info.addView(TextView(this).apply {
                text = lesson.subject; textSize = 18f; setTextColor(Color.WHITE); setTypeface(null, Typeface.BOLD)
            })
            info.addView(TextView(this).apply {
                text = "${lesson.start} — ${lesson.end}"; textSize = 13f; setTextColor(Color.LTGRAY)
            })
            card.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
            card.addView(Button(this).apply { text = "Изменить"; setOnClickListener { editLesson(index) } })
            card.addView(Button(this).apply {
                text = "×"; setOnClickListener { data[selectedDay]?.removeAt(index); persist(); renderLessons() }
            })
            lessonContainer.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        }
    }

    private fun editLesson(index: Int?) {
        val old = index?.let { data[selectedDay]?.getOrNull(it) }
        val subject = EditText(this).apply { hint = "Название урока"; setSingleLine(); setText(old?.subject ?: "") }
        val start = EditText(this).apply { hint = "Начало, например 08:30"; setSingleLine(); setText(old?.start ?: "08:30") }
        val end = EditText(this).apply { hint = "Конец, например 09:15"; setSingleLine(); setText(old?.end ?: "09:15") }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0)
            addView(subject); addView(start); addView(end)
        }
        AlertDialog.Builder(this).setTitle(if (old == null) "Новый урок" else "Изменить урок")
            .setView(box).setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить") { _, _ ->
                val name = subject.text.toString().trim()
                val s = start.text.toString().trim()
                val e = end.text.toString().trim()
                if (name.isEmpty() || !ScheduleStore.validTime(s) || !ScheduleStore.validTime(e) ||
                    (ScheduleStore.minutes(s) ?: 0) >= (ScheduleStore.minutes(e) ?: 0)) {
                    Toast.makeText(this, "Проверьте название и время (ЧЧ:ММ)", Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                val lesson = Lesson(name, s, e)
                val list = data.getOrPut(selectedDay) { mutableListOf() }
                if (index == null) list.add(lesson) else list[index] = lesson
                list.sortBy { ScheduleStore.minutes(it.start) ?: 0 }
                persist(); renderLessons()
            }.show()
    }

    private fun persist() {
        ScheduleStore.save(this, data)
        val manager = AppWidgetManager.getInstance(this)
        val ids = manager.getAppWidgetIds(ComponentName(this, ScheduleWidgetProvider::class.java))
        ScheduleWidgetProvider().onUpdate(this, manager, ids)
    }
}

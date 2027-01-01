kotlin
package com.sankalp90.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class Storage(context: Context) {
    private val prefs = context.getSharedPreferences("sankalp90_prefs", Context.MODE_PRIVATE)

    var selectedExam: ExamType
        get() = ExamType.valueOf(prefs.getString("exam", ExamType.SSC_CGL.name) ?: ExamType.SSC_CGL.name)
        set(value) = prefs.edit().putString("exam", value.name).apply()

    var selectedLanguage: AppLanguage
        get() = AppLanguage.valueOf(prefs.getString("lang", AppLanguage.HINGLISH.name) ?: AppLanguage.HINGLISH.name)
        set(value) = prefs.edit().putString("lang", value.name).apply()

    var strictMode: Boolean
        get() = prefs.getBoolean("strict_mode", false)
        set(value) = prefs.edit().putBoolean("strict_mode", value).apply()

    var examTargetDate: String
        get() = prefs.getString("exam_date", LocalDate.now().plusDays(90).toString()) ?: LocalDate.now().plusDays(90).toString()
        set(value) = prefs.edit().putString("exam_date", value).apply()

    fun daysUntilExam(): Long {
        return try {
            ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(examTargetDate)).coerceAtLeast(0)
        } catch (e: Exception) {
            90L
        }
    }

    fun getTodaySlots(): Int {
        val today = LocalDate.now().toString()
        return prefs.getInt("slots_$today", 0)
    }

    fun incrementTodaySlot(goal: String, recall: String): Int {
        val today = LocalDate.now().toString()
        val next = (getTodaySlots() + 1).coerceAtMost(9)
        prefs.edit().putInt("slots_$today", next).apply()
        saveLog(SlotLog(today, next, goal, recall))
        return next
    }

    fun getSlotsForDate(date: LocalDate): Int {
        return prefs.getInt("slots_$date", 0)
    }

    private fun saveLog(log: SlotLog) {
        val raw = prefs.getString("slot_logs", "[]") ?: "[]"
        val arr = JSONArray(raw)
        val obj = JSONObject().apply {
            put("date", log.date)
            put("slot", log.slotNumber)
            put("goal", log.goal)
            put("recall", log.recallNote)
        }
        arr.put(obj)
        prefs.edit().putString("slot_logs", arr.toString()).apply()
    }

    fun getRecentLogs(): List<SlotLog> {
        val raw = prefs.getString("slot_logs", "[]") ?: "[]"
        val arr = JSONArray(raw)
        val list = mutableListOf<SlotLog>()
        for (i in (arr.length() - 1) downTo 0) {
            if (list.size >= 10) break
            val o = arr.getJSONObject(i)
            list.add(
                SlotLog(
                    date = o.optString("date"),
                    slotNumber = o.optInt("slot"),
                    goal = o.optString("goal"),
                    recallNote = o.optString("recall")
                )
            )
        }
        return list
    }
}

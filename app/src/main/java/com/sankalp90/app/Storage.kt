package com.sankalp90.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

class Storage(context: Context) {
    private val prefs = context.getSharedPreferences("sankalp90_v2_prefs", Context.MODE_PRIVATE)

    var selectedExam: ExamType
        get() = ExamType.valueOf(prefs.getString("exam", ExamType.UPSC.name) ?: ExamType.UPSC.name)
        set(value) = prefs.edit().putString("exam", value.name).apply()

    // DEFAULT IS NOW ENGLISH
    var selectedLanguage: AppLanguage
        get() = AppLanguage.valueOf(prefs.getString("lang", AppLanguage.ENGLISH.name) ?: AppLanguage.ENGLISH.name)
        set(value) = prefs.edit().putString("lang", value.name).apply()

    var strictMode: Boolean
        get() = prefs.getBoolean("strict_mode", false)
        set(value) = prefs.edit().putBoolean("strict_mode", value).apply()

    var examTargetDate: String
        get() = prefs.getString("exam_date", LocalDate.now().plusDays(120).toString())
            ?: LocalDate.now().plusDays(120).toString()
        set(value) = prefs.edit().putString("exam_date", value).apply()

    fun daysUntilExam(): Long {
        return try {
            ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(examTargetDate)).coerceAtLeast(0)
        } catch (e: Exception) {
            120L
        }
    }

    fun getTodaySlots(): Int {
        val today = LocalDate.now().toString()
        return prefs.getInt("slots_$today", 0)
    }

    fun getTotalLifetimeSlots(): Int {
        return prefs.getInt("lifetime_slots", 0)
    }

    fun incrementTodaySlot(goal: String, recall: String): Int {
        val today = LocalDate.now().toString()
        val next = (getTodaySlots() + 1).coerceAtMost(9)
        prefs.edit()
            .putInt("slots_$today", next)
            .putInt("lifetime_slots", getTotalLifetimeSlots() + 1)
            .apply()
        saveLog(SlotLog(today, next, goal, recall))
        return next
    }

    fun getSlotsForDate(date: LocalDate): Int {
        return prefs.getInt("slots_$date", 0)
    }

    private fun saveLog(log: SlotLog) {
        val raw = prefs.getString("slot_logs", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (e: Exception) { JSONArray() }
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
        val arr = try { JSONArray(raw) } catch (e: Exception) { JSONArray() }
        val list = mutableListOf<SlotLog>()
        for (i in (arr.length() - 1) downTo 0) {
            if (list.size >= 20) break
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

    // SYLLABUS TRACKER STORAGE PER EXAM
    fun getSyllabus(exam: ExamType): List<SyllabusTopic> {
        val key = "syllabus_${exam.name}"
        val raw = prefs.getString(key, null)
        if (raw == null) {
            val seeded = exam.defaultSyllabus.mapIndexed { idx, pair ->
                SyllabusTopic("${exam.name}_$idx", pair.first, pair.second, false)
            }
            saveSyllabus(exam, seeded)
            return seeded
        }
        val arr = try { JSONArray(raw) } catch (e: Exception) { JSONArray() }
        val list = mutableListOf<SyllabusTopic>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                SyllabusTopic(
                    id = o.optString("id"),
                    subject = o.optString("subject"),
                    topic = o.optString("topic"),
                    completed = o.optBoolean("completed", false)
                )
            )
        }
        return list
    }

    fun saveSyllabus(exam: ExamType, topics: List<SyllabusTopic>) {
        val arr = JSONArray()
        topics.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("subject", t.subject)
                put("topic", t.topic)
                put("completed", t.completed)
            })
        }
        prefs.edit().putString("syllabus_${exam.name}", arr.toString()).apply()
    }

    fun toggleSyllabusTopic(exam: ExamType, id: String): List<SyllabusTopic> {
        val updated = getSyllabus(exam).map {
            if (it.id == id) it.copy(completed = !it.completed) else it
        }
        saveSyllabus(exam, updated)
        return updated
    }

    fun addSyllabusTopic(exam: ExamType, subject: String, topic: String): List<SyllabusTopic> {
        val current = getSyllabus(exam).toMutableList()
        current.add(0, SyllabusTopic(UUID.randomUUID().toString(), subject.trim(), topic.trim(), false))
        saveSyllabus(exam, current)
        return current
    }

    fun deleteSyllabusTopic(exam: ExamType, id: String): List<SyllabusTopic> {
        val updated = getSyllabus(exam).filterNot { it.id == id }
        saveSyllabus(exam, updated)
        return updated
    }
}

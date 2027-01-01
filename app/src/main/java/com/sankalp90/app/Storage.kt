package com.sankalp90.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

class Storage(context: Context) {
    private val prefs = context.getSharedPreferences("sankalp90_v4_pro", Context.MODE_PRIVATE)

    var selectedExam: ExamType
        get() = ExamType.valueOf(prefs.getString("exam", ExamType.NEET_UG.name) ?: ExamType.NEET_UG.name)
        set(value) = prefs.edit().putString("exam", value.name).apply()

    var selectedLanguage: AppLanguage
        get() = AppLanguage.valueOf(prefs.getString("lang", AppLanguage.ENGLISH.name) ?: AppLanguage.ENGLISH.name)
        set(value) = prefs.edit().putString("lang", value.name).apply()

    var strictMode: Boolean
        get() = prefs.getBoolean("strict_mode", false)
        set(value) = prefs.edit().putBoolean("strict_mode", value).apply()

    var dailySlotGoal: Int
        get() = prefs.getInt("daily_goal_slots", 5) // Default target: 905 (7.5h)
        set(value) = prefs.edit().putInt("daily_goal_slots", value).apply()

    var examTargetDate: String
        get() = prefs.getString("exam_date", LocalDate.now().plusDays(120).toString())
            ?: LocalDate.now().plusDays(120).toString()
        set(value) = prefs.edit().putString("exam_date", value).apply()

    fun daysUntilExam(): Long {
        return try {
            ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(examTargetDate)).coerceAtLeast(0)
        } catch (_: Exception) {
            120L
        }
    }

    fun getTodaySlots(): Int = prefs.getInt("slots_${LocalDate.now()}", 0)

    fun getTotalLifetimeSlots(): Int = prefs.getInt("lifetime_slots", 0)

    fun getSlotsForDate(date: LocalDate): Int = prefs.getInt("slots_$date", 0)

    fun getCurrentStreak(): Int {
        var streak = 0
        var cursor = LocalDate.now()
        if (getSlotsForDate(cursor) == 0) cursor = cursor.minusDays(1)
        while (getSlotsForDate(cursor) > 0) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun incrementTodaySlot(
        subject: String,
        modeTag: String,
        goal: String,
        recall: String,
        chapterId: String?
    ): Int {
        val today = LocalDate.now().toString()
        val next = (getTodaySlots() + 1).coerceAtMost(9)
        val subjKey = "subj_slots_${selectedExam.name}_$subject"
        prefs.edit()
            .putInt("slots_$today", next)
            .putInt("lifetime_slots", getTotalLifetimeSlots() + 1)
            .putInt(subjKey, prefs.getInt(subjKey, 0) + 1)
            .apply()

        saveLog(SlotLog(today, next, subject, modeTag, goal, recall))
        if (!chapterId.isNullOrBlank()) {
            addSlotToChapter(selectedExam, chapterId)
        }
        return next
    }

    // YPT-Style Subject Distribution Stats
    fun getSubjectSlotDistribution(exam: ExamType): Map<String, Int> {
        val map = linkedMapOf<String, Int>()
        exam.chaptersBySubject.keys.forEach { subj ->
            map[subj] = prefs.getInt("subj_slots_${exam.name}_$subj", 0)
        }
        return map
    }

    private fun saveLog(log: SlotLog) {
        val raw = prefs.getString("slot_logs", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        arr.put(JSONObject().apply {
            put("date", log.date)
            put("slot", log.slotNumber)
            put("subject", log.subject)
            put("mode", log.modeTag)
            put("goal", log.goal)
            put("recall", log.recallNote)
        })
        prefs.edit().putString("slot_logs", arr.toString()).apply()
    }

    fun getRecentLogs(): List<SlotLog> {
        val raw = prefs.getString("slot_logs", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        val list = mutableListOf<SlotLog>()
        for (i in (arr.length() - 1) downTo 0) {
            if (list.size >= 30) break
            val o = arr.getJSONObject(i)
            list.add(
                SlotLog(
                    date = o.optString("date"),
                    slotNumber = o.optInt("slot"),
                    subject = o.optString("subject", "Core"),
                    modeTag = o.optString("mode", "Deep Study"),
                    goal = o.optString("goal"),
                    recallNote = o.optString("recall")
                )
            )
        }
        return list
    }

    // Complete Official Chapter Database per Exam
    fun getChapters(exam: ExamType): List<ChapterProgress> {
        val key = "chapters_nta_v4_${exam.name}"
        val raw = prefs.getString(key, null)
        if (raw == null) {
            val seeded = mutableListOf<ChapterProgress>()
            var idx = 0
            exam.chaptersBySubject.forEach { (subj, chapList) ->
                chapList.forEach { chap ->
                    seeded.add(ChapterProgress("${exam.name}_$idx", subj, chap))
                    idx++
                }
            }
            saveChapters(exam, seeded)
            return seeded
        }
        val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        val list = mutableListOf<ChapterProgress>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                ChapterProgress(
                    id = o.optString("id"),
                    subject = o.optString("subject"),
                    chapter = o.optString("chapter"),
                    theoryDone = o.optBoolean("theory", false),
                    pyqDone = o.optBoolean("pyq", false),
                    rev1Done = o.optBoolean("rev1", false),
                    rev2Done = o.optBoolean("rev2", false),
                    slotsInvested = o.optInt("slots", 0)
                )
            )
        }
        return list
    }

    private fun saveChapters(exam: ExamType, list: List<ChapterProgress>) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("subject", c.subject)
                put("chapter", c.chapter)
                put("theory", c.theoryDone)
                put("pyq", c.pyqDone)
                put("rev1", c.rev1Done)
                put("rev2", c.rev2Done)
                put("slots", c.slotsInvested)
            })
        }
        prefs.edit().putString("chapters_nta_v4_${exam.name}", arr.toString()).apply()
    }

    fun toggleChapterStage(exam: ExamType, id: String, stageIndex: Int): List<ChapterProgress> {
        val updated = getChapters(exam).map { item ->
            if (item.id != id) item else when (stageIndex) {
                0 -> item.copy(theoryDone = !item.theoryDone)
                1 -> item.copy(pyqDone = !item.pyqDone)
                2 -> item.copy(rev1Done = !item.rev1Done)
                else -> item.copy(rev2Done = !item.rev2Done)
            }
        }
        saveChapters(exam, updated)
        return updated
    }

    fun addCustomChapter(exam: ExamType, subject: String, chapterName: String): List<ChapterProgress> {
        val current = getChapters(exam).toMutableList()
        current.add(0, ChapterProgress(UUID.randomUUID().toString(), subject.trim(), chapterName.trim()))
        saveChapters(exam, current)
        return current
    }

    private fun addSlotToChapter(exam: ExamType, id: String) {
        val updated = getChapters(exam).map {
            if (it.id == id) it.copy(slotsInvested = it.slotsInvested + 1) else it
        }
        saveChapters(exam, updated)
    }
}

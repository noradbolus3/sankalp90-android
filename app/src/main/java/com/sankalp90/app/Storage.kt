package com.sankalp90.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

class Storage(context: Context) {
    private val prefs = context.getSharedPreferences("sankalp90_v5_flagship", Context.MODE_PRIVATE)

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
        get() = prefs.getInt("daily_goal_slots", 5)
        set(value) = prefs.edit().putInt("daily_goal_slots", value).apply()

    var examTargetDate: String
        get() = prefs.getString("exam_date", LocalDate.now().plusDays(120).toString())
            ?: LocalDate.now().plusDays(120).toString()
        set(value) = prefs.edit().putString("exam_date", value).apply()

    fun daysUntilExam(): Long {
        return try {
            ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(examTargetDate)).coerceAtLeast(1L)
        } catch (_: Exception) {
            120L
        }
    }

    fun getTodaySlots(): Int = prefs.getInt("slots_${LocalDate.now()}", 0)

    fun getTotalLifetimeSlots(): Int = prefs.getInt("lifetime_slots", 0)

    fun getSlotsForDate(date: LocalDate): Int = prefs.getInt("slots_$date", 0)

    fun getSlotsInLastDays(days: Int): Int {
        var sum = 0
        val today = LocalDate.now()
        for (i in 0 until days) {
            sum += getSlotsForDate(today.minusDays(i.toLong()))
        }
        return sum
    }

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

    fun getSubjectSlotDistribution(exam: ExamType): Map<String, Int> {
        val map = linkedMapOf<String, Int>()
        exam.chaptersBySubject.keys.forEach { subj ->
            map[subj] = prefs.getInt("subj_slots_${exam.name}_$subj", 0)
        }
        return map
    }

    // Record Complete Audited 90-Min Slot + Update Chapter Stage Cost + Save Vault Items
    fun recordCompletedSlot(
        exam: ExamType,
        subject: String,
        chapterId: String?,
        stage: ChapterStage,
        auditReport: SessionAuditReport,
        qSolved: Int,
        qCorrect: Int,
        qTotalSec: Long,
        vaultItems: List<BookQuestionVaultItem>,
        markStageCompleted: Boolean
    ): Int {
        val today = LocalDate.now().toString()
        val nextSlot = (getTodaySlots() + 1).coerceAtMost(9)
        val subjKey = "subj_slots_${exam.name}_$subject"

        prefs.edit()
            .putInt("slots_$today", nextSlot)
            .putInt("lifetime_slots", getTotalLifetimeSlots() + 1)
            .putInt(subjKey, prefs.getInt(subjKey, 0) + 1)
            .apply()

        if (!chapterId.isNullOrBlank()) {
            updateChapterAfterSlot(
                exam = exam,
                chapterId = chapterId,
                stage = stage,
                wallSecAdded = auditReport.totalElapsedWallSec,
                qSolvedAdded = qSolved,
                qCorrectAdded = qCorrect,
                qSecAdded = qTotalSec,
                markDone = markStageCompleted
            )
        }

        saveAuditReport(auditReport.copy(slotNumber = nextSlot))
        if (vaultItems.isNotEmpty()) {
            appendVaultItems(vaultItems)
        }
        return nextSlot
    }

    // ==================== 5-STAGE CHAPTER COST DATABASE ====================
    fun getChapters(exam: ExamType): List<ChapterProgress> {
        val key = "chapters_v5_${exam.name}"
        val raw = prefs.getString(key, null)
        if (raw == null) {
            val seeded = mutableListOf<ChapterProgress>()
            var idx = 0
            exam.chaptersBySubject.forEach { (subj, chapList) ->
                chapList.forEach { chap ->
                    seeded.add(ChapterProgress(id = "${exam.name}_$idx", subject = subj, chapter = chap))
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
            val slotsArr = o.optJSONArray("stageSlots")
            val wallArr = o.optJSONArray("stageWallSec")
            val sSlots = List(5) { idx -> slotsArr?.optInt(idx, 0) ?: 0 }
            val sWall = List(5) { idx -> wallArr?.optLong(idx, 0L) ?: 0L }

            list.add(
                ChapterProgress(
                    id = o.optString("id"),
                    subject = o.optString("subject"),
                    chapter = o.optString("chapter"),
                    theoryDone = o.optBoolean("theory", false),
                    practiceDone = o.optBoolean("practice", false),
                    pyqDone = o.optBoolean("pyq", false),
                    rev1Done = o.optBoolean("rev1", false),
                    rev2Done = o.optBoolean("rev2", false),
                    stageSlots = sSlots,
                    stageWallSec = sWall,
                    questionsSolved = o.optInt("qSolved", 0),
                    questionsCorrect = o.optInt("qCorrect", 0),
                    totalQuestionSec = o.optLong("qSec", 0L)
                )
            )
        }
        return list
    }

    private fun saveChapters(exam: ExamType, list: List<ChapterProgress>) {
        val arr = JSONArray()
        list.forEach { c ->
            val slotsJson = JSONArray().apply { c.stageSlots.forEach { put(it) } }
            val wallJson = JSONArray().apply { c.stageWallSec.forEach { put(it) } }
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("subject", c.subject)
                put("chapter", c.chapter)
                put("theory", c.theoryDone)
                put("practice", c.practiceDone)
                put("pyq", c.pyqDone)
                put("rev1", c.rev1Done)
                put("rev2", c.rev2Done)
                put("stageSlots", slotsJson)
                put("stageWallSec", wallJson)
                put("qSolved", c.questionsSolved)
                put("qCorrect", c.questionsCorrect)
                put("qSec", c.totalQuestionSec)
            })
        }
        prefs.edit().putString("chapters_v5_${exam.name}", arr.toString()).apply()
    }

    fun toggleChapterStage(exam: ExamType, id: String, stageIndex: Int): List<ChapterProgress> {
        val updated = getChapters(exam).map { item ->
            if (item.id != id) item else when (stageIndex) {
                0 -> item.copy(theoryDone = !item.theoryDone)
                1 -> item.copy(practiceDone = !item.practiceDone)
                2 -> item.copy(pyqDone = !item.pyqDone)
                3 -> item.copy(rev1Done = !item.rev1Done)
                else -> item.copy(rev2Done = !item.rev2Done)
            }
        }
        saveChapters(exam, updated)
        return updated
    }

    fun addCustomChapter(exam: ExamType, subject: String, chapterName: String): List<ChapterProgress> {
        val current = getChapters(exam).toMutableList()
        current.add(0, ChapterProgress(id = UUID.randomUUID().toString(), subject = subject.trim(), chapter = chapterName.trim()))
        saveChapters(exam, current)
        return current
    }

    private fun updateChapterAfterSlot(
        exam: ExamType,
        chapterId: String,
        stage: ChapterStage,
        wallSecAdded: Long,
        qSolvedAdded: Int,
        qCorrectAdded: Int,
        qSecAdded: Long,
        markDone: Boolean
    ) {
        val updated = getChapters(exam).map { item ->
            if (item.id != chapterId) item else {
                val newSlots = item.stageSlots.toMutableList().apply {
                    this[stage.index] = this[stage.index] + 1
                }
                val newWall = item.stageWallSec.toMutableList().apply {
                    this[stage.index] = this[stage.index] + wallSecAdded
                }
                item.copy(
                    theoryDone = if (stage == ChapterStage.THEORY && markDone) true else item.theoryDone,
                    practiceDone = if (stage == ChapterStage.PRACTICE && markDone) true else item.practiceDone,
                    pyqDone = if (stage == ChapterStage.PYQ && markDone) true else item.pyqDone,
                    rev1Done = if (stage == ChapterStage.REV1 && markDone) true else item.rev1Done,
                    rev2Done = if (stage == ChapterStage.REV2 && markDone) true else item.rev2Done,
                    stageSlots = newSlots,
                    stageWallSec = newWall,
                    questionsSolved = item.questionsSolved + qSolvedAdded,
                    questionsCorrect = item.questionsCorrect + qCorrectAdded,
                    totalQuestionSec = item.totalQuestionSec + qSecAdded
                )
            }
        }
        saveChapters(exam, updated)
    }

    // ==================== BOOK STAR (1-5★) & DOUBT VAULT ====================
    fun getQuestionVault(exam: ExamType): List<BookQuestionVaultItem> {
        val raw = prefs.getString("question_vault_v5", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        val list = mutableListOf<BookQuestionVaultItem>()
        for (i in (arr.length() - 1) downTo 0) {
            val o = arr.getJSONObject(i)
            if (o.optString("examName") == exam.name) {
                list.add(
                    BookQuestionVaultItem(
                        id = o.optString("id"),
                        examName = o.optString("examName"),
                        subject = o.optString("subject"),
                        chapterId = o.optString("chapterId"),
                        chapterName = o.optString("chapterName"),
                        sourceBookEx = o.optString("sourceBookEx"),
                        questionNumber = o.optInt("questionNumber"),
                        timeTakenSec = o.optInt("timeTakenSec"),
                        targetSec = o.optInt("targetSec", 60),
                        stars = o.optInt("stars", 0),
                        isDoubt = o.optBoolean("isDoubt", false),
                        isWrong = o.optBoolean("isWrong", false),
                        resolved = o.optBoolean("resolved", false),
                        date = o.optString("date")
                    )
                )
            }
        }
        return list
    }

    private fun appendVaultItems(items: List<BookQuestionVaultItem>) {
        val raw = prefs.getString("question_vault_v5", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        items.forEach { v ->
            arr.put(JSONObject().apply {
                put("id", v.id)
                put("examName", v.examName)
                put("subject", v.subject)
                put("chapterId", v.chapterId)
                put("chapterName", v.chapterName)
                put("sourceBookEx", v.sourceBookEx)
                put("questionNumber", v.questionNumber)
                put("timeTakenSec", v.timeTakenSec)
                put("targetSec", v.targetSec)
                put("stars", v.stars)
                put("isDoubt", v.isDoubt)
                put("isWrong", v.isWrong)
                put("resolved", v.resolved)
                put("date", v.date)
            })
        }
        prefs.edit().putString("question_vault_v5", arr.toString()).apply()
    }

    fun toggleVaultItemResolved(exam: ExamType, itemId: String): List<BookQuestionVaultItem> {
        val raw = prefs.getString("question_vault_v5", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optString("id") == itemId) {
                o.put("resolved", !o.optBoolean("resolved", false))
            }
        }
        prefs.edit().putString("question_vault_v5", arr.toString()).apply()
        return getQuestionVault(exam)
    }

    // ==================== SESSION X-RAY AUDIT REPORTS ====================
    private fun saveAuditReport(r: SessionAuditReport) {
        val raw = prefs.getString("audit_reports_v5", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        val evArr = JSONArray()
        r.events.forEach { ev ->
            evArr.put(JSONObject().apply {
                put("type", ev.type)
                put("startClock", ev.startClock)
                put("endClock", ev.endClock)
                put("durationSec", ev.durationSec)
                put("detail", ev.detail)
            })
        }
        arr.put(JSONObject().apply {
            put("id", r.id)
            put("date", r.date)
            put("slotNumber", r.slotNumber)
            put("subject", r.subject)
            put("chapterName", r.chapterName)
            put("stageLabel", r.stageLabel)
            put("startWallClock", r.startWallClock)
            put("endWallClock", r.endWallClock)
            put("pureStudySec", r.pureStudySec)
            put("totalElapsedWallSec", r.totalElapsedWallSec)
            put("pauseCount", r.pauseCount)
            put("totalPauseSec", r.totalPauseSec)
            put("focusLostCount", r.focusLostCount)
            put("otherAppSec", r.otherAppSec)
            put("topDistractingApps", r.topDistractingApps)
            put("seriousnessScore", r.seriousnessScore)
            put("seriousnessVerdict", r.seriousnessVerdict)
            put("questionsAttempted", r.questionsAttempted)
            put("questionsCorrect", r.questionsCorrect)
            put("avgQuestionSec", r.avgQuestionSec)
            put("starredCount", r.starredCount)
            put("doubtCount", r.doubtCount)
            put("recallNote", r.recallNote)
            put("events", evArr)
        })
        prefs.edit().putString("audit_reports_v5", arr.toString()).apply()
    }

    fun getRecentAuditReports(): List<SessionAuditReport> {
        val raw = prefs.getString("audit_reports_v5", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        val list = mutableListOf<SessionAuditReport>()
        for (i in (arr.length() - 1) downTo 0) {
            if (list.size >= 30) break
            val o = arr.getJSONObject(i)
            val evArr = o.optJSONArray("events") ?: JSONArray()
            val evList = mutableListOf<FocusInterruptionEvent>()
            for (j in 0 until evArr.length()) {
                val e = evArr.getJSONObject(j)
                evList.add(
                    FocusInterruptionEvent(
                        type = e.optString("type"),
                        startClock = e.optString("startClock"),
                        endClock = e.optString("endClock"),
                        durationSec = e.optLong("durationSec"),
                        detail = e.optString("detail")
                    )
                )
            }
            list.add(
                SessionAuditReport(
                    id = o.optString("id"),
                    date = o.optString("date"),
                    slotNumber = o.optInt("slotNumber"),
                    subject = o.optString("subject"),
                    chapterName = o.optString("chapterName"),
                    stageLabel = o.optString("stageLabel"),
                    startWallClock = o.optString("startWallClock"),
                    endWallClock = o.optString("endWallClock"),
                    pureStudySec = o.optLong("pureStudySec"),
                    totalElapsedWallSec = o.optLong("totalElapsedWallSec"),
                    pauseCount = o.optInt("pauseCount"),
                    totalPauseSec = o.optLong("totalPauseSec"),
                    focusLostCount = o.optInt("focusLostCount"),
                    otherAppSec = o.optLong("otherAppSec"),
                    topDistractingApps = o.optString("topDistractingApps"),
                    seriousnessScore = o.optInt("seriousnessScore", 80),
                    seriousnessVerdict = o.optString("seriousnessVerdict"),
                    questionsAttempted = o.optInt("questionsAttempted"),
                    questionsCorrect = o.optInt("questionsCorrect"),
                    avgQuestionSec = o.optInt("avgQuestionSec"),
                    starredCount = o.optInt("starredCount"),
                    doubtCount = o.optInt("doubtCount"),
                    recallNote = o.optString("recallNote"),
                    events = evList
                )
            )
        }
        return list
    }
}

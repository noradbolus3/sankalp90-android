package com.sankalp90.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

object DailyMissionManager {

    private const val PREF_FILE = "sankalp90_daily_missions_v6"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)

    private fun loadAllForExam(context: Context, exam: ExamType): MutableList<DailyMissionSlot> {
        val raw = prefs(context).getString("queue_${exam.name}", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        val list = mutableListOf<DailyMissionSlot>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val stIdx = o.optInt("stageIndex", 0)
            val stage = ChapterStage.entries.firstOrNull { it.index == stIdx } ?: ChapterStage.THEORY
            list.add(
                DailyMissionSlot(
                    id = o.optString("id"),
                    plannedDate = o.optString("plannedDate"),
                    examName = o.optString("examName", exam.name),
                    subject = o.optString("subject"),
                    chapterId = o.optString("chapterId"),
                    chapterName = o.optString("chapterName"),
                    stage = stage,
                    bookEx = o.optString("bookEx", "Exercise 1"),
                    fromQ = o.optInt("fromQ", 1),
                    toQ = o.optInt("toQ", 45),
                    completed = o.optBoolean("completed", false),
                    orderIndex = o.optInt("orderIndex", i)
                )
            )
        }
        return list
    }

    private fun saveAllForExam(context: Context, exam: ExamType, list: List<DailyMissionSlot>) {
        val today = LocalDate.now()
        // Keep last 7 days clean history; auto-prune ancient completed entries
        val trimmed = list.filter {
            try {
                !LocalDate.parse(it.plannedDate).isBefore(today.minusDays(7))
            } catch (_: Exception) {
                true
            }
        }
        val arr = JSONArray()
        trimmed.forEachIndexed { idx, item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("plannedDate", item.plannedDate)
                put("examName", item.examName)
                put("subject", item.subject)
                put("chapterId", item.chapterId)
                put("chapterName", item.chapterName)
                put("stageIndex", item.stage.index)
                put("bookEx", item.bookEx)
                put("fromQ", item.fromQ)
                put("toQ", item.toQ)
                put("completed", item.completed)
                put("orderIndex", idx)
            })
        }
        prefs(context).edit().putString("queue_${exam.name}", arr.toString()).apply()
    }

    // Real 12:00 AM Calendar Today's Queue (Sorted by student's custom orderIndex)
    fun getTodayQueue(context: Context, exam: ExamType): List<DailyMissionSlot> {
        val todayStr = LocalDate.now().toString()
        return loadAllForExam(context, exam)
            .filter { it.plannedDate == todayStr }
            .sortedWith(compareBy<DailyMissionSlot> { it.completed }.thenBy { it.orderIndex })
    }

    // Unfinished slots from previous calendar days (for 1-Tap Import to Today!)
    fun getUnfinishedBacklog(context: Context, exam: ExamType): List<DailyMissionSlot> {
        val todayStr = LocalDate.now().toString()
        return loadAllForExam(context, exam)
            .filter { !it.completed && it.plannedDate < todayStr }
            .sortedBy { it.orderIndex }
    }

    // Student adds 1 or 2 slots for a specific Chapter + Stage (+ optional Book Q.Range)
    fun addTargetSlots(
        context: Context,
        exam: ExamType,
        subject: String,
        chapterId: String,
        chapterName: String,
        stage: ChapterStage,
        slotsCount: Int,
        bookEx: String = "Exercise 1",
        fromQ: Int = 1,
        toQ: Int = 45
    ): List<DailyMissionSlot> {
        val todayStr = LocalDate.now().toString()
        val all = loadAllForExam(context, exam)
        val todayMaxOrder = all.filter { it.plannedDate == todayStr }.maxOfOrNull { it.orderIndex } ?: -1
        val count = slotsCount.coerceIn(1, 3)

        // If student allocates 2 slots for Q.1 to Q.80, split range intelligently (Q.1-40 & Q.41-80)!
        val totalQs = (toQ - fromQ + 1).coerceAtLeast(1)
        val chunk = (totalQs / count).coerceAtLeast(1)

        for (i in 0 until count) {
            val segFrom = if (stage.isQuestionMode) (fromQ + i * chunk) else 1
            val segTo = if (stage.isQuestionMode) {
                if (i == count - 1) toQ else (segFrom + chunk - 1).coerceAtMost(toQ)
            } else 45

            all.add(
                DailyMissionSlot(
                    id = UUID.randomUUID().toString(),
                    plannedDate = todayStr,
                    examName = exam.name,
                    subject = subject,
                    chapterId = chapterId,
                    chapterName = chapterName,
                    stage = stage,
                    bookEx = bookEx.ifBlank { "Exercise 1" },
                    fromQ = segFrom,
                    toQ = segTo,
                    completed = false,
                    orderIndex = todayMaxOrder + 1 + i
                )
            )
        }
        saveAllForExam(context, exam, all)
        return getTodayQueue(context, exam)
    }

    // Manual Student Reorder (Up / Down Arrows)
    fun moveSlotOrder(context: Context, exam: ExamType, slotId: String, moveUp: Boolean): List<DailyMissionSlot> {
        val todayStr = LocalDate.now().toString()
        val all = loadAllForExam(context, exam)
        val todayPending = all
            .filter { it.plannedDate == todayStr && !it.completed }
            .sortedBy { it.orderIndex }
            .toMutableList()

        val idx = todayPending.indexOfFirst { it.id == slotId }
        if (idx == -1) return getTodayQueue(context, exam)
        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (targetIdx !in todayPending.indices) return getTodayQueue(context, exam)

        val temp = todayPending[idx]
        todayPending[idx] = todayPending[targetIdx]
        todayPending[targetIdx] = temp

        val updatedIds = todayPending.mapIndexed { newOrder, slot -> slot.id to newOrder }.toMap()
        val merged = all.map { item ->
            val newOrd = updatedIds[item.id]
            if (newOrd != null) item.copy(orderIndex = newOrd) else item
        }
        saveAllForExam(context, exam, merged)
        return getTodayQueue(context, exam)
    }

    // Optional 1-Tap Scientific Smart Sort (Theory fresh brain -> PYQ/Practice alternating subjects -> Revisions)
    fun applySmartCognitiveSort(context: Context, exam: ExamType): List<DailyMissionSlot> {
        val todayStr = LocalDate.now().toString()
        val all = loadAllForExam(context, exam)
        val pending = all.filter { it.plannedDate == todayStr && !it.completed }
        if (pending.size <= 1) return getTodayQueue(context, exam)

        val stagePriority = mapOf(
            ChapterStage.THEORY to 0,
            ChapterStage.PRACTICE to 1,
            ChapterStage.PYQ to 2,
            ChapterStage.REV1 to 3,
            ChapterStage.REV2 to 4
        )
        val baseSorted = pending
            .sortedBy { stagePriority[it.stage] ?: 2 }
            .toMutableList()

        // Subject alternation pass so 2 identical subjects don't sit back-to-back when avoidable
        val interleaved = mutableListOf<DailyMissionSlot>()
        while (baseSorted.isNotEmpty()) {
            val prevSubj = interleaved.lastOrNull()?.subject
            val diffIdx = if (prevSubj == null) 0 else baseSorted.indexOfFirst { it.subject != prevSubj }
            val pickIdx = if (diffIdx >= 0) diffIdx else 0
            interleaved.add(baseSorted.removeAt(pickIdx))
        }

        val orderMap = interleaved.mapIndexed { index, slot -> slot.id to index }.toMap()
        val merged = all.map { item ->
            val ord = orderMap[item.id]
            if (ord != null) item.copy(orderIndex = ord) else item
        }
        saveAllForExam(context, exam, merged)
        return getTodayQueue(context, exam)
    }

    fun removeSlot(context: Context, exam: ExamType, slotId: String): List<DailyMissionSlot> {
        val all = loadAllForExam(context, exam).filterNot { it.id == slotId }
        saveAllForExam(context, exam, all)
        return getTodayQueue(context, exam)
    }

    // 1-Tap Import Yesterday's Unfinished Backlog into Today's Queue
    fun importBacklogToToday(context: Context, exam: ExamType): List<DailyMissionSlot> {
        val todayStr = LocalDate.now().toString()
        val all = loadAllForExam(context, exam)
        var orderCursor = (all.filter { it.plannedDate == todayStr }.maxOfOrNull { it.orderIndex } ?: -1) + 1

        val migrated = all.map { item ->
            if (!item.completed && item.plannedDate < todayStr) {
                item.copy(plannedDate = todayStr, orderIndex = orderCursor++)
            } else {
                item
            }
        }
        saveAllForExam(context, exam, migrated)
        return getTodayQueue(context, exam)
    }

    fun dismissBacklog(context: Context, exam: ExamType) {
        val todayStr = LocalDate.now().toString()
        val cleaned = loadAllForExam(context, exam).filter { it.completed || it.plannedDate >= todayStr }
        saveAllForExam(context, exam, cleaned)
    }

    // Marks queued slot complete & automatically carries over leftover questions (e.g., Q.43-60) if unfinished!
    fun completeQueuedSlotAndHandleSpillover(
        context: Context,
        exam: ExamType,
        missionSlotId: String?,
        lastSolvedQuestionNo: Int,
        autoCarryLeftoverQuestions: Boolean
): Pair<List<DailyMissionSlot>, DailyMissionSlot?> {
if (missionSlotId.isNullOrBlank()) return getTodayQueue(context, exam) to null
val all = loadAllForExam(context, exam)
val idx = all.indexOfFirst { it.id == missionSlotId }
if (idx == -1) return getTodayQueue(context, exam) to null
val finishedSlot = all[idx]
all[idx] = finishedSlot.copy(completed = true)
var spilloverCreated: DailyMissionSlot? = null
if (autoCarryLeftoverQuestions &&
finishedSlot.stage.isQuestionMode &&
lastSolvedQuestionNo in finishedSlot.fromQ until finishedSlot.toQ
) {
val nextFrom = lastSolvedQuestionNo + 1
spilloverCreated = DailyMissionSlot(
id = UUID.randomUUID().toString(),
plannedDate = LocalDate.now().toString(),
examName = exam.name,
subject = finishedSlot.subject,
chapterId = finishedSlot.chapterId,
chapterName = finishedSlot.chapterName,
stage = finishedSlot.stage,
bookEx = finishedSlot.bookEx,
fromQ = nextFrom,
toQ = finishedSlot.toQ,
completed = false,
orderIndex = finishedSlot.orderIndex + 1
)
all.add(idx + 1, spilloverCreated)
}
saveAllForExam(context, exam, all)
return getTodayQueue(context, exam) to spilloverCreated
}
}
// Convenient Storage helper so SmartNudgeEngine & UI can call storage.getTodayMissionQueue(exam) cleanly!
private var appContextHolder: Context? = null
fun Storage.bindContext(context: Context) {
appContextHolder = context.applicationContext
}
fun Storage.getTodayMissionQueue(exam: ExamType): List<DailyMissionSlot> {
val ctx = appContextHolder ?: return emptyList()
return DailyMissionManager.getTodayQueue(ctx, exam)
}

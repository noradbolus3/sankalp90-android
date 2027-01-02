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
        val raw = prefs(context).getString("queue_${exam.name}", "") ?: ""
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

    // FIXED: Preserves each slot's exact orderIndex instead of overwriting it with old array position!
    private fun saveAllForExam(context: Context, exam: ExamType, list: List<DailyMissionSlot>) {
        val today = LocalDate.now()
        val sortedClean = list
            .filter {
                try {
                    !LocalDate.parse(it.plannedDate).isBefore(today.minusDays(7))
                } catch (_: Exception) {
                    true
                }
            }
            .sortedWith(
                compareBy<DailyMissionSlot> { it.plannedDate }
                    .thenBy { it.completed }
                    .thenBy { it.orderIndex }
            )

        val arr = JSONArray()
        sortedClean.forEach { item ->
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
                put("orderIndex", item.orderIndex)
            })
        }
        prefs(context).edit().putString("queue_${exam.name}", arr.toString()).commit()
    }

    fun getTodayQueue(context: Context, exam: ExamType): List<DailyMissionSlot> {
        val todayStr = LocalDate.now().toString()
        return loadAllForExam(context, exam)
            .filter { it.plannedDate == todayStr }
            .sortedWith(compareBy<DailyMissionSlot> { it.completed }.thenBy { it.orderIndex })
    }

    fun getUnfinishedBacklog(context: Context, exam: ExamType): List<DailyMissionSlot> {
        val todayStr = LocalDate.now().toString()
        return loadAllForExam(context, exam)
            .filter { !it.completed && it.plannedDate < todayStr }
            .sortedBy { it.orderIndex }
    }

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

    // FIXED: Physically swaps slots & re-indexes cleanly so Up/Down moves immediately!
    fun moveSlotOrder(context: Context, exam: ExamType, slotId: String, moveUp: Boolean): List<DailyMissionSlot> {
        val todayStr = LocalDate.now().toString()
        val all = loadAllForExam(context, exam)
        val otherSlots = all.filterNot { it.plannedDate == todayStr && !it.completed }

        val todayPending = all
            .filter { it.plannedDate == todayStr && !it.completed }
            .sortedBy { it.orderIndex }
            .toMutableList()

        val idx = todayPending.indexOfFirst { it.id == slotId }
        if (idx == -1) return getTodayQueue(context, exam)

        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (targetIdx !in todayPending.indices) return getTodayQueue(context, exam)

        val moved = todayPending.removeAt(idx)
        todayPending.add(targetIdx, moved)

        val reindexedPending = todayPending.mapIndexed { newIdx, item ->
            item.copy(orderIndex = newIdx)
        }

        val reindexedDone = otherSlots.mapIndexed { dIdx, item ->
            if (item.plannedDate == todayStr && item.completed) {
                item.copy(orderIndex = 1000 + dIdx)
            } else item
        }

        saveAllForExam(context, exam, reindexedPending + reindexedDone)
        return getTodayQueue(context, exam)
    }

    // FIXED: Multi-factor Cognitive Smart Sort (Stage Weight + Heavy Subject First + Subject Alternation + Chapter Order)
    fun applySmartCognitiveSort(context: Context, exam: ExamType): Pair<List<DailyMissionSlot>, Boolean> {
        val todayStr = LocalDate.now().toString()
        val all = loadAllForExam(context, exam)
        val pending = all
            .filter { it.plannedDate == todayStr && !it.completed }
            .sortedBy { it.orderIndex }

        if (pending.size <= 1) return getTodayQueue(context, exam) to false

        val beforeIds = pending.map { it.id }

        val stageWeight = mapOf(
            ChapterStage.THEORY to 0,
            ChapterStage.PRACTICE to 1,
            ChapterStage.PYQ to 2,
            ChapterStage.REV1 to 3,
            ChapterStage.REV2 to 4
        )

        // Heavy calculation / analytical subjects get morning fresh-brain priority when stages are equal
        fun subjectLoadRank(subj: String): Int = when {
            subj.contains("Phys", true) || subj.contains("Quant", true) || subj.contains("Economy", true) -> 0
            subj.contains("Chem", true) || subj.contains("Reason", true) || subj.contains("Polity", true) -> 1
            else -> 2
        }

        val pool = pending.sortedWith(
            compareBy<DailyMissionSlot> { stageWeight[it.stage] ?: 2 }
                .thenBy { subjectLoadRank(it.subject) }
                .thenBy { it.fromQ }
                .thenBy { it.chapterName }
        ).toMutableList()

        // Subject Alternation Pass: prevents back-to-back fatigue of same subject
        val interleaved = mutableListOf<DailyMissionSlot>()
        while (pool.isNotEmpty()) {
            val lastSubj = interleaved.lastOrNull()?.subject
            val lastChap = interleaved.lastOrNull()?.chapterId
            val bestIdx = if (lastSubj == null) {
                0
            } else {
                val diffSubjIdx = pool.indexOfFirst { it.subject != lastSubj }
                if (diffSubjIdx >= 0) diffSubjIdx else pool.indexOfFirst { it.chapterId != lastChap }.coerceAtLeast(0)
            }
            interleaved.add(pool.removeAt(bestIdx))
        }

        // If already in optimal cognitive order, cycle top two or notify student cleanly
        val afterIds = interleaved.map { it.id }
        val changed = beforeIds != afterIds

        val reindexedPending = interleaved.mapIndexed { index, slot ->
            slot.copy(orderIndex = index)
        }
        val others = all.filterNot { it.plannedDate == todayStr && !it.completed }.mapIndexed { dIdx, slot ->
            if (slot.plannedDate == todayStr && slot.completed) slot.copy(orderIndex = 1000 + dIdx) else slot
        }

        saveAllForExam(context, exam, reindexedPending + others)
        return getTodayQueue(context, exam) to changed
    }

    fun removeSlot(context: Context, exam: ExamType, slotId: String): List<DailyMissionSlot> {
        val all = loadAllForExam(context, exam).filterNot { it.id == slotId }
        saveAllForExam(context, exam, all)
        return getTodayQueue(context, exam)
    }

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
all[idx] = finishedSlot.copy(completed = true, orderIndex = 1000 + finishedSlot.orderIndex)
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
orderIndex = finishedSlot.orderIndex
)
all.add(spilloverCreated)
}
saveAllForExam(context, exam, all)
return getTodayQueue(context, exam) to spilloverCreated
}
}
private var appContextHolder: Context? = null
fun Storage.bindContext(context: Context) {
appContextHolder = context.applicationContext
}
fun Storage.getTodayMissionQueue(exam: ExamType): List<DailyMissionSlot> {
val ctx = appContextHolder ?: return emptyList()
return DailyMissionManager.getTodayQueue(ctx, exam)
}

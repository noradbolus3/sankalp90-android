package com.sankalp90.app

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate
import java.util.UUID

data class LiveQuestionAttempt(
    val questionNumber: Int,
    val timeTakenSec: Int,
    val targetSec: Int,
    val stars: Int,
    val isDoubt: Boolean,
    val isWrong: Boolean = false
)

object QuestionPacerEngine {

    val isPacerActive = MutableStateFlow(false)
    val bookExerciseName = MutableStateFlow("")
    val startQuestionNo = MutableStateFlow(1)
    val endQuestionNo = MutableStateFlow(45)
    val currentQuestionNo = MutableStateFlow(1)
    val currentQuestionElapsedSec = MutableStateFlow(0)
    val currentQuestionStars = MutableStateFlow(0) // 0 to 5 stars
    val targetSecPerQuestion = MutableStateFlow(60)
    val completedAttempts = MutableStateFlow<List<LiveQuestionAttempt>>(emptyList())

    private var questionStartElapsedMs = 0L
    private var accumulatedBeforePauseMs = 0L
    private var paused = false

    fun startSession(
        sourceEx: String,
        fromQ: Int,
        toQ: Int,
        benchmarkSec: Int
    ) {
        val safeFrom = fromQ.coerceAtLeast(1)
        val safeTo = toQ.coerceAtLeast(safeFrom)
        bookExerciseName.value = sourceEx.ifBlank { "Book Exercise" }
        startQuestionNo.value = safeFrom
        endQuestionNo.value = safeTo
        currentQuestionNo.value = safeFrom
        targetSecPerQuestion.value = benchmarkSec.coerceAtLeast(10)
        currentQuestionStars.value = 0
        currentQuestionElapsedSec.value = 0
        completedAttempts.value = emptyList()

        accumulatedBeforePauseMs = 0L
        questionStartElapsedMs = SystemClock.elapsedRealtime()
        paused = false
        isPacerActive.value = true
    }

    fun stopAndReset() {
        isPacerActive.value = false
        paused = false
        accumulatedBeforePauseMs = 0L
        currentQuestionElapsedSec.value = 0
        currentQuestionStars.value = 0
        completedAttempts.value = emptyList()
    }

    fun onTimerPaused() {
        if (!isPacerActive.value || paused) return
        accumulatedBeforePauseMs += (SystemClock.elapsedRealtime() - questionStartElapsedMs).coerceAtLeast(0L)
        paused = true
    }

    fun onTimerResumed() {
        if (!isPacerActive.value || !paused) return
        questionStartElapsedMs = SystemClock.elapsedRealtime()
        paused = false
    }

    fun onTick() {
        if (!isPacerActive.value || paused) return
        val totalMs = accumulatedBeforePauseMs + (SystemClock.elapsedRealtime() - questionStartElapsedMs)
        currentQuestionElapsedSec.value = (totalMs / 1000L).toInt().coerceAtLeast(0)
    }

    fun setStars(stars: Int) {
        currentQuestionStars.value = if (currentQuestionStars.value == stars) 0 else stars.coerceIn(0, 5)
    }

    fun submitCurrentQuestion(isDoubt: Boolean) {
        if (!isPacerActive.value) return
        onTick()
        val spentSec = currentQuestionElapsedSec.value.coerceAtLeast(1)
        val attempt = LiveQuestionAttempt(
            questionNumber = currentQuestionNo.value,
            timeTakenSec = spentSec,
            targetSec = targetSecPerQuestion.value,
            stars = currentQuestionStars.value,
            isDoubt = isDoubt,
            isWrong = false
        )
        completedAttempts.value = completedAttempts.value + attempt

        // Advance smoothly even beyond endQuestionNo (Bonus flow if 90m still running!)
        currentQuestionNo.value = currentQuestionNo.value + 1
        currentQuestionStars.value = 0
        currentQuestionElapsedSec.value = 0
        accumulatedBeforePauseMs = 0L
        questionStartElapsedMs = SystemClock.elapsedRealtime()
    }

    fun toggleWrongInAnswerKeyCheck(qNo: Int) {
        completedAttempts.value = completedAttempts.value.map { item ->
            if (item.questionNumber == qNo && !item.isDoubt) {
                item.copy(isWrong = !item.isWrong)
            } else {
                item
            }
        }
    }

    data class PacerSummary(
        val totalAttempted: Int,
        val solvedCount: Int,
        val correctCount: Int,
        val wrongCount: Int,
        val doubtCount: Int,
        val starredCount: Int,
        val totalQuestionSec: Long,
        val avgSecPerQ: Int,
        val overTimeCount: Int,
        val vaultItemsToSave: List<BookQuestionVaultItem>
    )

    fun buildSummary(
        examName: String,
        subject: String,
        chapterId: String,
        chapterName: String
    ): PacerSummary {
        val list = completedAttempts.value
        val today = LocalDate.now().toString()
        val solved = list.filter { !it.isDoubt }
        val wrong = solved.count { it.isWrong }
        val correct = (solved.size - wrong).coerceAtLeast(0)
        val doubts = list.count { it.isDoubt }
        val starred = list.count { it.stars > 0 }
        val totalSec = list.sumOf { it.timeTakenSec.toLong() }
        val avgSec = if (list.isNotEmpty()) (totalSec / list.size).toInt() else 0
        val overBenchmark = list.count { it.timeTakenSec > it.targetSec }

        // Save any question that is Starred (1-5★), Doubt, Wrong, or took >1.8x target time!
        val vaultList = list
            .filter { it.stars > 0 || it.isDoubt || it.isWrong || it.timeTakenSec > (it.targetSec * 18) / 10 }
            .map { att ->
                BookQuestionVaultItem(
                    id = UUID.randomUUID().toString(),
                    examName = examName,
                    subject = subject,
                    chapterId = chapterId,
                    chapterName = chapterName,
                    sourceBookEx = bookExerciseName.value,
                    questionNumber = att.questionNumber,
                    timeTakenSec = att.timeTakenSec,
                    targetSec = att.targetSec,
                    stars = att.stars,
                    isDoubt = att.isDoubt,
                    isWrong = att.isWrong,
                    resolved = false,
                    date = today
                )
            }

        return PacerSummary(
            totalAttempted = list.size,
            solvedCount = solved.size,
            correctCount = correct,
            wrongCount = wrong,
            doubtCount = doubts,
            starredCount = starred,
            totalQuestionSec = totalSec,
            avgSecPerQ = avgSec,
            overTimeCount = overBenchmark,
            vaultItemsToSave = vaultList
        )
    }
}

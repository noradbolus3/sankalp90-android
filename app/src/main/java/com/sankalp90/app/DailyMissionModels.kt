package com.sankalp90.app

data class DailyMissionSlot(
    val id: String,
    val plannedDate: String, // YYYY-MM-DD (Real 12:00 AM Calendar Date)
    val examName: String,
    val subject: String,
    val chapterId: String,
    val chapterName: String,
    val stage: ChapterStage,
    val bookEx: String = "Exercise 1",
    val fromQ: Int = 1,
    val toQ: Int = 45,
    val completed: Boolean = false,
    val orderIndex: Int = 0
) {
    val cleanChapterTitle: String
        get() = chapterName.replace(Regex("^\\d+\\.\\s*"), "")

    val displaySummary: String
        get() = if (stage.isQuestionMode) {
            "${stage.shortLabel} • $bookEx (Q.$fromQ–$toQ)"
        } else {
            stage.fullLabel
        }
}

fun ExamType.answerSheetTerm(): String = when (this) {
    ExamType.NEET_UG, ExamType.UPSC, ExamType.TGT -> "OMR sheet"
    ExamType.SSC_CGL, ExamType.BANKING, ExamType.NET_JRF -> "CBT screen"
}

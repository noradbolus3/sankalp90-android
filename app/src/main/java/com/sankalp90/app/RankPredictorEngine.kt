package com.sankalp90.app

import kotlin.math.roundToInt

data class RankPredictionSnapshot(
    val readinessScore: Int,
    val dailyStandingScore: Int,
    val weeklyStandingScore: Int,
    val monthlyStandingScore: Int,
    val dailyRankDeltaText: String,
    val projectedAirBand: String,
    val projectedCollegeOrPost: String,
    val currentStandingPosition: String,
    val syllabusCompletionEta: String,
    val requiredDailySlots: String,
    val unfilteredCoachDiagnosis: String,
    val todayActionMission: String
)

object RankPredictorEngine {

    fun evaluate(
        exam: ExamType,
        daysRemaining: Long,
        chapters: List<ChapterProgress>,
        todaySlots: Int,
        last7DaysSlots: Int,
        last30DaysSlots: Int,
        recentAudits: List<SessionAuditReport>
    ): RankPredictionSnapshot {
        val totalChapters = chapters.size.coerceAtLeast(1)
        val totalStages = totalChapters * 5

        val theoryCount = chapters.count { it.theoryDone }
        val practiceCount = chapters.count { it.practiceDone || it.pyqDone }
        val revCount = chapters.count { it.rev1Done } + chapters.count { it.rev2Done }
        val completedStages = chapters.sumOf { it.completedStagesCount }

        val syllabusRatio = completedStages.toDouble() / totalStages.toDouble()
        val practiceToTheoryRatio = if (theoryCount > 0) {
            (practiceCount.toDouble() / theoryCount.toDouble()).coerceAtMost(1.0)
        } else 0.0

        val avgPurity = if (recentAudits.isNotEmpty()) {
            recentAudits.take(10).map { it.seriousnessScore }.average()
        } else 78.0

        val totalQ = chapters.sumOf { it.questionsSolved }
        val totalCorrect = chapters.sumOf { it.questionsCorrect }
        val overallAcc = if (totalQ >= 20) (totalCorrect * 100.0 / totalQ) else 74.0

        val targetSec = exam.defaultBenchmarkSec.toDouble()
        val avgQSec = if (totalQ >= 20) {
            chapters.sumOf { it.totalQuestionSec }.toDouble() / totalQ.toDouble()
        } else targetSec * 1.12
        val speedFactor = (targetSec / avgQSec.coerceAtLeast(15.0)).coerceIn(0.45, 1.15)

        // 1. DAILY SCORE
        val todayAudits = recentAudits.take(todaySlots.coerceAtLeast(1))
        val todayPurity = if (todayAudits.isNotEmpty() && todaySlots > 0) {
            todayAudits.map { it.seriousnessScore }.average()
        } else 50.0
        val dailyVolumePts = ((todaySlots.coerceAtMost(7) / 6.0) * 620.0).coerceAtMost(650.0)
        val dailyPurityPts = (todayPurity / 100.0) * 350.0
        val dailyScore = if (todaySlots == 0) 120 else (dailyVolumePts + dailyPurityPts).roundToInt().coerceIn(120, 995)

        // 2. WEEKLY SCORE (Active-Day Smart Scaling so Day-1 users aren't punished by ÷7!)
        val activeDaysInWeek = recentAudits.map { it.date }.distinct().size.coerceIn(1, 7)
        val effectiveWeeklyAvg = if (activeDaysInWeek < 3) {
            (last7DaysSlots.toDouble() / activeDaysInWeek.toDouble()).coerceAtMost(6.0)
        } else {
            last7DaysSlots.toDouble() / 7.0
        }
        val weeklyConsistencyPts = ((effectiveWeeklyAvg / 5.0) * 600.0).coerceAtMost(620.0)
        val weeklyQualityPts = ((avgPurity / 100.0) * 200.0) + ((overallAcc / 100.0) * 180.0 * speedFactor).coerceAtMost(180.0)
        val weeklyScore = if (last7DaysSlots == 0) 140 else (weeklyConsistencyPts + weeklyQualityPts).roundToInt().coerceIn(160, 995)

        // 3. MONTHLY & OVERALL SELECTION SCORE
        val syllabusPts = syllabusRatio * 360.0
        val monthVolumePts = ((effectiveWeeklyAvg * 30.0 / 135.0) * 260.0).coerceAtMost(270.0)
        val purityPts = (avgPurity / 100.0) * 170.0
        val examSkillPts = ((overallAcc / 100.0) * 200.0 * speedFactor).coerceAtMost(200.0)

        var composite = (syllabusPts + monthVolumePts + purityPts + examSkillPts).roundToInt()

        val remainingStages = (totalStages - completedStages).coerceAtLeast(0)
        val slotsNeededToFinish = (remainingStages * 1.05).roundToInt()
        val safeDays = daysRemaining.coerceAtLeast(1L)
        val reqSlotsPerDay = slotsNeededToFinish.toDouble() / safeDays.toDouble()

        if (reqSlotsPerDay > 7.5 && syllabusRatio < 0.75) {
            composite -= 80
        } else if (reqSlotsPerDay <= 3.5 && syllabusRatio >= 0.50) {
            composite += 45
        }

        if (totalQ < 50 && theoryCount > 4) {
            composite = composite.coerceAtMost(610)
        }

        val finalScore = composite.coerceIn(180, 992)

        // Smart Day-1/Day-2 Calibration: Never show fake "~826 days late" when user just started!
        val etaString = when {
            remainingStages == 0 -> "100% Syllabus & 2x Revisions Locked!"
            last7DaysSlots == 0 -> "Complete your first 90m slot today to calibrate live ETA"
            activeDaysInWeek < 3 && last7DaysSlots < 6 -> {
                val targetCode = if (reqSlotsPerDay <= 3.5) "903 (4.5h/day)" else "905 (7.5h/day)"
                "Calibrating Pace (Day $activeDaysInWeek) • Hit $targetCode to finish comfortably in ${safeDays}d"
            }
            else -> {
                val estDays = (slotsNeededToFinish / effectiveWeeklyAvg.coerceAtLeast(1.0)).roundToInt()
                if (estDays <= safeDays) {
                    "On Track • Finishes in ~$estDays days (${safeDays - estDays}d buffer before exam)"
                } else {
                    "Pace Alert • Current velocity takes ~$estDays days (+${estDays - safeDays}d over target)"
                }
            }
        }

        val reqOddCode = when {
            reqSlotsPerDay <= 1.8 -> "901–903 (3.0h–4.5h/day)"
            reqSlotsPerDay <= 3.6 -> "903 (4.5h/day Pure Focus)"
            reqSlotsPerDay <= 5.6 -> "905 (7.5h/day Pure Focus)"
            reqSlotsPerDay <= 7.5 -> "907 (10.5h/day High-Intensity)"
            else -> "909 Peak Mode (Prioritize High-Weightage PYQs First)"
        }

        val deltaText = when {
            todaySlots >= 5 && todayPurity >= 85 -> "▲ +4,800 Projected Ranks Today"
            todaySlots >= 3 -> "▲ +1,950 Projected Ranks Today"
            todaySlots in 1..2 -> "▲ +520 Ranks Today (Push for 903!)"
            else -> "► 0 Slots Today — Start 901 to climb!"
        }

        val (airBand, collegeOrPost, positionTag) = mapExamOutcome(exam, finalScore)

        // Professional Coach Insight (Zero "UNFILTERED" or "Fake" insults!)
        val diagnosis = when {
            theoryCount in 1..3 && totalQ == 0 ->
                "Great start on Theory! Pair your completed chapter with 1 timed Practice or PYQ slot next—active solving locks concepts 3x deeper."
            totalQ < 40 && theoryCount > 3 ->
                "Theory-Heavy Alert: $theoryCount chapters read, but only $totalQ timed questions solved. Switch next 2 slots to PYQs to unlock higher AIR tiers."
            avgPurity < 70 && recentAudits.size >= 2 ->
                "Focus Split Detected: Average session purity is ${avgPurity.roundToInt()}%. Reducing mid-slot pauses will sharpen your 3-hour exam stamina."
            avgQSec > targetSec * 1.25 && totalQ >= 20 ->
                "Speed Bottleneck: Averaging ${avgQSec.roundToInt()}s/Q vs ${targetSec.roundToInt()}s exam benchmark. Use the Live Book Pacer to trim 10s per question."
            practiceToTheoryRatio < 0.5 && theoryCount >= 4 ->
                "Stage Gap: $theoryCount Theory chapters done, only $practiceCount practiced. Clear pending PYQ stages before adding new chapters."
            revCount < theoryCount / 2 && theoryCount >= 4 ->
                "Retention Guard: Schedule Rev-1 & 4★–5★ Vault revision slots so early chapters stay razor-sharp."
            else ->
                "Balanced Trajectory: Solid mix of Theory, timed MCQs, and ${avgPurity.roundToInt()}% session purity. Keep stacking Odd-90 milestones!"
        }

        val nextSlotTarget = if (todaySlots < 5) {
            val nextOdd = listOf(1, 3, 5, 7, 9).first { it > todaySlots }
            "Complete ${nextOdd - todaySlots} more clean 90m slot(s) today to unlock Milestone 90$nextOdd."
        } else {
            "Review your 4★–5★ & Doubt Vault questions for 20 mins tonight to seal today's gains."
        }

        return RankPredictionSnapshot(
            readinessScore = finalScore,
            dailyStandingScore = dailyScore,
            weeklyStandingScore = weeklyScore,
            monthlyStandingScore = finalScore,
            dailyRankDeltaText = deltaText,
            projectedAirBand = airBand,
            projectedCollegeOrPost = collegeOrPost,
            currentStandingPosition = positionTag,
            syllabusCompletionEta = etaString,
            requiredDailySlots = reqOddCode,
            unfilteredCoachDiagnosis = diagnosis,
            todayActionMission = nextSlotTarget
        )
    }

    private fun mapExamOutcome(exam: ExamType, score: Int): Triple<String, String, String> {
        return when (exam) {
            ExamType.NEET_UG -> when {
                score >= 890 -> Triple("AIR 1 – 750", "AIIMS New Delhi / MAMC / VMMC / JIPMER", "Top 0.05% Central AIIMS Zone")
                score >= 780 -> Triple("AIR 750 – 6,500", "Top State GMC (KGMU Lucknow / IMS-BHU / Seth GS)", "Safe Govt MBBS Seat Zone")
                score >= 640 -> Triple("AIR 6,500 – 23,500", "State Autonomous Govt Medical College (GMC)", "Govt MBBS Contender Zone")
                score >= 470 -> Triple("AIR 24,000 – 95,000", "Govt BDS / BAMS / Semi-Govt Medical Track", "Building Toward GMC Cutoff")
                else -> Triple("Foundation Phase", "Build Daily 903–905 Consistency to Enter GMC Race", "Early Preparation Stage")
            }

            ExamType.SSC_CGL -> when {
                score >= 880 -> Triple("AIR 1 – 250", "ASO in MEA / CSS (4600 GP Delhi)", "Dream Ministry Merit Zone")
                score >= 760 -> Triple("AIR 250 – 2,800", "3-Star Income Tax / GST Inspector", "4600 GP Inspector Zone")
score >= 620 -> Triple("AIR 2,800 – 8,500", "CAG Auditor / Divisional Accountant", "2800–4200 GP Safe Post Zone")
score >= 460 -> Triple("AIR 8,500 – 22,000", "Tax Assistant (CBDT / CBIC) Track", "Tier-1 Clear / Tier-2 Building")
else -> Triple("Foundation Phase", "Build Quant & PYQ Speed for Tier-2 Merit", "Early Preparation Stage")
}
ExamType.UPSC -> when {
score >= 890 -> Triple("AIR 1 – 90", "IAS Proper (LBSNAA Top Cadre)", "Top 100 Final List Trajectory")
score >= 770 -> Triple("AIR 91 – 480", "IPS / IFS / IRS (Group-A Services)", "All-India Services Zone")
score >= 630 -> Triple("AIR 481 – 950", "Central Group-A Services • Interview Zone", "Mains & Interview Contender")
score >= 470 -> Triple("Prelims Contender", "Strengthen GS + CSAT PYQ Accuracy", "Building Prelims Buffer")
else -> Triple("Foundation Phase", "Stack Daily 905 GS + Revision Blocks", "Early Preparation Stage")
}
ExamType.BANKING -> when {
score >= 860 -> Triple("Top 150 Merit", "RBI Grade-B Officer / SBI PO Top Batch", "Elite Central/PSU Officer Zone")
score >= 730 -> Triple("Top 1,500 Merit", "SBI PO / IBPS PO Confirmed Cabin", "Probationary Officer Zone")
score >= 590 -> Triple("Clerk / PO Mains", "SBI JA Confirmed • PO Mains Contender", "Speed Good, Push Mains DI")
else -> Triple("Foundation Phase", "Train 36s/Q Puzzle & DI Speed Daily", "Early Preparation Stage")
}
ExamType.TGT -> when {
score >= 840 -> Triple("State Top 100", "Home-District Govt High School Selection", "Top Merit Zone")
score >= 680 -> Triple("Safe Merit List", "Govt TGT Confirmed Posting", "Selection Zone")
score >= 500 -> Triple("Cutoff Contender", "Close to Final Merit — Push Subject PYQs", "Borderline Contender")
else -> Triple("Foundation Phase", "Complete NCERT Core + Pedagogy Blocks", "Early Preparation Stage")
}
ExamType.NET_JRF -> when {
score >= 850 -> Triple("99.7+ Percentile", "JRF Fellowship Stipend + Asst. Professor", "Confirmed JRF Zone")
score >= 700 -> Triple("98.5+ Percentile", "UGC NET Assistant Professor Qualified", "NET Safe • Close to JRF")
score >= 520 -> Triple("93–97 Percentile", "PhD Entrance Eligible • Push Paper-1 DI", "Building Toward NET Cutoff")
else -> Triple("Foundation Phase", "Cover Unit-Wise Paper-1 & Domain PYQs", "Early Preparation Stage")
}
}
}
}

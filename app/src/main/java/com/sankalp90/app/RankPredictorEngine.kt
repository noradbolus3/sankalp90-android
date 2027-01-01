package com.sankalp90.app

import kotlin.math.roundToInt

data class RankPredictionSnapshot(
    val readinessScore: Int,            // 0 to 1000
    val dailyStandingScore: Int,        // Today's execution rating (0 to 1000)
    val weeklyStandingScore: Int,       // Last 7 days trajectory
    val monthlyStandingScore: Int,      // Last 30 days + syllabus mastery trajectory
    val dailyRankDeltaText: String,     // e.g., "▲ +3,400 Ranks Today"
    val projectedAirBand: String,       // e.g., "AIR 1,200 – 4,500"
    val projectedCollegeOrPost: String, // e.g., "Top State Govt Medical College (KGMU / IMS-BHU)"
    val currentStandingPosition: String,// Honest current standing tier
    val syllabusCompletionEta: String,  // Will syllabus finish before exam?
    val requiredDailySlots: String,     // Exact slots/day needed for Govt Seat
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

        // Focus Purity Average from Audits
        val avgPurity = if (recentAudits.isNotEmpty()) {
            recentAudits.take(10).map { it.seriousnessScore }.average()
        } else 75.0

        // Question Speed & Accuracy Factor
        val totalQ = chapters.sumOf { it.questionsSolved }
        val totalCorrect = chapters.sumOf { it.questionsCorrect }
        val overallAcc = if (totalQ >= 20) (totalCorrect * 100.0 / totalQ) else 72.0

        val targetSec = exam.defaultBenchmarkSec.toDouble()
        val avgQSec = if (totalQ >= 20) {
            chapters.sumOf { it.totalQuestionSec }.toDouble() / totalQ.toDouble()
        } else targetSec * 1.15
        val speedFactor = (targetSec / avgQSec.coerceAtLeast(15.0)).coerceIn(0.45, 1.15)

        // 1. DAILY SCORE (0 - 1000): Driven by today's slots, today's focus purity & practice
        val todayAudits = recentAudits.take(todaySlots.coerceAtLeast(1))
        val todayPurity = if (todayAudits.isNotEmpty() && todaySlots > 0) {
            todayAudits.map { it.seriousnessScore }.average()
        } else 50.0
        val dailyVolumePts = ((todaySlots.coerceAtMost(7) / 6.0) * 620.0).coerceAtMost(650.0)
        val dailyPurityPts = (todayPurity / 100.0) * 350.0
        val dailyScore = if (todaySlots == 0) 120 else (dailyVolumePts + dailyPurityPts).roundToInt().coerceIn(120, 995)

        // 2. WEEKLY SCORE (0 - 1000): 7-day consistency (Target ~35 slots/week = 905 daily)
        val weeklyConsistencyPts = ((last7DaysSlots / 35.0) * 600.0).coerceAtMost(620.0)
        val weeklyQualityPts = ((avgPurity / 100.0) * 200.0) + ((overallAcc / 100.0) * 180.0 * speedFactor).coerceAtMost(180.0)
        val weeklyScore = (weeklyConsistencyPts + weeklyQualityPts).roundToInt().coerceIn(140, 995)

        // 3. MONTHLY & OVERALL READINESS SCORE (0 - 1000)
        // Honest Anti-Delusion Cap: Without question practice/PYQs, score cannot cross 610!
        val syllabusPts = syllabusRatio * 360.0
        val monthVolumePts = ((last30DaysSlots / 135.0) * 260.0).coerceAtMost(270.0)
        val purityPts = (avgPurity / 100.0) * 170.0
        val examSkillPts = ((overallAcc / 100.0) * 200.0 * speedFactor).coerceAtMost(200.0)

        var composite = (syllabusPts + monthVolumePts + purityPts + examSkillPts).roundToInt()

        // Velocity vs Days Remaining Penalty/Bonus
        val remainingStages = (totalStages - completedStages).coerceAtLeast(0)
        // Rough estimate: 1.2 slots per stage needed
        val slotsNeededToFinish = (remainingStages * 1.1).roundToInt()
        val safeDays = daysRemaining.coerceAtLeast(1L)
        val reqSlotsPerDay = (slotsNeededToFinish.toDouble() / safeDays.toDouble())

        if (reqSlotsPerDay > 7.5 && syllabusRatio < 0.75) {
            composite -= 95 // Severe time-deficit penalty
        } else if (reqSlotsPerDay <= 3.5 && syllabusRatio >= 0.50) {
            composite += 45 // Ahead of schedule bonus
        }

        if (totalQ < 50 && theoryCount > 3) {
            composite = composite.coerceAtMost(590) // Cap: Theory without Question Practice!
        }

        val finalScore = composite.coerceIn(150, 992)

        val etaString = when {
            remainingStages == 0 -> "100% Syllabus & 2x Revisions Completed!"
            last7DaysSlots == 0 -> "Stalled! Complete slots this week to calculate ETA"
            else -> {
                val avgDailySlots = (last7DaysSlots / 7.0).coerceAtLeast(0.5)
                val estDays = (slotsNeededToFinish / avgDailySlots).roundToInt()
                if (estDays <= safeDays) {
                    "On Track: Finishes in ~$estDays days (${safeDays - estDays}d buffer before exam)"
                } else {
                    "DEFICIT ALERT: Needs ~$estDays days at current speed (${estDays - safeDays}d late!)"
                }
            }
        }

        val reqOddCode = when {
            reqSlotsPerDay <= 1.5 -> "901–903 (3.0h–4.5h/day)"
            reqSlotsPerDay <= 3.5 -> "903 (4.5h/day Pure Focus)"
            reqSlotsPerDay <= 5.5 -> "905 (7.5h/day Pure Focus)"
            reqSlotsPerDay <= 7.5 -> "907 (10.5h/day Topper Grind)"
            else -> "909 Beast Mode (13.5h/day + Smart High-Weightage Chapters)"
        }

        val deltaText = when {
            todaySlots >= 5 && todayPurity >= 85 -> "▲ Surge: +4,800 Projected Ranks Today"
            todaySlots >= 3 -> "▲ Climbing: +1,950 Projected Ranks Today"
            todaySlots in 1..2 -> "► Holding Ground: +450 Ranks (Push for 903!)"
            else -> "▼ Slipping: -1,600 Ranks (0 Slots Today — Rivals are studying!)"
        }

        val (airBand, collegeOrPost, positionTag) = mapExamOutcome(exam, finalScore)

        val diagnosis = when {
            totalQ < 40 ->
                "UNFILTERED TRUTH: You have logged only $totalQ practice questions. Selections happen through timed MCQs/PYQs, not passive reading."
            avgPurity < 72 ->
                "FOCUS LEAKAGE: Your Seriousness Score is ${avgPurity.roundToInt()}%. Frequent pauses & phone checks are destroying exam-hall stamina."
            avgQSec > targetSec * 1.25 ->
                "SPEED BOTTLENECK: Taking ${avgQSec.roundToInt()}s/Q vs ${targetSec.roundToInt()}s benchmark. Paper will remain unfinished without timed Q-Practice."
            practiceToTheoryRatio < 0.5 ->
                "IMBALANCE: $theoryCount chapters theory done, but only $practiceCount practiced. Lock PYQ slots immediately."
            revCount < theoryCount / 2 ->
                "FORGETTING CURVE RISK: Revision lags behind Theory. Schedule Rev-1 & Star/Doubt Vault slots."
            else ->
                "STRONG TRAJECTORY: Balanced Theory, PYQ speed (${avgQSec.roundToInt()}s/Q), and ${avgPurity.roundToInt()}% focus purity. Stay ruthless!"
        }

        val nextSlotTarget = if (todaySlots < 5) {
            val nextOdd = listOf(1, 3, 5, 7, 9).first { it > todaySlots }
            "Complete ${nextOdd - todaySlots} more zero-pause 90m PYQ slot(s) today to unlock Milestone 90$nextOdd."
        } else {
            "Review your 4★–5★ & Doubt Vault questions for 30 mins before sleep to cement today's gains."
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
                score >= 890 -> Triple("AIR 1 – 750", "AIIMS New Delhi / MAMC / VMMC / JIPMER", "Top 0.05% Elite Medical Zone")
                score >= 780 -> Triple("AIR 750 – 6,500", "Top State GMC (KGMU Lucknow / IMS-BHU / Grant / SMS)", "Safe Govt MBBS Seat Zone")
                score >= 640 -> Triple("AIR 6,500 – 23,500", "State Peripheral / Autonomous Govt Medical College (GMC)", "Borderline Govt MBBS Cutoff")
                score >= 470 -> Triple("AIR 24,000 – 95,000", "Govt BDS / BAMS / Semi-Govt MBBS (Misses General GMC)", "Below GMC Cutoff — Needs Push")
                else -> Triple("AIR > 1,25,000", "High Drop Risk • Out of Govt Seat Race at Current Pace", "Danger Zone — Immediate Reset Needed")
            }

            ExamType.SSC_CGL -> when {
                score >= 880 -> Triple("AIR 1 – 250", "ASO in MEA (Foreign Posting) / CSS Delhi", "Top 4600-GP Dream Post Zone")
                score >= 760 -> Triple("AIR 250 – 2,800", "3-Star Income Tax Inspector / GST & Preventive Officer", "4600-GP Inspector Selection Zone")
score >= 620 -> Triple("AIR 2,800 – 8,500", "CAG Auditor / Divisional Accountant / Postal Inspector", "2800/4200-GP Safe Govt Post")
score >= 460 -> Triple("AIR 8,500 – 22,000", "Tax Assistant (CBIC/CBDT) — Tier-2 Borderline", "Prelims Clear, Merit Borderline")
else -> Triple("Unranked (> 35,000)", "Missing Tier-1 / Tier-2 Final Merit Cutoff", "Danger Zone — Boost Quant/PYQ Speed")
}
ExamType.UPSC -> when {
score >= 890 -> Triple("AIR 1 – 90", "IAS Proper (LBSNAA Top Cadre Choice)", "Top 100 Final List Trajectory")
score >= 770 -> Triple("AIR 91 – 480", "IPS / IFS / IRS (Group-A All India Services)", "Confirmed Final PDF Zone")
score >= 630 -> Triple("AIR 481 – 950", "Central Group-A/B Services • Dholpur Interview Zone", "Mains Clear / Interview Contender")
score >= 470 -> Triple("Prelims Borderline", "Stuck at Prelims / Mains GS Cutoff", "High Prelims Elimination Risk")
else -> Triple("Below Prelims Cutoff", "Current Pace Insufficient for UPSC GS + CSAT", "Foundation Deficit — Needs 905+ Daily")
}
ExamType.BANKING -> when {
score >= 860 -> Triple("Top 150 Merit", "RBI Grade-B Officer / SBI PO Top Batch", "Elite Central/PSU Officer Zone")
score >= 730 -> Triple("Top 1,500 Merit", "SBI PO / IBPS PO Confirmed Allotment", "Probationary Officer Cabin Locked")
score >= 590 -> Triple("Clerk / PO Waitlist", "SBI JA / IBPS Clerk Confirmed • PO Mains Border", "Prelims Safe, Mains DI Needs Work")
else -> Triple("Below Speed Cutoff", "Failing Sectional / Overall Prelims Speed Cutoff", "Puzzle & DI Speed Deficit")
}
ExamType.TGT -> when {
score >= 840 -> Triple("State Top 100 Merit", "Home-District Govt High School Allotment", "Confirmed Master Ji Selection")
score >= 680 -> Triple("Safe Selection List", "Govt TGT Teacher Confirmed Posting", "In Final Merit Zone")
score >= 500 -> Triple("Waiting List Border", "1–4 Marks Short of Final TGT Merit", "Needs NCERT + PYQ Revision")
else -> Triple("Out of Merit", "Below Selection Cutoff at Current Velocity", "Increase Daily Core Subject Slots")
}
ExamType.NET_JRF -> when {
score >= 850 -> Triple("99.7+ Percentile", "JRF Fellowship (~₹37k–₹42k/mo Stipend + Asst. Prof.)", "Confirmed JRF Award Letter Zone")
score >= 700 -> Triple("98.5+ Percentile", "UGC NET Assistant Professor Qualified (JRF Border)", "NET Safe • Push Paper-1 for JRF")
score >= 520 -> Triple("92–97 Percentile", "PhD Admission Eligible Only • Missing NET/JRF", "Borderline — Fix Paper-1 DI/Research")
else -> Triple("< 90 Percentile", "Below Qualifying Cutoff", "Needs Structured Unit-Wise PYQs")
}
}
}
}

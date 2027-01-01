package com.sankalp90.app

import androidx.compose.ui.graphics.Color

object ProTheme {
    val BgCanvas = Color(0xFF0A0C10)
    val CardSurface = Color(0xFF131720)
    val CardElevated = Color(0xFF1B212E)
    val SubtleBorder = Color(0xFF262F40)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
    val SuccessGreen = Color(0xFF10B981)
    val WarningAmber = Color(0xFFF59E0B)
    val DangerRed = Color(0xFFEF4444)
}

enum class AppLanguage(val label: String) {
    ENGLISH("English"),
    HINGLISH("Hinglish"),
    HINDI("हिंदी")
}

// 5-Stage Chapter Mastery & Slot Mode Selection
enum class ChapterStage(val index: Int, val shortLabel: String, val fullLabel: String, val isQuestionMode: Boolean) {
    THEORY(0, "Theory", "1. Theory / Lecture", false),
    PRACTICE(1, "Practice", "2. Book Q-Practice", true),
    PYQ(2, "PYQs", "3. Official PYQs", true),
    REV1(3, "Rev 1", "4. First Revision", false),
    REV2(4, "Rev 2", "5. Final Rapid Rev", false)
}

// Individual Chapter with Exact Stage-Wise Slots, Pure Study Sec & Real Wall-Clock Sec
data class ChapterProgress(
    val id: String,
    val subject: String,
    val chapter: String,
    val theoryDone: Boolean = false,
    val practiceDone: Boolean = false,
    val pyqDone: Boolean = false,
    val rev1Done: Boolean = false,
    val rev2Done: Boolean = false,
    val stageSlots: List<Int> = listOf(0, 0, 0, 0, 0),
    val stageWallSec: List<Long> = listOf(0L, 0L, 0L, 0L, 0L),
    val questionsSolved: Int = 0,
    val questionsCorrect: Int = 0,
    val totalQuestionSec: Long = 0L
) {
    val completedStagesCount: Int
        get() = listOf(theoryDone, practiceDone, pyqDone, rev1Done, rev2Done).count { it }

    val masteryPercent: Int
        get() = completedStagesCount * 20

    val isFullyMastered: Boolean
        get() = completedStagesCount == 5

    val totalSlots: Int
        get() = stageSlots.sum()

    val totalWallHours: Double
        get() = stageWallSec.sum() / 3600.0

    val avgSecPerQuestion: Int
        get() = if (questionsSolved > 0) (totalQuestionSec / questionsSolved).toInt() else 0

    val accuracyPercent: Int
        get() = if (questionsSolved > 0) ((questionsCorrect * 100) / questionsSolved) else 0
}

// Saved Starred (1-5★) or Doubt Question from Physical Book
data class BookQuestionVaultItem(
    val id: String,
    val examName: String,
    val subject: String,
    val chapterId: String,
    val chapterName: String,
    val sourceBookEx: String,
    val questionNumber: Int,
    val timeTakenSec: Int,
    val targetSec: Int,
    val stars: Int,         // 0 to 5
    val isDoubt: Boolean,
    val isWrong: Boolean = false,
    val resolved: Boolean = false,
    val date: String
)

// Timestamped Interruption Event (Pause or App Switch)
data class FocusInterruptionEvent(
    val type: String,       // "PAUSE" or "APP_SWITCH"
    val startClock: String, // e.g., "07:24:12 PM"
    val endClock: String,   // e.g., "07:31:02 PM"
    val durationSec: Long,
    val detail: String      // e.g., "Instagram (3m 10s)" or "Manual Pause"
)

// Post-Slot Unfiltered X-Ray Audit Report
data class SessionAuditReport(
    val id: String,
    val date: String,
    val slotNumber: Int,
    val subject: String,
    val chapterName: String,
    val stageLabel: String,
    val startWallClock: String,
    val endWallClock: String,
    val pureStudySec: Long,
    val totalElapsedWallSec: Long,
    val pauseCount: Int,
    val totalPauseSec: Long,
    val focusLostCount: Int,
    val otherAppSec: Long,
    val topDistractingApps: String,
    val seriousnessScore: Int,
    val seriousnessVerdict: String,
    val questionsAttempted: Int,
    val questionsCorrect: Int,
    val avgQuestionSec: Int,
    val starredCount: Int,
    val doubtCount: Int,
    val recallNote: String,
    val events: List<FocusInterruptionEvent>
)

enum class ExamType(
    val title: String,
    val badgeTag: String,
    val accentColor: Color,
    val benchmarkSecBySubject: Map<String, Int>,
    val defaultBenchmarkSec: Int,
    val milestones: Map<Int, Pair<String, String>>,
    val chaptersBySubject: Map<String, List<String>>
) {
    NEET_UG(
        title = "NEET UG",
        badgeTag = "180 Q / 180 Min • NTA Medical Track",
        accentColor = Color(0xFF10B981),
        benchmarkSecBySubject = mapOf("Biology" to 38, "Chemistry" to 55, "Physics" to 85),
        defaultBenchmarkSec = 60,
        milestones = mapOf(
            1 to ("901 • NCERT Ignition" to "1.5h • Line-by-Line Clarity"),
            3 to ("903 • Biology 360 Flow" to "4.5h • Diagram & Fact Command"),
            5 to ("905 • Physics Numerical Pro" to "7.5h • Speed & Accuracy"),
            7 to ("907 • Stethoscope Earned" to "10.5h • Govt Medical Seat Zone"),
            9 to ("909 • AIIMS Delhi Apron" to "13.5h • Top 100 AIR Peak")
        ),
        chaptersBySubject = mapOf(
            "Biology" to listOf(
                "1. The Living World", "2. Biological Classification", "3. Plant Kingdom", "4. Animal Kingdom",
                "5. Morphology of Flowering Plants", "6. Anatomy of Flowering Plants", "7. Structural Organisation in Animals",
                "8. Cell: The Unit of Life", "9. Biomolecules", "10. Cell Cycle and Cell Division",
                "11. Photosynthesis in Higher Plants", "12. Respiration in Plants", "13. Plant Growth and Development",
                "14. Breathing and Exchange of Gases", "15. Body Fluids and Circulation", "16. Excretory Products & Elimination",
                "17. Locomotion and Movement", "18. Neural Control and Coordination", "19. Chemical Coordination & Integration",
                "20. Sexual Reproduction in Flowering Plants", "21. Human Reproduction", "22. Reproductive Health",
                "23. Principles of Inheritance & Variation", "24. Molecular Basis of Inheritance", "25. Evolution",
                "26. Human Health and Disease", "27. Microbes in Human Welfare", "28. Biotechnology: Principles & Processes",
                "29. Biotechnology and its Applications", "30. Organisms and Populations", "31. Ecosystem",
                "32. Biodiversity and Conservation"
            ),
            "Physics" to listOf(
                "1. Units, Measurements & Errors", "2. Kinematics (1D & 2D)", "3. Laws of Motion & Friction",
                "4. Work, Energy and Power", "5. Rotational Motion & COM", "6. Gravitation",
                "7. Properties of Solids & Fluids", "8. Thermal Properties & Thermodynamics", "9. Kinetic Theory of Gases",
                "10. Oscillations (SHM)", "11. Waves", "12. Electrostatics & Field",
                "13. Potential and Capacitance", "14. Current Electricity", "15. Moving Charges and Magnetism",
                "16. Magnetism and Matter", "17. EMI & Alternating Current", "18. Electromagnetic Waves",
                "19. Ray Optics & Instruments", "20. Wave Optics", "21. Dual Nature of Radiation & Matter",
                "22. Atoms and Nuclei", "23. Semiconductor Electronics"
            ),
            "Chemistry" to listOf(
                "1. Mole Concept & Stoichiometry", "2. Structure of Atom", "3. Periodicity of Elements",
                "4. Chemical Bonding & Molecular Structure", "5. Chemical Thermodynamics", "6. Chemical & Ionic Equilibrium",
                "7. Redox Reactions", "8. Liquid Solutions", "9. Electrochemistry", "10. Chemical Kinetics",
                "11. p-Block Elements (NTA)", "12. d- and f-Block Elements", "13. Coordination Compounds",
                "14. General Organic Chemistry (GOC)", "15. Hydrocarbons", "16. Haloalkanes and Haloarenes",
                "17. Alcohols, Phenols and Ethers", "18. Aldehydes, Ketones & Carboxylic Acids",
                "19. Amines & Diazonium Salts", "20. Biomolecules & Practical Chemistry"
            )
        )
    ),

    SSC_CGL(
        title = "SSC CGL",
        badgeTag = "100 Q / 60 Min • 3-Star Inspector Track",
        accentColor = Color(0xFF38BDF8),
        benchmarkSecBySubject = mapOf("Quant" to 52, "Reasoning" to 38, "English" to 20, "General Awareness" to 15),
        defaultBenchmarkSec = 36,
        milestones = mapOf(
            1 to ("901 • Tier-1 Ignition" to "1.5h • Calculation Speed"),
            3 to ("903 • Quant Strategist" to "4.5h • Accuracy Locked"),
            5 to ("905 • Inspector Track" to "7.5h • Tier-2 Merit Zone"),
            7 to ("907 • ASO in MEA" to "10.5h • Top 500 Ranker"),
            9 to ("909 • 3-Star Income Tax" to "13.5h • Uniform Confirmed")
        ),
        chaptersBySubject = mapOf(
            "Quant" to listOf(
                "1. Percentage", "2. Ratio & Proportion", "3. Partnership & Alligation", "4. Profit, Loss & Discount",
                "5. Simple Interest", "6. Compound Interest", "7. Time & Work + Pipes", "8. Time, Speed, Distance & Trains",
                "9. Average & Ages", "10. Number System & Divisibility", "11. HCF, LCM & Simplification", "12. Algebra",
                "13. Geometry: Triangles & Lines", "14. Geometry: Circles & Polygons", "15. Mensuration 2D",
                "16. Mensuration 3D", "17. Trigonometry & Height-Distance", "18. Statistics & Probability"
            ),
            "English" to listOf(
                "1. Subject-Verb Agreement & Noun/Pronoun", "2. Tenses & Modals", "3. Preposition, Conjunction & Modifiers",
                "4. Active & Passive Voice", "5. Direct & Indirect Narration", "6. One Word Substitution",
                "7. Idioms & Phrases", "8. Synonyms, Antonyms & Spelling", "9. Cloze Test, Para Jumbles & RC"
            ),
            "Reasoning" to listOf(
                "1. Number & Alphabet Series", "2. Coding-Decoding", "3. Analogy & Classification",
                "4. Syllogism & Venn Diagram", "5. Blood Relations & Direction", "6. Dice, Cube & Mirror Image",
                "7. Seating Arrangement & Critical Logic"
            ),
"General Awareness" to listOf(
"1. Ancient & Medieval History", "2. Modern Freedom Struggle", "3. Indian Polity & Amendments",
"4. Indian & World Geography", "5. Economy, Budget & Five-Year Plans", "6. General Science (Phy/Chem/Bio)",
"7. Static GK: Dance, Festivals, Awards", "8. Computer Proficiency", "9. Last 8 Months Current Affairs"
)
)
),
UPSC(
title = "UPSC CSE",
badgeTag = "100 Q / 120 Min • LBSNAA IAS Track",
accentColor = Color(0xFFF59E0B),
benchmarkSecBySubject = mapOf("Polity" to 65, "History" to 65, "Geography" to 70, "Economy & Env" to 75),
defaultBenchmarkSec = 72,
milestones = mapOf(
1 to ("901 • Prelims Spark" to "1.5h • Foundation Ignited"),
3 to ("903 • CSAT Qualifier" to "4.5h • Serious Aspirant Zone"),
5 to ("905 • Mains Answer Pro" to "7.5h • GS Mastery Flow"),
7 to ("907 • Dholpur Board" to "10.5h • Interview Ready"),
9 to ("909 • AIR-1 LBSNAA" to "13.5h • Peak IAS Discipline")
),
chaptersBySubject = mapOf(
"Polity" to listOf(
"1. Historical Background & Making", "2. Preamble, Union & Citizenship", "3. Fundamental Rights",
"4. DPSP & Fundamental Duties", "5. Amendment & Basic Structure", "6. President, VP & Governor",
"7. PM, CM & Council of Ministers", "8. Parliament & Committees", "9. State Legislature",
"10. Supreme Court & High Courts", "11. Federalism & Centre-State", "12. Emergency Provisions",
"13. Panchayati Raj & Urban Bodies", "14. Constitutional & Statutory Bodies"
),
"History" to listOf(
"1. Indus Valley & Vedic Era", "2. Buddhism, Jainism & Mauryas", "3. Gupta & Sangam Period",
"4. Art, Architecture & Culture", "5. British Conquest & 1857 Revolt", "6. Socio-Religious Reforms",
"7. Early Nationalism & Swadeshi", "8. Gandhian Mass Movements", "9. Freedom & Partition (1939-47)"
),
"Geography" to listOf(
"1. Geomorphology & Plate Tectonics", "2. Climatology & Cyclones", "3. Oceanography",
"4. Indian Physiography & Rivers", "5. Monsoon, Vegetation & Soils", "6. Minerals, Crops & Industries"
),
"Economy & Env" to listOf(
"1. National Income & Growth", "2. RBI, Banking & Monetary Policy", "3. Budget, Taxation & Fiscal Policy",
"4. BoP, Trade & International Orgs", "5. Agriculture, MSP & Infrastructure", "6. Ecosystems & Biodiversity",
"7. Protected Areas, Acts & COP Climate Summits", "8. Science, Space, Defence & Biotech"
)
)
),
BANKING(
title = "Banking PO",
badgeTag = "100 Q / 60 Min • SBI PO / RBI Track",
accentColor = Color(0xFF818CF8),
benchmarkSecBySubject = mapOf("Quant & DI" to 45, "Reasoning" to 40, "English & GA" to 25),
defaultBenchmarkSec = 36,
milestones = mapOf(
1 to ("901 • Speed Math" to "1.5h • Calculation Warmup"),
3 to ("903 • Prelims Cracker" to "4.5h • Puzzle Speed"),
5 to ("905 • Mains DI Master" to "7.5h • High-Level Sets"),
7 to ("907 • SBI PO Cabin" to "10.5h • Descriptive + GD"),
9 to ("909 • RBI Grade-B" to "13.5h • Central Bank Elite")
),
chaptersBySubject = mapOf(
"Quant & DI" to listOf(
"1. Simplification & Quadratic", "2. Missing & Wrong Number Series", "3. Percentage, Ratio & Partnership",
"4. Profit-Loss, SI-CI & Alligation", "5. Time-Work & Speed-Distance", "6. Chart & Tabular DI",
"7. Caselet & Arithmetic Mains DI"
),
"Reasoning" to listOf(
"1. Inequality & Syllogism", "2. Coding-Decoding & Series", "3. Circular & Linear Seating",
"4. Floor, Flat & Box Puzzles", "5. Blood Relation & Direction", "6. Input-Output & Critical Reasoning"
),
"English & GA" to listOf(
"1. Editorial Reading Comprehension", "2. Para Jumbles & Connectors", "3. Cloze Test & Error Spotting",
"4. RBI Circulars, NPA & Monetary Policy", "5. Last 6 Months Financial Current Affairs"
)
)
),
TGT(
title = "TGT Teacher",
badgeTag = "125 Q / 120 Min • Govt Educator Track",
accentColor = Color(0xFFFACC15),
benchmarkSecBySubject = mapOf("Pedagogy" to 45, "Subject Core" to 60, "General Paper" to 45),
defaultBenchmarkSec = 55,
milestones = mapOf(
1 to ("901 • Lesson Plan" to "1.5h • Concept Start"),
3 to ("903 • Pedagogy Pro" to "4.5h • Psychology Flow"),
5 to ("905 • Subject Expert" to "7.5h • Core Mastery"),
7 to ("907 • Merit Topper" to "10.5h • Selection Zone"),
9 to ("909 • Govt. Master Ji" to "13.5h • Register Confirmed")
),
chaptersBySubject = mapOf(
"Pedagogy" to listOf(
"1. Growth & Development", "2. Piaget, Vygotsky & Kohlberg", "3. Learning & Motivation Theories",
"4. Inclusive Education & CWSN", "5. NEP 2020, NCF & RTE Act", "6. Assessment & Action Research"
),
"Subject Core" to listOf(
"1. Class 9 NCERT Part-1", "2. Class 9 NCERT Part-2", "3. Class 10 NCERT Part-1",
"4. Class 10 NCERT Part-2", "5. Class 11 Core Modules", "6. Class 12 Core Modules",
"7. Graduation Reference & 10-Yr TGT PYQs"
),
"General Paper" to listOf(
"1. General Hindi Grammar", "2. General English", "3. Reasoning & Arithmetic", "4. Educational Current Affairs"
)
)
),
NET_JRF(
title = "UGC NET / JRF",
badgeTag = "150 Q / 180 Min • JRF Fellowship Track",
accentColor = Color(0xFFFB923C),
benchmarkSecBySubject = mapOf("Paper-1" to 72, "Paper-2 Domain" to 70),
defaultBenchmarkSec = 72,
milestones = mapOf(
1 to ("901 • Paper-1 Spark" to "1.5h • Aptitude Ready"),
3 to ("903 • Research Scholar" to "4.5h • Methodology Depth"),
5 to ("905 • Asst. Professor" to "7.5h • Domain Authority"),
7 to ("907 • JRF Stipend" to "10.5h • 99.5+ Percentile"),
9 to ("909 • Senior Fellow" to "13.5h • Academic Peak")
),
chaptersBySubject = mapOf(
"Paper-1" to listOf(
"1. Teaching Aptitude", "2. Research Aptitude", "3. Reading Comprehension", "4. Communication",
"5. Mathematical Reasoning", "6. Logical Reasoning & Pramana", "7. Data Interpretation",
"8. ICT & Digital Initiatives", "9. People, Development & Environment", "10. Higher Education & NEP 2020"
),
"Paper-2 Domain" to listOf(
"1. Unit 1: Foundational Concepts", "2. Unit 2: Core Theories", "3. Unit 3: Thinkers & Schools",
"4. Unit 4: Indian Perspectives", "5. Unit 5: Comparative Frameworks", "6. Unit 6: Domain Research Methods",
"7. Unit 7: Contemporary Policies", "8. Unit 8: Sub-Discipline I", "9. Unit 9: Sub-Discipline II",
"10. Unit 10: Books, Chronology & NTA Shift PYQs"
)
)
);
fun targetSecFor(subject: String): Int = benchmarkSecBySubject[subject] ?: defaultBenchmarkSec
fun getNotificationText(slots: Int, lang: AppLanguage): String {
val badge = milestones[slots]?.first ?: "Slot $slots Completed"
return when (lang) {
AppLanguage.ENGLISH -> "Milestone Unlocked: $badge! Check your Unfiltered Focus X-Ray report."
AppLanguage.HINGLISH -> "$badge clear! Apना Unfiltered Focus X-Ray aur Rank Standing check karo!"
AppLanguage.HINDI -> "$badge पूर्ण! अपनी फोकस रिपोर्ट और रैंक स्टैंडिंग देखें!"
}
}
}

package com.sankalp90.app

import androidx.compose.ui.graphics.Color

enum class AppLanguage(val label: String) {
    ENGLISH("English"),
    HINGLISH("Hinglish"),
    HINDI("हिंदी")
}

data class ChapterProgress(
    val id: String,
    val subject: String,
    val chapter: String,
    val theoryDone: Boolean = false,
    val pyqDone: Boolean = false,
    val rev1Done: Boolean = false,
    val rev2Done: Boolean = false,
    val slotsInvested: Int = 0
) {
    val stageCount: Int
        get() = listOf(theoryDone, pyqDone, rev1Done, rev2Done).count { it }

    val masteryPercent: Int
        get() = stageCount * 25

    val isFullyMastered: Boolean
        get() = stageCount == 4
}

enum class ExamType(
    val title: String,
    val subtitle: String,
    val primaryColor: Color,
    val surfaceCard: Color,
    val accentColor: Color,
    val bgDark: Color,
    val milestones: Map<Int, Pair<String, String>>,
    val chaptersBySubject: Map<String, List<String>>
) {
    UPSC(
        title = "UPSC CSE",
        subtitle = "IAS / IPS • LBSNAA Mussoorie Track",
        primaryColor = Color(0xFF162B4D),
        surfaceCard = Color(0xFF0F1B31),
        accentColor = Color(0xFFF59E0B),
        bgDark = Color(0xFF070D18),
        milestones = mapOf(
            1 to ("901 • Prelims Spark" to "1.5 Hrs • Foundation Ignited"),
            3 to ("903 • CSAT Qualifier" to "4.5 Hrs • Serious Aspirant Zone"),
            5 to ("905 • Mains Answer Pro" to "7.5 Hrs • GS Mastery Flow"),
            7 to ("907 • Dholpur Interview" to "10.5 Hrs • Board Ready"),
            9 to ("909 • AIR-1 LBSNAA" to "13.5 Hrs • Ultimate IAS Grind")
        ),
        chaptersBySubject = mapOf(
            "Polity" to listOf(
                "Historical Background & Making of Constitution",
                "Preamble, Union & Citizenship",
                "Fundamental Rights (Art 12-35)",
                "DPSP & Fundamental Duties",
                "President, VP, PM & Council of Ministers",
                "Parliament: Lok Sabha & Rajya Sabha",
                "Supreme Court & High Courts",
                "Panchayati Raj & Municipalities",
                "Constitutional & Non-Constitutional Bodies"
            ),
            "History" to listOf(
                "Indus Valley & Vedic Civilization",
                "Buddhism, Jainism & Mauryan Empire",
                "Gupta Era & South Indian Kingdoms",
                "Revolt of 1857 & Socio-Religious Reforms",
                "INC Moderate & Extremist Phase (1885-1915)",
                "Gandhian Era: Non-Cooperation to Quit India",
                "Governor Generals & Constitutional Acts"
            ),
            "Geography" to listOf(
                "Geomorphology & Interior of Earth",
                "Climatology, Cyclones & Jet Streams",
                "Oceanography: Currents & Tides",
                "Indian Physiography & Drainage System",
                "Indian Monsoon, Soils & Natural Vegetation",
                "Minerals, Agriculture & Cropping Patterns"
            ),
            "Economy" to listOf(
                "National Income, GDP & Growth",
                "RBI, Monetary Policy & Banking Reforms",
                "Inflation, Fiscal Policy & Union Budget",
                "Balance of Payments & External Sector",
                "Agriculture Subsidies, MSP & Food Processing"
            )
        )
    ),
    SSC_CGL(
        title = "SSC CGL",
        subtitle = "3-Star Inspector & ASO Track",
        primaryColor = Color(0xFF0B4F6C),
        surfaceCard = Color(0xFF0D222E),
        accentColor = Color(0xFF38BDF8),
        bgDark = Color(0xFF061118),
        milestones = mapOf(
            1 to ("901 • Tier-1 Ignition" to "1.5 Hrs • Speed Math Ready"),
            3 to ("903 • Quant Strategist" to "4.5 Hrs • Accuracy Locked"),
            5 to ("905 • Inspector Track" to "7.5 Hrs • Tier-2 Merit Zone"),
            7 to ("907 • ASO in MEA" to "10.5 Hrs • Top 500 Ranker"),
            9 to ("909 • 3-Star Income Tax" to "13.5 Hrs • Uniform Confirmed")
        ),
        chaptersBySubject = mapOf(
            "Quant" to listOf(
                "Percentage",
                "Ratio, Proportion & Partnership",
                "Profit, Loss & Discount",
                "Simple & Compound Interest",
                "Time & Work + Pipes & Cisterns",
                "Time, Speed & Distance + Boat/Train",
                "Number System, HCF & LCM",
                "Algebra & Surds/Indices",
                "Geometry (Lines, Triangles, Circles)",
                "Mensuration 2D & 3D",
                "Trigonometry & Height-Distance"
            ),
            "English" to listOf(
                "Subject-Verb Agreement & Tenses",
                "Prepositions, Conjunctions & Articles",
                "Active-Passive Voice",
                "Direct-Indirect Narration",
                "One Word Substitution (Blackbook)",
                "Idioms & Phrases (PYQ Set)",
                "Synonyms & Antonyms",
                "Cloze Test & Para Jumbles"
            ),
            "Reasoning" to listOf(
                "Number & Alphabet Series",
                "Coding-Decoding & Analogy",
                "Syllogism & Venn Diagrams",
                "Blood Relations & Direction Sense",
                "Dice, Cube & Mirror Image",
                "Mathematical Operations & Seating"
            ),
            "GK / GS" to listOf(
                "Classical/Folk Dances & Festivals",
                "Indian Constitution Articles & Amendments",
                "Delhi Sultanate, Mughals & Modern History",
                "Rivers, Dams, National Parks & Census",
                "Five Year Plans & Physics/Chemistry Basics",
                "Last 8 Months Current Affairs"
            )
        )
    ),
    NEET_UG(
        title = "NEET UG",
        subtitle = "AIIMS White Coat & 680+ Track",
        primaryColor = Color(0xFF0A6847),
        surfaceCard = Color(0xFF0C261D),
        accentColor = Color(0xFF4ADE80),
        bgDark = Color(0xFF05130E),
        milestones = mapOf(
            1 to ("901 • NCERT Spark" to "1.5 Hrs • Line-by-Line Clarity"),
            3 to ("903 • Biology 360 Flow" to "4.5 Hrs • Diagram & Fact Pro"),
            5 to ("905 • Physics Numerical" to "7.5 Hrs • Formula Speed"),
            7 to ("907 • Stethoscope Earned" to "10.5 Hrs • Govt Medical Seat"),
            9 to ("909 • AIIMS Delhi Apron" to "13.5 Hrs • Top 100 AIR Grind")
        ),
        chaptersBySubject = mapOf(
            "Biology" to listOf(
                "Cell: The Unit of Life & Cell Cycle",
                "Biomolecules",
                "Plant Kingdom & Morphology of Flowering Plants",
                "Photosynthesis & Respiration in Plants",
                "Breathing, Body Fluids & Excretory System",
                "Locomotion, Neural & Chemical Coordination",
                "Sexual Reproduction in Flowering Plants",
                "Human Reproduction & Reproductive Health",
                "Principles of Inheritance & Molecular Basis",
                "Evolution & Human Health and Disease",
                "Biotechnology: Principles & Applications",
                "Organisms, Ecosystem & Biodiversity"
            ),
            "Chemistry" to listOf(
                "Some Basic Concepts (Mole Concept)",
                "Structure of Atom",
                "Chemical Bonding & Molecular Structure",
                "Chemical Thermodynamics",
                "Equilibrium (Chemical & Ionic)",
                "Electrochemistry & Chemical Kinetics",
                "Coordination Compounds & d/f-Block",
                "General Organic Chemistry (GOC) & Isomerism",
                "Hydrocarbons & Haloalkanes/Haloarenes",
                "Alcohols, Phenols, Aldehydes & Amines"
            ),
            "Physics" to listOf(
                "Units, Dimensions & Kinematics 1D/2D",
                "Laws of Motion & Friction",
                "Work, Energy, Power & Circular Motion",
                "System of Particles & Rotational Motion",
                "Gravitation, Thermodynamics & KTG",
                "Oscillations (SHM) & Waves",
                "Electrostatics & Capacitance",
                "Current Electricity",
                "Moving Charges, Magnetism & EMI/AC",
                "Ray Optics & Wave Optics",
                "Dual Nature, Atoms, Nuclei & Semiconductors"
            )
        )
    ),
    TGT(
        title = "TGT Teacher",
        subtitle = "Govt. Educator Selection Track",
        primaryColor = Color(0xFF2B580C),
        surfaceCard = Color(0xFF152411),
        accentColor = Color(0xFFFACC15),
        bgDark = Color(0xFF0A1208),
        milestones = mapOf(
            1 to ("901 • Lesson Plan" to "1.5 Hrs • Daily Concept Start"),
            3 to ("903 • Pedagogy Pro" to "4.5 Hrs • Child Psychology Flow"),
            5 to ("905 • Subject Specialist" to "7.5 Hrs • Core Mastery"),
            7 to ("907 • Merit List Topper" to "10.5 Hrs • Top Rank Zone"),
            9 to ("909 • Govt. Master Ji" to "13.5 Hrs • Selection Confirmed")
        ),
        chaptersBySubject = mapOf(
            "Pedagogy" to listOf(
                "Growth, Development & Adolescence",
                "Piaget, Vygotsky & Kohlberg Theories",
                "Intelligence, Motivation & Personality",
                "Inclusive Education & CWSN Learners",
                "NEP 2020, NCF & RTE Act 2009",
                "Assessment, CCE & Action Research"
            ),
            "Core Domain" to listOf(
                "NCERT Class 9 Complete Chapters",
                "NCERT Class 10 Complete Chapters",
                "NCERT Class 11 Core Chapters",
                "NCERT Class 12 Core Chapters",
                "Graduation Level Standard Reference",
                "Last 10 Years State TGT PYQ Papers"
            ),
            "General Paper" to listOf(
"Hindi Vyakaran: Sandhi, Samas, Alankar",
"English Grammar & Comprehension",
"Logical Reasoning & Arithmetic",
"Educational Current Affairs & ICT"
)
)
),
NET_JRF(
title = "UGC NET / JRF",
subtitle = "Assistant Professor & JRF Stipend",
primaryColor = Color(0xFF6A1E35),
surfaceCard = Color(0xFF281019),
accentColor = Color(0xFFFB923C),
bgDark = Color(0xFF13070C),
milestones = mapOf(
1 to ("901 • Paper-1 Spark" to "1.5 Hrs • Aptitude Ready"),
3 to ("903 • Research Scholar" to "4.5 Hrs • Methodology Depth"),
5 to ("905 • Asst. Professor" to "7.5 Hrs • Domain Authority"),
7 to ("907 • JRF Fellowship" to "10.5 Hrs • 99.5+ Percentile"),
9 to ("909 • Senior Research Fellow" to "13.5 Hrs • Academic Peak")
),
chaptersBySubject = mapOf(
"Paper-1" to listOf(
"Teaching Aptitude & Evaluation Systems",
"Research Aptitude, Ethics & Sampling",
"Reading Comprehension Passages",
"Communication Models & Barriers",
"Mathematical Reasoning & Averages/Ratio",
"Logical Reasoning & Pramana (Indian Logic)",
"Data Interpretation (Tables & Ratios)",
"ICT: Memory, Networking & Initiatives",
"People, Development & Climate Agreements",
"Higher Education System & NEP 2020"
),
"Paper-2 Core" to listOf(
"Chapter Block 1: Foundational Thinkers",
"Chapter Block 2: Classical Theories",
"Chapter Block 3: Modern & Post-Modern",
"Chapter Block 4: Indian Perspectives",
"Chapter Block 5: Applied Domain Methods",
"Chapter Block 6: Books, Authors & Chronology",
"Last 7 Cycles NTA Official PYQ Shifts"
)
)
),
BANKING(
title = "Banking PO",
subtitle = "SBI PO • IBPS • RBI Grade-B",
primaryColor = Color(0xFF1E3A8A),
surfaceCard = Color(0xFF111D38),
accentColor = Color(0xFF60A5FA),
bgDark = Color(0xFF070D1B),
milestones = mapOf(
1 to ("901 • Speed Math" to "1.5 Hrs • Calculation Warmup"),
3 to ("903 • Prelims Cracker" to "4.5 Hrs • 35/35 Puzzle Flow"),
5 to ("905 • Mains DI Master" to "7.5 Hrs • High-Level Sets"),
7 to ("907 • SBI PO Cabin" to "10.5 Hrs • Descriptive + GD"),
9 to ("909 • RBI Grade-B Officer" to "13.5 Hrs • Central Bank Elite")
),
chaptersBySubject = mapOf(
"Quant & DI" to listOf(
"Simplification, Approximation & Quadratic",
"Missing & Wrong Number Series",
"Percentage, Ratio & Average",
"Profit-Loss, SI-CI & Partnership",
"Time-Work, Pipes & Time-Speed-Distance",
"Bar, Line, Pie & Radar Chart DI",
"Caselet & Arithmetic Mains DI"
),
"Reasoning" to listOf(
"Inequality, Syllogism & Coding-Decoding",
"Circular & Linear Seating Arrangement",
"Floor, Flat & Box Based Puzzles",
"Month/Year & Scheduling Puzzles",
"Input-Output & Data Sufficiency",
"Critical Reasoning (Statement-Assumption)"
),
"English & GA" to listOf(
"Editorial Reading Comprehension",
"Cloze Test, Starters & Connectors",
"Error Detection & Phrase Replacement",
"RBI Monetary Policy, Basel Norms & NPA",
"Financial & Capital Market Awareness",
"Last 5 Months Banking Current Affairs"
)
)
);
fun getMotivationalCoachMessage(masteryPct: Int, todaySlots: Int, lang: AppLanguage): String {
return when (lang) {
AppLanguage.ENGLISH -> when {
todaySlots >= 5 -> "Elite discipline! You've crossed 905 (7.5h) today. Top 1% selection zone!"
masteryPct >= 60 -> "$masteryPct% Syllabus Mastered! Focus heavily on PYQs & Rev-2 pills now."
todaySlots >= 1 -> "Momentum unlocked (901+). Push for your next Odd Rank!"
else -> "Zero excuses today. Pick an unmastered chapter & lock in your first 90-min slot!"
}
AppLanguage.HINGLISH -> when {
todaySlots >= 5 -> "zabardast aag! Aaj 905 (7.5h) cross ho chuka hai—Topper rank pakki hai!"
masteryPct >= 60 -> "$masteryPct% Syllabus Master ho gaya! Ab PYQ aur Rev-2 par poora zor lagao."
todaySlots >= 1 -> "Shuruaat shandaar hai! Ab agla Odd Milestone todne ke liye baitho."
else -> "Aaj ka pehla 901 rank abhi baaki hai—koi ek chapter chuno aur lock kar do!"
}
AppLanguage.HINDI -> when {
todaySlots >= 5 -> "अद्भुत अनुशासन! आज 905 (7.5 घंटे) पार—आप टॉपर रैंक की राह पर हैं!"
masteryPct >= 60 -> "$masteryPct% सिलेबस तैयार! अब PYQ और दूसरे रिवीजन पर पूरा ध्यान दें।"
todaySlots >= 1 -> "शानदार शुरुआत! अब अगले ऑड माइलस्टोन के लिए जुट जाएं।"
else -> "आज का पहला 901 माइलस्टोन आपका इंतज़ार कर रहा है—एक अध्याय चुनें और शुरू करें!"
}
}
}
fun getNotificationText(slots: Int, lang: AppLanguage): String {
val badge = milestones[slots]?.first ?: "Slot $slots Completed"
return when (lang) {
AppLanguage.ENGLISH -> when (this) {
UPSC -> "Future IAS! $badge unlocked. One step closer to LBSNAA Mussoorie!"
SSC_CGL -> "3-Star Grind! $badge achieved. Stay sharp, future Inspector!"
NEET_UG -> "Future Doctor! $badge completed. Your AIIMS White Coat awaits!"
TGT -> "Educator Milestone! $badge unlocked. Top rank on the merit list awaits!"
NET_JRF -> "Scholar Milestone! $badge achieved. JRF Fellowship is within reach!"
BANKING -> "Executive Milestone! $badge completed. Your Officer cabin awaits!"
}
AppLanguage.HINGLISH -> when (this) {
UPSC -> "Collector Sahab! $badge clear ho gaya. LBSNAA Mussoorie ek kadam aur kareeb!"
SSC_CGL -> "Kandhe par 3-Star chamak rahe hain! $badge unlocked, Inspector Sahab!"
NEET_UG -> "Dr. Sahab! $badge poora hua. AIIMS ka white coat aapka intezaar kar raha hai!"
TGT -> "Master Ji! $badge clear! Sarkari school ka register aapke naam hone wala hai."
NET_JRF -> "Professor Sahab! $badge unlocked! JRF Fellowship ab door nahi."
BANKING -> "Officer on duty! $badge clear — Bank cabin ki chaabi aapke haath mein aa rahi hai!"
}
AppLanguage.HINDI -> when (this) {
UPSC -> "कलेक्टर साहब! $badge पूर्ण हुआ। मसूरी (LBSNAA) की मंज़िल और करीब आ गई है!"
SSC_CGL -> "शानदार! $badge पूरा हुआ। कंधे पर तीन सितारे अब दूर नहीं, इंस्पेक्टर साहब!"
NEET_UG -> "डॉक्टर साहब! $badge पूर्ण! सफेद कोट और स्टेथोस्कोप आपका इंतज़ार कर रहे हैं।"
TGT -> "मास्टर जी! $badge पूरा हुआ! चयन सूची में आपका नाम पक्का हो रहा है।"
NET_JRF -> "प्रोफेसर साहब! $badge पूर्ण! JRF फेलोशिप की मंज़िल बेहद करीब है।"
BANKING -> "ऑफिसर साहब! $badge पूरा हुआ! बैंक ऑफिसर केबिन की तैयारी शानदार चल रही है।"
}
}
}
}
data class SlotLog(
val date: String,
val slotNumber: Int,
val goal: String,
val recallNote: String
)

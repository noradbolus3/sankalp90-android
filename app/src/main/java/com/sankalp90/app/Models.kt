package com.sankalp90.app

import androidx.compose.ui.graphics.Color

enum class AppLanguage(val label: String) {
    ENGLISH("English"),
    HINGLISH("Hinglish"),
    HINDI("हिंदी")
}

data class SyllabusTopic(
    val id: String,
    val subject: String,
    val topic: String,
    val completed: Boolean = false
)

enum class ExamType(
    val title: String,
    val subtitle: String,
    val primaryColor: Color,
    val surfaceCard: Color,
    val accentColor: Color,
    val bgDark: Color,
    val milestones: Map<Int, Pair<String, String>>,
    val defaultSyllabus: List<Pair<String, String>>
) {
    UPSC(
        title = "UPSC CSE",
        subtitle = "Civil Services • LBSNAA Track",
        primaryColor = Color(0xFF162A4A),
        surfaceCard = Color(0xFF101F38),
        accentColor = Color(0xFFD4AF37),
        bgDark = Color(0xFF08101D),
        milestones = mapOf(
            1 to ("901 • Prelims Spark" to "1.5 Hrs • Foundation Ignited"),
            3 to ("903 • CSAT Qualifier" to "4.5 Hrs • Serious Aspirant Zone"),
            5 to ("905 • Mains Writer" to "7.5 Hrs • Answer Writing Mastery"),
            7 to ("907 • Interview Board" to "10.5 Hrs • Dholpur House Ready"),
            9 to ("909 • AIR-1 LBSNAA" to "13.5 Hrs • Peak Mussoorie Grind")
        ),
        defaultSyllabus = listOf(
            "GS-2 Polity" to "Indian Constitution & Fundamental Rights",
            "GS-2 Polity" to "Parliament, Judiciary & Federalism",
            "GS-1 History" to "Modern India: 1857 to Independence",
            "GS-1 Geography" to "Indian Monsoon, Rivers & Resources",
            "GS-3 Economy" to "Monetary Policy, RBI, Budget & Inflation",
            "GS-3 Environment" to "Biodiversity, Climate Conventions & Parks",
            "GS-4 Ethics" to "Ethics, Integrity & Case Studies",
            "Prelims" to "Current Affairs & CSAT Comprehension"
        )
    ),
    SSC_CGL(
        title = "SSC CGL",
        subtitle = "3-Star Inspector & ASO Track",
        primaryColor = Color(0xFF005F73),
        surfaceCard = Color(0xFF073642),
        accentColor = Color(0xFF48CAE4),
        bgDark = Color(0xFF031920),
        milestones = mapOf(
            1 to ("901 • Tier-1 Ready" to "1.5 Hrs • Speed & Accuracy Start"),
            3 to ("903 • Quant Master" to "4.5 Hrs • Calculation Beast"),
            5 to ("905 • Inspector Track" to "7.5 Hrs • Tier-2 Merit Zone"),
            7 to ("907 • ASO in MEA" to "10.5 Hrs • Top 500 Ranker Grind"),
            9 to ("909 • Income Tax Inspector" to "13.5 Hrs • 3-Star Uniform Locked")
        ),
        defaultSyllabus = listOf(
            "Quant" to "Percentage, Profit-Loss & Discount",
            "Quant" to "Geometry, Mensuration & Trigonometry",
            "Quant" to "Algebra, Number System & Time-Work",
            "English" to "Grammar Rules, Error Spotting & Cloze Test",
            "English" to "Blackbook Vocab: Idioms, OWS & Synonyms",
            "Reasoning" to "Number Series, Coding & Syllogism",
            "General Awareness" to "Static GK, Dance, Awards & Polity",
            "Tier-2" to "Computer Proficiency & Full Mock Analysis"
        )
    ),
    NEET_UG(
        title = "NEET UG",
        subtitle = "AIIMS White Coat & MBBS Track",
        primaryColor = Color(0xFF0A7E5C),
        surfaceCard = Color(0xFF093B2D),
        accentColor = Color(0xFF52B788),
        bgDark = Color(0xFF041C15),
        milestones = mapOf(
            1 to ("901 • NCERT Base" to "1.5 Hrs • Line-by-Line Focus"),
            3 to ("903 • Bio Master" to "4.5 Hrs • 360/360 Biology Flow"),
            5 to ("905 • Physics Cracker" to "7.5 Hrs • Numerical Precision"),
            7 to ("907 • Stethoscope Earned" to "10.5 Hrs • 680+ Score Trajectory"),
            9 to ("909 • AIIMS Delhi Apron" to "13.5 Hrs • Top Medical Ranker")
        ),
        defaultSyllabus = listOf(
            "Biology" to "Human Physiology & Genetics (NCERT)",
            "Biology" to "Plant Physiology, Ecology & Biotech",
            "Biology" to "Cell Cycle, Biomolecules & Reproduction",
            "Physics" to "Mechanics, Laws of Motion & Work-Energy",
            "Physics" to "Electrodynamics, Current & Magnetism",
            "Physics" to "Optics & Modern Physics Numericals",
            "Chemistry" to "Organic Chemistry Named Reactions & GOC",
            "Chemistry" to "Chemical Bonding, Coordination & Thermodynamics"
        )
    ),
    TGT(
        title = "TGT Teacher",
        subtitle = "Govt. Educator Selection Track",
        primaryColor = Color(0xFF2D6A4F),
        surfaceCard = Color(0xFF173629),
        accentColor = Color(0xFFFFB703),
        bgDark = Color(0xFF091812),
        milestones = mapOf(
            1 to ("901 • Lesson Plan" to "1.5 Hrs • Daily Concept Clarity"),
            3 to ("903 • Pedagogy Pro" to "4.5 Hrs • Teaching Methodology"),
            5 to ("905 • Subject Expert" to "7.5 Hrs • Core Subject Command"),
            7 to ("907 • Merit List Topper" to "10.5 Hrs • Selection Zone"),
            9 to ("909 • Govt. Master Ji" to "13.5 Hrs • Appointment Letter Ready")
        ),
        defaultSyllabus = listOf(
            "Core Subject" to "Unit 1-3 Core Subject Standard Books",
            "Core Subject" to "Unit 4-6 Advanced Subject & PYQs",
            "Pedagogy" to "Child Development & Learning Theories",
            "Pedagogy" to "NEP 2020, Inclusive Education & Assessment",
            "Language" to "General Hindi & English Comprehension",
            "General Studies" to "Educational Current Affairs & Reasoning"
        )
    ),
    NET_JRF(
        title = "UGC NET / JRF",
        subtitle = "Assistant Professor & Fellowship",
        primaryColor = Color(0xFF6B1D2F),
        surfaceCard = Color(0xFF3B111B),
        accentColor = Color(0xFFF4A261),
        bgDark = Color(0xFF1C070C),
        milestones = mapOf(
            1 to ("901 • Paper-1 Clear" to "1.5 Hrs • Aptitude & Logic"),
            3 to ("903 • Research Pro" to "4.5 Hrs • Methodology Depth"),
            5 to ("905 • Asst. Professor" to "7.5 Hrs • Paper-2 Mastery"),
            7 to ("907 • JRF Stipend" to "10.5 Hrs • 99.5+ Percentile Zone"),
            9 to ("909 • Senior Research Fellow" to "13.5 Hrs • Ultimate Scholar")
        ),
        defaultSyllabus = listOf(
            "Paper-1" to "Teaching & Research Aptitude",
            "Paper-1" to "Data Interpretation, Logical & Math Reasoning",
            "Paper-1" to "ICT, Higher Education & People-Environment",
            "Paper-2" to "Core Subject Units 1 to 5 Revision",
            "Paper-2" to "Core Subject Units 6 to 10 + Last 5 Yr PYQs"
        )
    ),
    BANKING(
        title = "Banking PO / RBI",
        subtitle = "SBI PO • IBPS • RBI Grade-B",
        primaryColor = Color(0xFF1D3557),
        surfaceCard = Color(0xFF12233B),
        accentColor = Color(0xFF90E0EF),
        bgDark = Color(0xFF08111E),
        milestones = mapOf(
            1 to ("901 • Speed Math" to "1.5 Hrs • Simplification & Quadratic"),
            3 to ("903 • Prelims Clear" to "4.5 Hrs • Puzzle & Seating Pro"),
            5 to ("905 • Mains Cracker" to "7.5 Hrs • High-Level DI & GA"),
            7 to ("907 • SBI PO Cabin" to "10.5 Hrs • Interview & Descriptive"),
            9 to ("909 • RBI Grade-B Officer" to "13.5 Hrs • Central Bank Elite")
        ),
        defaultSyllabus = listOf(
            "Reasoning" to "Floor/Box Puzzles & Circular Seating",
            "Reasoning" to "Critical Reasoning, Input-Output & Syllogism",
            "Quant & DI" to "Caselet DI, Missing DI & Arithmetic",
            "English" to "Editorial Reading Comprehension & Para Jumbles",
            "Banking GA" to "RBI Circulars, Banking Awareness & Last 6M CA"
        )
    );

    fun getNotificationText(slots: Int, lang: AppLanguage): String {
        val badge = milestones[slots]?.first ?: "Slot $slots Completed"
        return when (lang) {
            AppLanguage.ENGLISH -> when (this) {
                UPSC -> "Future IAS! $badge unlocked. One step closer to LBSNAA Mussoorie!"
                SSC_CGL -> "3-Star Grind! $badge achieved. Stay sharp, future Inspector!"
                NEET_UG -> "Future Doctor! $badge completed. Your White Coat & Stethoscope await!"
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

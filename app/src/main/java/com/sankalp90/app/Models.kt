package com.sankalp90.app

import androidx.compose.ui.graphics.Color

// Clean Neutral Obsidian UI Palette (YPT / Linear Pro Style — No Swamp Backgrounds!)
object ProTheme {
    val BgCanvas = Color(0xFF0A0C10)
    val CardSurface = Color(0xFF131720)
    val CardElevated = Color(0xFF1A202C)
    val SubtleBorder = Color(0xFF252D3D)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
    val SuccessGreen = Color(0xFF10B981)
}

enum class AppLanguage(val label: String) {
    ENGLISH("English"),
    HINGLISH("Hinglish"),
    HINDI("हिंदी")
}

enum class StudyModeTag(val label: String) {
    THEORY("Concept / Lecture"),
    PYQ("PYQ / Numericals"),
    REVISION("NCERT / Notes Rev"),
    MOCK("Mock & Analysis")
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
    val badgeTag: String,
    val accentColor: Color,
    val softTint: Color,
    val milestones: Map<Int, Pair<String, String>>,
    val chaptersBySubject: Map<String, List<String>>
) {
    NEET_UG(
        title = "NEET UG",
        badgeTag = "NTA Updated Syllabus • MBBS Track",
        accentColor = Color(0xFF10B981),
        softTint = Color(0xFF064E3B),
        milestones = mapOf(
            1 to ("901 • NCERT Ignition" to "1.5h • Line-by-Line Clarity"),
            3 to ("903 • Biology 360 Flow" to "4.5h • Diagram & Fact Command"),
            5 to ("905 • Physics Numerical Pro" to "7.5h • Speed & Accuracy"),
            7 to ("907 • Stethoscope Earned" to "10.5h • Govt Medical Seat Zone"),
            9 to ("909 • AIIMS Delhi Apron" to "13.5h • Top 100 AIR Peak")
        ),
        // COMPLETE OFFICIAL NTA UPDATED NEET SYLLABUS (72 Individual Unmerged Chapters!)
        chaptersBySubject = mapOf(
            "Biology" to listOf(
                "1. The Living World",
                "2. Biological Classification",
                "3. Plant Kingdom",
                "4. Animal Kingdom",
                "5. Morphology of Flowering Plants",
                "6. Anatomy of Flowering Plants",
                "7. Structural Organisation in Animals",
                "8. Cell: The Unit of Life",
                "9. Biomolecules",
                "10. Cell Cycle and Cell Division",
                "11. Photosynthesis in Higher Plants",
                "12. Respiration in Plants",
                "13. Plant Growth and Development",
                "14. Breathing and Exchange of Gases",
                "15. Body Fluids and Circulation",
                "16. Excretory Products and their Elimination",
                "17. Locomotion and Movement",
                "18. Neural Control and Coordination",
                "19. Chemical Coordination and Integration",
                "20. Sexual Reproduction in Flowering Plants",
                "21. Human Reproduction",
                "22. Reproductive Health",
                "23. Principles of Inheritance and Variation",
                "24. Molecular Basis of Inheritance",
                "25. Evolution",
                "26. Human Health and Disease",
                "27. Microbes in Human Welfare",
                "28. Biotechnology: Principles and Processes",
                "29. Biotechnology and its Applications",
                "30. Organisms and Populations",
                "31. Ecosystem",
                "32. Biodiversity and Conservation"
            ),
            "Physics" to listOf(
                "1. Physics and Measurement (Units & Errors)",
                "2. Kinematics (Motion in 1D & 2D)",
                "3. Laws of Motion & Friction",
                "4. Work, Energy and Power",
                "5. Rotational Motion & Centre of Mass",
                "6. Gravitation",
                "7. Mechanical Properties of Solids & Fluids",
                "8. Thermal Properties & Thermodynamics",
                "9. Kinetic Theory of Gases",
                "10. Oscillations (SHM)",
                "11. Waves",
                "12. Electrostatics & Electric Field",
                "13. Electrostatic Potential and Capacitance",
                "14. Current Electricity",
                "15. Moving Charges and Magnetism",
                "16. Magnetism and Matter",
                "17. Electromagnetic Induction & AC",
                "18. Electromagnetic Waves",
                "19. Ray Optics and Optical Instruments",
                "20. Wave Optics",
                "21. Dual Nature of Radiation and Matter",
                "22. Atoms and Nuclei",
                "23. Semiconductor Electronics"
            ),
            "Chemistry" to listOf(
                "1. Some Basic Concepts of Chemistry (Mole)",
                "2. Structure of Atom",
                "3. Classification of Elements & Periodicity",
                "4. Chemical Bonding and Molecular Structure",
                "5. Chemical Thermodynamics",
                "6. Chemical & Ionic Equilibrium",
                "7. Redox Reactions",
                "8. Solutions",
                "9. Electrochemistry",
                "10. Chemical Kinetics",
                "11. p-Block Elements (NTA Scope)",
                "12. d- and f-Block Elements",
                "13. Coordination Compounds",
                "14. Purification & Basic Principles of Organic (GOC)",
                "15. Hydrocarbons",
                "16. Haloalkanes and Haloarenes",
                "17. Alcohols, Phenols and Ethers",
                "18. Aldehydes, Ketones and Carboxylic Acids",
                "19. Organic Compounds Containing Nitrogen (Amines)",
                "20. Biomolecules & Practical Chemistry"
            )
        )
    ),

    UPSC(
        title = "UPSC CSE",
        badgeTag = "IAS / IPS • LBSNAA Track",
        accentColor = Color(0xFFF59E0B),
        softTint = Color(0xFF451A03),
        milestones = mapOf(
            1 to ("901 • Prelims Spark" to "1.5h • Foundation Ignited"),
            3 to ("903 • CSAT Qualifier" to "4.5h • Serious Aspirant Zone"),
            5 to ("905 • Mains Answer Pro" to "7.5h • GS Mastery Flow"),
            7 to ("907 • Dholpur Board" to "10.5h • Interview Ready"),
            9 to ("909 • AIR-1 LBSNAA" to "13.5h • Peak IAS Discipline")
        ),
        chaptersBySubject = mapOf(
            "Polity" to listOf(
                "1. Historical Underpinnings & Making of Constitution",
                "2. Salient Features & Preamble",
                "3. Union, Territory & Citizenship",
                "4. Fundamental Rights (Art 12-35)",
                "5. DPSP & Fundamental Duties",
                "6. Amendment & Basic Structure Doctrine",
                "7. President, Vice-President & Governor",
                "8. Prime Minister, CM & Council of Ministers",
                "9. Parliament: Working, Committees & Bills",
                "10. State Legislature",
                "11. Supreme Court, High Courts & Judicial Review",
                "12. Federalism, Centre-State & Inter-State Relations",
                "13. Emergency Provisions",
                "14. Panchayati Raj & Municipalities",
                "15. Election Commission, CAG, UPSC & Finance Comm."
            ),
            "History" to listOf(
                "1. Indus Valley Civilization & Vedic Age",
                "2. Buddhism, Jainism & Mahajanapadas",
                "3. Mauryan & Post-Mauryan Empires",
                "4. Gupta Age & Sangam Literature",
                "5. Indian Architecture, Paintings & Performing Arts",
                "6. Advent of Europeans & British Expansion",
                "7. Revolt of 1857 & Peasant/Tribal Movements",
                "8. Socio-Religious Reform Movements",
                "9. Moderate, Extremist & Swadeshi Phase",
                "10. Gandhian Mass Movements (1917-1942)",
                "11. INA, Cabinet Mission & Independence"
            ),
            "Geography" to listOf(
                "1. Interior of Earth, Rocks & Plate Tectonics",
                "2. Landforms: Fluvial, Glacial, Karst & Aeolian",
                "3. Atmosphere, Insolation, Winds & Cyclones",
                "4. Ocean Relief, Salinity, Tides & Currents",
                "5. Physiographic Divisions of India",
                "6. Himalayan & Peninsular River Systems",
                "7. Indian Monsoon, El-Nino & Climatic Regions",
                "8. Natural Vegetation & Soil Types of India",
                "9. Agriculture, Minerals & Industrial Corridors"
            ),
            "Economy & Env" to listOf(
                "1. National Income Accounting & GDP",
                "2. Money, Banking, RBI & Monetary Policy",
                "3. Government Budgeting, Fiscal Deficit & Taxation",
                "4. Balance of Payments, WTO & Forex",
                "5. Agriculture, MSP, PDS & Food Processing",
                "6. Infrastructure, Inclusive Growth & NITI Aayog",
                "7. Ecology, Terrestrial & Aquatic Ecosystems",
                "8. Biodiversity Hotspots, Protected Areas & Acts",
                "9. Climate Change, COP Summits & Pollution"
            )
        )
    ),

    SSC_CGL(
        title = "SSC CGL",
        badgeTag = "Tier 1 + 2 • 3-Star Inspector Track",
        accentColor = Color(0xFF38BDF8),
        softTint = Color(0xFF0C4A6E),
        milestones = mapOf(
            1 to ("901 • Tier-1 Ignition" to "1.5h • Calculation Speed"),
            3 to ("903 • Quant Strategist" to "4.5h • Accuracy Locked"),
5 to ("905 • Inspector Track" to "7.5h • Tier-2 Merit Zone"),
7 to ("907 • ASO in MEA" to "10.5h • Top 500 Ranker"),
9 to ("909 • 3-Star Income Tax" to "13.5h • Uniform Confirmed")
),
chaptersBySubject = mapOf(
"Quant" to listOf(
"1. Percentage",
"2. Ratio & Proportion",
"3. Partnership & Mixture-Alligation",
"4. Profit, Loss & Discount",
"5. Simple Interest",
"6. Compound Interest & Installments",
"7. Time and Work + Pipes & Cisterns",
"8. Time, Speed, Distance, Trains & Boats",
"9. Average & Ages",
"10. Number System, Divisibility & Remainder",
"11. HCF, LCM & Simplification",
"12. Algebra & Identities",
"13. Geometry: Lines, Angles & Triangles",
"14. Geometry: Circles & Quadrilaterals",
"15. Mensuration 2D (Area & Perimeter)",
"16. Mensuration 3D (Prism, Pyramid, Cone, Sphere)",
"17. Trigonometry & Height-Distance",
"18. Statistics & Probability (Tier-2)"
),
"English" to listOf(
"1. Noun, Pronoun & Subject-Verb Agreement",
"2. Tenses, Conditional Sentences & Modals",
"3. Adjective, Adverb, Preposition & Conjunction",
"4. Active and Passive Voice",
"5. Direct and Indirect Narration",
"6. One Word Substitution",
"7. Idioms and Phrases",
"8. Synonyms, Antonyms & Spelling",
"9. Cloze Test, Para Jumbles & Reading Comp."
),
"Reasoning" to listOf(
"1. Number, Letter & Wrong Series",
"2. Coding-Decoding",
"3. Analogy & Odd One Out",
"4. Syllogism & Venn Diagram",
"5. Blood Relations & Direction Test",
"6. Dice, Cube, Paper Folding & Mirror Image",
"7. Seating Arrangement & Statement-Conclusion"
),
"General Awareness" to listOf(
"1. Ancient & Medieval Indian History",
"2. Modern History & Freedom Struggle",
"3. Indian Polity: Articles, Schedules & Amendments",
"4. Indian & World Geography",
"5. Five Year Plans, Budget & Basic Economics",
"6. Physics, Chemistry & Biology NCERT Facts",
"7. Static GK: Dances, Festivals, Awards & Books",
"8. Computer Awareness (Tier-2 Qualifying)",
"9. Last 8 Months Current Affairs"
)
)
),
TGT(
title = "TGT Teacher",
badgeTag = "Govt. Educator Selection Track",
accentColor = Color(0xFFFACC15),
softTint = Color(0xFF422006),
milestones = mapOf(
1 to ("901 • Lesson Plan" to "1.5h • Concept Start"),
3 to ("903 • Pedagogy Pro" to "4.5h • Psychology Flow"),
5 to ("905 • Subject Expert" to "7.5h • Core Mastery"),
7 to ("907 • Merit Topper" to "10.5h • Selection Zone"),
9 to ("909 • Govt. Master Ji" to "13.5h • Register Confirmed")
),
chaptersBySubject = mapOf(
"Pedagogy" to listOf(
"1. Concept of Growth, Development & Stages",
"2. Piaget, Vygotsky, Bruner & Kohlberg Theories",
"3. Behavioral & Constructivist Learning Theories",
"4. Intelligence, Creativity & Personality",
"5. Inclusive Education, RPWD Act & CWSN",
"6. NEP 2020, NCF 2023 & RTE Act 2009",
"7. Teaching Aids, Lesson Planning & Micro-Teaching",
"8. Assessment, CCE & Action Research"
),
"Subject Core" to listOf(
"1. Class 9 NCERT Part-1 Core Chapters",
"2. Class 9 NCERT Part-2 Core Chapters",
"3. Class 10 NCERT Part-1 Core Chapters",
"4. Class 10 NCERT Part-2 Core Chapters",
"5. Class 11 Standard Core Chapters",
"6. Class 12 Standard Core Chapters",
"7. Graduation Level Standard Reference Topics",
"8. State TGT Official Last 10-Year PYQs"
),
"General Paper" to listOf(
"1. General Hindi: Sandhi, Samas, Upasarg, Muhavare",
"2. General English: Grammar, Vocab & Passage",
"3. General Reasoning & Basic Arithmetic",
"4. ICT in Teaching & Current Educational Schemes"
)
)
),
NET_JRF(
title = "UGC NET / JRF",
badgeTag = "Asst. Professor & JRF Fellowship",
accentColor = Color(0xFFFB923C),
softTint = Color(0xFF431407),
milestones = mapOf(
1 to ("901 • Paper-1 Spark" to "1.5h • Aptitude Ready"),
3 to ("903 • Research Scholar" to "4.5h • Methodology Depth"),
5 to ("905 • Asst. Professor" to "7.5h • Domain Authority"),
7 to ("907 • JRF Stipend" to "10.5h • 99.5+ Percentile"),
9 to ("909 • Senior Fellow" to "13.5h • Academic Peak")
),
chaptersBySubject = mapOf(
"Paper-1 (All 10 Units)" to listOf(
"1. Unit-I: Teaching Aptitude & SWAYAM/MOOCs",
"2. Unit-II: Research Aptitude, Methods & Ethics",
"3. Unit-III: Academic Reading Comprehension",
"4. Unit-IV: Communication Types & Barriers",
"5. Unit-V: Mathematical Reasoning & Aptitude",
"6. Unit-VI: Logical Reasoning & Indian Logic (Pramana)",
"7. Unit-VII: Data Interpretation (Tables & Ratios)",
"8. Unit-VIII: ICT, Digital Initiatives & Cyber Security",
"9. Unit-IX: People, Development, SDGs & Environment",
"10. Unit-X: Higher Education System & NEP 2020"
),
"Paper-2 Domain" to listOf(
"1. Unit 1: Classical & Foundational Concepts",
"2. Unit 2: Core Theoretical Frameworks",
"3. Unit 3: Advanced Thinkers & Schools",
"4. Unit 4: Indian Context & Contributions",
"5. Unit 5: Comparative & Global Perspectives",
"6. Unit 6: Quantitative / Research Methods in Domain",
"7. Unit 7: Contemporary Issues & Policies",
"8. Unit 8: Specialized Sub-Discipline I",
"9. Unit 9: Specialized Sub-Discipline II",
"10. Unit 10: Chronology, Books, Authors & NTA PYQs"
)
)
),
BANKING(
title = "Banking PO",
badgeTag = "SBI PO • IBPS • RBI Grade-B",
accentColor = Color(0xFF818CF8),
softTint = Color(0xFF1E1B4B),
milestones = mapOf(
1 to ("901 • Speed Math" to "1.5h • Calculation Warmup"),
3 to ("903 • Prelims Cracker" to "4.5h • Puzzle Speed"),
5 to ("905 • Mains DI Master" to "7.5h • High-Level Sets"),
7 to ("907 • SBI PO Cabin" to "10.5h • Descriptive + GD"),
9 to ("909 • RBI Grade-B" to "13.5h • Central Bank Elite")
),
chaptersBySubject = mapOf(
"Quant & DI" to listOf(
"1. Simplification, Approximation & Speed Math",
"2. Quadratic Equations & Quantity Comparison",
"3. Missing & Wrong Number Series",
"4. Percentage, Ratio & Partnership",
"5. Profit-Loss, SI-CI & Mixture",
"6. Time-Work, Pipes & Time-Speed-Distance",
"7. Tabular, Pie, Line & Radar DI",
"8. Caselet & Arithmetic Mains DI"
),
"Reasoning" to listOf(
"1. Inequality & Coded Inequality",
"2. Syllogism & Reverse Syllogism",
"3. Alphanumeric Series & Coding-Decoding",
"4. Circular, Square & Linear Seating",
"5. Floor, Flat, Box & Month-Based Puzzles",
"6. Blood Relation, Direction & Order-Ranking",
"7. Machine Input-Output & Data Sufficiency",
"8. Critical Reasoning (Assumption, Inference, Course)"
),
"English & GA" to listOf(
"1. Editorial Reading Comprehension",
"2. Para Jumbles, Odd Sentence & Connectors",
"3. Cloze Test, Fillers & Error Detection",
"4. Descriptive Essay & Letter Writing",
"5. RBI Monetary Policy, Banking Terms & NPA",
"6. Union Budget, Govt Schemes & Static Banking",
"7. Last 6 Months Financial & National Current Affairs"
)
)
);
fun getMotivationalCoachMessage(masteryPct: Int, todaySlots: Int, lang: AppLanguage): String {
return when (lang) {
AppLanguage.ENGLISH -> when {
todaySlots >= 5 -> "Elite grind! 905+ crossed (${todaySlots * 1.5}h). You're in the Top 1% zone."
masteryPct >= 50 -> "$masteryPct% chapters covered! Prioritize PYQ & Rev-2 stages now."
todaySlots >= 1 -> "901 unlocked! Rest well & aim for your next Odd Milestone."
else -> "Start clean: pick any chapter below and lock in your first 90-min slot."
}
AppLanguage.HINGLISH -> when {
todaySlots >= 5 -> "Zabardast! Aaj 905 (${todaySlots * 1.5}h) paar—Topper discipline!"
masteryPct >= 50 -> "$masteryPct% syllabus cover! Ab PYQ aur Rev-2 par zor lagao."
todaySlots >= 1 -> "901 clear! Ab agla Odd Rank todne ki taiyari karo."
else -> "Aaj ki shuruaat karo—koi ek chapter chuno aur 90-min lock kar do!"
}
AppLanguage.HINDI -> when {
todaySlots >= 5 -> "शानदार अनुशासन! आज 905 (${todaySlots * 1.5}h) पार!"
masteryPct >= 50 -> "$masteryPct% सिलेबस पूरा! अब PYQ और रिवीजन पर ध्यान दें।"
todaySlots >= 1 -> "901 पूर्ण! अब अगले ऑड माइलस्टोन के लिए आगे बढ़ें।"
else -> "आज का पहला कदम—कोई एक अध्याय चुनें और 90-मिनट स्लॉट शुरू करें!"
}
}
}
fun getNotificationText(slots: Int, lang: AppLanguage): String {
val badge = milestones[slots]?.first ?: "Slot $slots Completed"
return when (lang) {
AppLanguage.ENGLISH -> "Milestone Unlocked: $badge! Keep building unstoppable momentum."
AppLanguage.HINGLISH -> "$badge clear ho gaya! Manzil ek kadam aur kareeb aa gayi hai!"
AppLanguage.HINDI -> "$badge पूर्ण हुआ! आपकी मेहनत रंग ला रही है, आगे बढ़ते रहें!"
}
}
}

data class SlotLog(
val date: String,
val slotNumber: Int,
val subject: String,
val modeTag: String,
val goal: String,
val recallNote: String
)

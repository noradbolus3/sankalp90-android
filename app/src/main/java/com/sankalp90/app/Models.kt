kotlin
package com.sankalp90.app

import androidx.compose.ui.graphics.Color

enum class AppLanguage(val label: String) {
    HINGLISH("Hinglish"),
    HINDI("शुद्ध हिंदी"),
    ENGLISH("English")
}

enum class ExamType(
    val title: String,
    val primaryColor: Color,
    val accentColor: Color,
    val bgDark: Color,
    val milestones: Map<Int, String>
) {
    UPSC(
        title = "UPSC CSE",
        primaryColor = Color(0xFF162A4A),
        accentColor = Color(0xFFD4AF37),
        bgDark = Color(0xFF0A1424),
        milestones = mapOf(
            1 to "901 • Prelims Spark",
            3 to "903 • CSAT Qualifier",
            5 to "905 • Mains Writer",
            7 to "907 • Interview Board",
            9 to "909 • AIR-1 LBSNAA"
        )
    ),
    SSC_CGL(
        title = "SSC CGL",
        primaryColor = Color(0xFF005F73),
        accentColor = Color(0xFF94D2BD),
        bgDark = Color(0xFF04242C),
        milestones = mapOf(
            1 to "901 • Tier-1 Ready",
            3 to "903 • Quant Master",
            5 to "905 • Inspector Track",
            7 to "907 • ASO in MEA",
            9 to "909 • 3-Star Income Tax Inspector"
        )
    ),
    NEET_UG(
        title = "NEET UG",
        primaryColor = Color(0xFF0A7E5C),
        accentColor = Color(0xFF74C69D),
        bgDark = Color(0xFF06291F),
        milestones = mapOf(
            1 to "901 • NCERT Base",
            3 to "903 • Bio Master",
            5 to "905 • Physics Cracker",
            7 to "907 • Stethoscope Earned",
            9 to "909 • AIIMS Delhi White Coat"
        )
    ),
    TGT(
        title = "TGT Teacher",
        primaryColor = Color(0xFF1B4332),
        accentColor = Color(0xFFFFB703),
        bgDark = Color(0xFF0D2118),
        milestones = mapOf(
            1 to "901 • Lesson Plan",
            3 to "903 • Pedagogy Pro",
            5 to "905 • Subject Expert",
            7 to "907 • Merit List",
            9 to "909 • Govt. Master Ji"
        )
    ),
    NET_JRF(
        title = "UGC NET / JRF",
        primaryColor = Color(0xFF6B1D2F),
        accentColor = Color(0xFFF4A261),
        bgDark = Color(0xFF2B0B13),
        milestones = mapOf(
            1 to "901 • Paper-1 Clear",
            3 to "903 • Research Aptitude",
            5 to "905 • Assistant Professor",
            7 to "907 • JRF Stipend",
            9 to "909 • Senior Research Fellow"
        )
    ),
    BANKING(
        title = "Banking (PO/RBI)",
        primaryColor = Color(0xFF1D3557),
        accentColor = Color(0xFFA8DADC),
        bgDark = Color(0xFF0B1626),
        milestones = mapOf(
            1 to "901 • Speed Math",
            3 to "903 • Prelims Clear",
            5 to "905 • Mains Cracker",
            7 to "907 • SBI PO Cabin",
            9 to "909 • RBI Grade-B Officer"
        )
    );

    fun milestoneCode(slots: Int): String = when {
        slots >= 9 -> "909"
        slots >= 7 -> "907"
        slots >= 5 -> "905"
        slots >= 3 -> "903"
        slots >= 1 -> "901"
        else -> "---"
    }

    fun getNotificationText(slots: Int, lang: AppLanguage): String {
        val badge = milestones[slots] ?: "Slot $slots Completed"
        return when (lang) {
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
            AppLanguage.ENGLISH -> when (this) {
                UPSC -> "Future IAS! $badge unlocked. One step closer to LBSNAA Mussoorie!"
                SSC_CGL -> "3-Star Grind! $badge achieved. Stay sharp, future Inspector!"
                NEET_UG -> "Doctor in the making! $badge completed. Keep pushing toward that White Coat!"
                TGT -> "Educator Milestone! $badge unlocked. Top rank on the merit list awaits!"
                NET_JRF -> "Scholar Milestone! $badge achieved. JRF Fellowship is within reach!"
                BANKING -> "Executive Milestone! $badge completed. Your Officer cabin awaits!"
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

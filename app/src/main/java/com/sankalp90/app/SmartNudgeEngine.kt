package com.sankalp90.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import java.time.LocalTime

enum class NudgeTrigger {
    APP_SWITCH_MID_SLOT,
    SCREEN_LOCK_MID_SLOT,
    LONG_PAUSE,
    STAGE_GAP_PENDING,
    DAILY_TARGET_IDLE,
    VICTORY_PRAISE,
    PURE_MOTIVATION
}

object SmartNudgeEngine {

    private const val CHANNEL_NUDGE = "sankalp90_live_coach_v8"
    private const val PREFS_DECK = "sankalp90_nudge_deck_v8"
    private var lastNudgeEpochMs = 0L

    data class NudgeVars(
        val chapter: String,
        val subject: String,
        val missingStage: String,
        val minsLeft: Long,
        val examTitle: String,
        val sheetTerm: String,
        val todaySlots: Int,
        val todayHours: String,
        val oddRankCode: String,
        val streakDays: Int,
        val daysLeft: Long
    )

    private data class PunchTemplate(
        val id: String,
        val trigger: NudgeTrigger,
        val en: String,
        val hiEn: String,
        val hi: String
    )

    fun fireSmartNudge(
        context: Context,
        trigger: NudgeTrigger,
        storage: Storage,
        activeChapter: String? = null,
        activeSubject: String? = null,
        activeStageLabel: String? = null,
        minsLeftInSlot: Long = 45L,
        forceImmediate: Boolean = false
    ) {
        val now = System.currentTimeMillis()
        if (!forceImmediate && (now - lastNudgeEpochMs) < 8_000L) return
        lastNudgeEpochMs = now

        val exam = storage.selectedExam
        val lang = storage.selectedLanguage
        val chapters = storage.getChapters(exam)
        val pendingQueueItem = storage.getTodayMissionQueue(exam).firstOrNull { !it.completed }
        val todaySlots = storage.getTodaySlots()
        val streak = storage.getCurrentStreak().coerceAtLeast(1)
        val dLeft = storage.daysUntilExam()

        val masteredChap = chapters.firstOrNull { it.isFullyMastered } ?: chapters.firstOrNull { it.theoryDone }
        val gapChapter = chapters.firstOrNull { it.theoryDone && (!it.practiceDone || !it.pyqDone) }
            ?: chapters.firstOrNull { (it.practiceDone || it.pyqDone) && (!it.rev1Done || !it.rev2Done) }
            ?: chapters.firstOrNull { !it.isFullyMastered }

        val chosenChapter = when {
            !activeChapter.isNullOrBlank() -> activeChapter
            trigger == NudgeTrigger.VICTORY_PRAISE && masteredChap != null -> masteredChap.chapter
            trigger == NudgeTrigger.DAILY_TARGET_IDLE && pendingQueueItem != null -> pendingQueueItem.chapterName
            gapChapter != null -> gapChapter.chapter
            pendingQueueItem != null -> pendingQueueItem.chapterName
            else -> chapters.firstOrNull()?.chapter ?: exam.title
        }

        val chosenSubject = when {
            !activeSubject.isNullOrBlank() -> activeSubject
            trigger == NudgeTrigger.DAILY_TARGET_IDLE && pendingQueueItem != null -> pendingQueueItem.subject
            gapChapter != null -> gapChapter.subject
            else -> "Core"
        }

        val missingStage = when {
            !activeStageLabel.isNullOrBlank() -> activeStageLabel
            trigger == NudgeTrigger.DAILY_TARGET_IDLE && pendingQueueItem != null -> pendingQueueItem.displaySummary
            gapChapter == null -> "PYQs"
            !gapChapter.theoryDone -> "Theory"
            !gapChapter.practiceDone -> "Book Q-Practice"
            !gapChapter.pyqDone -> "Official PYQs"
            !gapChapter.rev1Done -> "Revision-1"
            else -> "Final Revision-2"
        }

        val oddNum = when {
            todaySlots <= 1 -> 1
            todaySlots % 2 == 1 -> todaySlots
            else -> todaySlots - 1
        }

        val vars = NudgeVars(
            chapter = chosenChapter.replace(Regex("^\\d+\\.\\s*"), ""),
            subject = chosenSubject,
            missingStage = missingStage,
            minsLeft = minsLeftInSlot.coerceAtLeast(1L),
            examTitle = exam.title,
            sheetTerm = exam.answerSheetTerm(),
            todaySlots = todaySlots,
            todayHours = "%.1f".format(todaySlots * 1.5),
            oddRankCode = "90$oddNum",
            streakDays = streak,
            daysLeft = dLeft
        )

        val (title, body) = drawNextUniqueCard(context, trigger, lang, vars)
        sendHighPriorityNotif(context, 3100 + trigger.ordinal, title, body)
    }

    private fun drawNextUniqueCard(
        context: Context,
        trigger: NudgeTrigger,
        lang: AppLanguage,
        v: NudgeVars
    ): Pair<String, String> {
        val prefs = context.getSharedPreferences(PREFS_DECK, Context.MODE_PRIVATE)
        val triggerPool = masterDeck.filter { it.trigger == trigger }
        val seenKey = "seen_ids_${trigger.name}"
        val seenSet = (prefs.getString(seenKey, "") ?: "")
            .split(",")
            .filter { it.isNotBlank() }
            .toMutableSet()

        var unseen = triggerPool.filter { it.id !in seenSet }
        if (unseen.isEmpty()) {
            seenSet.clear()
            unseen = triggerPool
        }

        val picked = unseen.random()
        seenSet.add(picked.id)
        prefs.edit().putString(seenKey, seenSet.joinToString(",")).apply()

        val hr = LocalTime.now().hour
        val title = when (trigger) {
            NudgeTrigger.VICTORY_PRAISE ->
                "🏆 Salute Champion • Rank ${v.oddRankCode} (${v.todayHours}h Done!)"
            NudgeTrigger.PURE_MOTIVATION ->
                "💪 D-${v.daysLeft} Focus Fuel • ${v.examTitle}"
            NudgeTrigger.APP_SWITCH_MID_SLOT ->
                if (hr in 0..4) "🦉 Late-Night Drift • ${v.minsLeft}m Left" else "⚡ ${v.chapter} Waiting • ${v.minsLeft}m Left"
            NudgeTrigger.SCREEN_LOCK_MID_SLOT ->
                "🖤 Desk 3D Flip Clock • ${v.minsLeft}m Left"
            NudgeTrigger.LONG_PAUSE ->
                "⏸ Flow Getting Cold • ${v.chapter}"
            NudgeTrigger.STAGE_GAP_PENDING ->
                "🎯 Finish Strong: ${v.chapter}"
            NudgeTrigger.DAILY_TARGET_IDLE ->
                "📋 Today's Mission Waiting • ${v.examTitle}"
        }

        val raw = when (lang) {
            AppLanguage.ENGLISH -> picked.en
            AppLanguage.HINGLISH -> picked.hiEn
            AppLanguage.HINDI -> picked.hi
        }
        return title to renderVars(raw, v)
    }

    private fun renderVars(text: String, v: NudgeVars): String {
        return text
            .replace("{CH}", v.chapter)
            .replace("{SUB}", v.subject)
            .replace("{ST}", v.missingStage)
            .replace("{MIN}", v.minsLeft.toString())
            .replace("{EX}", v.examTitle)
            .replace("{SH}", v.sheetTerm)
            .replace("{SL}", v.todaySlots.toString())
            .replace("{HR}", v.todayHours)
            .replace("{RK}", v.oddRankCode)
            .replace("{STR}", v.streakDays.toString())
            .replace("{DD}", v.daysLeft.toString())
    }

    private fun sendHighPriorityNotif(context: Context, id: Int, title: String, body: String) {
        val appCtx = context.applicationContext
        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channel = NotificationChannel(
            CHANNEL_NUDGE,
            "Sankalp90 Coach: Praise, Fuel & Nudges",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Celebrations, motivation and smart study nudges"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 220, 100, 220)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(channel)

        val pi = PendingIntent.getActivity(
            appCtx,
            id,
            Intent(appCtx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val n = NotificationCompat.Builder(appCtx, CHANNEL_NUDGE)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        val uniqueBannerId = (System.currentTimeMillis() % 100000).toInt()
        nm.notify(uniqueBannerId, n)
    }

    // 232 Distinct Non-Repeating Cards: Victory Badhai + Deep Motivation + Witty Zomato Roasts!
    private val masterDeck: List<PunchTemplate> by lazy {
        val cards = mutableListOf<PunchTemplate>()

        fun addExpanded(
            trigger: NudgeTrigger,
            prefix: String,
            base: List<Triple<String, String, String>>,
            variations: List<Triple<String, String, String>>
        ) {
            variations.forEachIndexed { vIdx, tail ->
                base.forEachIndexed { bIdx, core ->
                    cards.add(
                        PunchTemplate(
                            id = "${prefix}_${vIdx}_$bIdx",
                            trigger = trigger,
                            en = "${core.first} ${tail.first}".trim(),
                            hiEn = "${core.second} ${tail.second}".trim(),
                            hi = "${core.third} ${tail.third}".trim()
                        )
                    )
                }
            }
        }

// ==================== A. VICTORY PRAISE / BADHAI (8 x 4 = 32 Unique) ====================
addExpanded(
trigger = NudgeTrigger.VICTORY_PRAISE,
prefix = "WIN",
base = listOf(
Triple(
"{SL} pure slots ({HR}h) banked today—even Sharma ji would ask for your timetable right now!",
"Aaj tumhara {RK} meter ({HR}h pure study) dekh kar Sharma ji ko bhi paseena aa jaye bhai!",
"आज तुम्हारा {RK} मीटर ({HR} घंटे की शुद्ध पढ़ाई) देखकर शर्मा जी को भी पसीना आ जाए भाई!"
),
Triple(
"Zero drama, pure execution: {SL} slots crushed and {STR}-day streak standing tall!",
"Bina shor machaye {SL} slots ({HR}h) nipta diye aur {STR} din ki streak chattan jaisi khadi hai!",
"बिना शोर मचाए {SL} स्लॉट ({HR} घंटे) निपटा दिए और {STR} दिन की स्ट्रीक चट्टान जैसी खड़ी है!"
),
Triple(
"While 90% of the crowd only made plans today, you actually put {HR} hours into the bank.",
"Jahan 90% bheed aaj sirf strategy video dekhti reh gayi, tumne {HR} ghante ki asli mehnat jeb mein daal li!",
"जहाँ 90% भीड़ आज सिर्फ़ स्ट्रैटेजी वीडियो देखती रह गई, तुमने {HR} घंटे की असली मेहनत अपने नाम कर ली!"
),
Triple(
"Respect! Sitting through {SL} deep 90-min blocks takes real top-1% temperament.",
"Dil se salute hai dost! {SL} poore 90-min slots kursi tod kar baithna har kisi ke bas ki baat nahi hoti.",
"दिल से सलाम है दोस्त! {SL} पूरे 90-मिनट के स्लॉट टिककर बैठना हर किसी के बस की बात नहीं होती।"
),
Triple(
"Look at that {RK} badge glowing—this exact consistency is how Govt selection lists are written!",
"Ye {RK} rank yun hi nahi chamak rahi—bilkul isi zidd se {EX} ki final PDF mein naam chhapta hai!",
"यह {RK} रैंक यूँ ही नहीं चमक रही—बिल्कुल इसी ज़िद से {EX} की फाइनल मेरिट लिस्ट में नाम छपता है!"
),
Triple(
"Your parents' quiet prayers and your {HR}h effort today are moving in the exact same direction.",
"Ghar walon ka bharosa aur aaj ki tumhari {HR}h ki tapasya—dono ekdum sahi raste par ja rahe hain!",
"घर वालों का भरोसा और आज की तुम्हारी {HR} घंटे की तपस्या—दोनों एकदम सही रास्ते पर जा रहे हैं!"
),
Triple(
"Quiet flex: {CH} progress + Rank {RK} locked. Sleep like a warrior tonight!",
"Asli flex Reels par nahi, tumhare Sankalp90 ledger mein dikh raha hai—{HR}h pure focus complete!",
"असली रुतबा बातों में नहीं, तुम्हारे आज के {HR} घंटे के प्योर फोकस रिकॉर्ड में चमक रहा है!"
),
Triple(
"{STR} days of unbroken discipline! Compounding is now working in your favour for {EX}.",
"Lagatar {STR} din ka anushasan! Ab tumhari mehnat par compound interest lagna shuru ho chuka hai.",
"लगातार {STR} दिन का अनुशासन! अब तुम्हारी मेहनत सीधा रैंक में बदलना शुरू हो चुकी है।"
)
),
variations = listOf(
Triple("Proud of this grind!", "Garv hai tumhari is rafaatar par!", "गर्व है तुम्हारी इस रफ़्तार पर!"),
Triple("Keep that crown steady tomorrow too.", "Bas yahi aag kal bhi zinda rakhna!", "बस यही आग कल भी ज़िंदा रखना!"),
Triple("Review your ★ Vault for 10m & rest well.", "Raat ko 10 min ★ Vault dekhna aur sukoon se sona!", "रात को 10 मिनट ★ Vault देखना और सुकून की नींद लेना!"),
Triple("Top-tier {EX} energy right here!", "Yahi hai asli {EX} topper walaandaaz!", "यही है असली {EX} टॉपर वाला अंदाज़!")
)
)
// ==================== B. PURE MOTIVATION / BROTHERHOOD FUEL (8 x 4 = 32 Unique) ====================
addExpanded(
trigger = NudgeTrigger.PURE_MOTIVATION,
prefix = "MOT",
base = listOf(
Triple(
"Selections aren't won by studying 16h once a month—they're won by showing up for your next 90m slot today.",
"Selection kisi ek din 16 ghante padhne se nahi hota mere bhai—roz imandari se apne 90m slots nibhane se hota hai.",
"सिलेक्शन किसी एक दिन 16 घंटे पढ़ने से नहीं होता मेरे भाई—रोज़ ईमानदारी से अपने 90m स्लॉट निभाने से होता है।"
),
Triple(
"D-{DD} left: Every tough MCQ you wrestle with in {CH} today is one less panic moment in the {EX} hall.",
"D-{DD} bache hain: Aaj {CH} ke jis kathin sawal se bhidoge, exam hall mein wahi sawal tumhari muskurahat banega!",
"सिर्फ़ {DD} दिन बाकी हैं: आज {CH} के जिस कठिन सवाल से भिड़ोगे, एग्ज़ाम हॉल में वही सवाल तुम्हारी ताकत बनेगा!"
),
Triple(
"Don't look at the whole syllabus mountain—just conquer one honest 90-minute brick on {CH} right now.",
"Poore syllabus ka pahad dekh kar mat ghabrao dost—abhi sirf {CH} ki ek 90-minute ki eent pakki rakho!",
"पूरे सिलेबस का पहाड़ देखकर मत घबराओ दोस्त—अभी सिर्फ़ {CH} का एक 90-मिनट का स्लॉट पक्का करो!"
),
Triple(
"Imagine the day the {EX} final PDF opens, Ctrl+F hits your Roll Number, and the whole house erupts!",
"Bas us ek pal ko yaad karo jab {EX} ki final PDF khulegi, tumhara Roll Number dikhega aur ghar mein mithai bategi!",
"बस उस एक पल को याद करो जब {EX} का रिज़ल्ट खुलेगा, तुम्हारा रोल नंबर चमकेगा और माँ-पापा की आँखें खुशी से भर जाएंगी!"
),
Triple(
"Average days build extraordinary ranks when you refuse to skip even a single 901.",
"Jis din mann na kare, us din bhi kam se kam 901–903 kheench lena—yahi zidd average ko topper banati hai!",
"जिस दिन मन न करे, उस दिन भी कम से कम 901–903 खींच लेना—यही ज़िद एक साधारण छात्र को टॉपर बनाती है!"
),
Triple(
"Hard chapters like {CH} are filters designed to eliminate quitters and reward fighters like you.",
"{CH} jaise tough chapters bheed chhaantne ke liye hote hain bhai—tum bheed nahi, fighter ho!",
"{CH} जैसे कठिन चैप्टर भीड़ छाँटने के लिए होते हैं भाई—और तुम भीड़ नहीं, फाइटर हो!"
),
Triple(
"No fancy gadgets needed—just your book, black coffee/water, and one focused 90-minute Sankalp.",
"Kisi jadoo ki zaroorat nahi hai—bas kitaab kholo, 90m timer lock karo aur duniya bhool jao!",
"किसी जादू की ज़रूरत नहीं है—बस अपनी किताब खोलो, 90m टाइमर लॉक करो और जुट जाओ!"
),
Triple(
"One year of quiet discipline inside your room buys forty years of respect outside it.",
"Kamre ke andar ki kuch mahino ki khamosh mehnat bahar 40 saal ka sarkari rutba aur sukoon deti hai!",
"कमरे के अंदर की कुछ महीनों की खामोश मेहनत बाहर 40 साल का सम्मान और सुकून देती है!"
)
),
variations = listOf(
Triple("Let's lock the next 90m together!", "Chalo agla 90m slot shuru karte hain!", "चलो अगला 90m स्लॉट पूरे दम से शुरू करते हैं!"),
Triple("You've got this—tap Start when ready.", "Tum kar loge bhai—bas shuruwat karo!", "तुम पक्का कर लोगे भाई—बस शुरुआत करो!"),
Triple("One clean block on {CH} changes the whole day.", "{CH} ka ek clean slot poore din ka confidence badal dega!", "{CH} का एक क्लीन स्लॉट पूरे दिन का आत्मविश्वास बदल देगा!"),
Triple("Back yourself 100% today.", "Khud par bharosa rakho aur bhid jao!", "खुद पर पूरा भरोसा रखो और भिड़ जाओ!")
)
)
// ==================== C. APP SWITCH MID-SLOT ROAST (12 x 3 = 36 Unique) ====================
addExpanded(
trigger = NudgeTrigger.APP_SWITCH_MID_SLOT,
prefix = "SW",
base = listOf(
Triple(
"Scrolling feeds builds thumb muscles, not {EX} ranks.",
"Reels scroll karne se sirf anguthe ki muscle banti hai bhai, {EX} merit mein naam nahi aata.",
"रील्स स्क्रॉल करने से सिर्फ़ अंगूठे की कसरत होती है भाई, {EX} मेरिट में नाम नहीं आता।"
),
Triple(
"Your {SH} has zero options for 'just checked one message'.",
"{SH} mein 'bas 2 minute phone dekha tha' wala option nahi hota boss.",
"{SH} में 'बस 2 मिनट फोन देखा था' वाला विकल्प नहीं होता बॉस।"
),
Triple(
"Somewhere your direct rival just solved 4 more questions while you switched out.",
"Udhar Sharma ji ka ladka 4 aur sawal nipta gaya aur idhar tum dusre app ki gali mein mud gaye?",
"उधर शर्मा जी का लड़का 4 और सवाल निपटा गया और इधर तुम दूसरे ऐप की गली में मुड़ गए?"
),
Triple(
"Missing cutoff by 1 mark resets 365 days; skipping 1 notification costs zero.",
"Cutoff 1 number se rukti hai toh poora saal reset hota hai, aur yahan 1 notification ke liye flow tod diya?",
"कटऑफ 1 नंबर से रुकती है तो पूरा साल रीसेट होता है, और यहाँ 1 नोटिफिकेशन के लिए फ्लो तोड़ दिया?"
),
Triple(
"Dekh raha hai Binod? Took a 90-min vow on {CH} and took a detour already!",
"Dekh raha hai Binod... kaise 90-min ka Sankalp lekar beech raste dusra app khola ja raha hai!",
"देख रहा है बिनोद... कैसे 90 मिनट का संकल्प लेकर बीच रास्ते दूसरा ऐप खोला जा रहा है!"
),
Triple(
"Cheap dopamine is free, a Government seat isn't.",
"Sasta dopamine free milta hai dost, par Govt seat ke liye kursi garm rakhni padti hai.",
"सस्ता डोपामिन फ्री मिलता है दोस्त, पर सरकारी सीट के लिए कुर्सी पर टिकना पड़ता है।"
),
Triple(
"Spoiler alert: The app you just opened has 0% weightage in {EX}.",
"Spoiler alert: Jo app abhi khola hai usse {EX} mein 1 sawal nahi aayega, par {CH} se pakka aayega!",
"स्पॉइलर अलर्ट: जो ऐप अभी खोला है उससे {EX} में 1 सवाल नहीं आएगा, पर {CH} से पक्का आएगा!"
),
Triple(
"Even delivery riders don't detour mid-order like you just detoured from {CH}.",
"Zomato rider bhi order lekar raste mein itna nahi bhatakta bhai jitna tum {CH} chhod kar bhatak gaye!",
"डिलीवरी बॉय भी रास्ते में इतना नहीं भटकता भाई जितना तुम {CH} छोड़कर भटक गए!"
),
Triple(
"Relatives asking 'Result kya raha?' stings way harder than 30 mins of focus.",
"Rishtedaron ka 'Beta result kya raha?' is boriyat se 100 guna zyada chubhega!",
"रिश्तेदारों का 'बेटा रिज़ल्ट क्या रहा?' इस बोरियत से सौ गुना ज़्यादा चुभेगा!"
),
Triple(
"5G is fast, distractions are faster, but {EX} competition is ruthless.",
"5G tez hai par {EX} ki cutoff usse bhi tez bhaag rahi hai mere bhai!",
"5G तेज़ है पर {EX} की कटऑफ उससे भी तेज़ भाग रही है मेरे भाई!"
),
Triple(
"That app has crores of daily users; your target post has tiny vacancies.",
"Us app par croreon log baithe hain, par {EX} mein selection wali kursi ginti ki hai!",
"उस ऐप पर करोड़ों लोग बैठे हैं, पर {EX} में सिलेक्शन वाली कुर्सी गिनती की है!"
),
Triple(
"Your exam-hall version is begging you not to leak focus right now.",
"Exam hall mein baitha tumhara future version hath jod raha hai—flow mat tod bhai!",
"एग्ज़ाम हॉल में बैठा तुम्हारा भविष्य हाथ जोड़ रहा है—फ्लो मत तोड़ भाई!"
)
),
variations = listOf(
Triple("{CH} still has {MIN}m left!", "{CH} mein abhi {MIN}m bache hain—wapas aao!", "{CH} में अभी {MIN} मिनट बाकी हैं—वापस आओ!"),
Triple("Lock back into {CH} ({MIN}m to go).", "Seedha {CH} par lauto, sirf {MIN}m ki baat hai!", "सीधा {CH} पर लौटो, सिर्फ़ {MIN} मिनट की बात है!"),
Triple("Protect your Focus % ({MIN}m left).", "Apna Focus % mat girao—{MIN}m bache hain!", "अपना Focus % मत गिराओ—{MIN} मिनट बाकी हैं!")
)
)
// ==================== D. STAGE GAP: THEORY DONE -> PYQ / REV PENDING (12 x 4 = 48 Unique) ====================
addExpanded(
trigger = NudgeTrigger.STAGE_GAP_PENDING,
prefix = "GAP",
base = listOf(
Triple(
"Reading {CH} Theory without {ST} is like watching swimming on YouTube and jumping into a river!",
"Bhai {CH} ki sirf Theory padh kar {EX} dene jana waisa hi hai jaise YouTube par swimming dekh kar Ganga ji mein kood jana!",
"भाई {CH} की सिर्फ़ थ्योरी पढ़कर {EX} देने जाना वैसा ही है जैसे YouTube पर स्विमिंग देखकर सीधा नदी में कूद जाना!"
),
Triple(
"Pretty notes in {CH} fetch 0 marks until tested against {ST}.",
"{CH} ke rang-birange notes toh saja liye boss, par examiner handwriting dekh kar +4 nahi deta!",
"{CH} के सुंदर नोट्स तो सजा लिए बॉस, पर एग्ज़ामिनर राइटिंग देखकर नंबर नहीं देता!"
),
Triple(
"'I understood the lecture' is the #1 illusion in {EX} prep until you clear {ST} in {CH}.",
"Lecture dekh kar 'sab samajh aa gaya' duniya ka sabse bada bharam hai jab tak {CH} ke sawal na hilein!",
"लेक्चर देखकर 'सब समझ आ गया' दुनिया का सबसे बड़ा भ्रम है जब तक {CH} के सवाल खुद न बनें!"
),
Triple(
"Baraat is ready without the groom—{CH} Theory is done, {ST} is sitting at zero!",
"Baraat taiyar hai par dulha gayab hai—{CH} ki Theory tick ho gayi aur {ST} abhi tak sookha pada hai?",
"बारात तैयार है पर दूल्हा गायब है—{CH} की थ्योरी हो गई और {ST} अभी तक सूखा पड़ा है?"
),
Triple(
"Skip {ST} on {CH} today, and Option B & Option D will look like identical twins on exam day!",
"Agar {CH} ka {ST} chhod diya na, toh paper mein Option A aur Option C judwa bhai lagenge!",
"अगर {CH} का {ST} छोड़ दिया ना, तो पेपर में ऑप्शन A और C जुड़वाँ भाई लगेंगे!"
),
Triple(
"Your brain isn't Google Drive—one Theory read in {CH} evaporates without {ST}.",
"Dimaag hai bhai, Google Drive nahi jo ek baar {CH} padha toh hamesha save rahega!",
"दिमाग़ है भाई, Google Drive नहीं जो एक बार {CH} पढ़ा तो हमेशा सेव रहेगा!"
),
Triple(
"Half-cooked chai and half-finished {CH} both ruin the effort.",
"Adh-paki chai aur adhura chhoda hua {CH} dono mehnat kharab karte hain.",
"अधपकी चाय और अधूरा छोड़ा हुआ {CH} दोनों मेहनत खराब करते हैं।"
),
Triple(
"Buying a gym pass doesn't build abs; ticking {CH} Theory without {ST} doesn't build rank.",
"Gym ki fees bharne se body nahi banti dost, waise hi {CH} ki sirf Theory se cutoff nahi nikalti!",
"जिम की फीस भरने से बॉडी नहीं बनती दोस्त, वैसे ही {CH} की सिर्फ़ थ्योरी से कटऑफ नहीं निकलती!"
),
Triple(
"Toppers spend 30% effort on Theory and 70% on {ST}. {CH} is waiting!",
"Topper 30% time Theory aur 70% time {ST} ko deta hai—tumhara {CH} abhi aadha adhura hai!",
"टॉपर 30% समय थ्योरी और 70% समय {ST} को देता है—तुम्हारा {CH} अभी अधूरा है!"
),
Triple(
"{EX} paper setters love trapping students who skipped {ST} in {CH}.",
"{EX} paper setter ka sabse asaan shikaar wahi hota hai jisne {CH} padha par {ST} chhod diya!",
"{EX} पेपर बनाने वालों का सबसे आसान शिकार वही होता है जिसने {CH} पढ़ा पर {ST} छोड़ दिया!"
),
Triple(
"Every 48 hours without {ST}, 30% of {CH} slips out of memory.",
"Har guzarte din ke saath {CH} ki padhi hui Theory hawa ban kar ud rahi hai!",
"हर गुज़रते दिन के साथ {CH} की पढ़ी हुई थ्योरी भाप बनकर उड़ रही है!"
),
Triple(
"Rulebooks don't win matches—net practice does. {CH} needs {ST}!",

"Sirf cricket ke niyam padhne se century nahi lagti bhai, pitch par {CH} ke sawal khelne padte hain!",
"सिर्फ़ क्रिकेट के नियम पढ़ने से शतक नहीं लगता भाई, पिच पर {CH} के सवाल खेलने पड़ते हैं!"
)
),
variations = listOf(
Triple("Lock a 90m {ST} slot today!", "Aaj hi iska {ST} slot laga kar hisaab barabar karo!", "आज ही इसका {ST} स्लॉट लगाकर हिसाब बराबर करो!"),
Triple("Queue {ST} into Today's Mission now.", "Iska {ST} abhi Today's Mission mein add karo!", "इसका {ST} अभी आज के टारगेट में जोड़ो!"),
Triple("Seal {CH} with 1 solid {ST} block.", "Ek 90m {ST} block maro aur {CH} par pakka taala lagao!", "एक 90m {ST} ब्लॉक मारो और {CH} पर पक्का ताला लगाओ!"),
Triple("Turn that Theory into real marks—start {ST}.", "Padhi hui Theory ko numberon mein badlo—{ST} niptao!", "पढ़ी हुई थ्योरी को पक्के नंबरों में बदलो—{ST} निपटाओ!")
)
)
// ==================== E. SCREEN LOCK, LONG PAUSE & DAILY TARGET IDLE (84 Unique) ====================
addExpanded(
trigger = NudgeTrigger.SCREEN_LOCK_MID_SLOT,
prefix = "LCK",
base = listOf(
Triple(
"Locking screen saves 2% battery; keeping Desk 3D Flip Clock open builds real exam-hall pace.",
"Screen lock karke 2% battery toh bacha loge bhai, par samne chalti ghadi ka exam-pressure gayab ho jayega!",
"स्क्रीन लॉक करके 2% बैटरी तो बचा लोगे भाई, पर सामने चलती घड़ी का प्रेशर गायब हो जाएगा!"
),
Triple(
"In the real {EX} center, the timer never hides in your pocket.",
"Asli {EX} center mein ghadi jeb mein band nahi hoti boss—samne tick-tick karti hai!",
"असली {EX} सेंटर में घड़ी जेब में बंद नहीं होती बॉस—सामने टिक-टिक करती है!"
),
Triple(
"Pitch-black AMOLED Flip Clock sips less battery than 1 short video.",
"1 Reel dekhne mein jitni battery jati hai usse kam mein 90m Black Flip Clock chal jata hai!",
"1 रील देखने में जितनी बैटरी जाती है उससे कम में 90m ब्लैक Flip Clock चल जाता है!"
),
Triple(
"Out-of-sight clock turns a 60-second MCQ into a 4-minute daydream.",
"Ghadi aankhon ke samne na ho toh 1 minute ka sawal kab 4 minute kha jata hai pata hi nahi chalta!",
"घड़ी आँखों के सामने न हो तो 1 मिनट का सवाल कब 4 मिनट खा जाता है पता ही नहीं चलता!"
),
Triple(
"Your {CH} timer is running rock-solid in background ({MIN}m left).",
"Timer ruka nahi hai ({MIN}m left), par table par Flip Clock rakh kar padhne ka rutba alag hai!",
"टाइमर रुका नहीं है ({MIN}m बाकी), पर मेज पर Flip Clock रखकर पढ़ने का अनुशासन अलग है!"
),
Triple(
"Serious aspirants trust deep study hours more than battery icons.",
"Asli aspirant battery % bachane par nahi, {CH} ki speed banane par bharosa rakhte hain!",
"असली एस्पिरेंट बैटरी बचाने पर नहीं, {CH} की रफ़्तार बनाने पर भरोसा रखते हैं!"
),
Triple(
"Chargers are replaceable, exam-hall speed habits are priceless.",
"Charger toh har kamre mein mil jayega dost, exam wali tezi samne ghadi rakhne se aati hai!",
"चार्जर तो हर कमरे में मिल जाएगा दोस्त, एग्ज़ाम वाली तेज़ी सामने घड़ी रखने से आती है!"
)
),
variations = listOf(
Triple("Tap for AMOLED Flip Clock!", "Tap karo aur Black 3D Flip Clock desk par rakho!", "टैप करो और Black 3D Flip Clock मेज पर लगाओ!"),
Triple("{MIN}m left on {CH}—go Landscape Mode.", "{CH} mein {MIN}m bache hain—Landscape Clock kholo!", "{CH} में {MIN}m बाकी हैं—Landscape Clock खोलो!"),
Triple("Train with the live clock on your desk.", "Samne chalti ghadi ke saath speed banao!", "सामने चलती घड़ी के साथ अपनी स्पीड बनाओ!"),
Triple("Zero glare, pure OLED black.", "Zero glare, poora black OLED—khula rakho!", "आँखों पर ज़ीरो ज़ोर, पूरा ब्लैक क्लॉक—खुला रखो!")
)
)
addExpanded(
trigger = NudgeTrigger.LONG_PAUSE,
prefix = "PAU",
base = listOf(
Triple(
"Even a Govt bank lunch break ends faster than this pause!",
"Itna lamba break toh sarkari bank ke Counter No. 4 par bhi nahi hota boss!",
"इतना लंबा ब्रेक तो सरकारी बैंक के काउंटर नंबर-4 पर भी नहीं होता बॉस!"
),
Triple(
"Your tea got cold and so did your neural flow on {CH}.",
"Chai bhi thandi ho gayi aur {CH} wala momentum bhi thanda pad gaya!",
"चाय भी ठंडी हो गई और {CH} वाला मोमेंटम भी ठंडा पड़ गया!"
),
Triple(
"The {EX} exam hall doesn't offer a Pause button when you feel sleepy.",
"Asli {EX} hall mein '20 min pause kar do' wala button nahi milta bhai!",
"असली {EX} हॉल में '20 मिनट पॉज़ कर दो' वाला बटन नहीं मिलता भाई!"
),
Triple(
"A 2-minute water break turning into a Five-Year Plan?",
"2 minute paani peene uthe the ya nayi Panchvarshiya Yojana banane lag gaye?",
"2 मिनट पानी पीने उठे थे या नई पंचवर्षीय योजना बनाने लग गए?"
),
Triple(
"A paused timer is just procrastination wearing an aspirant ID card.",
"Timer pause par chhod kar khud ko 'padhai chal rahi hai' mat bolo dost!",
"टाइमर पॉज़ पर छोड़कर खुद को 'पढ़ाई चल रही है' मत बोलो दोस्त!"
),
Triple(
"Session Receipt is counting every leaked pause minute right now.",
"Slot khatm hote hi Performance Receipt par har pause ka hisaab aayega!",
"स्लॉट खत्म होते ही Performance Receipt पर हर पॉज़ का हिसाब आएगा!"
),
Triple(
"It takes 20 mins to enter deep work and 1 long pause to break it.",
"Flow banne mein 20 minute lagte hain aur todne mein ek lamba pause!",
"फ्लो बनने में 20 मिनट लगते हैं और तोड़ने में एक लंबा पॉज़!"
)
),
variations = listOf(
Triple("Hit Resume—{MIN}m left in {CH}!", "Turant Resume dabao, {CH} mein {MIN}m bache hain!", "तुरंत Resume दबाओ, {CH} में {MIN}m बाकी हैं!"),
Triple("Resume now or close the slot cleanly.", "Ya toh Resume maro ya slot imandari se band karo!", "या तो तुरंत Resume दबाओ या ईमानदारी से स्लॉट बंद करो!"),
Triple("Finish {CH} strong!", "Wapas aao aur {CH} khatm karke hi utho!", "वापस आओ और {CH} खत्म करके ही उठो!"),
Triple("Protect your Focus % now.", "Apna Focus % bacha lo—wapas seat par baitho!", "अपना Focus % बचा लो—वापस सीट पर बैठो!")
)
)
addExpanded(
trigger = NudgeTrigger.DAILY_TARGET_IDLE,
prefix = "TGT",
base = listOf(
Triple(
"You added {CH} ({ST}) to Today's Mission with topper-level confidence.",
"Subah bade josh mein {CH} ({ST}) ko Today's Queue mein sajaya tha bhai...",
"सुबह बड़े जोश में {CH} ({ST}) को आज के टारगेट में सजाया था भाई..."
),
Triple(
"Planning timetables burns 0 calories and scores 0 marks in {EX}.",
"Sirf target sajane se selection hota toh har diary kharidne wala topper hota!",
"सिर्फ़ टारगेट सजाने से सिलेक्शन होता तो हर डायरी खरीदने वाला टॉपर होता!"
),
Triple(
"Your Smart Queue already loaded {CH} ({ST})—zero thinking needed.",
"Sochna kuch hai hi nahi—Smart Queue mein {CH} ({ST}) pehle se taiyar khada hai!",
"सोचना कुछ है ही नहीं—Smart Queue में {CH} ({ST}) पहले से तैयार खड़ा है!"
),
Triple(
"Pushing {CH} to tomorrow turns a small task into a backlog mountain.",
"Aaj ka {CH} kal par mat dhakelo dost—kal ka backlog badh kar pahad ban jayega!",
"आज का {CH} कल पर मत धकेलो दोस्त—कल का बैकलॉग बढ़कर पहाड़ बन जाएगा!"
),
Triple(
"90 minutes from now, you'll either own +1 slot on {CH} or +90m of regret.",
"Ab se 90 minute baad ya toh {CH} ka 1 slot jeb mein hoga ya phir afsos!",
"अब से 90 मिनट बाद या तो {CH} का 1 स्लॉट जेब में होगा या फिर अफ़सोस!"
),
Triple(
"Dreams are Govt-seat big; don't let today's execution meter sit empty.",
"Sapne Govt seat aur rutbe ke hain toh aaj ki Queue khali kaise baithi hai?",
"सपने सरकारी सीट के हैं तो आज की Queue खाली कैसे बैठी है?"
),
Triple(
"Keep the promise you made to yourself when building today's queue!",
"Khud se kiya hua aaj ka wada mat todo mere bhai—{CH} bula raha hai!",
"खुद से किया हुआ आज का वादा मत तोड़ो मेरे भाई—{CH} बुला रहा है!"
)
),
variations = listOf(
Triple("Tap Launch right now!", "Woh khud solve nahi hoga—abhi Launch dabao!", "वो खुद सॉल्व नहीं होगा—अभी Launch दबाओ!"),
Triple("Knock out {CH} next.", "Bina soche 1 slot lock karo aur nipta do!", "बिना सोचे 1 स्लॉट लॉक करो और निपटा दो!"),
Triple("Turn your plan into real AIR points.", "Plan ko asli rank mein badalne ka waqt aa gaya hai!", "प्लान को असली रैंक में बदलने का वक्त आ गया है!"),
Triple("Start your queued slot now!", "App kholo aur queued slot launch karo!", "ऐप खोलो और अगला स्लॉट लॉन्च करो!")
)
)
cards
}
}

# Sankalp90 v5.0 — Flagship Study Engine (Pure Kotlin + Jetpack Compose)

90-minute deep-study slots ke liye Android app: foreground-service timer (lock-screen + wake-lock safe), offline ambient sound engine (44.1kHz DSP), strict anti-cheat mode, 901-909 odd milestone ladder, AMOLED pitch-black 3D flip clock, aur ab **Unfiltered Focus X-Ray telemetry** ke saath.

## v5.0 Features
- **5-Stage Chapter Ledger** — Theory -> Practice -> PYQs -> Rev 1 -> Rev 2. Har chapter mein stage-wise slots, real wall hours, questions solved/correct, speed (sec/Q) aur accuracy. Poora NTA chapter database (NEET 75, SSC CGL, UPSC, Banking, TGT, NET/JRF).
- **Live Book Question Pacer** — Practice/PYQ slot mein Ex-1: Q.13 to Q.56 jaisa range do: per-question live stopwatch, 1-5 star importance, Doubt/Skip, Solved -> Next. Range khatm ho jaye to Bonus Mode (Q.57+) apne aap khulta hai, timer band nahi hota.
- **Answer-Key Tap Grid + Star/Doubt Vault** — slot ke baad galat jawab tap karke Wrong mark karo; starred/doubt/wrong/overtime questions Vault mein save hote hain, baad mein Resolved mark kar sakte ho.
- **Unfiltered Focus X-Ray** — har slot ke baad exact wall-clock report: pause count + timestamps, app-switch events (Usage Access ON ho to dusri app ka asli naam + time, OFF ho to bhi lifecycle clock se exact background seconds), seriousness score aur verdict.
- **AIR & Govt College/Post Predictor** — Daily/Weekly/Monthly standing scores, projected AIR band, college/post tier, syllabus ETA, required daily pace. Honest Rank Cap: bina PYQ/practice ke score artificial cap ho jata hai.
- **Stealth Real Clock** — header aur flip clock mein normal ghadi dikhti hai, telemetry andar chalti rehti hai.
- Alert language: English / Hinglish / shuddh Hindi.

## APK banane ke liye
1. Is repo ko GitHub par push karo.
2. **Actions** tab mein **Build Sankalp90 Android APK** workflow chalegi.
3. Artifacts se **Sankalp90-Android-APK** download karke phone mein install karo. (v5 install karne se pehle purani app uninstall kar dena — naya 5-stage database fresh load hoga.)

Local build: `./gradlew assembleDebug` — APK `app/build/outputs/apk/debug/app-debug.apk` mein milega.

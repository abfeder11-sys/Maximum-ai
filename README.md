# MAXIMUM — MASTER YOURSELF.

> **"לא מודדים רק מה עשית. מודדים גם מי אתה הופך להיות."**

MAXIMUM היא אפליקציית Android נייטיבית (Kotlin + Jetpack Compose + Material 3) להתפתחות אישית, משמעת, תכנון יומי, ניהול מטרות והרגלים, יומן רפלקציה, טיימר מיקוד, אנליטיקת ביצועים ומאמן AI אסטרטגי מבוסס Gemini.

---

## יכולות ליבה

- **עיצוב Futuristic Dark & תמיכה מלאה בעברית RTL**: רקע שחור עמוק (`#07090D`), משטחי פחם כהים, דגש ירוק-ליים (`#B9FF2B`), גרפיקה מותאמת ותמיכה בגלילה, מקלדת, וגדלי מסך שונים (טלפונים וטאבלטים).
- **5 מסכי ניווט ראשיים + מסכי עומק**:
  1. **בית (HOME)**: ברכה מותאמת לשעה, מד התקדמות יומית, **DAILY 3** (עתיד / אחריות / עצמי + הצעת מאמן), הפעולה הבאה, 6 תחומי חיים עם הערות ויעדים קשורים, תובנת מאמן מנתונים אמיתיים, ופעולות מהירות.
  2. **מטרות (GOALS)**: ניהול מטרות לפי טווח זמן, עדיפות וסטטוס, אבני דרך, פירוק AI לצעדים (עם אישור מפורש), ומערכת **אתגרי התפתחות** (אישור/מעקב יומי/הצעת AI).
  3. **מאמן AI (COACH)**: 5 מצבי אימון ייעודיים (**בוקר, פוקוס, מחשבה, ביצועים, התאוששות**), שיתוף מפורש של רשומת יומן לבקשה בודדת, הצעות פעולה מובנות ב-JSON הדורשות אישור משתמש מפורש, ומנגנון **הכוונה מקומית (Offline Fallback)** כשאין רשת או כשה-AI כבוי.
  4. **ביצועים (PERFORMANCE)**: 6 ממדי ביצוע אמיתיים (עקביות, ביצוע, אמון עצמי, צמיחה, איזון, התאוששות), מדד MAXIMUM כללי שקוף (מוצג רק כשיש די נתונים), גרפים ל-7 ו-30 יום, XP/דרגות/הישגים/שיאים אישיים, מעקב הרגלים וסקירה שבועית הניתנת לעריכה.
  5. **פרופיל (PROFILE)**: זהות, תקציר הקשר קומפקטי למאמן, זיכרון אישי מובנה עם הבחנה בין עובדות מאומתות, תצפיות מהתנהגות והשערות AI פתוחות.
- **מסכים משלימים**: פתיחה (Onboarding), מתכנן יומי + **יום מינימום (Minimum Day)**, טיימר מיקוד עמיד לרקע, יומן אישי פרטי עם חיפוש ושיתוף מפורש, ומסך הגדרות מלא.

---

## ארכיטקטורה וטכנולוגיות

- **UI**: Jetpack Compose + Material 3 + Navigation Compose
- **State & Architecture**: MVVM (`MaximumViewModel` + `StateFlow`) + שכבות `data / domain / ai / reminders / ui`
- **Persistence**:
  - **Room Database v2** (`MaximumDatabase` עם `MIGRATION_1_2`) — משימות, מטרות, אבני דרך, הרגלים, יומן, אתגרים, סשני מיקוד, הערות תחום, זיכרון, סיכומים וצ'אט.
  - **DataStore Preferences** — העדפות משתמש, מצב טיימר מיקוד ברקע, שעות שקט, מצב מאמן ותזכורות.
- **Background & Notifications**: **WorkManager** (`MaximumReminderWorker`) + `NotificationChannel` + `BootReceiver` + מדיניות שעות שקט ומגבלת התראות יומית.
- **AI & Security**: **Firebase AI Logic** (`Firebase.ai` עם `gemini-4-hydrogen` ונסיגה ל-`gemini-3.5-flash-lite`) מוגן ב-**Firebase App Check** (Play Integrity ב-Release, Debug Provider ב-Debug).

---

## חיבור Firebase, AI Logic ו-App Check (מדריך הגדרה מלא)

### חלק א': מה שכבר מוגדר בקוד הפרויקט
- `app/google-services.json` מחובר לפרויקט Firebase (`com.aistudio.maximum.kqvzrx`).
- `app/build.gradle.kts` כולל `firebase-ai`, `firebase-appcheck-playintegrity`, `firebase-appcheck-recaptcha` ו-`firebase-appcheck-debug`.
- `AppCheckHelper.kt` מפעיל `DebugAppCheckProviderFactory` ב-`BuildConfig.DEBUG` ו-`PlayIntegrityAppCheckProviderFactory` בגרסת Release.
- מפתחות סודיים לעולם אינם מוחזקים בקוד המקור; גיבויים ומסדי נתונים אישיים מוחרגים ב-`.gitignore`.

### חלק ב': צעדים נדרשים מצדך ב-Firebase Console / Google Cloud
1. **פתיחת Firebase Console**: היכנס ל-`console.firebase.google.com` ובחר את פרויקט ה-Firebase שלך (`gen-lang-client-0235349105`).
2. **אימות חבילת האנדרואיד**: ודא שב-Project Settings רשומה אפליקציית Android עם Package Name תואם: `com.aistudio.maximum.kqvzrx`.
3. **רישום SHA-1 ו-SHA-256**: הוסף את טביעות האצבע של מפתח החתימה (Debug והמפתח לשחרור ב-Play Console) ב-Project Settings -> Your apps.
4. **הפעלת Firebase AI Logic / Gemini API**: ב-Firebase Console, פתח את **AI -> AI Logic** (או Vertex AI / Gemini Developer API בהתאם להגדרת הפרויקט) והפעל את ה-API.
5. **הגדרת App Check ב-Firebase Console**: עבור ל-**App Check -> Apps**, בחר את אפליקציית האנדרואיד והפעל **Play Integrity** (ולא חובה רק אם צריך: reCAPTCHA).
6. **אכיפת App Check (Enforcement)**: לאחר בדיקת פעילות תקינה, הפעל **Enforce** עבור **Firebase AI Logic** כדי שבקשות לא מאומתות ייחסמו.
7. **טוקן Debug לבדיקות פיתוח**: בעת הרצה במצב Debug, העתק את Debug Token המודפס ב-Logcat (`DebugAppCheckProvider`) והוסף אותו ב-App Check -> Manage debug tokens.
8. **מכסות וחיוב (Quotas & Billing)**: ודא חשבון חיוב ומגבלות Rate Limit מתאימות בפרויקט Google Cloud של Gemini API כדי למנוע חסימת 429 מיותרת.
9. **בקרות פרטיות באפליקציה**: באפליקציה עצמה תחת **פרופיל -> הגדרות**, ניתן לכבות לחלוטין את שירות ה-AI, לנקות היסטוריית שיחה, לייצא/לייבא גיבוי JSON או למחוק את כל הנתונים המקומיים.
10. **בדיקת חיבור חיה מתוך האפליקציה**: היכנס ל-**פרופיל -> הגדרות -> בדוק חיבור Gemini + App Check** כדי לאמת תקשורת אמת.

---

## בניית APK והרצת בדיקות

### הרצה מקומית
```bash
# הרצת בדיקות יחידה ו-Robolectric
./gradlew testDebugUnitTest --no-daemon

# בניית Debug APK
./gradlew assembleDebug --no-daemon
```
קובץ ה-APK ייווצר בנתיב:
`app/build/outputs/apk/debug/app-debug.apk`

### GitHub Actions — בנייה והורדת APK אוטומטית
קובץ ה-Workflow מוגדר ב-`.github/workflows/build-apk.yml` ורץ אוטומטית בכל `push` ל-`main`/`master` או בהפעלה ידנית:
1. *(אופציונלי עבור חיבור Firebase AI ב-CI)* הוסף ב-GitHub תחת **Settings -> Secrets and variables -> Actions** את הסוד `GOOGLE_SERVICES_JSON_B64` (תוכן `app/google-services.json` מקודד ב-Base64). אם הקובץ לא סופק, הבנייה עדיין עוברת נקי לחלוטין ללא אזהרות.
2. פתח את המאגר ב-GitHub ועבור ללשונית **Actions**.
3. בחר ב-Workflow בשם **Build MAXIMUM APK**.
4. לחץ על **Run workflow** (אם ברצונך להריץ ידנית) והמתן לסיום הריצה.
5. בתחתית דף הריצה תחת **Artifacts**, הורד את **`MAXIMUM-debug-apk`**.
6. חלץ את קובץ ה-`app-debug.apk`, העבר למכשיר Android ואשר התקנה ממקור זה.

---

## מדיניות פרטיות ואבטחה
- יומן אישי, משימות, מטרות, הרגלים, סשני מיקוד ופרופיל נשמרים מקומית במכשיר (`Room` + `DataStore`).
- רשומות יומן אינן נשלחות אוטומטית ל-Gemini — רק רשומה שנבחרה מפורשות לשיתוף בבקשה בודדת.
- כל פעולה של המאמן המשנה תוכניות, משימות או מטרות מוצגת לאישור מפורש של המשתמש.

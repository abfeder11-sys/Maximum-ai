package com.example.data.model

data class ChallengePreset(
    val id: String,
    val title: String,
    val goalDescription: String,
    val description: String,
    val category: ChallengeCategory,
    val durationDays: Int,
    val dailyTaskTitle: String,
    val tasks: List<String>
)

object ChallengeLibrary {
    val presets: List<ChallengePreset> = listOf(
        ChallengePreset(
            id = "preset_morning_focus",
            title = "7 ימים ללא מסך בשעה הראשונה",
            goalDescription = "פתיחת הבוקר בשליטה עצמית לפני גלילה או התראות",
            description = "שומרים על 45–60 הדקות הראשונות של הבוקר נקיות מרשתות חברתיות וחדשות.",
            category = ChallengeCategory.SELF_DISCIPLINE,
            durationDays = 7,
            dailyTaskTitle = "בוקר נקי ממסכים (45 דקות ראשונות)",
            tasks = listOf("הרחקת טלפון מהמיטה", "תכנון הצעד הראשון ליום")
        ),
        ChallengePreset(
            id = "preset_deep_study",
            title = "14 ימי למידה יומית (25 דקות)",
            goalDescription = "בניית מומנטום קבוע בלמידה, שפה או מקצוע",
            description = "בלוק למידה אחד של 25 דקות בכל יום, בלי קשר לעומס.",
            category = ChallengeCategory.LEARNING,
            durationDays = 14,
            dailyTaskTitle = "בלוק למידה ממוקד — 25 דקות",
            tasks = listOf("25 דקות למידה ממוקדת", "סיכום נקודה אחת שנלמדה")
        ),
        ChallengePreset(
            id = "preset_single_priority",
            title = "10 ימי ביצוע לפני צהריים",
            goalDescription = "סיום המשימה החשובה ביותר לפני 12:00",
            description = "כל בוקר מתחילים מהפעולה בעלת ההשפעה הגבוהה ביותר לפני שעוברים לשוטף.",
            category = ChallengeCategory.PRODUCTIVITY,
            durationDays = 10,
            dailyTaskTitle = "השלמת משימת העדיפות הראשונה עד 12:00",
            tasks = listOf("הגדרת משימה #1", "עבודה עמוקה 30 דקות")
        ),
        ChallengePreset(
            id = "preset_movement_21",
            title = "21 ימי תנועה יומית",
            goalDescription = "החזרת אנרגיה ומשמעת גופנית עקבית",
            description = "מינימום 20 דקות הליכה, אימון כוח או מתיחות בכל יום.",
            category = ChallengeCategory.FITNESS,
            durationDays = 21,
            dailyTaskTitle = "תנועה יומית (מינימום 20 דקות)",
            tasks = listOf("20+ דקות תנועה", "שתיית מים אחרי הפעילות")
        ),
        ChallengePreset(
            id = "preset_habit_anchor",
            title = "14 ימי עיגון הרגל ערב",
            goalDescription = "סגירת יום רגועה והכנה למחר ב-10 דקות",
            description = "סידור שולחן, כתיבת משפט סיכום ובחירת 3 פעולות למחר.",
            category = ChallengeCategory.HABITS,
            durationDays = 14,
            dailyTaskTitle = "שגרת סגירת ערב (10 דקות)",
            tasks = listOf("סקירת סוף יום", "קביעת פעולה ראשונה למחר")
        ),
        ChallengePreset(
            id = "preset_journal_clarity",
            title = "7 ימי בהירות ויומן קצר",
            goalDescription = "ניקוי רעש מנטלי וזיהוי דפוסי מחשבה",
            description = "5 דקות כתיבה כנה בכל ערב: מה עבד, מה בלם, ומה אמת מול השערה.",
            category = ChallengeCategory.PERSONAL_GROWTH,
            durationDays = 7,
            dailyTaskTitle = "כתיבת 5 דקות ביומן",
            tasks = listOf("רפלקציה קצרה ביומן")
        ),
        ChallengePreset(
            id = "preset_time_blocking",
            title = "7 ימי תכנון שעות (Time Blocking)",
            goalDescription = "הפיכת משימות מופשטות לחלונות זמן ברורים",
            description = "שיבוץ שלפחות 2 משימות חשובות על ציר הזמן בכל יום.",
            category = ChallengeCategory.TIME_MANAGEMENT,
            durationDays = 7,
            dailyTaskTitle = "שיבוץ שעות ברור ל-2 פעולות מפתח",
            tasks = listOf("שיבוץ שעות בציר הזמן", "עמידה בזמן ההתחלה")
        ),
        ChallengePreset(
            id = "preset_finance_control",
            title = "14 ימי מודעות תקציב יומית",
            goalDescription = "שליטה בהוצאות שוטפות והחלטות כלכליות מודעות",
            description = "בדיקת הוצאות של 3 דקות בערב והימנעות מקנייה אימפולסיבית.",
            category = ChallengeCategory.FINANCE,
            durationDays = 14,
            dailyTaskTitle = "בדיקת הוצאות יומית (3 דקות)",
            tasks = listOf("רישום ובדיקת הוצאות", "עצירה של 24 שעות לפני רכישה לא מתוכננת")
        )
    )
}

package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import java.util.Calendar

enum class GrowthDomain(
    val titleHe: String,
    val subtitleHe: String,
    val accentColor: Color,
    val icon: ImageVector
) {
    SELF_MASTERY(
        titleHe = "שליטה עצמית",
        subtitleHe = "משמעת, ניהול זמן, דחיית סיפוקים והתמודדות עם הסחות",
        accentColor = Color(0xFF38BDF8),
        icon = Icons.Rounded.Psychology
    ),
    LEARNING_GROWTH(
        titleHe = "למידה וצמיחה",
        subtitleHe = "ידע, קריאה, שפות, סקרנות ואתגרים חדשים",
        accentColor = Color(0xFF818CF8),
        icon = Icons.AutoMirrored.Rounded.MenuBook
    ),
    BODY_ENERGY(
        titleHe = "גוף ואנרגיה",
        subtitleHe = "פעילות גופנית, שינה, תזונה ואיזון מאמץ-מנוחה",
        accentColor = Color(0xFF22C55E),
        icon = Icons.Rounded.FitnessCenter
    ),
    CAREER_MONEY(
        titleHe = "קריירה וכסף",
        subtitleHe = "מטרות מקצועיות, מיומנויות, ניהול כספים ועצמאות",
        accentColor = Color(0xFFFBBF24),
        icon = Icons.Rounded.WorkOutline
    ),
    RELATIONSHIPS(
        titleHe = "מערכות יחסים",
        subtitleHe = "משפחה, חברים, תקשורת, הקשבה וקשרים משמעותיים",
        accentColor = Color(0xFFF472B6),
        icon = Icons.Rounded.People
    ),
    IDENTITY_MEANING(
        titleHe = "זהות ומשמעות",
        subtitleHe = "ערכים אישיים, ביטחון עצמי, בחירה עצמית וחזון",
        accentColor = Color(0xFFA78BFA),
        icon = Icons.Rounded.AutoAwesome
    );

    companion object {
        fun fromKey(key: String?): GrowthDomain {
            return entries.firstOrNull { it.name == key || it.titleHe == key } ?: SELF_MASTERY
        }
    }
}

enum class DailyThreeSlot(
    val titleHe: String,
    val subtitleHe: String,
    val accentColor: Color
) {
    NONE("משימה רגילה", "", Color(0xFF94A3B8)),
    FUTURE("עתיד", "צעד שמקדם מטרה ארוכת טווח", Color(0xFFB9FF2B)),
    RESPONSIBILITY("אחריות", "מחויבות חשובה שצריך למלא", Color(0xFF38BDF8)),
    SELF("עצמי", "פעולה לחיזוק הגוף, השקט או הרווחה", Color(0xFF22C55E));

    companion object {
        val activeSlots = listOf(FUTURE, RESPONSIBILITY, SELF)

        fun fromKey(key: String?): DailyThreeSlot {
            return entries.firstOrNull { it.name == key || it.titleHe == key } ?: NONE
        }
    }
}

enum class TaskPriority(val titleHe: String, val weight: Int) {
    LOW("נמוכה", 1),
    MEDIUM("בינונית", 2),
    HIGH("גבוהה", 3);

    companion object {
        fun fromKey(key: String?): TaskPriority {
            return entries.firstOrNull { it.name == key || it.titleHe == key } ?: MEDIUM
        }
    }
}

enum class TaskStatus(val titleHe: String) {
    OPEN("פתוחה"),
    COMPLETED("הושלמה"),
    CANCELLED("בוטלה");

    companion object {
        fun fromKey(key: String?, isCompletedFallback: Boolean = false): TaskStatus {
            return entries.firstOrNull { it.name == key }
                ?: if (isCompletedFallback) COMPLETED else OPEN
        }
    }
}

enum class GoalLevel(val titleHe: String, val subtitleHe: String) {
    SUPER_GOAL("מטרת על", "שאיפה אסטרטגית גדולה של החיים (מאגדת יעדים ומשימות)"),
    GOAL("יעד", "יעד מדיד וברור — עצמאי או מקושר למטרת על");

    companion object {
        fun fromKey(key: String?): GoalLevel {
            return entries.firstOrNull { it.name == key || it.titleHe == key } ?: GOAL
        }
    }
}

enum class GoalProgressMode(val titleHe: String) {
    AUTO("אוטומטי (מצעדים ומשימות)"),
    MANUAL("מדידה ידנית");

    companion object {
        fun fromKey(key: String?): GoalProgressMode {
            return entries.firstOrNull { it.name == key } ?: AUTO
        }
    }
}

enum class GoalHorizon(val titleHe: String) {
    SHORT("טווח קצר"),
    MEDIUM("טווח בינוני"),
    LONG("טווח ארוך");

    companion object {
        fun fromKey(key: String?): GoalHorizon {
            return entries.firstOrNull { it.name == key || it.titleHe == key } ?: SHORT
        }
    }
}

enum class GoalStatus(val titleHe: String) {
    ACTIVE("פעילה"),
    PAUSED("בהשהיה"),
    COMPLETED("הושלמה");

    companion object {
        fun fromKey(key: String?): GoalStatus {
            return entries.firstOrNull { it.name == key || it.titleHe == key } ?: ACTIVE
        }
    }
}

enum class HabitFrequency(val titleHe: String) {
    DAILY("יומי"),
    WEEKLY("שבועי"),
    CUSTOM("ימים קבועים");

    companion object {
        fun fromKey(key: String?): HabitFrequency {
            return entries.firstOrNull { it.name == key || it.titleHe == key } ?: WEEKLY
        }
    }
}

enum class DayOfWeekHe(val calendarDay: Int, val shortLabel: String, val fullLabel: String) {
    SUNDAY(Calendar.SUNDAY, "א׳", "ראשון"),
    MONDAY(Calendar.MONDAY, "ב׳", "שני"),
    TUESDAY(Calendar.TUESDAY, "ג׳", "שלישי"),
    WEDNESDAY(Calendar.WEDNESDAY, "ד׳", "רביעי"),
    THURSDAY(Calendar.THURSDAY, "ה׳", "חמישי"),
    FRIDAY(Calendar.FRIDAY, "ו׳", "שישי"),
    SATURDAY(Calendar.SATURDAY, "ש׳", "שבת");

    companion object {
        fun parseCsv(csv: String): Set<Int> {
            val parsed = csv.split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it in 1..7 }
                .toSet()
            return if (parsed.isEmpty()) entries.map { it.calendarDay }.toSet() else parsed
        }
    }
}

enum class ChallengeStatus(val titleHe: String) {
    PROPOSED("הצעה לאישור"),
    ACTIVE("פעיל"),
    PAUSED("מושהה"),
    COMPLETED("הושלם"),
    STOPPED("הופסק");

    companion object {
        fun fromKey(key: String?): ChallengeStatus {
            return entries.firstOrNull { it.name == key } ?: ACTIVE
        }
    }
}

enum class ChallengeCategory(
    val titleHe: String,
    val defaultDomain: GrowthDomain,
    val icon: ImageVector
) {
    SELF_DISCIPLINE("משמעת עצמית", GrowthDomain.SELF_MASTERY, Icons.Rounded.Shield),
    LEARNING("למידה", GrowthDomain.LEARNING_GROWTH, Icons.AutoMirrored.Rounded.MenuBook),
    PRODUCTIVITY("פרודוקטיביות", GrowthDomain.CAREER_MONEY, Icons.Rounded.TaskAlt),
    FITNESS("כושר", GrowthDomain.BODY_ENERGY, Icons.Rounded.FitnessCenter),
    HABITS("הרגלים", GrowthDomain.BODY_ENERGY, Icons.Rounded.Refresh),
    PERSONAL_GROWTH("התפתחות אישית", GrowthDomain.IDENTITY_MEANING, Icons.Rounded.AutoAwesome),
    TIME_MANAGEMENT("ניהול זמן", GrowthDomain.SELF_MASTERY, Icons.Rounded.Schedule),
    FINANCE("פיננסים", GrowthDomain.CAREER_MONEY, Icons.Rounded.Savings);

    companion object {
        fun fromKey(key: String?): ChallengeCategory {
            return entries.firstOrNull { it.name == key || it.titleHe == key } ?: SELF_DISCIPLINE
        }
    }
}

enum class MemorySource(val titleHe: String) {
    USER_CONFIRMED("אושר על ידך"),
    BEHAVIOR_OBSERVATION("תצפית מהתנהגות"),
    AI_HYPOTHESIS("השערת AI");

    companion object {
        fun fromKey(key: String?): MemorySource {
            return entries.firstOrNull { it.name == key } ?: USER_CONFIRMED
        }
    }
}

enum class MemoryCategory(
    val titleHe: String,
    val descriptionHe: String,
    val isUserConfirmedDefault: Boolean,
    val defaultSource: MemorySource
) {
    FACT("עובדה אישית", "עובדות ששיתפת לגבי חייך והשגרה שלך", true, MemorySource.USER_CONFIRMED),
    VALUE("ערך אישי", "מה שחשוב לך ומנחה את ההחלטות שלך", true, MemorySource.USER_CONFIRMED),
    STRENGTH("חוזקה", "יכולות שכבר הוכחת במציאות", true, MemorySource.USER_CONFIRMED),
    IMPROVEMENT("אתגר / תחום לשיפור", "מקומות שבחרת לחזק בהדרגה", true, MemorySource.USER_CONFIRMED),
    LIFE_GOAL("שאיפה ארוכת טווח", "כיוון ארוך טווח ומשמעות", true, MemorySource.USER_CONFIRMED),
    APPROVED_INSIGHT("תצפית / תובנה מאושרת", "דפוס התנהגות שבחנת ואישרת", true, MemorySource.BEHAVIOR_OBSERVATION),
    COACH_HYPOTHESIS("השערה פתוחה של המאמן", "נקודת בדיקה של המאמן — לא עובדה עד שתאשר", false, MemorySource.AI_HYPOTHESIS);

    companion object {
        fun fromKey(key: String?): MemoryCategory {
            return entries.firstOrNull { it.name == key } ?: FACT
        }

        fun parseAllowedCsv(csv: String): Set<MemoryCategory> {
            if (csv.isBlank()) return entries.toSet()
            val set = csv.split(",").mapNotNull { key ->
                entries.firstOrNull { it.name == key.trim() }
            }.toSet()
            return if (set.isEmpty()) entries.toSet() else set
        }
    }
}

enum class CoachMode(
    val titleHe: String,
    val shortTitleHe: String,
    val descriptionHe: String,
    val icon: ImageVector,
    val starterPrompts: List<String>
) {
    MORNING(
        titleHe = "מאמן בוקר",
        shortTitleHe = "בוקר",
        descriptionHe = "סקירת מחויבויות, בחירת Daily 3, זיהוי חסמים ותוכנית ריאלית",
        icon = Icons.Rounded.WbSunny,
        starterPrompts = listOf(
            "עזור לי לבחור את שלושת העיקריים להיום",
            "היום אני הולך לשיעור נהיגה במקום לעבודה — התאם את הלו״ז",
            "בנה לי תוכנית שבועית להשגת המטרה המרכזית שלי"
        )
    ),
    FOCUS(
        titleHe = "מאמן פוקוס",
        shortTitleHe = "פוקוס",
        descriptionHe = "פירוק משימות גדולות לצעדים זעירים, סשן מיקוד וצמצום הסחות",
        icon = Icons.Rounded.CenterFocusStrong,
        starterPrompts = listOf(
            "אני דוחה שוב ושוב את אותה משימה",
            "פרק לי משימה גדולה לצעד של 15 דקות",
            "תפעיל לי סשן פוקוס של 25 דקות"
        )
    ),
    MIND(
        titleHe = "מאמן מחשבה",
        shortTitleHe = "מחשבה",
        descriptionHe = "רפלקציה, זיהוי דפוסים חוזרים והפרדה בין עובדות להנחות",
        icon = Icons.Rounded.Psychology,
        starterPrompts = listOf(
            "אני חושב יותר מדי ולא זז",
            "אני רוצה לשפר את הביטחון העצמי שלי",
            "מה ההבדל בין העובדות להנחות שלי כאן?"
        )
    ),
    PERFORMANCE(
        titleHe = "מאמן ביצועים",
        shortTitleHe = "ביצועים",
        descriptionHe = "ניתוח התקדמות, זיהוי צווארי בקבוק, סקירת מטרות וביצוע",
        icon = Icons.Rounded.Insights,
        starterPrompts = listOf(
            "נתח את צווארי הבקבוק שלי השבוע",
            "איזה תחום חיים אני מזניח לאחרונה?",
            "הצע לי אתגר מדויק לשבעה ימים"
        )
    ),
    RESET(
        titleHe = "מאמן התאוששות",
        shortTitleHe = "התאוששות",
        descriptionHe = "התאוששות מיום קשה, יום מינימום ושבירת חשיבת הכל-או-כלום",
        icon = Icons.Rounded.Refresh,
        starterPrompts = listOf(
            "לא הספקתי את המשימות שלי היום",
            "אני מאבד מוטיבציה ומרגיש מוצף",
            "עזור לי לבנות יום מינימום בלי אשמה"
        )
    );

    companion object {
        fun fromKey(key: String?): CoachMode {
            return entries.firstOrNull { it.name == key } ?: MORNING
        }
    }
}

package com.example.data.model

import com.example.util.DateUtils
import java.util.Calendar

data class NaturalTaskDraft(
    val originalInput: String,
    val title: String,
    val scheduledDate: String,
    val scheduledTime: String?,
    val estimatedMinutes: Int,
    val domain: GrowthDomain,
    val priority: TaskPriority,
    val needsClarification: Boolean = false,
    val clarificationQuestion: String? = null
)

object NaturalLanguageTaskParser {

    fun parse(
        rawText: String,
        defaultDate: String = DateUtils.todayKey()
    ): NaturalTaskDraft {
        val text = rawText.trim()
        if (text.isBlank()) {
            return NaturalTaskDraft(
                originalInput = rawText,
                title = "",
                scheduledDate = defaultDate,
                scheduledTime = null,
                estimatedMinutes = 30,
                domain = GrowthDomain.SELF_MASTERY,
                priority = TaskPriority.MEDIUM,
                needsClarification = true,
                clarificationQuestion = "איזו פעולה תרצה לשבץ ובאיזה יום ושעה?"
            )
        }

        var working = text
        var date = defaultDate
        var explicitTime: String? = null
        var durationMin = 30
        var ambiguityNote: String? = null

        // 1. Parse relative date words
        when {
            Regex("מחרתיים").containsMatchIn(working) -> {
                date = DateUtils.offsetDateKey(2, defaultDate)
                working = working.replace(Regex("ב?מחרתיים"), " ")
            }
            Regex("מחר").containsMatchIn(working) -> {
                date = DateUtils.offsetDateKey(1, defaultDate)
                working = working.replace(Regex("ב?מחר"), " ")
            }
            Regex("היום").containsMatchIn(working) -> {
                date = defaultDate
                working = working.replace(Regex("היום"), " ")
            }
            else -> {
                val weekdayMap = listOf(
                    Regex("(ב?יום\\s+)?ראשון") to Calendar.SUNDAY,
                    Regex("(ב?יום\\s+)?שני") to Calendar.MONDAY,
                    Regex("(ב?יום\\s+)?שלישי") to Calendar.TUESDAY,
                    Regex("(ב?יום\\s+)?רביעי") to Calendar.WEDNESDAY,
                    Regex("(ב?יום\\s+)?חמישי") to Calendar.THURSDAY,
                    Regex("(ב?יום\\s+)?שישי") to Calendar.FRIDAY,
                    Regex("(ב?יום\\s+)?שבת") to Calendar.SATURDAY
                )
                for ((regex, dow) in weekdayMap) {
                    if (regex.containsMatchIn(working)) {
                        date = nextDateForWeekday(dow, defaultDate)
                        working = working.replace(regex, " ")
                        break
                    }
                }
            }
        }

        // Explicit ISO date yyyy-MM-dd
        Regex("\\b(\\d{4}-\\d{2}-\\d{2})\\b").find(working)?.let { match ->
            val candidate = match.groupValues[1]
            if (DateUtils.isValidDateKey(candidate)) {
                date = candidate
                working = working.replace(match.value, " ")
            }
        }

        // 2. Parse duration phrases
        val hourWordDuration = Regex("(במשך|למשך|ל-)?\\s*(שעתיים|שעה וחצי|שעה|חצי שעה)").find(working)
        if (hourWordDuration != null) {
            durationMin = when {
                "שעתיים" in hourWordDuration.value -> 120
                "שעה וחצי" in hourWordDuration.value -> 90
                "חצי שעה" in hourWordDuration.value -> 30
                else -> 60
            }
            working = working.replace(hourWordDuration.value, " ")
        } else {
            val minuteDuration = Regex("(במשך|למשך)?\\s*(\\d{1,3})\\s*(דקות|דק׳|דק')").find(working)
            if (minuteDuration != null) {
                durationMin = (minuteDuration.groupValues[2].toIntOrNull() ?: 30).coerceIn(5, 240)
                working = working.replace(minuteDuration.value, " ")
            } else {
                val multiHourDuration = Regex("(במשך|למשך)?\\s*(\\d{1,2})\\s*שעות").find(working)
                if (multiHourDuration != null) {
                    val hrs = (multiHourDuration.groupValues[2].toIntOrNull() ?: 1).coerceIn(1, 6)
                    durationMin = hrs * 60
                    working = working.replace(multiHourDuration.value, " ")
                }
            }
        }

        // 3. Parse time (e.g. "בשעה 18:00", "ב-18:30", "18:00", or ambiguous "בשעה 8")
        val hhMmMatch = Regex("(בשעה|ב-|ב)?\\s*(\\d{1,2}):(\\d{2})").find(working)
        if (hhMmMatch != null) {
            val h = hhMmMatch.groupValues[2].toIntOrNull()
            val m = hhMmMatch.groupValues[3].toIntOrNull()
            if (h != null && m != null && h in 0..23 && m in 0..59) {
                explicitTime = DateUtils.formatTimeMinutes(h * 60 + m)
                working = working.replace(hhMmMatch.value, " ")
            }
        } else {
            val singleHourMatch = Regex("(בשעה|ב-)\\s*(\\d{1,2})(?!\\d)").find(working)
            if (singleHourMatch != null) {
                val rawHour = singleHourMatch.groupValues[2].toIntOrNull()
                if (rawHour != null && rawHour in 0..23) {
                    val hasEvening = Regex("בערב|אחה״צ|אחר הצהריים|בלילה").containsMatchIn(working)
                    val hasMorning = Regex("בבוקר").containsMatchIn(working)
                    val resolvedHour = when {
                        rawHour in 1..11 && hasEvening -> rawHour + 12
                        rawHour in 1..11 && !hasMorning -> {
                            ambiguityNote = "האם הכוונה ל-${String.format("%02d:00", rawHour)} בבוקר או ל-${String.format("%02d:00", rawHour + 12)}?"
                            rawHour + 12
                        }
                        else -> rawHour
                    }
                    explicitTime = DateUtils.formatTimeMinutes(resolvedHour * 60)
                    working = working.replace(singleHourMatch.value, " ")
                }
            } else {
                when {
                    Regex("בבוקר").containsMatchIn(working) -> {
                        explicitTime = "09:00"
                        ambiguityNote = "באיזו שעה בבוקר תרצה לשבץ (ברירת מחדל 09:00)?"
                    }
                    Regex("בצהריים").containsMatchIn(working) -> {
                        explicitTime = "13:00"
                        ambiguityNote = "באיזו שעה בצהריים תרצה לשבץ (ברירת מחדל 13:00)?"
                    }
                    Regex("בערב").containsMatchIn(working) -> {
                        explicitTime = "19:30"
                        ambiguityNote = "באיזו שעה בערב תרצה לשבץ (ברירת מחדל 19:30)?"
                    }
                }
            }
        }

        // Remove leftover time-of-day filler if already extracted time
        working = working
            .replace(Regex("\\s*(בבוקר|בצהריים|בערב|אחר הצהריים|אחה״צ)\\s*"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim(',', '-', ':', '.')

        val cleanTitle = working.ifBlank { text }

        if (cleanTitle.length < 3 && ambiguityNote == null) {
            ambiguityNote = "תרצה לפרט מעט יותר את שם המשימה לפני השמירה?"
        }

        val domain = inferDomain(text)
        val priority = inferPriority(text)

        return NaturalTaskDraft(
            originalInput = text,
            title = cleanTitle,
            scheduledDate = date,
            scheduledTime = explicitTime,
            estimatedMinutes = durationMin,
            domain = domain,
            priority = priority,
            needsClarification = ambiguityNote != null,
            clarificationQuestion = ambiguityNote
        )
    }

    private fun nextDateForWeekday(targetDow: Int, baseDateKey: String): String {
        val currentDow = DateUtils.dayOfWeekNumber(baseDateKey)
        var delta = (targetDow - currentDow + 7) % 7
        if (delta == 0) delta = 7
        return DateUtils.offsetDateKey(delta, baseDateKey)
    }

    private fun inferDomain(text: String): GrowthDomain {
        val lower = text.lowercase()
        return when {
            listOf("ריצה", "לרוץ", "ארוץ", "רצה", "אימון", "להתאמן", "מתאמן", "כושר", "חדר כושר", "הליכה", "שינה", "יוגה", "בריאות", "ספורט", "מתיחות", "שחייה", "לשחות")
                .any { it in lower } -> GrowthDomain.BODY_ENERGY
            listOf("ללמוד", "למידה", "אנגלית", "קורס", "לקרוא", "קריאה", "ספר", "תרגול", "שיעור")
                .any { it in lower } -> GrowthDomain.LEARNING_GROWTH
            listOf("עבודה", "פרויקט", "קוד", "ראיון", "תקציב", "כסף", "חיסכון", "לקוח", "דוח", "פגישה")
                .any { it in lower } -> GrowthDomain.CAREER_MONEY
            listOf("משפחה", "חבר", "שיחה", "אמא", "אבא", "דייט", "בן זוג", "בת זוג", "הורים")
                .any { it in lower } -> GrowthDomain.RELATIONSHIPS
            listOf("יומן", "מדיטציה", "ערכים", "רפלקציה", "הודיה")
                .any { it in lower } -> GrowthDomain.IDENTITY_MEANING
            else -> GrowthDomain.SELF_MASTERY
        }
    }

    private fun inferPriority(text: String): TaskPriority {
        val lower = text.lowercase()
        return when {
            listOf("דחוף", "קריטי", "חייב", "חשוב מאוד").any { it in lower } -> TaskPriority.HIGH
            listOf("אפשר", "קל", "נמוך").any { it in lower } -> TaskPriority.LOW
            else -> TaskPriority.MEDIUM
        }
    }
}

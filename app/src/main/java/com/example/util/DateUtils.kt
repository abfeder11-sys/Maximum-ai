package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object DateUtils {
    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }

    fun todayKey(): String = isoFormat.format(Calendar.getInstance().time)

    fun tomorrowKey(): String = offsetDateKey(1)

    fun yesterdayKey(): String = offsetDateKey(-1)

    fun offsetDateKey(daysOffset: Int, baseDateKey: String? = null): String {
        val cal = Calendar.getInstance()
        if (!baseDateKey.isNullOrBlank()) {
            isoFormat.parse(baseDateKey)?.let { cal.time = it }
        }
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return isoFormat.format(cal.time)
    }

    fun lastNDaysKeys(days: Int, endDateKey: String? = null): List<String> {
        return (days - 1 downTo 0).map { offset -> offsetDateKey(-offset, endDateKey) }
    }

    fun currentWeekKey(): String {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        return String.format(Locale.US, "%04d-W%02d", year, week)
    }

    fun hebrewTodayFormatted(): String = hebrewDateFormatted(todayKey())

    fun hebrewDateFormatted(dateKey: String): String {
        if (dateKey.isBlank()) return "ללא תאריך"
        return try {
            val date = isoFormat.parse(dateKey) ?: return dateKey
            val cal = Calendar.getInstance().apply { time = date }
            val dayOfWeek = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SUNDAY -> "יום ראשון"
                Calendar.MONDAY -> "יום שני"
                Calendar.TUESDAY -> "יום שלישי"
                Calendar.WEDNESDAY -> "יום רביעי"
                Calendar.THURSDAY -> "יום חמישי"
                Calendar.FRIDAY -> "יום שישי"
                Calendar.SATURDAY -> "שבת"
                else -> ""
            }
            val months = arrayOf(
                "בינואר", "בפברואר", "במרץ", "באפריל", "במאי", "ביוני",
                "ביולי", "באוגוסט", "בספטמבר", "באוקטובר", "בנובמבר", "בדצמבר"
            )
            val day = cal.get(Calendar.DAY_OF_MONTH)
            val monthName = months[cal.get(Calendar.MONTH)]
            "$dayOfWeek, $day $monthName"
        } catch (_: Exception) {
            dateKey
        }
    }

    fun hebrewShortDayLabel(dateKey: String): String {
        return try {
            val date = isoFormat.parse(dateKey) ?: return dateKey.takeLast(2)
            val cal = Calendar.getInstance().apply { time = date }
            when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SUNDAY -> "א׳"
                Calendar.MONDAY -> "ב׳"
                Calendar.TUESDAY -> "ג׳"
                Calendar.WEDNESDAY -> "ד׳"
                Calendar.THURSDAY -> "ה׳"
                Calendar.FRIDAY -> "ו׳"
                Calendar.SATURDAY -> "ש׳"
                else -> ""
            }
        } catch (_: Exception) {
            dateKey.takeLast(2)
        }
    }

    fun dayOfWeekNumber(dateKey: String): Int {
        return try {
            val date = isoFormat.parse(dateKey) ?: return Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            Calendar.getInstance().apply { time = date }.get(Calendar.DAY_OF_WEEK)
        } catch (_: Exception) {
            Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        }
    }

    fun relativeDayBadgeHe(dateKey: String, todayKey: String = todayKey()): String {
        return when (dateKey) {
            "" -> "ללא תאריך"
            todayKey -> "היום"
            offsetDateKey(1, todayKey) -> "מחר"
            offsetDateKey(-1, todayKey) -> "אתמול"
            else -> hebrewDateFormatted(dateKey)
        }
    }

    fun currentGreetingHe(name: String): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val base = when (hour) {
            in 5..11 -> "בוקר טוב"
            in 12..16 -> "צהריים טובים"
            in 17..21 -> "ערב טוב"
            else -> "לילה שקט"
        }
        return if (name.isNotBlank()) "$base, $name" else base
    }

    fun parseTimeMinutes(timeStr: String?): Int? {
        if (timeStr.isNullOrBlank()) return null
        val match = Regex("^(\\d{1,2}):(\\d{2})$").find(timeStr.trim()) ?: return null
        val h = match.groupValues[1].toIntOrNull() ?: return null
        val m = match.groupValues[2].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun formatTimeMinutes(totalMinutes: Int): String {
        val normalized = ((totalMinutes % 1440) + 1440) % 1440
        return String.format(Locale.US, "%02d:%02d", normalized / 60, normalized % 60)
    }

    fun addMinutesToTime(timeStr: String, minutes: Int): String? {
        val start = parseTimeMinutes(timeStr) ?: return null
        return formatTimeMinutes(start + minutes)
    }

    fun currentMinutesOfDay(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun isValidDateKey(dateKey: String): Boolean {
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(dateKey)) return false
        return runCatching { isoFormat.parse(dateKey) != null }.getOrDefault(false)
    }

    fun epochToDateKey(epochMs: Long): String = isoFormat.format(java.util.Date(epochMs))

    fun formatDateTimeHe(epochMs: Long): String {
        val fmt = SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.US)
        return fmt.format(java.util.Date(epochMs))
    }

    fun daysBetween(startDateKey: String, endDateKey: String): Int {
        return try {
            val d1 = isoFormat.parse(startDateKey)?.time ?: return 0
            val d2 = isoFormat.parse(endDateKey)?.time ?: return 0
            ((d2 - d1) / (24L * 60L * 60L * 1000L)).toInt()
        } catch (_: Exception) {
            0
        }
    }
}

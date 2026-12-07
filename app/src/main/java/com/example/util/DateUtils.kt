package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object DateUtils {
    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayKey(): String = isoFormat.format(Calendar.getInstance().time)

    fun tomorrowKey(): String = offsetDateKey(1)

    fun offsetDateKey(daysOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return isoFormat.format(cal.time)
    }

    fun lastNDaysKeys(days: Int): List<String> {
        return (days - 1 downTo 0).map { offset -> offsetDateKey(-offset) }
    }

    fun currentWeekKey(): String {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        return String.format(Locale.US, "%04d-W%02d", year, week)
    }

    fun hebrewTodayFormatted(): String {
        val cal = Calendar.getInstance()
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
        return "$dayOfWeek, $day $monthName"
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

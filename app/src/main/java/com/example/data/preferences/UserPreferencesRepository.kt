package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "maximum_prefs")

enum class ThemeMode(val titleHe: String) {
    SYSTEM("לפי המערכת"),
    LIGHT("בהיר"),
    DARK("כהה")
}

enum class TextScaleOption(val titleHe: String, val scaleFactor: Float) {
    NORMAL("רגיל", 1.0f),
    LARGE("מוגדל", 1.15f),
    EXTRA_LARGE("גדול מאוד", 1.3f)
}

data class UserPreferences(
    val userName: String = "",
    val themeMode: ThemeMode = ThemeMode.DARK,
    val textScale: TextScaleOption = TextScaleOption.NORMAL,
    val reduceAnimations: Boolean = false,
    val dailyCheckInReminderEnabled: Boolean = false,
    val dailyCheckInHour: Int = 8,
    val dailyCheckInMinute: Int = 30,
    val dailySummaryReminderEnabled: Boolean = false,
    val dailySummaryHour: Int = 21,
    val dailySummaryMinute: Int = 0,
    val weeklySummaryReminderEnabled: Boolean = false,
    val weeklySummaryDayOfWeek: Int = 6, // Calendar.FRIDAY = 6
    val weeklySummaryHour: Int = 14,
    val weeklySummaryMinute: Int = 0
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TEXT_SCALE = stringPreferencesKey("text_scale")
        val REDUCE_ANIMATIONS = booleanPreferencesKey("reduce_animations")
        val CHECKIN_REMINDER_ENABLED = booleanPreferencesKey("checkin_reminder_enabled")
        val CHECKIN_HOUR = intPreferencesKey("checkin_hour")
        val CHECKIN_MINUTE = intPreferencesKey("checkin_minute")
        val SUMMARY_REMINDER_ENABLED = booleanPreferencesKey("summary_reminder_enabled")
        val SUMMARY_HOUR = intPreferencesKey("summary_hour")
        val SUMMARY_MINUTE = intPreferencesKey("summary_minute")
        val WEEKLY_REMINDER_ENABLED = booleanPreferencesKey("weekly_reminder_enabled")
        val WEEKLY_DAY = intPreferencesKey("weekly_day")
        val WEEKLY_HOUR = intPreferencesKey("weekly_hour")
        val WEEKLY_MINUTE = intPreferencesKey("weekly_minute")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            userName = prefs[Keys.USER_NAME].orEmpty(),
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.DARK,
            textScale = prefs[Keys.TEXT_SCALE]?.let { runCatching { TextScaleOption.valueOf(it) }.getOrNull() }
                ?: TextScaleOption.NORMAL,
            reduceAnimations = prefs[Keys.REDUCE_ANIMATIONS] ?: false,
            dailyCheckInReminderEnabled = prefs[Keys.CHECKIN_REMINDER_ENABLED] ?: false,
            dailyCheckInHour = prefs[Keys.CHECKIN_HOUR] ?: 8,
            dailyCheckInMinute = prefs[Keys.CHECKIN_MINUTE] ?: 30,
            dailySummaryReminderEnabled = prefs[Keys.SUMMARY_REMINDER_ENABLED] ?: false,
            dailySummaryHour = prefs[Keys.SUMMARY_HOUR] ?: 21,
            dailySummaryMinute = prefs[Keys.SUMMARY_MINUTE] ?: 0,
            weeklySummaryReminderEnabled = prefs[Keys.WEEKLY_REMINDER_ENABLED] ?: false,
            weeklySummaryDayOfWeek = prefs[Keys.WEEKLY_DAY] ?: 6,
            weeklySummaryHour = prefs[Keys.WEEKLY_HOUR] ?: 14,
            weeklySummaryMinute = prefs[Keys.WEEKLY_MINUTE] ?: 0
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferences.first()

    suspend fun updateUserName(name: String) {
        context.dataStore.edit { it[Keys.USER_NAME] = name.trim() }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateTextScale(scale: TextScaleOption) {
        context.dataStore.edit { it[Keys.TEXT_SCALE] = scale.name }
    }

    suspend fun updateReduceAnimations(reduce: Boolean) {
        context.dataStore.edit { it[Keys.REDUCE_ANIMATIONS] = reduce }
    }

    suspend fun updateDailyCheckInReminder(enabled: Boolean, hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.CHECKIN_REMINDER_ENABLED] = enabled
            it[Keys.CHECKIN_HOUR] = hour
            it[Keys.CHECKIN_MINUTE] = minute
        }
    }

    suspend fun updateDailySummaryReminder(enabled: Boolean, hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.SUMMARY_REMINDER_ENABLED] = enabled
            it[Keys.SUMMARY_HOUR] = hour
            it[Keys.SUMMARY_MINUTE] = minute
        }
    }

    suspend fun updateWeeklySummaryReminder(enabled: Boolean, dayOfWeek: Int, hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.WEEKLY_REMINDER_ENABLED] = enabled
            it[Keys.WEEKLY_DAY] = dayOfWeek
            it[Keys.WEEKLY_HOUR] = hour
            it[Keys.WEEKLY_MINUTE] = minute
        }
    }
}

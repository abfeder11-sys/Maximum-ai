package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CoachMode
import com.example.data.model.GrowthDomain
import com.example.data.model.MemoryCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "maximum_prefs")

enum class ThemeMode(val titleHe: String) {
    DARK("כהה"),
    SYSTEM("לפי המערכת"),
    LIGHT("בהיר")
}

enum class TextScaleOption(val titleHe: String, val scaleFactor: Float) {
    NORMAL("רגיל", 1.0f),
    LARGE("מוגדל", 1.15f),
    EXTRA_LARGE("גדול מאוד", 1.3f)
}

enum class AppLanguageOption(val titleHe: String) {
    HEBREW("עברית (RTL)"),
    BILINGUAL("עברית + מונחים באנגלית")
}

data class UserPreferences(
    val userName: String = "",
    val profileBio: String = "",
    val profilePhotoPath: String = "",
    val onboardingCompleted: Boolean = false,
    val primaryFocusDomain: String = GrowthDomain.SELF_MASTERY.name,
    val compactContextSummary: String = "",
    val themeMode: ThemeMode = ThemeMode.DARK,
    val textScale: TextScaleOption = TextScaleOption.NORMAL,
    val languageOption: AppLanguageOption = AppLanguageOption.HEBREW,
    val reduceAnimations: Boolean = false,
    val aiEnabled: Boolean = true,
    val aiMemoryAllowedCategoriesCsv: String = MemoryCategory.entries.joinToString(",") { it.name },
    val coachMode: String = CoachMode.MORNING.name,
    val dailyCheckInReminderEnabled: Boolean = false,
    val dailyCheckInHour: Int = 8,
    val dailyCheckInMinute: Int = 30,
    val dailySummaryReminderEnabled: Boolean = false,
    val dailySummaryHour: Int = 21,
    val dailySummaryMinute: Int = 0,
    val weeklySummaryReminderEnabled: Boolean = false,
    val weeklySummaryDayOfWeek: Int = 6, // Calendar.FRIDAY = 6
    val weeklySummaryHour: Int = 14,
    val weeklySummaryMinute: Int = 0,
    val habitRemindersEnabled: Boolean = false,
    val habitReminderHour: Int = 19,
    val habitReminderMinute: Int = 0,
    val challengeRemindersEnabled: Boolean = false,
    val challengeReminderHour: Int = 18,
    val challengeReminderMinute: Int = 0,
    val upcomingTaskRemindersEnabled: Boolean = true,
    val taskLeadMinutes: Int = 15,
    val personalRemindersEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = true,
    val quietStartHour: Int = 22,
    val quietStartMinute: Int = 30,
    val quietEndHour: Int = 7,
    val quietEndMinute: Int = 0,
    val maxDailyNotifications: Int = 6,
    val minimumDayActiveDate: String = "",
    // Background-resilient Focus Timer state
    val activeFocusEndEpochMs: Long = 0L,
    val activeFocusDurationMin: Int = 25,
    val activeFocusRemainingSec: Int = 25 * 60,
    val activeFocusRunning: Boolean = false,
    val activeFocusIsBreak: Boolean = false,
    val activeFocusTaskId: Long = 0L,
    val activeFocusTaskTitle: String = ""
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val PROFILE_BIO = stringPreferencesKey("profile_bio")
        val PROFILE_PHOTO_PATH = stringPreferencesKey("profile_photo_path")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val PRIMARY_FOCUS_DOMAIN = stringPreferencesKey("primary_focus_domain")
        val COMPACT_CONTEXT_SUMMARY = stringPreferencesKey("compact_context_summary")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TEXT_SCALE = stringPreferencesKey("text_scale")
        val LANGUAGE_OPTION = stringPreferencesKey("language_option")
        val REDUCE_ANIMATIONS = booleanPreferencesKey("reduce_animations")
        val AI_ENABLED = booleanPreferencesKey("ai_enabled")
        val AI_MEMORY_ALLOWED_CSV = stringPreferencesKey("ai_memory_allowed_csv")
        val COACH_MODE = stringPreferencesKey("coach_mode")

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

        val HABIT_REMINDERS_ENABLED = booleanPreferencesKey("habit_reminders_enabled")
        val HABIT_REMINDER_HOUR = intPreferencesKey("habit_reminder_hour")
        val HABIT_REMINDER_MINUTE = intPreferencesKey("habit_reminder_minute")

        val CHALLENGE_REMINDERS_ENABLED = booleanPreferencesKey("challenge_reminders_enabled")
        val CHALLENGE_REMINDER_HOUR = intPreferencesKey("challenge_reminder_hour")
        val CHALLENGE_REMINDER_MINUTE = intPreferencesKey("challenge_reminder_minute")

        val UPCOMING_TASK_REMINDERS_ENABLED = booleanPreferencesKey("upcoming_task_reminders_enabled")
        val TASK_LEAD_MINUTES = intPreferencesKey("task_lead_minutes")
        val PERSONAL_REMINDERS_ENABLED = booleanPreferencesKey("personal_reminders_enabled")

        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_START_HOUR = intPreferencesKey("quiet_start_hour")
        val QUIET_START_MINUTE = intPreferencesKey("quiet_start_minute")
        val QUIET_END_HOUR = intPreferencesKey("quiet_end_hour")
        val QUIET_END_MINUTE = intPreferencesKey("quiet_end_minute")
        val MAX_DAILY_NOTIFICATIONS = intPreferencesKey("max_daily_notifications")

        val MINIMUM_DAY_ACTIVE_DATE = stringPreferencesKey("minimum_day_active_date")

        val FOCUS_END_EPOCH_MS = longPreferencesKey("focus_end_epoch_ms")
        val FOCUS_DURATION_MIN = intPreferencesKey("focus_duration_min")
        val FOCUS_REMAINING_SEC = intPreferencesKey("focus_remaining_sec")
        val FOCUS_RUNNING = booleanPreferencesKey("focus_running")
        val FOCUS_IS_BREAK = booleanPreferencesKey("focus_is_break")
        val FOCUS_TASK_ID = longPreferencesKey("focus_task_id")
        val FOCUS_TASK_TITLE = stringPreferencesKey("focus_task_title")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            userName = prefs[Keys.USER_NAME].orEmpty(),
            profileBio = prefs[Keys.PROFILE_BIO].orEmpty(),
            profilePhotoPath = prefs[Keys.PROFILE_PHOTO_PATH].orEmpty(),
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            primaryFocusDomain = prefs[Keys.PRIMARY_FOCUS_DOMAIN] ?: GrowthDomain.SELF_MASTERY.name,
            compactContextSummary = prefs[Keys.COMPACT_CONTEXT_SUMMARY].orEmpty(),
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.DARK,
            textScale = prefs[Keys.TEXT_SCALE]?.let { runCatching { TextScaleOption.valueOf(it) }.getOrNull() }
                ?: TextScaleOption.NORMAL,
            languageOption = prefs[Keys.LANGUAGE_OPTION]?.let { runCatching { AppLanguageOption.valueOf(it) }.getOrNull() }
                ?: AppLanguageOption.HEBREW,
            reduceAnimations = prefs[Keys.REDUCE_ANIMATIONS] ?: false,
            aiEnabled = prefs[Keys.AI_ENABLED] ?: true,
            aiMemoryAllowedCategoriesCsv = prefs[Keys.AI_MEMORY_ALLOWED_CSV]
                ?: MemoryCategory.entries.joinToString(",") { it.name },
            coachMode = prefs[Keys.COACH_MODE] ?: CoachMode.MORNING.name,
            dailyCheckInReminderEnabled = prefs[Keys.CHECKIN_REMINDER_ENABLED] ?: false,
            dailyCheckInHour = prefs[Keys.CHECKIN_HOUR] ?: 8,
            dailyCheckInMinute = prefs[Keys.CHECKIN_MINUTE] ?: 30,
            dailySummaryReminderEnabled = prefs[Keys.SUMMARY_REMINDER_ENABLED] ?: false,
            dailySummaryHour = prefs[Keys.SUMMARY_HOUR] ?: 21,
            dailySummaryMinute = prefs[Keys.SUMMARY_MINUTE] ?: 0,
            weeklySummaryReminderEnabled = prefs[Keys.WEEKLY_REMINDER_ENABLED] ?: false,
            weeklySummaryDayOfWeek = prefs[Keys.WEEKLY_DAY] ?: 6,
            weeklySummaryHour = prefs[Keys.WEEKLY_HOUR] ?: 14,
            weeklySummaryMinute = prefs[Keys.WEEKLY_MINUTE] ?: 0,
            habitRemindersEnabled = prefs[Keys.HABIT_REMINDERS_ENABLED] ?: false,
            habitReminderHour = prefs[Keys.HABIT_REMINDER_HOUR] ?: 19,
            habitReminderMinute = prefs[Keys.HABIT_REMINDER_MINUTE] ?: 0,
            challengeRemindersEnabled = prefs[Keys.CHALLENGE_REMINDERS_ENABLED] ?: false,
            challengeReminderHour = prefs[Keys.CHALLENGE_REMINDER_HOUR] ?: 18,
            challengeReminderMinute = prefs[Keys.CHALLENGE_REMINDER_MINUTE] ?: 0,
            upcomingTaskRemindersEnabled = prefs[Keys.UPCOMING_TASK_REMINDERS_ENABLED] ?: true,
            taskLeadMinutes = prefs[Keys.TASK_LEAD_MINUTES] ?: 15,
            personalRemindersEnabled = prefs[Keys.PERSONAL_REMINDERS_ENABLED] ?: true,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: true,
            quietStartHour = prefs[Keys.QUIET_START_HOUR] ?: 22,
            quietStartMinute = prefs[Keys.QUIET_START_MINUTE] ?: 30,
            quietEndHour = prefs[Keys.QUIET_END_HOUR] ?: 7,
            quietEndMinute = prefs[Keys.QUIET_END_MINUTE] ?: 0,
            maxDailyNotifications = prefs[Keys.MAX_DAILY_NOTIFICATIONS] ?: 6,
            minimumDayActiveDate = prefs[Keys.MINIMUM_DAY_ACTIVE_DATE].orEmpty(),
            activeFocusEndEpochMs = prefs[Keys.FOCUS_END_EPOCH_MS] ?: 0L,
            activeFocusDurationMin = prefs[Keys.FOCUS_DURATION_MIN] ?: 25,
            activeFocusRemainingSec = prefs[Keys.FOCUS_REMAINING_SEC] ?: (25 * 60),
            activeFocusRunning = prefs[Keys.FOCUS_RUNNING] ?: false,
            activeFocusIsBreak = prefs[Keys.FOCUS_IS_BREAK] ?: false,
            activeFocusTaskId = prefs[Keys.FOCUS_TASK_ID] ?: 0L,
            activeFocusTaskTitle = prefs[Keys.FOCUS_TASK_TITLE].orEmpty()
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferences.first()

    suspend fun updateUserName(name: String) {
        context.dataStore.edit { it[Keys.USER_NAME] = name.trim() }
    }

    suspend fun updateProfileBio(bio: String) {
        context.dataStore.edit { it[Keys.PROFILE_BIO] = bio.trim() }
    }

    suspend fun updateProfilePhotoPath(path: String) {
        context.dataStore.edit { it[Keys.PROFILE_PHOTO_PATH] = path }
    }

    suspend fun completeOnboarding(
        userName: String,
        focusDomain: GrowthDomain,
        morningHour: Int,
        morningMinute: Int,
        enableMorningReminder: Boolean
    ) {
        context.dataStore.edit {
            if (userName.isNotBlank()) it[Keys.USER_NAME] = userName.trim()
            it[Keys.PRIMARY_FOCUS_DOMAIN] = focusDomain.name
            it[Keys.CHECKIN_HOUR] = morningHour
            it[Keys.CHECKIN_MINUTE] = morningMinute
            it[Keys.CHECKIN_REMINDER_ENABLED] = enableMorningReminder
            it[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun updateCompactContextSummary(summary: String) {
        context.dataStore.edit { it[Keys.COMPACT_CONTEXT_SUMMARY] = summary.trim() }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateTextScale(scale: TextScaleOption) {
        context.dataStore.edit { it[Keys.TEXT_SCALE] = scale.name }
    }

    suspend fun updateLanguageOption(option: AppLanguageOption) {
        context.dataStore.edit { it[Keys.LANGUAGE_OPTION] = option.name }
    }

    suspend fun updateReduceAnimations(reduce: Boolean) {
        context.dataStore.edit { it[Keys.REDUCE_ANIMATIONS] = reduce }
    }

    suspend fun updateAiEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AI_ENABLED] = enabled }
    }

    suspend fun updateAiMemoryAllowedCategories(categories: Set<MemoryCategory>) {
        context.dataStore.edit {
            it[Keys.AI_MEMORY_ALLOWED_CSV] = categories.joinToString(",") { cat -> cat.name }
        }
    }

    suspend fun updateCoachMode(mode: CoachMode) {
        context.dataStore.edit { it[Keys.COACH_MODE] = mode.name }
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

    suspend fun updateHabitReminder(enabled: Boolean, hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.HABIT_REMINDERS_ENABLED] = enabled
            it[Keys.HABIT_REMINDER_HOUR] = hour
            it[Keys.HABIT_REMINDER_MINUTE] = minute
        }
    }

    suspend fun updateChallengeReminder(enabled: Boolean, hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.CHALLENGE_REMINDERS_ENABLED] = enabled
            it[Keys.CHALLENGE_REMINDER_HOUR] = hour
            it[Keys.CHALLENGE_REMINDER_MINUTE] = minute
        }
    }

    suspend fun updateUpcomingTaskReminders(enabled: Boolean, leadMinutes: Int) {
        context.dataStore.edit {
            it[Keys.UPCOMING_TASK_REMINDERS_ENABLED] = enabled
            it[Keys.TASK_LEAD_MINUTES] = leadMinutes.coerceIn(5, 60)
        }
    }

    suspend fun updatePersonalRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PERSONAL_REMINDERS_ENABLED] = enabled }
    }

    suspend fun updateQuietHours(
        enabled: Boolean,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        maxDailyNotifications: Int
    ) {
        context.dataStore.edit {
            it[Keys.QUIET_HOURS_ENABLED] = enabled
            it[Keys.QUIET_START_HOUR] = startHour
            it[Keys.QUIET_START_MINUTE] = startMinute
            it[Keys.QUIET_END_HOUR] = endHour
            it[Keys.QUIET_END_MINUTE] = endMinute
            it[Keys.MAX_DAILY_NOTIFICATIONS] = maxDailyNotifications.coerceIn(1, 12)
        }
    }

    suspend fun updateMinimumDayActiveDate(dateKey: String) {
        context.dataStore.edit { it[Keys.MINIMUM_DAY_ACTIVE_DATE] = dateKey }
    }

    suspend fun saveFocusTimerState(
        endEpochMs: Long,
        durationMin: Int,
        remainingSec: Int,
        running: Boolean,
        isBreak: Boolean,
        taskId: Long?,
        taskTitle: String
    ) {
        context.dataStore.edit {
            it[Keys.FOCUS_END_EPOCH_MS] = endEpochMs
            it[Keys.FOCUS_DURATION_MIN] = durationMin
            it[Keys.FOCUS_REMAINING_SEC] = remainingSec
            it[Keys.FOCUS_RUNNING] = running
            it[Keys.FOCUS_IS_BREAK] = isBreak
            it[Keys.FOCUS_TASK_ID] = taskId ?: 0L
            it[Keys.FOCUS_TASK_TITLE] = taskTitle
        }
    }

    suspend fun clearAllPreferences() {
        context.dataStore.edit { it.clear() }
    }
}

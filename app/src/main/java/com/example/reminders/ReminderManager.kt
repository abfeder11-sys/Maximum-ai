package com.example.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

object ReminderConstants {
    const val CHANNEL_ID = "maximum_gentle_reminders"
    const val EXTRA_TYPE = "reminder_type"
    const val EXTRA_TITLE = "reminder_title"
    const val EXTRA_BODY = "reminder_body"
    const val EXTRA_TASK_ID = "reminder_task_id"

    const val TYPE_DAILY_CHECKIN = "daily_checkin"
    const val TYPE_DAILY_SUMMARY = "daily_summary"
    const val TYPE_WEEKLY_SUMMARY = "weekly_summary"
    const val TYPE_HABIT = "habit_reminder"
    const val TYPE_CHALLENGE = "challenge_reminder"
    const val TYPE_TASK = "task_reminder"
    const val TYPE_FOCUS_DONE = "focus_done"

    const val WORK_CHECKIN = "maximum_work_checkin"
    const val WORK_EVENING_SUMMARY = "maximum_work_evening_summary"
    const val WORK_WEEKLY_REVIEW = "maximum_work_weekly_review"
    const val WORK_HABIT = "maximum_work_habit"
    const val WORK_CHALLENGE = "maximum_work_challenge"
    const val WORK_FOCUS_PREFIX = "maximum_work_focus"
    const val WORK_TASK_PREFIX = "maximum_work_task_"

    private const val PREFS_RATE_LIMIT = "maximum_notification_limits"
}

object QuietHoursPolicy {
    fun isWithinQuietHours(
        currentHour: Int,
        currentMinute: Int,
        quietEnabled: Boolean,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int
    ): Boolean {
        if (!quietEnabled) return false
        val now = currentHour * 60 + currentMinute
        val start = startHour * 60 + startMinute
        val end = endHour * 60 + endMinute
        return if (start <= end) {
            now in start until end
        } else {
            now >= start || now < end
        }
    }

    fun canSendNotificationToday(context: Context, maxDaily: Int, todayKey: String = DateUtils.todayKey()): Boolean {
        val prefs = context.getSharedPreferences("maximum_notification_limits", Context.MODE_PRIVATE)
        val savedDate = prefs.getString("last_date", "")
        val count = if (savedDate == todayKey) prefs.getInt("count", 0) else 0
        return count < maxDaily.coerceAtLeast(1)
    }

    fun recordNotificationSent(context: Context, todayKey: String = DateUtils.todayKey()) {
        val prefs = context.getSharedPreferences("maximum_notification_limits", Context.MODE_PRIVATE)
        val savedDate = prefs.getString("last_date", "")
        val count = if (savedDate == todayKey) prefs.getInt("count", 0) else 0
        prefs.edit()
            .putString("last_date", todayKey)
            .putInt("count", count + 1)
            .apply()
    }
}

class MaximumReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val type = inputData.getString(ReminderConstants.EXTRA_TYPE) ?: return Result.success()
        val title = inputData.getString(ReminderConstants.EXTRA_TITLE) ?: "MAXIMUM"
        val body = inputData.getString(ReminderConstants.EXTRA_BODY) ?: ""
        val taskId = inputData.getLong(ReminderConstants.EXTRA_TASK_ID, 0L)

        val prefs = UserPreferencesRepository(applicationContext).getSnapshot()
        if (type == ReminderConstants.TYPE_WEEKLY_SUMMARY) {
            val todayDow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            if (todayDow != prefs.weeklySummaryDayOfWeek) {
                return Result.success()
            }
        }

        val cal = Calendar.getInstance()
        val isFocusComplete = type == ReminderConstants.TYPE_FOCUS_DONE
        if (!isFocusComplete) {
            val inQuiet = QuietHoursPolicy.isWithinQuietHours(
                currentHour = cal.get(Calendar.HOUR_OF_DAY),
                currentMinute = cal.get(Calendar.MINUTE),
                quietEnabled = prefs.quietHoursEnabled,
                startHour = prefs.quietStartHour,
                startMinute = prefs.quietStartMinute,
                endHour = prefs.quietEndHour,
                endMinute = prefs.quietEndMinute
            )
            if (inQuiet || !QuietHoursPolicy.canSendNotificationToday(applicationContext, prefs.maxDailyNotifications)) {
                return Result.success()
            }
        }

        ReminderScheduler.postNotification(
            context = applicationContext,
            type = type,
            title = title,
            body = body,
            notificationId = type.hashCode() + taskId.toInt()
        )
        if (!isFocusComplete) {
            QuietHoursPolicy.recordNotificationSent(applicationContext)
        }
        return Result.success()
    }
}

object ReminderScheduler {
    private const val TAG = "ReminderScheduler"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                ReminderConstants.CHANNEL_ID,
                "תזכורות עדינות — MAXIMUM",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "תזכורות לבדיקת בוקר, משימות, הרגלים, אתגרים וסיכומים"
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    fun postNotification(
        context: Context,
        type: String,
        title: String,
        body: String,
        notificationId: Int
    ) {
        ensureNotificationChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            type.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, ReminderConstants.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (se: SecurityException) {
            Log.w(TAG, "POST_NOTIFICATIONS permission not granted", se)
        }
    }

    fun scheduleAllFromPreferences(context: Context, prefs: UserPreferences) {
        ensureNotificationChannel(context)
        val wm = WorkManager.getInstance(context)

        if (prefs.dailyCheckInReminderEnabled) {
            enqueueDailyWorker(
                wm = wm,
                uniqueName = ReminderConstants.WORK_CHECKIN,
                type = ReminderConstants.TYPE_DAILY_CHECKIN,
                hour = prefs.dailyCheckInHour,
                minute = prefs.dailyCheckInMinute,
                title = "בדיקת בוקר — MAXIMUM",
                body = "איך האנרגיה שלך היום, ומה שלושת העיקריים שיקדמו אותך?"
            )
        } else {
            wm.cancelUniqueWork(ReminderConstants.WORK_CHECKIN)
        }

        if (prefs.dailySummaryReminderEnabled) {
            enqueueDailyWorker(
                wm = wm,
                uniqueName = ReminderConstants.WORK_EVENING_SUMMARY,
                type = ReminderConstants.TYPE_DAILY_SUMMARY,
                hour = prefs.dailySummaryHour,
                minute = prefs.dailySummaryMinute,
                title = "סיכום ערב — MAXIMUM",
                body = "רגע להסתכל על היום: מה עבד ומה כדאי לדייק למחר?"
            )
        } else {
            wm.cancelUniqueWork(ReminderConstants.WORK_EVENING_SUMMARY)
        }

        if (prefs.weeklySummaryReminderEnabled) {
            enqueueDailyWorker(
                wm = wm,
                uniqueName = ReminderConstants.WORK_WEEKLY_REVIEW,
                type = ReminderConstants.TYPE_WEEKLY_SUMMARY,
                hour = prefs.weeklySummaryHour,
                minute = prefs.weeklySummaryMinute,
                title = "סקירה שבועית — MAXIMUM",
                body = "כמה דקות לסקור את השבוע בלי שיפוטיות, בתנועה קדימה."
            )
        } else {
            wm.cancelUniqueWork(ReminderConstants.WORK_WEEKLY_REVIEW)
        }

        if (prefs.habitRemindersEnabled) {
            enqueueDailyWorker(
                wm = wm,
                uniqueName = ReminderConstants.WORK_HABIT,
                type = ReminderConstants.TYPE_HABIT,
                hour = prefs.habitReminderHour,
                minute = prefs.habitReminderMinute,
                title = "תזכורת הרגלים",
                body = "דקה אחת לסמן את ההרגלים שלך היום ולשמור על המומנטום."
            )
        } else {
            wm.cancelUniqueWork(ReminderConstants.WORK_HABIT)
        }

        if (prefs.challengeRemindersEnabled) {
            enqueueDailyWorker(
                wm = wm,
                uniqueName = ReminderConstants.WORK_CHALLENGE,
                type = ReminderConstants.TYPE_CHALLENGE,
                hour = prefs.challengeReminderHour,
                minute = prefs.challengeReminderMinute,
                title = "אתגר יומי פעיל",
                body = "זכור לבדוק את התקדמות האתגר שלך להיום."
            )
        } else {
            wm.cancelUniqueWork(ReminderConstants.WORK_CHALLENGE)
        }
    }

    fun scheduleTaskReminder(context: Context, taskId: Long, taskTitle: String, hour: Int, minute: Int) {
        ensureNotificationChannel(context)
        val delayMs = computeDelayUntilNextOccurrence(hour, minute)
        val data = Data.Builder()
            .putString(ReminderConstants.EXTRA_TYPE, ReminderConstants.TYPE_TASK)
            .putString(ReminderConstants.EXTRA_TITLE, "תזכורת למשימה")
            .putString(ReminderConstants.EXTRA_BODY, taskTitle)
            .putLong(ReminderConstants.EXTRA_TASK_ID, taskId)
            .build()

        val request = OneTimeWorkRequestBuilder<MaximumReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "${ReminderConstants.WORK_TASK_PREFIX}$taskId",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun scheduleFocusTimerCompletion(context: Context, durationMinutes: Int, taskTitle: String, isBreak: Boolean) {
        ensureNotificationChannel(context)
        val data = Data.Builder()
            .putString(ReminderConstants.EXTRA_TYPE, ReminderConstants.TYPE_FOCUS_DONE)
            .putString(
                ReminderConstants.EXTRA_TITLE,
                if (isBreak) "ההפסקה הסתיימה" else "סשן המיקוד הושלם!"
            )
            .putString(
                ReminderConstants.EXTRA_BODY,
                if (isBreak) "מוכן לחזור לצעד הבא?" else if (taskTitle.isNotBlank()) "השלמת $durationMinutes דקות על: $taskTitle" else "השלמת $durationMinutes דקות של מיקוד."
            )
            .putLong(ReminderConstants.EXTRA_TASK_ID, 999L)
            .build()

        val request = OneTimeWorkRequestBuilder<MaximumReminderWorker>()
            .setInitialDelay(durationMinutes.toLong(), TimeUnit.MINUTES)
            .setInputData(data)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            ReminderConstants.WORK_FOCUS_PREFIX,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelFocusTimerCompletion(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(ReminderConstants.WORK_FOCUS_PREFIX)
    }

    private fun enqueueDailyWorker(
        wm: WorkManager,
        uniqueName: String,
        type: String,
        hour: Int,
        minute: Int,
        title: String,
        body: String
    ) {
        val delayMs = computeDelayUntilNextOccurrence(hour, minute)
        val data = Data.Builder()
            .putString(ReminderConstants.EXTRA_TYPE, type)
            .putString(ReminderConstants.EXTRA_TITLE, title)
            .putString(ReminderConstants.EXTRA_BODY, body)
            .putLong(ReminderConstants.EXTRA_TASK_ID, 0L)
            .build()

        val request = PeriodicWorkRequestBuilder<MaximumReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .build()

        wm.enqueueUniquePeriodicWork(
            uniqueName,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun computeDelayUntilNextOccurrence(hour: Int, minute: Int, nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= nowMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return (cal.timeInMillis - nowMillis).coerceAtLeast(1_000L)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra(ReminderConstants.EXTRA_TYPE) ?: return
        val title = intent.getStringExtra(ReminderConstants.EXTRA_TITLE) ?: "MAXIMUM"
        val body = intent.getStringExtra(ReminderConstants.EXTRA_BODY) ?: ""
        val taskId = intent.getLongExtra(ReminderConstants.EXTRA_TASK_ID, 0L)
        ReminderScheduler.postNotification(context, type, title, body, type.hashCode() + taskId.toInt())
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(context).getSnapshot()
                ReminderScheduler.scheduleAllFromPreferences(context, prefs)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

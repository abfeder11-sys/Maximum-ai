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
import com.example.data.local.MaximumDatabase
import com.example.data.local.PersonalReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.model.DayOfWeekHe
import com.example.data.model.TaskStatus
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

object ReminderConstants {
    const val CHANNEL_ID = "maximum_gentle_reminders"
    const val EXTRA_TYPE = "reminder_type"
    const val EXTRA_TITLE = "reminder_title"
    const val EXTRA_BODY = "reminder_body"
    const val EXTRA_TASK_ID = "reminder_task_id"
    const val EXTRA_TARGET_ROUTE = "reminder_target_route"
    const val EXTRA_DAYS_CSV = "reminder_days_csv"

    const val TYPE_DAILY_CHECKIN = "daily_checkin"
    const val TYPE_DAILY_SUMMARY = "daily_summary"
    const val TYPE_WEEKLY_SUMMARY = "weekly_summary"
    const val TYPE_HABIT = "habit_reminder"
    const val TYPE_CHALLENGE = "challenge_reminder"
    const val TYPE_TASK = "task_reminder"
    const val TYPE_PERSONAL = "personal_reminder"
    const val TYPE_FOCUS_DONE = "focus_done"

    const val WORK_CHECKIN = "maximum_work_checkin"
    const val WORK_EVENING_SUMMARY = "maximum_work_evening_summary"
    const val WORK_WEEKLY_REVIEW = "maximum_work_weekly_review"
    const val WORK_HABIT = "maximum_work_habit"
    const val WORK_CHALLENGE = "maximum_work_challenge"
    const val WORK_FOCUS_PREFIX = "maximum_work_focus"
    const val WORK_TASK_PREFIX = "maximum_work_task_"
    const val WORK_PERSONAL_PREFIX = "maximum_work_personal_"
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
        val targetRoute = inputData.getString(ReminderConstants.EXTRA_TARGET_ROUTE)
        val daysCsv = inputData.getString(ReminderConstants.EXTRA_DAYS_CSV)

        val prefs = UserPreferencesRepository(applicationContext).getSnapshot()
        if (type == ReminderConstants.TYPE_WEEKLY_SUMMARY) {
            val todayDow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            if (todayDow != prefs.weeklySummaryDayOfWeek) {
                return Result.success()
            }
        }

        if (!daysCsv.isNullOrBlank()) {
            val todayDow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            val allowedDays = DayOfWeekHe.parseCsv(daysCsv)
            if (todayDow !in allowedDays) {
                return Result.success()
            }
        }

        val cal = Calendar.getInstance()
        val isFocusComplete = type == ReminderConstants.TYPE_FOCUS_DONE
        val isTaskOrPersonal = type == ReminderConstants.TYPE_TASK || type == ReminderConstants.TYPE_PERSONAL
        if (!isFocusComplete) {
            val inQuiet = !isTaskOrPersonal && QuietHoursPolicy.isWithinQuietHours(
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
            notificationId = (type.hashCode() * 31) + taskId.toInt(),
            targetRoute = targetRoute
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
                "תזכורות ופעילויות — MAXIMUM",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "התראות לפעילויות מתוכננות, הרגלים, אתגרים, תזכורות אישיות וסקירת סוף יום"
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
        notificationId: Int,
        targetRoute: String? = null
    ) {
        ensureNotificationChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!targetRoute.isNullOrBlank()) {
                putExtra(ReminderConstants.EXTRA_TARGET_ROUTE, targetRoute)
            }
        }
        val contentPi = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, ReminderConstants.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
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

    private fun getWorkManagerOrNull(context: Context): WorkManager? {
        return try {
            WorkManager.getInstance(context)
        } catch (_: IllegalStateException) {
            try {
                WorkManager.initialize(
                    context.applicationContext,
                    androidx.work.Configuration.Builder().build()
                )
                WorkManager.getInstance(context)
            } catch (t: Throwable) {
                Log.w(TAG, "WorkManager unavailable: ${t.message}")
                null
            }
        }
    }

    fun scheduleAllFromPreferences(context: Context, prefs: UserPreferences) {
        ensureNotificationChannel(context)
        val wm = getWorkManagerOrNull(context) ?: return

        if (prefs.dailyCheckInReminderEnabled) {
            enqueueDailyWorker(
                wm = wm,
                uniqueName = ReminderConstants.WORK_CHECKIN,
                type = ReminderConstants.TYPE_DAILY_CHECKIN,
                hour = prefs.dailyCheckInHour,
                minute = prefs.dailyCheckInMinute,
                title = "בדיקת בוקר — MAXIMUM",
                body = "איך האנרגיה שלך היום, ומה הצעד החשוב ביותר בציר הזמן?",
                targetRoute = "home"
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
                title = "סקירת סוף יום — MAXIMUM",
                body = "בדוק מה הושלם והחלט בנחת מה להעביר או לסגור להיום.",
                targetRoute = "day_review"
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
                body = "כמה דקות לסקור את המגמות, ההרגלים והמטרות שלך לשבוע הקרוב.",
                targetRoute = "performance"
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
                title = "תזכורת הרגלים יומית",
                body = "דקה אחת לסמן את ההרגלים שלך היום ולשמור על הרצף.",
                targetRoute = "performance"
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
                title = "אתגר פעיל — MAXIMUM",
                body = "זכור לבדוק ולסמן את ההתקדמות באתגר הפעיל שלך היום.",
                targetRoute = "goals"
            )
        } else {
            wm.cancelUniqueWork(ReminderConstants.WORK_CHALLENGE)
        }
    }

    fun syncTaskUpcomingReminders(context: Context, tasks: List<TaskEntity>, prefs: UserPreferences) {
        val wm = getWorkManagerOrNull(context) ?: return
        val nowMs = System.currentTimeMillis()
        tasks.forEach { task ->
            val workName = "${ReminderConstants.WORK_TASK_PREFIX}${task.id}"
            if (!prefs.upcomingTaskRemindersEnabled ||
                task.resolvedStatus != TaskStatus.OPEN ||
                task.scheduledDate.isBlank()
            ) {
                wm.cancelUniqueWork(workName)
                return@forEach
            }

            val triggerAtMs = computeTaskTriggerEpoch(task, prefs.taskLeadMinutes)
            if (triggerAtMs == null || triggerAtMs <= nowMs) {
                wm.cancelUniqueWork(workName)
                return@forEach
            }

            val delayMs = (triggerAtMs - nowMs).coerceAtLeast(1_000L)
            val timeLabel = task.scheduledTime ?: task.reminderTime ?: ""
            val body = if (!task.reminderTime.isNullOrBlank()) {
                "${task.title} (${task.reminderTime})"
            } else {
                "בעוד ${prefs.taskLeadMinutes} דקות ($timeLabel): ${task.title}"
            }
            val data = Data.Builder()
                .putString(ReminderConstants.EXTRA_TYPE, ReminderConstants.TYPE_TASK)
                .putString(ReminderConstants.EXTRA_TITLE, "פעילות קרובה — MAXIMUM")
                .putString(ReminderConstants.EXTRA_BODY, body)
                .putLong(ReminderConstants.EXTRA_TASK_ID, task.id)
                .putString(ReminderConstants.EXTRA_TARGET_ROUTE, "home")
                .build()

            val request = OneTimeWorkRequestBuilder<MaximumReminderWorker>()
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .setInputData(data)
                .build()

            wm.enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, request)
        }
    }

    fun cancelTaskReminder(context: Context, taskId: Long) {
        getWorkManagerOrNull(context)?.cancelUniqueWork("${ReminderConstants.WORK_TASK_PREFIX}$taskId")
    }

    fun syncPersonalReminders(context: Context, reminders: List<PersonalReminderEntity>, prefs: UserPreferences) {
        val wm = getWorkManagerOrNull(context) ?: return
        reminders.forEach { reminder ->
            val uniqueName = "${ReminderConstants.WORK_PERSONAL_PREFIX}${reminder.id}"
            if (!prefs.personalRemindersEnabled || !reminder.isEnabled) {
                wm.cancelUniqueWork(uniqueName)
                return@forEach
            }
            enqueueDailyWorker(
                wm = wm,
                uniqueName = uniqueName,
                type = ReminderConstants.TYPE_PERSONAL,
                hour = reminder.hour,
                minute = reminder.minute,
                title = reminder.title.ifBlank { "תזכורת אישית" },
                body = reminder.note.ifBlank { "תזכורת שהגדרת ב-MAXIMUM" },
                targetRoute = "home",
                taskId = reminder.id,
                daysCsv = reminder.daysCsv
            )
        }
    }

    fun cancelPersonalReminder(context: Context, reminderId: Long) {
        getWorkManagerOrNull(context)?.cancelUniqueWork("${ReminderConstants.WORK_PERSONAL_PREFIX}$reminderId")
    }

    fun scheduleTaskReminder(context: Context, taskId: Long, taskTitle: String, hour: Int, minute: Int) {
        ensureNotificationChannel(context)
        val delayMs = computeDelayUntilNextOccurrence(hour, minute)
        val data = Data.Builder()
            .putString(ReminderConstants.EXTRA_TYPE, ReminderConstants.TYPE_TASK)
            .putString(ReminderConstants.EXTRA_TITLE, "תזכורת למשימה")
            .putString(ReminderConstants.EXTRA_BODY, taskTitle)
            .putLong(ReminderConstants.EXTRA_TASK_ID, taskId)
            .putString(ReminderConstants.EXTRA_TARGET_ROUTE, "home")
            .build()

        val request = OneTimeWorkRequestBuilder<MaximumReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .build()

        getWorkManagerOrNull(context)?.enqueueUniqueWork(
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
            .putString(ReminderConstants.EXTRA_TARGET_ROUTE, "focus")
            .build()

        val request = OneTimeWorkRequestBuilder<MaximumReminderWorker>()
            .setInitialDelay(durationMinutes.toLong(), TimeUnit.MINUTES)
            .setInputData(data)
            .build()

        getWorkManagerOrNull(context)?.enqueueUniqueWork(
            ReminderConstants.WORK_FOCUS_PREFIX,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelFocusTimerCompletion(context: Context) {
        getWorkManagerOrNull(context)?.cancelUniqueWork(ReminderConstants.WORK_FOCUS_PREFIX)
    }

    private fun computeTaskTriggerEpoch(task: TaskEntity, leadMinutes: Int): Long? {
        if (!DateUtils.isValidDateKey(task.scheduledDate)) return null
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = runCatching { fmt.parse(task.scheduledDate) }.getOrNull() ?: return null
        val explicitReminderMin = DateUtils.parseTimeMinutes(task.reminderTime)
        val scheduledMin = DateUtils.parseTimeMinutes(task.scheduledTime)
        val targetMin = when {
            explicitReminderMin != null -> explicitReminderMin
            scheduledMin != null -> (scheduledMin - leadMinutes).coerceAtLeast(0)
            else -> return null
        }
        val cal = Calendar.getInstance().apply {
            time = date
            set(Calendar.HOUR_OF_DAY, targetMin / 60)
            set(Calendar.MINUTE, targetMin % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun enqueueDailyWorker(
        wm: WorkManager,
        uniqueName: String,
        type: String,
        hour: Int,
        minute: Int,
        title: String,
        body: String,
        targetRoute: String? = null,
        taskId: Long = 0L,
        daysCsv: String? = null
    ) {
        val delayMs = computeDelayUntilNextOccurrence(hour, minute)
        val data = Data.Builder()
            .putString(ReminderConstants.EXTRA_TYPE, type)
            .putString(ReminderConstants.EXTRA_TITLE, title)
            .putString(ReminderConstants.EXTRA_BODY, body)
            .putLong(ReminderConstants.EXTRA_TASK_ID, taskId)
            .apply {
                if (!targetRoute.isNullOrBlank()) putString(ReminderConstants.EXTRA_TARGET_ROUTE, targetRoute)
                if (!daysCsv.isNullOrBlank()) putString(ReminderConstants.EXTRA_DAYS_CSV, daysCsv)
            }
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
        val targetRoute = intent.getStringExtra(ReminderConstants.EXTRA_TARGET_ROUTE)
        ReminderScheduler.postNotification(context, type, title, body, type.hashCode() + taskId.toInt(), targetRoute)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(context).getSnapshot()
                ReminderScheduler.scheduleAllFromPreferences(context, prefs)
                val db = MaximumDatabase.getInstance(context)
                val tasks = db.taskDao().getAllTasksOnce()
                val personal = db.personalReminderDao().getAllRemindersOnce()
                ReminderScheduler.syncTaskUpcomingReminders(context, tasks, prefs)
                ReminderScheduler.syncPersonalReminders(context, personal, prefs)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

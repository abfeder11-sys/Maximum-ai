package com.example.reminders

import android.app.AlarmManager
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
import com.example.MainActivity
import com.example.R
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

object ReminderConstants {
    const val CHANNEL_ID = "maximum_gentle_reminders"
    const val EXTRA_TYPE = "reminder_type"
    const val EXTRA_TITLE = "reminder_title"
    const val EXTRA_BODY = "reminder_body"
    const val EXTRA_TASK_ID = "reminder_task_id"

    const val TYPE_DAILY_CHECKIN = "daily_checkin"
    const val TYPE_DAILY_SUMMARY = "daily_summary"
    const val TYPE_WEEKLY_SUMMARY = "weekly_summary"
    const val TYPE_TASK = "task_reminder"

    const val REQ_DAILY_CHECKIN = 1001
    const val REQ_DAILY_SUMMARY = 1002
    const val REQ_WEEKLY_SUMMARY = 1003
    const val REQ_TASK_BASE = 2000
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
                description = "תזכורות לבדיקת מצב יומית, סיכום יום, סיכום שבועי ומשימות"
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    fun scheduleAllFromPreferences(
        context: Context,
        checkInEnabled: Boolean,
        checkInHour: Int,
        checkInMinute: Int,
        summaryEnabled: Boolean,
        summaryHour: Int,
        summaryMinute: Int,
        weeklyEnabled: Boolean,
        weeklyDay: Int,
        weeklyHour: Int,
        weeklyMinute: Int
    ) {
        ensureNotificationChannel(context)
        if (checkInEnabled) {
            scheduleDailyReminder(
                context = context,
                requestCode = ReminderConstants.REQ_DAILY_CHECKIN,
                type = ReminderConstants.TYPE_DAILY_CHECKIN,
                hour = checkInHour,
                minute = checkInMinute,
                title = "בדיקת מצב יומית",
                body = "איך האנרגיה שלך היום, ומה צעד אחד שחשוב לקדם?"
            )
        } else {
            cancelReminder(context, ReminderConstants.REQ_DAILY_CHECKIN)
        }

        if (summaryEnabled) {
            scheduleDailyReminder(
                context = context,
                requestCode = ReminderConstants.REQ_DAILY_SUMMARY,
                type = ReminderConstants.TYPE_DAILY_SUMMARY,
                hour = summaryHour,
                minute = summaryMinute,
                title = "רגע לסיכום היום",
                body = "מה עבד היום ומה שווה לשנות בעדינות מחר?"
            )
        } else {
            cancelReminder(context, ReminderConstants.REQ_DAILY_SUMMARY)
        }

        if (weeklyEnabled) {
            scheduleWeeklyReminder(
                context = context,
                dayOfWeek = weeklyDay,
                hour = weeklyHour,
                minute = weeklyMinute
            )
        } else {
            cancelReminder(context, ReminderConstants.REQ_WEEKLY_SUMMARY)
        }
    }

    fun scheduleDailyReminder(
        context: Context,
        requestCode: Int,
        type: String,
        hour: Int,
        minute: Int,
        title: String,
        body: String
    ) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        scheduleAlarm(context, requestCode, cal.timeInMillis, type, title, body, 0L)
    }

    fun scheduleWeeklyReminder(
        context: Context,
        dayOfWeek: Int,
        hour: Int,
        minute: Int
    ) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, dayOfWeek.coerceIn(Calendar.SUNDAY, Calendar.SATURDAY))
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.WEEK_OF_YEAR, 1)
            }
        }
        scheduleAlarm(
            context = context,
            requestCode = ReminderConstants.REQ_WEEKLY_SUMMARY,
            triggerAtMillis = cal.timeInMillis,
            type = ReminderConstants.TYPE_WEEKLY_SUMMARY,
            title = "סיכום שבועי ב-MAXIMUM",
            body = "כמה דקות להסתכל על השבוע שעבר — בלי שיפוטיות, בתנועה קדימה.",
            taskId = 0L
        )
    }

    fun scheduleTaskReminder(context: Context, taskId: Long, taskTitle: String, hour: Int, minute: Int) {
        ensureNotificationChannel(context)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val reqCode = ReminderConstants.REQ_TASK_BASE + (taskId.toInt() and 0x0FFF)
        scheduleAlarm(
            context = context,
            requestCode = reqCode,
            triggerAtMillis = cal.timeInMillis,
            type = ReminderConstants.TYPE_TASK,
            title = "תזכורת למשימה",
            body = taskTitle,
            taskId = taskId
        )
    }

    private fun scheduleAlarm(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        type: String,
        title: String,
        body: String,
        taskId: Long
    ) {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                putExtra(ReminderConstants.EXTRA_TYPE, type)
                putExtra(ReminderConstants.EXTRA_TITLE, title)
                putExtra(ReminderConstants.EXTRA_BODY, body)
                putExtra(ReminderConstants.EXTRA_TASK_ID, taskId)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to schedule alarm", e)
        }
    }

    fun cancelReminder(context: Context, requestCode: Int) {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, ReminderReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                am.cancel(pi)
                pi.cancel()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to cancel alarm", e)
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra(ReminderConstants.EXTRA_TYPE) ?: return
        val title = intent.getStringExtra(ReminderConstants.EXTRA_TITLE) ?: "MAXIMUM"
        val body = intent.getStringExtra(ReminderConstants.EXTRA_BODY) ?: ""
        val taskId = intent.getLongExtra(ReminderConstants.EXTRA_TASK_ID, 0L)

        ReminderScheduler.ensureNotificationChannel(context)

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
            NotificationManagerCompat.from(context).notify(
                (type.hashCode() + taskId.toInt()),
                notification
            )
        } catch (se: SecurityException) {
            Log.w("ReminderReceiver", "POST_NOTIFICATIONS permission not granted", se)
        }

        // Reschedule recurring daily/weekly reminders cleanly
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(context).getSnapshot()
                ReminderScheduler.scheduleAllFromPreferences(
                    context = context,
                    checkInEnabled = prefs.dailyCheckInReminderEnabled,
                    checkInHour = prefs.dailyCheckInHour,
                    checkInMinute = prefs.dailyCheckInMinute,
                    summaryEnabled = prefs.dailySummaryReminderEnabled,
                    summaryHour = prefs.dailySummaryHour,
                    summaryMinute = prefs.dailySummaryMinute,
                    weeklyEnabled = prefs.weeklySummaryReminderEnabled,
                    weeklyDay = prefs.weeklySummaryDayOfWeek,
                    weeklyHour = prefs.weeklySummaryHour,
                    weeklyMinute = prefs.weeklySummaryMinute
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(context).getSnapshot()
                ReminderScheduler.scheduleAllFromPreferences(
                    context = context,
                    checkInEnabled = prefs.dailyCheckInReminderEnabled,
                    checkInHour = prefs.dailyCheckInHour,
                    checkInMinute = prefs.dailyCheckInMinute,
                    summaryEnabled = prefs.dailySummaryReminderEnabled,
                    summaryHour = prefs.dailySummaryHour,
                    summaryMinute = prefs.dailySummaryMinute,
                    weeklyEnabled = prefs.weeklySummaryReminderEnabled,
                    weeklyDay = prefs.weeklySummaryDayOfWeek,
                    weeklyHour = prefs.weeklySummaryHour,
                    weeklyMinute = prefs.weeklySummaryMinute
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}

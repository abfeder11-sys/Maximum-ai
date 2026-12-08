package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.ai.AppCheckProviderStatus
import com.example.ai.MaximumAiService
import com.example.ai.diagnoseFirebaseConfig
import com.example.data.preferences.AppLanguageOption
import com.example.data.preferences.TextScaleOption
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.repository.BackupPreview
import com.example.ui.AiTestState
import com.example.ui.theme.MaxEmerald
import com.example.ui.theme.MaxLime
import com.example.ui.theme.MaxOnLime
import com.example.ui.theme.MaxSkyBlue
import com.example.ui.theme.MaxWarning
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    firebaseInitialized: Boolean,
    appCheckStatus: AppCheckProviderStatus,
    appCheckLastError: String?,
    aiTestState: AiTestState,
    onThemeChange: (ThemeMode) -> Unit,
    onTextScaleChange: (TextScaleOption) -> Unit,
    onLanguageChange: (AppLanguageOption) -> Unit,
    onReduceAnimationsChange: (Boolean) -> Unit,
    onAiEnabledChange: (Boolean) -> Unit,
    onTestAiConnection: () -> Unit,
    onResetAiTestState: () -> Unit,
    onUpdateUpcomingTaskReminders: (Boolean, Int) -> Unit,
    onUpdatePersonalRemindersEnabled: (Boolean) -> Unit,
    onUpdateCheckInReminder: (Boolean, Int, Int) -> Unit,
    onUpdateSummaryReminder: (Boolean, Int, Int) -> Unit,
    onUpdateWeeklyReminder: (Boolean, Int, Int, Int) -> Unit,
    onUpdateHabitReminder: (Boolean, Int, Int) -> Unit,
    onUpdateChallengeReminder: (Boolean, Int, Int) -> Unit,
    onUpdateQuietHours: (Boolean, Int, Int, Int, Int, Int) -> Unit,
    onExportJson: suspend () -> String,
    onInspectBackupJson: (String) -> Result<BackupPreview>,
    onConfirmImportJson: (String) -> Unit,
    onClearAllData: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val diagnostics = remember(aiTestState, firebaseInitialized) { diagnoseFirebaseConfig(context) }
    var copiedDebugToken by remember { mutableStateOf(false) }

    var pendingReminderAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingBackupPayload by remember { mutableStateOf<Pair<String, BackupPreview>?>(null) }
    var invalidBackupError by remember { mutableStateOf<String?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) pendingReminderAction?.invoke()
        pendingReminderAction = null
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) action() else {
                pendingReminderAction = action
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            action()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onExportJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!text.isNullOrBlank()) {
                onInspectBackupJson(text).fold(
                    onSuccess = { preview -> pendingBackupPayload = text to preview },
                    onFailure = { err -> invalidBackupError = err.localizedMessage ?: "קובץ גיבוי לא תקין" }
                )
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "חזרה")
                }
                Text("הגדרות ופרטיות", style = MaterialTheme.typography.headlineMedium)
            }
        }

        // 1. Appearance & Language
        item {
            SettingsCard(title = "תצוגה ושפה") {
                Text("ערכת נושא", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = preferences.themeMode == mode,
                            onClick = { onThemeChange(mode) },
                            label = { Text(mode.titleHe) }
                        )
                    }
                }
                Text("גודל טקסט", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextScaleOption.entries.forEach { scale ->
                        FilterChip(
                            selected = preferences.textScale == scale,
                            onClick = { onTextScaleChange(scale) },
                            label = { Text(scale.titleHe) }
                        )
                    }
                }
                Text("שפה וכיוון פריסה", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppLanguageOption.entries.forEach { opt ->
                        FilterChip(
                            selected = preferences.languageOption == opt,
                            onClick = { onLanguageChange(opt) },
                            label = { Text(opt.titleHe) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("הפחתת אנימציות", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = preferences.reduceAnimations, onCheckedChange = onReduceAnimationsChange)
                }
            }
        }

        // 2. Notifications, Upcoming Task Lead Time & Quiet Hours
        item {
            SettingsCard(title = "התראות, משימות ושעות שקט") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("התראה לפני פעילות בציר הזמן", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "קבל התראה לפני שעת התחלה של משימה (${preferences.taskLeadMinutes} דק׳ לפני)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.upcomingTaskRemindersEnabled,
                        onCheckedChange = { en ->
                            if (en) runWithNotificationPermission {
                                onUpdateUpcomingTaskReminders(true, preferences.taskLeadMinutes)
                            } else onUpdateUpcomingTaskReminders(false, preferences.taskLeadMinutes)
                        }
                    )
                }
                if (preferences.upcomingTaskRemindersEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(5, 10, 15, 30).forEach { mins ->
                            FilterChip(
                                selected = preferences.taskLeadMinutes == mins,
                                onClick = { onUpdateUpcomingTaskReminders(true, mins) },
                                label = { Text("$mins דק׳") }
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("תזכורות אישיות מותאמות", style = MaterialTheme.typography.bodyLarge)
                        Text("מופעלות מהמסך 'אני'", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = preferences.personalRemindersEnabled,
                        onCheckedChange = { en ->
                            if (en) runWithNotificationPermission { onUpdatePersonalRemindersEnabled(true) }
                            else onUpdatePersonalRemindersEnabled(false)
                        }
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                ReminderRow(
                    title = "צ׳ק-אין בוקר",
                    timeLabel = fmtTime(preferences.dailyCheckInHour, preferences.dailyCheckInMinute),
                    checked = preferences.dailyCheckInReminderEnabled,
                    onToggle = { en ->
                        if (en) runWithNotificationPermission {
                            onUpdateCheckInReminder(true, preferences.dailyCheckInHour, preferences.dailyCheckInMinute)
                        } else onUpdateCheckInReminder(false, preferences.dailyCheckInHour, preferences.dailyCheckInMinute)
                    },
                    onCycleHour = {
                        onUpdateCheckInReminder(preferences.dailyCheckInReminderEnabled, (preferences.dailyCheckInHour + 1) % 24, preferences.dailyCheckInMinute)
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ReminderRow(
                    title = "סקירת סוף יום (ערב)",
                    timeLabel = fmtTime(preferences.dailySummaryHour, preferences.dailySummaryMinute),
                    checked = preferences.dailySummaryReminderEnabled,
                    onToggle = { en ->
                        if (en) runWithNotificationPermission {
                            onUpdateSummaryReminder(true, preferences.dailySummaryHour, preferences.dailySummaryMinute)
                        } else onUpdateSummaryReminder(false, preferences.dailySummaryHour, preferences.dailySummaryMinute)
                    },
                    onCycleHour = {
                        onUpdateSummaryReminder(preferences.dailySummaryReminderEnabled, (preferences.dailySummaryHour + 1) % 24, preferences.dailySummaryMinute)
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ReminderRow(
                    title = "תזכורת הרגלים",
                    timeLabel = fmtTime(preferences.habitReminderHour, preferences.habitReminderMinute),
                    checked = preferences.habitRemindersEnabled,
                    onToggle = { en ->
                        if (en) runWithNotificationPermission {
                            onUpdateHabitReminder(true, preferences.habitReminderHour, preferences.habitReminderMinute)
                        } else onUpdateHabitReminder(false, preferences.habitReminderHour, preferences.habitReminderMinute)
                    },
                    onCycleHour = {
                        onUpdateHabitReminder(preferences.habitRemindersEnabled, (preferences.habitReminderHour + 1) % 24, preferences.habitReminderMinute)
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ReminderRow(
                    title = "תזכורת אתגרים",
                    timeLabel = fmtTime(preferences.challengeReminderHour, preferences.challengeReminderMinute),
                    checked = preferences.challengeRemindersEnabled,
                    onToggle = { en ->
                        if (en) runWithNotificationPermission {
                            onUpdateChallengeReminder(true, preferences.challengeReminderHour, preferences.challengeReminderMinute)
                        } else onUpdateChallengeReminder(false, preferences.challengeReminderHour, preferences.challengeReminderMinute)
                    },
                    onCycleHour = {
                        onUpdateChallengeReminder(preferences.challengeRemindersEnabled, (preferences.challengeReminderHour + 1) % 24, preferences.challengeReminderMinute)
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ReminderRow(
                    title = "סקירה שבועית (יום ו׳)",
                    timeLabel = fmtTime(preferences.weeklySummaryHour, preferences.weeklySummaryMinute),
                    checked = preferences.weeklySummaryReminderEnabled,
                    onToggle = { en ->
                        if (en) runWithNotificationPermission {
                            onUpdateWeeklyReminder(true, preferences.weeklySummaryDayOfWeek, preferences.weeklySummaryHour, preferences.weeklySummaryMinute)
                        } else onUpdateWeeklyReminder(false, preferences.weeklySummaryDayOfWeek, preferences.weeklySummaryHour, preferences.weeklySummaryMinute)
                    },
                    onCycleHour = {
                        onUpdateWeeklyReminder(preferences.weeklySummaryReminderEnabled, preferences.weeklySummaryDayOfWeek, (preferences.weeklySummaryHour + 1) % 24, preferences.weeklySummaryMinute)
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("שעות שקט והגבלת עומס", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${fmtTime(preferences.quietStartHour, preferences.quietStartMinute)}–${fmtTime(preferences.quietEndHour, preferences.quietEndMinute)} · עד ${preferences.maxDailyNotifications} ליום",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.quietHoursEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateQuietHours(
                                enabled,
                                preferences.quietStartHour,
                                preferences.quietStartMinute,
                                preferences.quietEndHour,
                                preferences.quietEndMinute,
                                preferences.maxDailyNotifications
                            )
                        }
                    )
                }
            }
        }

        // 3. AI, Privacy, Firebase & App Check Status
        item {
            SettingsCard(title = "פרטיות, AI ו-Firebase App Check") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("אפשר מאמן AI (Gemini)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "רק נתוני מטרות, משימות, הרגלים וקטגוריות הזיכרון שבחרת נשלחים בעת בקשה.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = preferences.aiEnabled, onCheckedChange = onAiEnabledChange)
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Rounded.Security,
                        contentDescription = null,
                        tint = if (firebaseInitialized) MaxEmerald else MaxWarning,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Firebase: ${if (firebaseInitialized) "מאותחל" else "לא אותחל"} · App Check: ${appCheckStatus.name}",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = if (BuildConfig.DEBUG) "מצב Debug — Debug App Check פעיל" else "מצב Release — Play Integrity פעיל",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "פרויקט: ${diagnostics.projectId ?: "חסר"} · חבילה: ${diagnostics.packageName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "מודלים: ${MaximumAiService.PRIMARY_MODEL} (גיבוי: ${MaximumAiService.FALLBACK_MODEL})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (BuildConfig.DEBUG) {
                            val tokenSecret = diagnostics.debugTokenSecret
                            if (!tokenSecret.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Debug Token: $tokenSecret",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaxSkyBlue,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(tokenSecret))
                                            copiedDebugToken = true
                                        },
                                        modifier = Modifier.testTag("copy_debug_token_button")
                                    ) {
                                        Text(if (copiedDebugToken) "הועתק" else "העתק")
                                    }
                                }
                            } else {
                                Text(
                                    text = "Debug Token ייווצר במכשיר בלחיצה על בדיקת החיבור למטה.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (!appCheckLastError.isNullOrBlank()) {
                            Text(
                                text = appCheckLastError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaxWarning
                            )
                        }
                    }
                }

                Button(
                    onClick = onTestAiConnection,
                    enabled = aiTestState !is AiTestState.Testing,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MaxLime, contentColor = MaxOnLime),
                    modifier = Modifier.fillMaxWidth().testTag("test_ai_connection_button")
                ) {
                    if (aiTestState is AiTestState.Testing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaxOnLime)
                        Spacer(Modifier.width(8.dp))
                        Text("בודק חיבור...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("בדוק חיבור Gemini + App Check")
                    }
                }

                when (aiTestState) {
                    is AiTestState.Success -> {
                        Text(aiTestState.message, style = MaterialTheme.typography.bodySmall, color = MaxEmerald)
                    }
                    is AiTestState.Error -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().testTag("ai_test_error_card")
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = aiTestState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                TextButton(onClick = onResetAiTestState) {
                                    Text("נקה הודעה")
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            }
        }

        // 4. Backup & Restore + Data Deletion
        item {
            SettingsCard(title = "גיבוי, שחזור ומחיקת נתונים") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { exportLauncher.launch("maximum_backup_v3.json") },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("export_backup_button")
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ייצוא גיבוי")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("import_backup_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("שחזור גיבוי")
                    }
                }
                TextButton(
                    onClick = { showClearAllDialog = true },
                    modifier = Modifier.fillMaxWidth().testTag("clear_all_data_button")
                ) {
                    Text("מחק את כל הנתונים המקומיים", color = MaxWarning)
                }
            }
        }

        // 5. About MAXIMUM
        item {
            SettingsCard(title = "אודות MAXIMUM") {
                Text("MAXIMUM V2 — MASTER YOURSELF.", style = MaterialTheme.typography.titleSmall, color = MaxLime)
                Text("גרסה ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelMedium)
                Text(
                    "״לא מודדים רק מה הספקת היום, אלא מי אתה בוחר להפוך להיות.״",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "מערכת אישית המשלבת ציר זמן יומי, היררכיית מטרות, אתגרים, הרגלים, סקירת סוף יום, יומן פרטי ומאמן AI אסטרטגי.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    pendingBackupPayload?.let { (json, preview) ->
        AlertDialog(
            onDismissRequest = { pendingBackupPayload = null },
            title = { Text("אישור שחזור גיבוי (גרסה ${preview.version})") },
            text = {
                Text(
                    "שחזור הגיבוי יחליף את הנתונים הנוכחיים במכשיר בנתוני הקובץ:\n" +
                        "• ${preview.tasksCount} משימות\n" +
                        "• ${preview.goalsCount} מטרות\n" +
                        "• ${preview.habitsCount} הרגלים\n" +
                        "• ${preview.journalCount} רשומות יומן\n" +
                        "• ${preview.challengesCount} אתגרים"
                )
            },
            confirmButton = {
                Button(onClick = {
                    onConfirmImportJson(json)
                    pendingBackupPayload = null
                }) { Text("אשר ושחזר") }
            },
            dismissButton = {
                TextButton(onClick = { pendingBackupPayload = null }) { Text("ביטול") }
            }
        )
    }

    invalidBackupError?.let { err ->
        AlertDialog(
            onDismissRequest = { invalidBackupError = null },
            title = { Text("קובץ גיבוי לא תקין") },
            text = { Text(err) },
            confirmButton = {
                Button(onClick = { invalidBackupError = null }) { Text("סגור") }
            }
        )
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("מחיקת כל הנתונים") },
            text = { Text("פעולה זו תמחק לצמיתות את כל המשימות, המטרות, ההרגלים, היומן, הזיכרון והשיחות מהמכשיר.") },
            confirmButton = {
                Button(onClick = {
                    onClearAllData()
                    showClearAllDialog = false
                }) { Text("מחק הכל") }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) { Text("ביטול") }
            }
        )
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun ReminderRow(
    title: String,
    timeLabel: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
    onCycleHour: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant,
                onClick = onCycleHour
            ) {
                Text(
                    text = "שעה: $timeLabel (הקש לשינוי)",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}

private fun fmtTime(hour: Int, minute: Int): String =
    String.format(Locale.US, "%02d:%02d", hour, minute)

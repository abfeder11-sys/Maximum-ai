package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FocusSessionEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.SummaryEntity
import com.example.data.local.TaskEntity
import com.example.data.model.GrowthDomain
import com.example.data.model.TaskStatus
import com.example.ui.SummaryGenerationState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SummaryReviewDialog
import com.example.ui.theme.MaxLime
import com.example.ui.theme.MaxOnLime
import com.example.ui.theme.MaxSkyBlue
import com.example.ui.theme.MaxSuccess
import com.example.ui.theme.MaxWarning
import com.example.util.DateUtils

@Composable
fun EndOfDayReviewScreen(
    todayKey: String,
    tomorrowKey: String,
    allTasks: List<TaskEntity>,
    activeHabits: List<HabitEntity>,
    habitLogs: List<HabitLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    summaries: List<SummaryEntity>,
    summaryGenState: SummaryGenerationState,
    onToggleCompleted: (TaskEntity) -> Unit,
    onMoveToDate: (TaskEntity, String) -> Unit,
    onMoveToUndated: (TaskEntity) -> Unit,
    onCancelTask: (TaskEntity) -> Unit,
    onGenerateDailySummary: (useAi: Boolean) -> Unit,
    onUpdateSummary: (SummaryEntity) -> Unit,
    onOpenJournal: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var showSummaryDialog by remember { mutableStateOf(false) }
    var customDateTask by remember { mutableStateOf<TaskEntity?>(null) }

    val todayCompleted = remember(allTasks, todayKey) {
        allTasks.count { it.scheduledDate == todayKey && it.isCompleted }
    }
    val todayOpenTasks = remember(allTasks, todayKey) {
        allTasks.filter {
            it.scheduledDate == todayKey && it.resolvedStatus == TaskStatus.OPEN
        }
    }
    val overdueOpenTasks = remember(allTasks, todayKey) {
        allTasks.filter {
            it.resolvedStatus == TaskStatus.OPEN &&
                it.scheduledDate.isNotBlank() &&
                it.scheduledDate < todayKey
        }.sortedByDescending { it.scheduledDate }
    }
    val habitsDoneToday = remember(habitLogs, todayKey) {
        habitLogs.count { it.date == todayKey && it.completed }
    }
    val focusMinutesToday = remember(focusSessions, todayKey) {
        focusSessions
            .filter { it.completed && !it.isBreak && DateUtils.epochToDateKey(it.endedAt) == todayKey }
            .sumOf { it.actualMinutes }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("day_review_screen"),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "חזרה")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("סקירת סוף יום", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = DateUtils.hebrewDateFormatted(todayKey),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Non-judgmental review summary strip
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaxLime.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.NightlightRound, contentDescription = null, tint = MaxLime)
                        Text("סוגרים את היום בשליטה", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "משימות שלא בוצעו אינן נמחקות ואינן מסומנות כהושלמו אוטומטית. אתה בוחר בצורה מודעת מה להמשיך מחר, מה לשמור ללא תאריך ומה לבטל.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        ReviewStat("משימות שהושלמו", "$todayCompleted", MaxSuccess)
                        ReviewStat("הרגלים", "$habitsDoneToday/${activeHabits.size}", MaxSkyBlue)
                        ReviewStat("דקות מיקוד", "$focusMinutesToday", MaxLime)
                    }
                }
            }
        }

        // Reflection & Journal quick triggers
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { showSummaryDialog = true },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MaxLime, contentColor = MaxOnLime),
                    modifier = Modifier.weight(1f).testTag("day_review_summary_button")
                ) {
                    Icon(Icons.Rounded.Summarize, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("סיכום יום")
                }
                OutlinedButton(
                    onClick = onOpenJournal,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).testTag("day_review_journal_button")
                ) {
                    Icon(Icons.Rounded.Book, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("כתיבה ביומן")
                }
            }
        }

        if (todayOpenTasks.isEmpty() && overdueOpenTasks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.CheckCircle,
                    title = "היום סגור ונקי!",
                    subtitle = "אין משימות פתוחות שממתינות להחלטה. אפשר לכתוב סיכום קצר או לנוח בראש שקט.",
                    actionLabel = "פתח סיכום יום",
                    onAction = { showSummaryDialog = true }
                )
            }
        } else {
            if (todayOpenTasks.isNotEmpty()) {
                item {
                    Text(
                        text = "משימות פתוחות מהיום (${todayOpenTasks.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                items(todayOpenTasks, key = { "rev_today_${it.id}" }) { task ->
                    ReviewTaskCard(
                        task = task,
                        todayKey = todayKey,
                        tomorrowKey = tomorrowKey,
                        onMoveTomorrow = { onMoveToDate(task, tomorrowKey) },
                        onMoveCustom = { customDateTask = task },
                        onMoveToUndated = { onMoveToUndated(task) },
                        onComplete = { onToggleCompleted(task) },
                        onCancel = { onCancelTask(task) }
                    )
                }
            }

            if (overdueOpenTasks.isNotEmpty()) {
                item {
                    Text(
                        text = "משימות פתוחות מימים קודמים (${overdueOpenTasks.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaxWarning
                    )
                }
                items(overdueOpenTasks, key = { "rev_over_${it.id}" }) { task ->
                    ReviewTaskCard(
                        task = task,
                        todayKey = todayKey,
                        tomorrowKey = tomorrowKey,
                        onMoveTomorrow = { onMoveToDate(task, tomorrowKey) },
                        onMoveCustom = { customDateTask = task },
                        onMoveToUndated = { onMoveToUndated(task) },
                        onComplete = { onToggleCompleted(task) },
                        onCancel = { onCancelTask(task) }
                    )
                }
            }
        }
    }

    customDateTask?.let { task ->
        val dayAfterTomorrow = DateUtils.offsetDateKey(2, todayKey)
        val nextWeek = DateUtils.offsetDateKey(7, todayKey)
        var dateInput by remember(task.id) { mutableStateOf(tomorrowKey) }
        AlertDialog(
            onDismissRequest = { customDateTask = null },
            title = { Text("העברה ליום אחר") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("בחר תאריך יעד חדש עבור: ${task.title}", style = MaterialTheme.typography.bodySmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = dateInput == todayKey,
                            onClick = { dateInput = todayKey },
                            label = { Text("היום") }
                        )
                        FilterChip(
                            selected = dateInput == tomorrowKey,
                            onClick = { dateInput = tomorrowKey },
                            label = { Text("מחר") }
                        )
                        FilterChip(
                            selected = dateInput == dayAfterTomorrow,
                            onClick = { dateInput = dayAfterTomorrow },
                            label = { Text("מחרתיים") }
                        )
                        FilterChip(
                            selected = dateInput == nextWeek,
                            onClick = { dateInput = nextWeek },
                            label = { Text("עוד שבוע") }
                        )
                    }
                    OutlinedTextField(
                        value = dateInput,
                        onValueChange = { dateInput = it.trim() },
                        label = { Text("תאריך YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onMoveToDate(task, dateInput)
                        customDateTask = null
                    },
                    enabled = DateUtils.isValidDateKey(dateInput)
                ) { Text("העבר") }
            },
            dismissButton = {
                TextButton(onClick = { customDateTask = null }) { Text("ביטול") }
            }
        )
    }

    if (showSummaryDialog) {
        val latest = summaries.firstOrNull { it.type == "DAILY" }
        SummaryReviewDialog(
            isWeekly = false,
            latestSummary = latest,
            generationState = summaryGenState,
            onGenerate = onGenerateDailySummary,
            onUpdateSummary = onUpdateSummary,
            onDismiss = { showSummaryDialog = false }
        )
    }
}

@Composable
private fun ReviewStat(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ReviewTaskCard(
    task: TaskEntity,
    todayKey: String,
    tomorrowKey: String,
    onMoveTomorrow: () -> Unit,
    onMoveCustom: () -> Unit,
    onMoveToUndated: () -> Unit,
    onComplete: () -> Unit,
    onCancel: () -> Unit
) {
    val domain = GrowthDomain.fromKey(task.domain)
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(task.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${DateUtils.relativeDayBadgeHe(task.scheduledDate, todayKey)} · ${domain.titleHe}" +
                        (task.scheduledTime?.let { " · $it" } ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaxLime.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, MaxLime.copy(alpha = 0.55f)),
                    onClick = onMoveTomorrow,
                    modifier = Modifier.testTag("review_move_tomorrow_${task.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.EventRepeat, contentDescription = null, tint = MaxLime, modifier = Modifier.size(15.dp))
                        Text("העבר למחר", style = MaterialTheme.typography.labelMedium, color = MaxLime)
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    onClick = onMoveCustom
                ) {
                    Text(
                        text = "ליום אחר",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaxSkyBlue.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MaxSkyBlue.copy(alpha = 0.45f)),
                    onClick = onMoveToUndated,
                    modifier = Modifier.testTag("review_move_undated_${task.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Inbox, contentDescription = null, tint = MaxSkyBlue, modifier = Modifier.size(15.dp))
                        Text("ללא תאריך", style = MaterialTheme.typography.labelMedium, color = MaxSkyBlue)
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = MaxSuccess.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, MaxSuccess.copy(alpha = 0.45f)),
                    onClick = onComplete,
                    modifier = Modifier.testTag("review_complete_${task.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaxSuccess, modifier = Modifier.size(15.dp))
                        Text("הושלמה", style = MaterialTheme.typography.labelMedium, color = MaxSuccess)
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = MaxWarning.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, MaxWarning.copy(alpha = 0.45f)),
                    onClick = onCancel,
                    modifier = Modifier.testTag("review_cancel_${task.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Cancel, contentDescription = null, tint = MaxWarning, modifier = Modifier.size(15.dp))
                        Text("בטל משימה", style = MaterialTheme.typography.labelMedium, color = MaxWarning)
                    }
                }
            }
        }
    }
}

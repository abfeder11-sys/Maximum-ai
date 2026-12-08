package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.GoalEntity
import com.example.data.local.TaskEntity
import com.example.data.model.DailyThreeSlot
import com.example.data.model.GrowthDomain
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TaskEditorDialog
import com.example.ui.theme.MaxLime
import com.example.ui.theme.MaxOnLime
import com.example.ui.theme.MaxSkyBlue
import com.example.ui.theme.MaxSuccess
import com.example.ui.theme.MaxWarning

@Composable
fun DailyPlannerScreen(
    todayKey: String,
    tomorrowKey: String,
    allTasks: List<TaskEntity>,
    activeGoals: List<GoalEntity>,
    isMinimumDayActive: Boolean,
    onToggleMinimumDay: () -> Unit,
    onToggleMinimumDayAction: (TaskEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onAddTask: (
        String, String, GrowthDomain, String, String?, Boolean, Boolean, String?,
        DailyThreeSlot, TaskPriority, Int, String?, Long?, Boolean
    ) -> Unit,
    onUpdateTask: (TaskEntity) -> Unit,
    onPostponeTask: (TaskEntity) -> Unit,
    onMoveToUndated: (TaskEntity) -> Unit,
    onCancelTask: (TaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onOpenAdaptiveCoach: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedDateKey by remember { mutableStateOf(todayKey) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val dayTasks = remember(allTasks, selectedDateKey, isMinimumDayActive, todayKey) {
        val base = allTasks.filter {
            it.scheduledDate == selectedDateKey && it.resolvedStatus != TaskStatus.CANCELLED
        }
        if (isMinimumDayActive && selectedDateKey == todayKey) {
            val minOnly = base.filter { it.isMinimumDayAction || it.dailyThreeSlot != DailyThreeSlot.NONE.name }
            minOnly.ifEmpty { base.take(2) }
        } else {
            base
        }
    }

    val timedTasks = remember(dayTasks) {
        dayTasks.filter { !it.scheduledTime.isNullOrBlank() }.sortedBy { it.scheduledTime }
    }
    val unscheduledTasks = remember(dayTasks) {
        dayTasks.filter { it.scheduledTime.isNullOrBlank() }
    }
    val totalPlannedMin = dayTasks.filter { !it.isCompleted }.sumOf { it.estimatedMinutes }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "חזרה")
                    }
                    Column {
                        Text("מתכנן יומי", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = if (totalPlannedMin > 0) "עומס פתוח משוער: $totalPlannedMin דק׳" else "לו״ז מאוזן",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(
                    onClick = { showAddDialog = true },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MaxLime, contentColor = MaxOnLime),
                    modifier = Modifier.testTag("planner_add_task_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("הוסף")
                }
            }
        }

        // Date selector (Today, Tomorrow, Undated) + Minimum Day toggle
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedDateKey == todayKey,
                    onClick = { selectedDateKey = todayKey },
                    label = { Text("היום ($todayKey)") }
                )
                FilterChip(
                    selected = selectedDateKey == tomorrowKey,
                    onClick = { selectedDateKey = tomorrowKey },
                    label = { Text("מחר ($tomorrowKey)") }
                )
                FilterChip(
                    selected = selectedDateKey.isBlank(),
                    onClick = { selectedDateKey = "" },
                    label = { Text("ללא תאריך") }
                )
                FilterChip(
                    selected = isMinimumDayActive,
                    onClick = onToggleMinimumDay,
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.BatteryChargingFull,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isMinimumDayActive) MaxLime else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    label = { Text(if (isMinimumDayActive) "יום מינימום פעיל" else "הפעל יום מינימום") },
                    modifier = Modifier.testTag("minimum_day_toggle_chip")
                )
            }
        }

        // Adaptive Planning with Coach Banner
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaxLime.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("היום השתנה במציאות?", style = MaterialTheme.typography.titleSmall, color = MaxLime)
                        Text(
                            "ספר למאמן מה זז בלו״ז וקבל הצעה מותאמת לאישור לפני כל שינוי.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            onOpenAdaptiveCoach("הלו״ז שלי היום השתנה — יש לי אילוץ חדש ואני צריך להתאים את התוכנית בלי להעמיס.")
                        },
                        shape = CircleShape,
                        modifier = Modifier.testTag("planner_adaptive_coach_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("התאם עם AI")
                    }
                }
            }
        }

        if (dayTasks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.EventNote,
                    title = if (selectedDateKey.isBlank()) "אין משימות ברשימת ללא תאריך" else "אין משימות בתאריך זה",
                    subtitle = if (isMinimumDayActive) {
                        "במצב יום מינימום בחר פעולה קטנה אחת או בטל סינון כדי לראות הכל."
                    } else {
                        "תכנן זמן עבודה, מנוחה ופעולות Daily 3 ליום ברור."
                    },
                    actionLabel = "הוסף פעולה",
                    onAction = { showAddDialog = true }
                )
            }
        } else {
            if (timedTasks.isNotEmpty()) {
                item {
                    Text("ציר זמן לפי שעות", style = MaterialTheme.typography.titleMedium)
                }
                items(timedTasks, key = { it.id }) { task ->
                    PlannerTaskCard(
                        task = task,
                        onToggle = { onToggleTask(task) },
                        onEdit = { editingTask = task },
                        onPostpone = { onPostponeTask(task) },
                        onMoveToUndated = { onMoveToUndated(task) },
                        onCancel = { onCancelTask(task) },
                        onToggleMinDay = { onToggleMinimumDayAction(task) },
                        onDelete = { onDeleteTask(task.id) }
                    )
                }
            }

            if (unscheduledTasks.isNotEmpty()) {
                item {
                    Text(if (selectedDateKey.isBlank()) "משימות ללא תאריך" else "ללא שעה קבועה", style = MaterialTheme.typography.titleMedium)
                }
                items(unscheduledTasks, key = { it.id }) { task ->
                    PlannerTaskCard(
                        task = task,
                        onToggle = { onToggleTask(task) },
                        onEdit = { editingTask = task },
                        onPostpone = { onPostponeTask(task) },
                        onMoveToUndated = { onMoveToUndated(task) },
                        onCancel = { onCancelTask(task) },
                        onToggleMinDay = { onToggleMinimumDayAction(task) },
                        onDelete = { onDeleteTask(task.id) }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        TaskEditorDialog(
            initialTask = null,
            defaultScheduledDate = selectedDateKey,
            tomorrowDate = tomorrowKey,
            activeGoals = activeGoals,
            onDismiss = { showAddDialog = false },
            onSave = { title, notes, domain, schedDate, schedTime, isMit, isRec, remTime, slot, priority, estMin, deadline, goalId, isMinDay ->
                onAddTask(title, notes, domain, schedDate, schedTime, isMit, isRec, remTime, slot, priority, estMin, deadline, goalId, isMinDay)
                showAddDialog = false
            }
        )
    }

    editingTask?.let { existing ->
        TaskEditorDialog(
            initialTask = existing,
            defaultScheduledDate = todayKey,
            tomorrowDate = tomorrowKey,
            activeGoals = activeGoals,
            onDismiss = { editingTask = null },
            onSave = { title, notes, domain, schedDate, schedTime, isMit, isRec, remTime, slot, priority, estMin, deadline, goalId, isMinDay ->
                onUpdateTask(
                    existing.copy(
                        title = title,
                        notes = notes,
                        domain = domain.name,
                        scheduledDate = schedDate,
                        scheduledTime = schedTime,
                        isMostImportant = isMit,
                        isRecurring = isRec,
                        reminderTime = remTime,
                        dailyThreeSlot = slot.name,
                        priority = priority.name,
                        estimatedMinutes = estMin,
                        deadlineDate = deadline,
                        goalId = goalId,
                        isMinimumDayAction = isMinDay
                    )
                )
                editingTask = null
            }
        )
    }
}

@Composable
private fun PlannerTaskCard(
    task: TaskEntity,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onPostpone: () -> Unit,
    onMoveToUndated: () -> Unit,
    onCancel: () -> Unit,
    onToggleMinDay: () -> Unit,
    onDelete: () -> Unit
) {
    val domain = GrowthDomain.fromKey(task.domain)
    val slot = DailyThreeSlot.fromKey(task.dailyThreeSlot)
    val priority = TaskPriority.fromKey(task.priority)

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (slot != DailyThreeSlot.NONE) slot.accentColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggle, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(
                        imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = "סימון השלמה",
                        tint = if (task.isCompleted) MaxSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleSmall,
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    )
                    if (task.notes.isNotBlank()) {
                        Text(
                            text = task.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Edit, contentDescription = "עריכת משימה", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "מחיקת משימה", tint = MaxWarning, modifier = Modifier.size(18.dp))
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!task.scheduledTime.isNullOrBlank()) {
                    PlannerBadge(task.scheduledTime, MaxSkyBlue, Icons.Rounded.Schedule)
                }
                PlannerBadge("${task.estimatedMinutes} דק׳", MaterialTheme.colorScheme.onSurfaceVariant)
                PlannerBadge("עדיפות ${priority.titleHe}", if (priority == TaskPriority.HIGH) MaxWarning else MaterialTheme.colorScheme.onSurfaceVariant)
                if (slot != DailyThreeSlot.NONE) {
                    PlannerBadge("Daily 3: ${slot.titleHe}", slot.accentColor)
                }
                PlannerBadge(domain.titleHe, domain.accentColor)
                if (task.isRecurring) {
                    PlannerBadge("חוזרת", MaxSkyBlue, Icons.Rounded.Repeat)
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.clickable(onClick = onPostpone)
                ) {
                    Text(
                        text = "דחה למחר",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                if (task.scheduledDate.isNotBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable(onClick = onMoveToUndated)
                    ) {
                        Text(
                            text = "ללא תאריך",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = if (task.isMinimumDayAction) MaxLime.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.clickable(onClick = onToggleMinDay)
                ) {
                    Text(
                        text = if (task.isMinimumDayAction) "כלול ביום מינימום" else "סמן ליום מינימום",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (task.isMinimumDayAction) MaxLime else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                if (!task.isCompleted) {
                    Surface(
                        shape = CircleShape,
                        color = MaxWarning.copy(alpha = 0.14f),
                        modifier = Modifier.clickable(onClick = onCancel)
                    ) {
                        Text(
                            text = "בטל משימה",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaxWarning,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlannerBadge(
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = tint.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp))
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DailyCheckInEntity
import com.example.data.local.SummaryEntity
import com.example.data.local.TaskEntity
import com.example.data.model.GrowthDomain
import com.example.ui.SummaryGenerationState
import com.example.ui.components.AddTaskDialog
import com.example.ui.components.DailyCheckInDialog
import com.example.ui.theme.MaxLime
import com.example.ui.theme.MaxOnLime
import com.example.ui.theme.MaxSkyBlue
import com.example.ui.theme.MaxSuccess
import com.example.ui.theme.MaxWarning
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    userName: String,
    todayKey: String,
    tomorrowKey: String,
    todayCheckIn: DailyCheckInEntity?,
    todayTasks: List<TaskEntity>,
    tomorrowTasks: List<TaskEntity>,
    weeklyCompletedCount: Int,
    latestDailySummary: SummaryEntity?,
    summaryGenState: SummaryGenerationState,
    reduceAnimations: Boolean,
    onSaveCheckIn: (Int, String, String, String) -> Unit,
    onAddTask: (String, String, GrowthDomain, String, String?, Boolean, Boolean, String?) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onSetMit: (TaskEntity) -> Unit,
    onPostponeTask: (TaskEntity) -> Unit,
    onMoveTaskOrder: (TaskEntity, Boolean) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onOpenCoachWithPrompt: (String?) -> Unit,
    onGenerateDailySummary: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCheckInDialog by remember { mutableStateOf(false) }
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var viewingTomorrow by remember { mutableStateOf(false) }
    var selectedTaskForSheet by remember { mutableStateOf<TaskEntity?>(null) }

    val displayedTasks = if (viewingTomorrow) tomorrowTasks else todayTasks
    val mitTask = todayTasks.firstOrNull { it.isMostImportant }
    val regularTasks = if (viewingTomorrow) displayedTasks else displayedTasks.filter { it.id != mitTask?.id }
    val completedToday = todayTasks.count { it.isCompleted }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Clean Top Header: Greeting + Date + Single Check-In Pill
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = DateUtils.currentGreetingHe(userName),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = DateUtils.hebrewTodayFormatted(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (todayCheckIn == null) MaxLime.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .clickable { showCheckInDialog = true }
                            .testTag("daily_checkin_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WbSunny,
                                contentDescription = "מצב יומי",
                                tint = if (todayCheckIn == null) MaxLime else MaxSkyBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (todayCheckIn == null) {
                                    "בדיקת מצב"
                                } else {
                                    "${todayCheckIn.moodState} · ${todayCheckIn.energyLevel}/5"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // 2. Single Clear Focus Card (The ONE most important thing today)
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (mitTask != null && !mitTask.isCompleted) MaxLime.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (mitTask != null) onToggleTask(mitTask) else showAddTaskDialog = true
                        }
                        .testTag("mit_toggle_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (mitTask?.isCompleted == true) MaxSuccess.copy(alpha = 0.2f) else MaxLime
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (mitTask?.isCompleted == true) Icons.Rounded.CheckCircle else Icons.Rounded.Star,
                                contentDescription = null,
                                tint = if (mitTask?.isCompleted == true) MaxSuccess else MaxOnLime,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "המשימה המרכזית להיום",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (mitTask != null) MaxLime else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = mitTask?.title ?: "בחר צעד אחד משמעותי להיום",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textDecoration = if (mitTask?.isCompleted == true) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 3. Clean Schedule & Tasks Header (Today | Tomorrow + Add)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "הלו״ז",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (todayTasks.isNotEmpty() && !viewingTomorrow) {
                            Text(
                                text = "$completedToday/${todayTasks.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SegmentPill(
                            label = "היום",
                            selected = !viewingTomorrow,
                            onClick = { viewingTomorrow = false }
                        )
                        SegmentPill(
                            label = "מחר",
                            selected = viewingTomorrow,
                            onClick = { viewingTomorrow = true }
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaxLime,
                            modifier = Modifier
                                .size(36.dp)
                                .clickable { showAddTaskDialog = true }
                                .testTag("home_add_task_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "הוסף ללו״ז",
                                    tint = MaxOnLime,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Clean Task List (Uncluttered single card or sleek minimal rows)
            if (regularTasks.isEmpty() && (viewingTomorrow || mitTask == null)) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = MaxLime,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = if (viewingTomorrow) "הלו״ז למחר ריק" else "אין משימות נוספות להיום",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "הוסף משימה פשוטה עם + או בקש מהמאמן לתכנן איתך.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (regularTasks.isNotEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            regularTasks.forEachIndexed { index, task ->
                                CleanScheduleRow(
                                    task = task,
                                    onToggle = { onToggleTask(task) },
                                    onRowClick = { selectedTaskForSheet = task }
                                )
                                if (index < regularTasks.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Floating Calm Coach CTA Pill at bottom
        Button(
            onClick = { onOpenCoachWithPrompt(null) },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaxLime,
                contentColor = MaxOnLime
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 14.dp)
                .fillMaxWidth()
                .height(52.dp)
                .testTag("home_open_coach_button")
        ) {
            Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "דבר עם המאמן MAXIMUM",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
        }
    }

    // Bottom Sheet for task actions (keeps rows super clean!)
    selectedTaskForSheet?.let { task ->
        val idx = displayedTasks.indexOfFirst { it.id == task.id }
        ModalBottomSheet(
            onDismissRequest = { selectedTaskForSheet = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                if (task.notes.isNotBlank()) {
                    Text(
                        text = task.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline)
                if (!task.isMostImportant) {
                    ListItem(
                        headlineContent = { Text("קבע כמשימה המרכזית להיום") },
                        leadingContent = { Icon(Icons.Rounded.Star, contentDescription = null, tint = MaxLime) },
                        modifier = Modifier.clickable {
                            onSetMit(task)
                            selectedTaskForSheet = null
                        }
                    )
                }
                ListItem(
                    headlineContent = { Text("דחה למחר") },
                    leadingContent = { Icon(Icons.Rounded.SkipNext, contentDescription = null) },
                    modifier = Modifier.clickable {
                        onPostponeTask(task)
                        selectedTaskForSheet = null
                    }
                )
                if (idx > 0) {
                    ListItem(
                        headlineContent = { Text("העלה בסדר") },
                        leadingContent = { Icon(Icons.Rounded.ArrowUpward, contentDescription = null) },
                        modifier = Modifier.clickable {
                            onMoveTaskOrder(task, true)
                            selectedTaskForSheet = null
                        }
                    )
                }
                if (idx in 0 until displayedTasks.lastIndex) {
                    ListItem(
                        headlineContent = { Text("הורד בסדר") },
                        leadingContent = { Icon(Icons.Rounded.ArrowDownward, contentDescription = null) },
                        modifier = Modifier.clickable {
                            onMoveTaskOrder(task, false)
                            selectedTaskForSheet = null
                        }
                    )
                }
                ListItem(
                    headlineContent = { Text("מחק משימה", color = MaxWarning) },
                    leadingContent = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaxWarning) },
                    modifier = Modifier.clickable {
                        onDeleteTask(task.id)
                        selectedTaskForSheet = null
                    }
                )
            }
        }
    }

    if (showCheckInDialog) {
        DailyCheckInDialog(
            initial = todayCheckIn,
            onDismiss = { showCheckInDialog = false },
            onSave = { energy, mood, focus, obstacle ->
                onSaveCheckIn(energy, mood, focus, obstacle)
                showCheckInDialog = false
            }
        )
    }

    if (showAddTaskDialog) {
        AddTaskDialog(
            defaultDateLabel = if (viewingTomorrow) "מחר" else "היום",
            defaultScheduledDate = todayKey,
            tomorrowDate = tomorrowKey,
            onDismiss = { showAddTaskDialog = false },
            onSave = { title, notes, domain, schedDate, schedTime, isMit, isRec, remTime ->
                onAddTask(title, notes, domain, schedDate, schedTime, isMit, isRec, remTime)
                showAddTaskDialog = false
            }
        )
    }
}

@Composable
private fun SegmentPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaxLime.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaxLime else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun CleanScheduleRow(
    task: TaskEntity,
    onToggle: () -> Unit,
    onRowClick: () -> Unit
) {
    val domain = GrowthDomain.fromKey(task.domain)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRowClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onToggle,
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Icon(
                imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (task.isCompleted) "סומן כהושלם" else "סמן כהושלם",
                tint = if (task.isCompleted) MaxSuccess else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
            )
            Text(
                text = domain.titleHe,
                style = MaterialTheme.typography.labelSmall,
                color = domain.accentColor.copy(alpha = 0.9f)
            )
        }
        if (!task.scheduledTime.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = task.scheduledTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

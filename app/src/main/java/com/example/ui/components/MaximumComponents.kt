package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.DailyCheckInEntity
import com.example.data.local.GoalEntity
import com.example.data.local.SummaryEntity
import com.example.data.local.TaskEntity
import com.example.data.model.DailyThreeSlot
import com.example.data.model.GrowthDomain
import com.example.data.model.TaskPriority
import com.example.ui.SummaryGenerationState

@Composable
fun DomainTag(domain: GrowthDomain, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = domain.accentColor.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = domain.icon,
                contentDescription = null,
                tint = domain.accentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = domain.titleHe,
                style = MaterialTheme.typography.labelSmall,
                color = domain.accentColor
            )
        }
    }
}

@Composable
fun SectionTitle(title: String, subtitle: String? = null, action: @Composable (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        action?.invoke()
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun DailyCheckInDialog(
    initial: DailyCheckInEntity?,
    onDismiss: () -> Unit,
    onSave: (energy: Int, mood: String, mainFocus: String, obstacle: String) -> Unit
) {
    val moodOptions = listOf("ממוקד", "רגוע", "מתלהב", "עייף", "תקוע", "מוצף")
    var energy by remember { mutableIntStateOf(initial?.energyLevel ?: 3) }
    var mood by remember { mutableStateOf(initial?.moodState ?: "ממוקד") }
    var focus by remember { mutableStateOf(initial?.mainFocus.orEmpty()) }
    var obstacle by remember { mutableStateOf(initial?.obstacleNote.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("בדיקת מצב יומית") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "כמה אנרגיה יש לך היום? ($energy מתוך 5)",
                    style = MaterialTheme.typography.titleSmall
                )
                Slider(
                    value = energy.toFloat(),
                    onValueChange = { energy = it.toInt().coerceIn(1, 5) },
                    valueRange = 1f..5f,
                    steps = 3
                )
                Text("איך המצב שלך עכשיו?", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    moodOptions.forEach { option ->
                        FilterChip(
                            selected = mood == option,
                            onClick = { mood = option },
                            label = { Text(option) }
                        )
                    }
                }
                OutlinedTextField(
                    value = focus,
                    onValueChange = { focus = it },
                    label = { Text("מה הדבר החשוב ביותר שתרצה לקדם?") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
                OutlinedTextField(
                    value = obstacle,
                    onValueChange = { obstacle = it },
                    label = { Text("מה עלול להפריע היום? (אופציונלי)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(energy, mood, focus, obstacle) },
                modifier = Modifier.testTag("save_checkin_button")
            ) {
                Text("שמור בדיקה")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ביטול") }
        }
    )
}

@Composable
fun TaskEditorDialog(
    initialTask: TaskEntity? = null,
    defaultScheduledDate: String,
    tomorrowDate: String,
    defaultSlot: DailyThreeSlot = DailyThreeSlot.NONE,
    activeGoals: List<GoalEntity> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        notes: String,
        domain: GrowthDomain,
        scheduledDate: String,
        scheduledTime: String?,
        isMostImportant: Boolean,
        isRecurring: Boolean,
        reminderTime: String?,
        dailyThreeSlot: DailyThreeSlot,
        priority: TaskPriority,
        estimatedMinutes: Int,
        deadlineDate: String?,
        goalId: Long?,
        isMinimumDayAction: Boolean
    ) -> Unit
) {
    var title by remember(initialTask) { mutableStateOf(initialTask?.title.orEmpty()) }
    var notes by remember(initialTask) { mutableStateOf(initialTask?.notes.orEmpty()) }
    var selectedDomain by remember(initialTask) {
        mutableStateOf(GrowthDomain.fromKey(initialTask?.domain))
    }
    var scheduledDate by remember(initialTask, defaultScheduledDate) {
        mutableStateOf(initialTask?.scheduledDate ?: defaultScheduledDate)
    }
    var scheduledTime by remember(initialTask) { mutableStateOf(initialTask?.scheduledTime.orEmpty()) }
    var reminderTime by remember(initialTask) { mutableStateOf(initialTask?.reminderTime.orEmpty()) }
    var deadlineDate by remember(initialTask) { mutableStateOf(initialTask?.deadlineDate.orEmpty()) }
    var isMit by remember(initialTask) { mutableStateOf(initialTask?.isMostImportant ?: false) }
    var isRecurring by remember(initialTask) { mutableStateOf(initialTask?.isRecurring ?: false) }
    var isMinDay by remember(initialTask) { mutableStateOf(initialTask?.isMinimumDayAction ?: false) }
    var selectedSlot by remember(initialTask, defaultSlot) {
        mutableStateOf(
            initialTask?.let { DailyThreeSlot.fromKey(it.dailyThreeSlot) } ?: defaultSlot
        )
    }
    var selectedPriority by remember(initialTask) {
        mutableStateOf(
            initialTask?.let { TaskPriority.fromKey(it.priority) } ?: TaskPriority.MEDIUM
        )
    }
    var estimatedMinutes by remember(initialTask) {
        mutableIntStateOf(initialTask?.estimatedMinutes ?: 25)
    }
    var selectedGoalId by remember(initialTask) { mutableStateOf(initialTask?.goalId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialTask == null) "משימה חדשה" else "עריכת משימה") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("מה הפעולה?") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("הערה / פירוט (אופציונלי)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )

                Text("שיוך ל-Daily 3", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DailyThreeSlot.entries.forEach { slot ->
                        FilterChip(
                            selected = selectedSlot == slot,
                            onClick = { selectedSlot = slot },
                            label = { Text(slot.titleHe) }
                        )
                    }
                }

                Text("עדיפות", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(
                            selected = selectedPriority == p,
                            onClick = { selectedPriority = p },
                            label = { Text(p.titleHe) }
                        )
                    }
                }

                Text("תחום התפתחות", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GrowthDomain.entries.forEach { domain ->
                        FilterChip(
                            selected = selectedDomain == domain,
                            onClick = { selectedDomain = domain },
                            label = { Text(domain.titleHe) }
                        )
                    }
                }

                Text("תאריך מתוכנן", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = scheduledDate == defaultScheduledDate,
                        onClick = { scheduledDate = defaultScheduledDate },
                        label = { Text("היום") }
                    )
                    FilterChip(
                        selected = scheduledDate == tomorrowDate,
                        onClick = { scheduledDate = tomorrowDate },
                        label = { Text("מחר") }
                    )
                }

                OutlinedTextField(
                    value = scheduledTime,
                    onValueChange = { scheduledTime = it },
                    label = { Text("שעה מתוכננת (למשל 18:30)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text("משך משוער: $estimatedMinutes דקות", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = estimatedMinutes.toFloat(),
                    onValueChange = { estimatedMinutes = ((it / 5f).toInt() * 5).coerceIn(5, 180) },
                    valueRange = 5f..120f
                )

                OutlinedTextField(
                    value = deadlineDate,
                    onValueChange = { deadlineDate = it },
                    label = { Text("תאריך יעד / דדליין (למשל 2026-12-31, לא חובה)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = reminderTime,
                    onValueChange = { reminderTime = it },
                    label = { Text("תזכורת בשעה (למשל 18:15, לא חובה)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                if (activeGoals.isNotEmpty()) {
                    Text("קישור למטרה", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedGoalId == null,
                            onClick = { selectedGoalId = null },
                            label = { Text("ללא") }
                        )
                        activeGoals.take(5).forEach { goal ->
                            FilterChip(
                                selected = selectedGoalId == goal.id,
                                onClick = { selectedGoalId = goal.id },
                                label = { Text(goal.title.take(18)) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("המשימה החשובה ביותר", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isMit, onCheckedChange = { isMit = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("פעולת יום מינימום", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isMinDay, onCheckedChange = { isMinDay = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("משימה קבועה (חוזרת)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isRecurring, onCheckedChange = { isRecurring = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            title,
                            notes,
                            selectedDomain,
                            scheduledDate,
                            scheduledTime.trim().ifBlank { null },
                            isMit,
                            isRecurring,
                            reminderTime.trim().ifBlank { null },
                            selectedSlot,
                            selectedPriority,
                            estimatedMinutes,
                            deadlineDate.trim().ifBlank { null },
                            selectedGoalId,
                            isMinDay
                        )
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_task_button")
            ) {
                Text(if (initialTask == null) "הוסף משימה" else "שמור שינויים")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ביטול") }
        }
    )
}

@Composable
fun SummaryReviewDialog(
    isWeekly: Boolean,
    latestSummary: SummaryEntity?,
    generationState: SummaryGenerationState,
    onGenerate: (useAi: Boolean) -> Unit,
    onUpdateSummary: (SummaryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var editingMode by remember(latestSummary) { mutableStateOf(false) }
    var editLearned by remember(latestSummary) { mutableStateOf(latestSummary?.learnedInsight.orEmpty()) }
    var editObstacles by remember(latestSummary) { mutableStateOf(latestSummary?.obstaclesSummary.orEmpty()) }
    var editPatterns by remember(latestSummary) { mutableStateOf(latestSummary?.repeatingPatterns.orEmpty()) }
    var editNextChange by remember(latestSummary) { mutableStateOf(latestSummary?.tomorrowChange.orEmpty()) }
    var editPriorities by remember(latestSummary) { mutableStateOf(latestSummary?.nextWeekPriorities.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (isWeekly) "סקירה שבועית" else "סיכום יום")
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "סגירה")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (generationState is SummaryGenerationState.Loading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("המאמן מנתח את הנתונים האמיתיים מהתקופה...")
                    }
                }
                if (generationState is SummaryGenerationState.Error) {
                    Text(
                        text = generationState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (latestSummary != null) {
                    if (!editingMode) {
                        SummaryField("מה הושג", latestSummary.doneSummary)
                        SummaryField("תחומי התקדמות וחסרים", latestSummary.progressSummary)
                        SummaryField("מה לא הושלם", latestSummary.missedSummary)
                        if (latestSummary.obstaclesSummary.isNotBlank()) {
                            SummaryField("חסמים שזוהו", latestSummary.obstaclesSummary)
                        }
                        if (latestSummary.repeatingPatterns.isNotBlank()) {
                            SummaryField("דפוסים חוזרים", latestSummary.repeatingPatterns)
                        }
                        SummaryField("מה למדנו (תובנות)", latestSummary.learnedInsight)
                        SummaryField(
                            if (isWeekly) "התאמות לשבוע הבא" else "מה כדאי לשנות מחר",
                            latestSummary.tomorrowChange
                        )
                        if (latestSummary.nextWeekPriorities.isNotBlank()) {
                            SummaryField("עדיפויות להמשך", latestSummary.nextWeekPriorities)
                        }
                        TextButton(onClick = {
                            editLearned = latestSummary.learnedInsight
                            editObstacles = latestSummary.obstaclesSummary
                            editPatterns = latestSummary.repeatingPatterns
                            editNextChange = latestSummary.tomorrowChange
                            editPriorities = latestSummary.nextWeekPriorities
                            editingMode = true
                        }) {
                            Text("ערוך והתאם את הסיכום")
                        }
                    } else {
                        OutlinedTextField(
                            value = editLearned,
                            onValueChange = { editLearned = it },
                            label = { Text("מה למדתי / הישגים") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 3
                        )
                        OutlinedTextField(
                            value = editObstacles,
                            onValueChange = { editObstacles = it },
                            label = { Text("חסמים") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 2
                        )
                        OutlinedTextField(
                            value = editPatterns,
                            onValueChange = { editPatterns = it },
                            label = { Text("דפוסים חוזרים") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 2
                        )
                        OutlinedTextField(
                            value = editNextChange,
                            onValueChange = { editNextChange = it },
                            label = { Text("שינוי או התאמה להמשך") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 2
                        )
                        OutlinedTextField(
                            value = editPriorities,
                            onValueChange = { editPriorities = it },
                            label = { Text("עדיפויות לתקופה הבאה") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 2
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                onUpdateSummary(
                                    latestSummary.copy(
                                        learnedInsight = editLearned,
                                        obstaclesSummary = editObstacles,
                                        repeatingPatterns = editPatterns,
                                        tomorrowChange = editNextChange,
                                        nextWeekPriorities = editPriorities
                                    )
                                )
                                editingMode = false
                            }) {
                                Text("שמור עריכה")
                            }
                            TextButton(onClick = { editingMode = false }) { Text("ביטול") }
                        }
                    }
                } else {
                    Text(
                        text = "הפק סקירה מתוך המשימות, ההרגלים, סשני המיקוד ובדיקות המצב האמיתיות שלך.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onGenerate(true) },
                enabled = generationState !is SummaryGenerationState.Loading,
                modifier = Modifier.testTag("generate_ai_summary_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("הפק עם המאמן")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = { onGenerate(false) },
                enabled = generationState !is SummaryGenerationState.Loading
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("סקירה מקומית")
            }
        }
    )
}

@Composable
private fun SummaryField(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

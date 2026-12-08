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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.analytics.AnalyticsEngine
import com.example.data.local.GoalEntity
import com.example.data.local.GoalProgressLogEntity
import com.example.data.local.GoalStepEntity
import com.example.data.local.TaskEntity
import com.example.data.model.DailyThreeSlot
import com.example.data.model.GoalHorizon
import com.example.data.model.GoalLevel
import com.example.data.model.GoalProgressMode
import com.example.data.model.GoalStatus
import com.example.data.model.GrowthDomain
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.ui.BreakdownUiState
import com.example.ui.components.TaskEditorDialog
import com.example.ui.theme.MaxLime
import com.example.ui.theme.MaxOnLime
import com.example.ui.theme.MaxSkyBlue
import com.example.ui.theme.MaxSuccess
import com.example.ui.theme.MaxWarning
import com.example.util.DateUtils

@Composable
fun GoalDetailScreen(
    goalId: Long,
    todayKey: String,
    tomorrowKey: String,
    allGoals: List<GoalEntity>,
    allGoalSteps: List<GoalStepEntity>,
    allTasks: List<TaskEntity>,
    progressLogs: List<GoalProgressLogEntity>,
    breakdownState: BreakdownUiState,
    onUpdateGoal: (GoalEntity) -> Unit,
    onToggleGoalCompleted: (GoalEntity) -> Unit,
    onDeleteGoal: (Long) -> Unit,
    onLogManualProgress: (GoalEntity, Int, String) -> Unit,
    onAddStep: (Long, String) -> Unit,
    onToggleStep: (GoalStepEntity) -> Unit,
    onDeleteStep: (Long) -> Unit,
    onAddTask: (
        String, String, GrowthDomain, String, String?, Boolean, Boolean, String?,
        DailyThreeSlot, TaskPriority, Int, String?, Long?, Boolean
    ) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onAddChildGoal: (String, String, GoalHorizon, GrowthDomain, String?, TaskPriority, String, GoalLevel, Long?, String, GoalProgressMode) -> Unit,
    onRequestAiBreakdown: (GoalEntity) -> Unit,
    onConfirmBreakdown: (GoalEntity, List<String>, Boolean) -> Unit,
    onDismissBreakdown: () -> Unit,
    onOpenOtherGoal: (Long) -> Unit,
    onOpenCoachForGoal: (GoalEntity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val goal = allGoals.firstOrNull { it.id == goalId }
    if (goal == null) {
        Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "חזרה")
            }
            Text("המטרה לא נמצאה או נמחקה.", style = MaterialTheme.typography.titleMedium)
        }
        return
    }

    val steps = remember(allGoalSteps, goal.id) { allGoalSteps.filter { it.goalId == goal.id } }
    val linkedTasks = remember(allTasks, goal.id) {
        allTasks.filter { it.goalId == goal.id && it.resolvedStatus != TaskStatus.CANCELLED }
    }
    val childGoals = remember(allGoals, goal.id) { allGoals.filter { it.parentGoalId == goal.id } }
    val parentGoal = remember(allGoals, goal.parentGoalId) {
        goal.parentGoalId?.let { pid -> allGoals.firstOrNull { it.id == pid } }
    }
    val logs = remember(progressLogs, goal.id) {
        progressLogs.filter { it.goalId == goal.id }
    }

    val (progressPct, progressDetail) = AnalyticsEngine.computeGoalProgress(goal, allGoalSteps, allTasks, allGoals)
    val domain = GrowthDomain.fromKey(goal.domain)
    val level = GoalLevel.fromKey(goal.level)
    val progressMode = GoalProgressMode.fromKey(goal.progressMode)

    var newStepText by remember(goal.id) { mutableStateOf("") }
    var notesDraft by remember(goal.id, goal.notes) { mutableStateOf(goal.notes) }
    var manualSlider by remember(goal.id, goal.manualProgressPercent) { mutableIntStateOf(goal.manualProgressPercent) }
    var manualNote by remember(goal.id) { mutableStateOf("") }
    var showEditGoalDialog by remember { mutableStateOf(false) }
    var showAddLinkedTaskDialog by remember { mutableStateOf(false) }
    var showAddChildGoalDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("goal_detail_screen"),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "חזרה")
                    }
                    Column {
                        Text(level.titleHe, style = MaterialTheme.typography.labelMedium, color = MaxLime)
                        Text(goal.title, style = MaterialTheme.typography.titleLarge)
                    }
                }
                Row {
                    IconButton(onClick = { showEditGoalDialog = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "עריכת מטרה")
                    }
                    IconButton(onClick = { onToggleGoalCompleted(goal) }) {
                        Icon(
                            imageVector = if (goal.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = "סמן כהושלמה",
                            tint = if (goal.isCompleted) MaxSuccess else MaxLime
                        )
                    }
                }
            }
        }

        // Metadata & Parent Link
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (goal.description.isNotBlank()) {
                        Text(goal.description, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (goal.successMetric.isNotBlank()) {
                        Text("מדד הצלחה: ${goal.successMetric}", style = MaterialTheme.typography.bodySmall, color = MaxSkyBlue)
                    }
                    Text(
                        text = "${domain.titleHe} · ${GoalHorizon.fromKey(goal.horizon).titleHe} · התחלה ${goal.startDate}" +
                            (goal.deadlineDate?.let { " · יעד $it" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (parentGoal != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaxLime.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, MaxLime.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth().clickable { onOpenOtherGoal(parentGoal.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("חלק ממטרת העל: ${parentGoal.title}", style = MaterialTheme.typography.labelMedium, color = MaxLime)
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = MaxLime, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GoalStatus.entries.forEach { st ->
                            FilterChip(
                                selected = GoalStatus.fromKey(goal.status) == st,
                                onClick = {
                                    onUpdateGoal(goal.copy(status = st.name, isCompleted = st == GoalStatus.COMPLETED))
                                },
                                label = { Text(st.titleHe) }
                            )
                        }
                    }
                }
            }
        }

        // Progress Card (Auto vs Manual)
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaxLime.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("התקדמות: $progressPct%", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaxLime)
                            Text(progressDetail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GoalProgressMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = progressMode == mode,
                                    onClick = { onUpdateGoal(goal.copy(progressMode = mode.name)) },
                                    label = { Text(mode.titleHe) }
                                )
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (progressPct / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = if (goal.isCompleted) MaxSuccess else domain.accentColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    if (progressMode == GoalProgressMode.MANUAL) {
                        Text("עדכון אחוז ידני: $manualSlider%", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = manualSlider.toFloat(),
                            onValueChange = { manualSlider = it.toInt().coerceIn(0, 100) },
                            valueRange = 0f..100f
                        )
                        OutlinedTextField(
                            value = manualNote,
                            onValueChange = { manualNote = it },
                            label = { Text("מה התקדם בעדכון זה? (אופציונלי)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                onLogManualProgress(goal, manualSlider, manualNote)
                                manualNote = ""
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = MaxLime, contentColor = MaxOnLime),
                            modifier = Modifier.fillMaxWidth().testTag("goal_log_manual_progress_button")
                        ) {
                            Text("תעד התקדמות")
                        }
                    }

                    if (logs.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        Text("היסטוריית עדכונים אחרונה:", style = MaterialTheme.typography.labelMedium, color = MaxSkyBlue)
                        logs.take(4).forEach { log ->
                            Text(
                                text = "• ${log.progressPercent}% — ${log.note.ifBlank { "עדכון ידני" }} (${DateUtils.formatDateTimeHe(log.createdAt)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Child Goals if SUPER_GOAL
        if (level == GoalLevel.SUPER_GOAL || childGoals.isNotEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("יעדים תחת מטרת העל (${childGoals.size})", style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(onClick = { showAddChildGoalDialog = true }, shape = CircleShape) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("יעד")
                            }
                        }
                        if (childGoals.isEmpty()) {
                            Text("הוסף יעדים מדידים שמרכיבים את מטרת העל.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            childGoals.forEach { child ->
                                val (cPct, _) = AnalyticsEngine.computeGoalProgress(child, allGoalSteps, allTasks, allGoals)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenOtherGoal(child.id) }
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(child.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    Text("$cPct%", style = MaterialTheme.typography.labelMedium, color = MaxLime)
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Milestones / Steps Section
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("אבני דרך וצעדים (${steps.size})", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = { onRequestAiBreakdown(goal) }, shape = CircleShape) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaxLime, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("פירוק AI")
                        }
                    }

                    if (steps.isEmpty()) {
                        Text("אין עדיין אבני דרך. הוסף צעד ראשון או בקש פירוק AI.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        steps.forEach { step ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = step.isCompleted, onCheckedChange = { onToggleStep(step) })
                                Text(
                                    text = step.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textDecoration = if (step.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onDeleteStep(step.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "מחיקת צעד", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newStepText,
                            onValueChange = { newStepText = it },
                            placeholder = { Text("הוסף אבן דרך...") },
                            modifier = Modifier.weight(1f).testTag("goal_detail_step_input"),
                            singleLine = true
                        )
                        IconButton(
                            onClick = {
                                if (newStepText.isNotBlank()) {
                                    onAddStep(goal.id, newStepText)
                                    newStepText = ""
                                }
                            },
                            enabled = newStepText.isNotBlank(),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "הוסף צעד")
                        }
                    }
                }
            }
        }

        // Linked Tasks Section
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("משימות מקושרות (${linkedTasks.size})", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = { showAddLinkedTaskDialog = true }, shape = CircleShape) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("משימה למטרה")
                        }
                    }

                    if (linkedTasks.isEmpty()) {
                        Text("אין עדיין משימות המקושרות למטרה זו.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        linkedTasks.forEach { t ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { onToggleTask(t) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                    Icon(
                                        imageVector = if (t.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = "סמן",
                                        tint = if (t.isCompleted) MaxSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = t.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        textDecoration = if (t.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    Text(
                                        text = "${DateUtils.relativeDayBadgeHe(t.scheduledDate, todayKey)}${t.scheduledTime?.let { " · $it" } ?: ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Notes, Coach Help & Safe Delete
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = notesDraft,
                        onValueChange = { notesDraft = it },
                        label = { Text("הערות ותובנות אישיות למטרה") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 4
                    )
                    if (notesDraft != goal.notes) {
                        Button(
                            onClick = { onUpdateGoal(goal.copy(notes = notesDraft)) },
                            shape = CircleShape
                        ) { Text("שמור הערות") }
                    }

                    OutlinedButton(
                        onClick = { onOpenCoachForGoal(goal) },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaxLime, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("התייעץ עם המאמן על המטרה הזו")
                    }

                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("מחק מטרה", color = MaxWarning)
                    }
                }
            }
        }
    }

    if (showEditGoalDialog) {
        var titleEdit by remember { mutableStateOf(goal.title) }
        var descEdit by remember { mutableStateOf(goal.description) }
        var metricEdit by remember { mutableStateOf(goal.successMetric) }
        var deadlineEdit by remember { mutableStateOf(goal.deadlineDate.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditGoalDialog = false },
            title = { Text("עריכת פרטי מטרה") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = titleEdit, onValueChange = { titleEdit = it }, label = { Text("כותרת") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = descEdit, onValueChange = { descEdit = it }, label = { Text("תיאור") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
                    OutlinedTextField(value = metricEdit, onValueChange = { metricEdit = it }, label = { Text("מדד הצלחה") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = deadlineEdit, onValueChange = { deadlineEdit = it.trim() }, label = { Text("תאריך יעד (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (titleEdit.isNotBlank()) {
                            onUpdateGoal(
                                goal.copy(
                                    title = titleEdit.trim(),
                                    description = descEdit.trim(),
                                    successMetric = metricEdit.trim(),
                                    deadlineDate = deadlineEdit.ifBlank { null }
                                )
                            )
                            showEditGoalDialog = false
                        }
                    }
                ) { Text("שמור") }
            },
            dismissButton = { TextButton(onClick = { showEditGoalDialog = false }) { Text("ביטול") } }
        )
    }

    if (showAddLinkedTaskDialog) {
        TaskEditorDialog(
            initialTask = null,
            defaultScheduledDate = todayKey,
            tomorrowDate = tomorrowKey,
            defaultGoalId = goal.id,
            activeGoals = allGoals.filter { !it.isCompleted },
            onDismiss = { showAddLinkedTaskDialog = false },
            onSave = { title, notes, dom, schedDate, schedTime, isMit, isRec, remTime, slot, priority, estMin, deadline, gId, isMinDay ->
                onAddTask(title, notes, dom, schedDate, schedTime, isMit, isRec, remTime, slot, priority, estMin, deadline, gId ?: goal.id, isMinDay)
                showAddLinkedTaskDialog = false
            }
        )
    }

    if (showAddChildGoalDialog) {
        var childTitle by remember { mutableStateOf("") }
        var childMetric by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddChildGoalDialog = false },
            title = { Text("יעד תחת '${goal.title}'") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = childTitle, onValueChange = { childTitle = it }, label = { Text("שם היעד") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = childMetric, onValueChange = { childMetric = it }, label = { Text("מדד הצלחה (אופציונלי)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (childTitle.isNotBlank()) {
                            onAddChildGoal(
                                childTitle.trim(),
                                "",
                                GoalHorizon.SHORT,
                                domain,
                                goal.deadlineDate,
                                TaskPriority.MEDIUM,
                                "",
                                GoalLevel.GOAL,
                                goal.id,
                                childMetric.trim(),
                                GoalProgressMode.AUTO
                            )
                            showAddChildGoalDialog = false
                        }
                    },
                    enabled = childTitle.isNotBlank()
                ) { Text("הוסף יעד") }
            },
            dismissButton = { TextButton(onClick = { showAddChildGoalDialog = false }) { Text("ביטול") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("מחיקת מטרה") },
            text = { Text("המשימות והיעדים הקשורים יישמרו במערכת ורק ינותקו מהמטרה הזו. להמשיך?") },
            confirmButton = {
                Button(onClick = {
                    showDeleteConfirm = false
                    onDeleteGoal(goal.id)
                    onBack()
                }) { Text("מחק") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("ביטול") } }
        )
    }

    when (breakdownState) {
        is BreakdownUiState.Loading -> {
            AlertDialog(
                onDismissRequest = onDismissBreakdown,
                title = { Text("מפרק מטרה לצעדים") },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Text("המאמן בונה הצעה לצעדים מציאותיים...")
                    }
                },
                confirmButton = {}
            )
        }
        is BreakdownUiState.Error -> {
            AlertDialog(
                onDismissRequest = onDismissBreakdown,
                title = { Text("לא ניתן לפרק כרגע") },
                text = { Text(breakdownState.message) },
                confirmButton = { Button(onClick = onDismissBreakdown) { Text("הבנתי") } }
            )
        }
        is BreakdownUiState.Ready -> {
            val selected = remember(breakdownState.suggestedSteps) {
                mutableStateMapOf<Int, Boolean>().apply {
                    breakdownState.suggestedSteps.indices.forEach { put(it, true) }
                }
            }
            var addFirstToToday by remember { mutableStateOf(true) }
            AlertDialog(
                onDismissRequest = onDismissBreakdown,
                title = { Text("אישור אבני דרך: ${breakdownState.goal.title}") },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        breakdownState.suggestedSteps.forEachIndexed { idx, step ->
                            val checked = selected[idx] ?: true
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { selected[idx] = !checked },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = checked, onCheckedChange = { selected[idx] = it })
                                Text(step, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("הוסף צעד ראשון למשימות היום", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = addFirstToToday, onCheckedChange = { addFirstToToday = it })
                        }
                    }
                },
                confirmButton = {
                    val chosen = breakdownState.suggestedSteps.filterIndexed { idx, _ -> selected[idx] == true }
                    Button(
                        onClick = { onConfirmBreakdown(breakdownState.goal, chosen, addFirstToToday) },
                        enabled = chosen.isNotEmpty()
                    ) { Text("אשר (${chosen.size})") }
                },
                dismissButton = { TextButton(onClick = onDismissBreakdown) { Text("ביטול") } }
            )
        }
        BreakdownUiState.Idle -> Unit
    }
}

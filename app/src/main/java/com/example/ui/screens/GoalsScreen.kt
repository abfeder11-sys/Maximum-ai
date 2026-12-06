package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.GoalEntity
import com.example.data.local.GoalStepEntity
import com.example.data.model.GoalHorizon
import com.example.data.model.GrowthDomain
import com.example.ui.BreakdownUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.MaxLime
import com.example.ui.theme.MaxOnLime
import com.example.ui.theme.MaxSuccess
import com.example.ui.theme.MaxWarning

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    goals: List<GoalEntity>,
    goalSteps: List<GoalStepEntity>,
    breakdownState: BreakdownUiState,
    onAddGoal: (String, String, GoalHorizon, GrowthDomain, String?) -> Unit,
    onToggleGoalCompleted: (GoalEntity) -> Unit,
    onDeleteGoal: (Long) -> Unit,
    onAddStep: (Long, String) -> Unit,
    onToggleStep: (GoalStepEntity) -> Unit,
    onDeleteStep: (Long) -> Unit,
    onRequestAiBreakdown: (GoalEntity) -> Unit,
    onConfirmBreakdown: (GoalEntity, List<String>, Boolean) -> Unit,
    onDismissBreakdown: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedHorizon by remember { mutableStateOf<GoalHorizon?>(null) }
    var showAddGoalDialog by remember { mutableStateOf(false) }
    var selectedGoalForSheet by remember { mutableStateOf<GoalEntity?>(null) }

    val filteredGoals = remember(goals, selectedHorizon) {
        if (selectedHorizon == null) goals
        else goals.filter { GoalHorizon.fromKey(it.horizon) == selectedHorizon }
    }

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
                Column {
                    Text("מטרות", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "הקש על מטרה לפירוט צעדים",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaxLime,
                    modifier = Modifier
                        .size(40.dp)
                        .clickable { showAddGoalDialog = true }
                        .testTag("add_goal_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "מטרה חדשה", tint = MaxOnLime)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GoalHorizonChip("הכל", selectedHorizon == null) { selectedHorizon = null }
                GoalHorizon.entries.forEach { horizon ->
                    GoalHorizonChip(horizon.titleHe, selectedHorizon == horizon) {
                        selectedHorizon = horizon
                    }
                }
            }
        }

        if (filteredGoals.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Flag,
                    title = "אין מטרות עדיין",
                    subtitle = "הגדר מטרה אחת ברורה ופרק אותה לצעדים קטנים.",
                    actionLabel = "הוסף מטרה",
                    onAction = { showAddGoalDialog = true }
                )
            }
        } else {
            items(filteredGoals, key = { it.id }) { goal ->
                val steps = goalSteps.filter { it.goalId == goal.id }
                val doneSteps = steps.count { it.isCompleted }
                val progress = when {
                    goal.isCompleted -> 1f
                    steps.isNotEmpty() -> doneSteps.toFloat() / steps.size
                    else -> 0f
                }
                val domain = GrowthDomain.fromKey(goal.domain)

                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (goal.isCompleted) MaxSuccess.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedGoalForSheet = goal }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = goal.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    textDecoration = if (goal.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                )
                                Text(
                                    text = "${GoalHorizon.fromKey(goal.horizon).titleHe} · ${domain.titleHe}" +
                                        if (!goal.deadlineDate.isNullOrBlank()) " · יעד ${goal.deadlineDate}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = if (goal.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.ChevronLeft,
                                contentDescription = "פתיחת פרטי מטרה",
                                tint = if (goal.isCompleted) MaxSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (goal.isCompleted) MaxSuccess else domain.accentColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Text(
                                text = if (steps.isEmpty()) "ללא צעדים" else "$doneSteps/${steps.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    // Focused Goal Detail Bottom Sheet
    selectedGoalForSheet?.let { current ->
        val liveGoal = goals.firstOrNull { it.id == current.id } ?: current
        val steps = goalSteps.filter { it.goalId == liveGoal.id }
        var newStepText by remember(liveGoal.id) { mutableStateOf("") }

        ModalBottomSheet(
            onDismissRequest = { selectedGoalForSheet = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(liveGoal.title, style = MaterialTheme.typography.titleLarge)
                        if (liveGoal.description.isNotBlank()) {
                            Text(
                                liveGoal.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = { onToggleGoalCompleted(liveGoal) }) {
                        Icon(
                            imageVector = if (liveGoal.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = "סמן מטרה כהושלמה",
                            tint = if (liveGoal.isCompleted) MaxSuccess else MaxLime
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Text("צעדים לביצוע", style = MaterialTheme.typography.titleSmall)
                if (steps.isEmpty()) {
                    Text(
                        "עדיין לא הוגדרו צעדים למטרה זו.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    steps.forEach { step ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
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
                        placeholder = { Text("הוסף צעד ידנית...") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    IconButton(
                        onClick = {
                            if (newStepText.isNotBlank()) {
                                onAddStep(liveGoal.id, newStepText)
                                newStepText = ""
                            }
                        },
                        enabled = newStepText.isNotBlank(),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "הוסף צעד")
                    }
                }

                Button(
                    onClick = { onRequestAiBreakdown(liveGoal) },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MaxLime, contentColor = MaxOnLime),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("פרק לצעדים עם המאמן")
                }

                TextButton(
                    onClick = {
                        onDeleteGoal(liveGoal.id)
                        selectedGoalForSheet = null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("מחק מטרה", color = MaxWarning)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showAddGoalDialog) {
        AddGoalDialog(
            onDismiss = { showAddGoalDialog = false },
            onSave = { title, desc, horizon, domain, deadline ->
                onAddGoal(title, desc, horizon, domain, deadline)
                showAddGoalDialog = false
            }
        )
    }

    when (breakdownState) {
        is BreakdownUiState.Loading -> {
            AlertDialog(
                onDismissRequest = onDismissBreakdown,
                title = { Text("מפרק מטרה לצעדים") },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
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
                confirmButton = {
                    Button(onClick = onDismissBreakdown) { Text("הבנתי") }
                }
            )
        }
        is BreakdownUiState.Ready -> {
            BreakdownApprovalDialog(
                goal = breakdownState.goal,
                suggestions = breakdownState.suggestedSteps,
                onConfirm = { approved, addFirstToToday ->
                    onConfirmBreakdown(breakdownState.goal, approved, addFirstToToday)
                },
                onDismiss = onDismissBreakdown
            )
        }
        BreakdownUiState.Idle -> Unit
    }
}

@Composable
private fun GoalHorizonChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaxLime.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaxLime.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaxLime else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun AddGoalDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, GoalHorizon, GrowthDomain, String?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var horizon by remember { mutableStateOf(GoalHorizon.SHORT) }
    var domain by remember { mutableStateOf(GrowthDomain.CAREER_MONEY) }
    var deadline by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("מטרה חדשה") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("מה תרצה להשיג?") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("למה זה חשוב לך? (אופציונלי)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
                Text("טווח זמן", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GoalHorizon.entries.forEach { h ->
                        FilterChip(
                            selected = horizon == h,
                            onClick = { horizon = h },
                            label = { Text(h.titleHe) }
                        )
                    }
                }
                Text("תחום התפתחות", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GrowthDomain.entries.forEach { d ->
                        FilterChip(
                            selected = domain == d,
                            onClick = { domain = d },
                            label = { Text(d.titleHe) }
                        )
                    }
                }
                OutlinedTextField(
                    value = deadline,
                    onValueChange = { deadline = it },
                    label = { Text("מועד יעד (למשל 2026-12-31, לא חובה)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(title, description, horizon, domain, deadline.trim().ifBlank { null })
                    }
                },
                enabled = title.isNotBlank()
            ) { Text("שמור מטרה") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ביטול") }
        }
    )
}

@Composable
private fun BreakdownApprovalDialog(
    goal: GoalEntity,
    suggestions: List<String>,
    onConfirm: (List<String>, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val selected = remember(suggestions) {
        mutableStateMapOf<Int, Boolean>().apply {
            suggestions.indices.forEach { put(it, true) }
        }
    }
    var addFirstToToday by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("אישור צעדים למטרה: ${goal.title}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "בחר אילו צעדים תרצה להוסיף בפועל:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                suggestions.forEachIndexed { idx, step ->
                    val checked = selected[idx] ?: true
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selected[idx] = !checked },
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
            val chosen = suggestions.filterIndexed { idx, _ -> selected[idx] == true }
            Button(
                onClick = { onConfirm(chosen, addFirstToToday) },
                enabled = chosen.isNotEmpty()
            ) { Text("אשר והוסף (${chosen.size})") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ביטול") }
        }
    )
}

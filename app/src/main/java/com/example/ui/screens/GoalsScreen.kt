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
import androidx.compose.material.icons.rounded.EmojiEvents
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.ChallengeEntity
import com.example.data.local.GoalEntity
import com.example.data.local.GoalStepEntity
import com.example.data.local.HabitEntity
import com.example.data.local.TaskEntity
import com.example.data.model.ChallengeStatus
import com.example.data.model.GoalHorizon
import com.example.data.model.GoalStatus
import com.example.data.model.GrowthDomain
import com.example.data.model.TaskPriority
import com.example.ui.BreakdownUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.MaxLime
import com.example.ui.theme.MaxOnLime
import com.example.ui.theme.MaxSkyBlue
import com.example.ui.theme.MaxSuccess
import com.example.ui.theme.MaxWarning

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    todayKey: String,
    goals: List<GoalEntity>,
    goalSteps: List<GoalStepEntity>,
    habits: List<HabitEntity>,
    tasks: List<TaskEntity>,
    challenges: List<ChallengeEntity>,
    breakdownState: BreakdownUiState,
    challengeAiError: String?,
    onAddGoal: (String, String, GoalHorizon, GrowthDomain, String?, TaskPriority, String) -> Unit,
    onUpdateGoal: (GoalEntity) -> Unit,
    onToggleGoalCompleted: (GoalEntity) -> Unit,
    onDeleteGoal: (Long) -> Unit,
    onAddStep: (Long, String) -> Unit,
    onToggleStep: (GoalStepEntity) -> Unit,
    onDeleteStep: (Long) -> Unit,
    onRequestAiBreakdown: (GoalEntity) -> Unit,
    onConfirmBreakdown: (GoalEntity, List<String>, Boolean) -> Unit,
    onDismissBreakdown: () -> Unit,
    onAddChallenge: (String, String, GrowthDomain, Int) -> Unit,
    onRequestAiChallenge: () -> Unit,
    onApproveChallenge: (ChallengeEntity) -> Unit,
    onStopChallenge: (ChallengeEntity) -> Unit,
    onToggleChallengeToday: (ChallengeEntity) -> Unit,
    onDeleteChallenge: (Long) -> Unit,
    onDismissChallengeAiError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedHorizon by remember { mutableStateOf<GoalHorizon?>(null) }
    var showAddGoalDialog by remember { mutableStateOf(false) }
    var showAddChallengeDialog by remember { mutableStateOf(false) }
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
                    Text("מטרות ואתגרים", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "הקש על מטרה לצפייה באבני דרך, הערות והרגלים קשורים",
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
            Spacer(Modifier.height(10.dp))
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
                    subtitle = "הגדר מטרה אחת ברורה ופרק אותה לאבני דרך קטנות.",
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
                val status = GoalStatus.fromKey(goal.status)
                val priority = TaskPriority.fromKey(goal.priority)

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
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                    text = "${GoalHorizon.fromKey(goal.horizon).titleHe} · ${domain.titleHe} · ${status.titleHe} · עדיפות ${priority.titleHe}" +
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
                                text = if (steps.isEmpty()) "ללא אבני דרך" else "$doneSteps/${steps.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Challenges Section
        item {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("אתגרי התפתחות", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onRequestAiChallenge,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("ai_propose_challenge_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaxLime)
                        Spacer(Modifier.width(4.dp))
                        Text("הצעת AI", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { showAddChallengeDialog = true },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("add_challenge_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("אתגר", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        if (challenges.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.EmojiEvents,
                    title = "אין אתגרים פעילים",
                    subtitle = "הוסף אתגר קצר של 7–21 ימים או בקש מהמאמן הצעה מותאמת.",
                    actionLabel = "צור אתגר",
                    onAction = { showAddChallengeDialog = true }
                )
            }
        } else {
            items(challenges, key = { "ch_${it.id}" }) { challenge ->
                val status = ChallengeStatus.fromKey(challenge.status)
                val completedDates = challenge.completedDatesCsv.split(",").filter { it.isNotBlank() }
                val doneToday = todayKey in completedDates
                val ratio = (completedDates.size.toFloat() / challenge.durationDays.coerceAtLeast(1)).coerceIn(0f, 1f)

                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        when (status) {
                            ChallengeStatus.PROPOSED -> MaxLime.copy(alpha = 0.6f)
                            ChallengeStatus.COMPLETED -> MaxSuccess.copy(alpha = 0.5f)
                            else -> MaterialTheme.colorScheme.outline
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(challenge.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${GrowthDomain.fromKey(challenge.domain).titleHe} · ${status.titleHe} · ${completedDates.size}/${challenge.durationDays} ימים",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (status == ChallengeStatus.PROPOSED) MaxLime else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteChallenge(challenge.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "מחק אתגר", modifier = Modifier.size(18.dp))
                            }
                        }
                        if (challenge.description.isNotBlank()) {
                            Text(challenge.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                            color = MaxLime,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            when (status) {
                                ChallengeStatus.PROPOSED -> {
                                    Button(
                                        onClick = { onApproveChallenge(challenge) },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = MaxLime, contentColor = MaxOnLime)
                                    ) { Text("אשר והתחל") }
                                    OutlinedButton(onClick = { onDeleteChallenge(challenge.id) }, shape = CircleShape) {
                                        Text("דחה")
                                    }
                                }
                                ChallengeStatus.ACTIVE -> {
                                    Button(
                                        onClick = { onToggleChallengeToday(challenge) },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (doneToday) MaxSuccess else MaxLime,
                                            contentColor = MaxOnLime
                                        )
                                    ) { Text(if (doneToday) "בוצע היום ✓" else "סמן יום היום") }
                                    OutlinedButton(onClick = { onStopChallenge(challenge) }, shape = CircleShape) {
                                        Text("הפסק")
                                    }
                                }
                                else -> Unit
                            }
                        }
                    }
                }
            }
        }
    }

    // Goal Detail Bottom Sheet
    selectedGoalForSheet?.let { current ->
        val liveGoal = goals.firstOrNull { it.id == current.id } ?: current
        val steps = goalSteps.filter { it.goalId == liveGoal.id }
        val relatedHabits = habits.filter { it.domain == liveGoal.domain }
        val relatedTasks = tasks.filter { it.goalId == liveGoal.id }
        var newStepText by remember(liveGoal.id) { mutableStateOf("") }
        var notesDraft by remember(liveGoal.id, liveGoal.notes) { mutableStateOf(liveGoal.notes) }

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
                            Text(liveGoal.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

                // Status Switcher
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoalStatus.entries.forEach { st ->
                        FilterChip(
                            selected = GoalStatus.fromKey(liveGoal.status) == st,
                            onClick = {
                                onUpdateGoal(liveGoal.copy(status = st.name, isCompleted = st == GoalStatus.COMPLETED))
                            },
                            label = { Text(st.titleHe) }
                        )
                    }
                }

                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = { notesDraft = it },
                    label = { Text("הערות למטרה") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
                if (notesDraft != liveGoal.notes) {
                    OutlinedButton(onClick = { onUpdateGoal(liveGoal.copy(notes = notesDraft)) }) {
                        Text("שמור הערות")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Text("אבני דרך וצעדים (${steps.size})", style = MaterialTheme.typography.titleSmall)

                if (steps.isEmpty()) {
                    Text("עדיין לא הוגדרו צעדים למטרה זו.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        placeholder = { Text("הוסף אבן דרך ידנית...") },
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

                if (relatedHabits.isNotEmpty() || relatedTasks.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    if (relatedTasks.isNotEmpty()) {
                        Text("משימות מקושרות (${relatedTasks.size}):", style = MaterialTheme.typography.labelLarge, color = MaxSkyBlue)
                        relatedTasks.take(4).forEach { Text("• ${it.title}", style = MaterialTheme.typography.bodySmall) }
                    }
                    if (relatedHabits.isNotEmpty()) {
                        Text("הרגלים בתחום:", style = MaterialTheme.typography.labelLarge, color = MaxLime)
                        relatedHabits.take(4).forEach { Text("• ${it.title}", style = MaterialTheme.typography.bodySmall) }
                    }
                }

                Button(
                    onClick = { onRequestAiBreakdown(liveGoal) },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MaxLime, contentColor = MaxOnLime),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("פרק לאבני דרך עם המאמן")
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
            onSave = { title, desc, horizon, domain, deadline, priority, notes ->
                onAddGoal(title, desc, horizon, domain, deadline, priority, notes)
                showAddGoalDialog = false
            }
        )
    }

    if (showAddChallengeDialog) {
        AddChallengeDialog(
            onDismiss = { showAddChallengeDialog = false },
            onSave = { title, desc, domain, days ->
                onAddChallenge(title, desc, domain, days)
                showAddChallengeDialog = false
            }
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

    challengeAiError?.let { errorMessage ->
        AlertDialog(
            onDismissRequest = onDismissChallengeAiError,
            title = { Text("שגיאה בהצעת אתגר AI") },
            text = { Text(errorMessage) },
            confirmButton = { Button(onClick = onDismissChallengeAiError) { Text("הבנתי") } }
        )
    }
}

@Composable
private fun GoalHorizonChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaxLime.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) MaxLime.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline),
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
    onSave: (String, String, GoalHorizon, GrowthDomain, String?, TaskPriority, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var horizon by remember { mutableStateOf(GoalHorizon.SHORT) }
    var domain by remember { mutableStateOf(GrowthDomain.CAREER_MONEY) }
    var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var deadline by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("מטרה חדשה") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("מה תרצה להשיג?") },
                    modifier = Modifier.fillMaxWidth().testTag("goal_title_input"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("למה זה חשוב? (אופציונלי)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
                Text("עדיפות", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.titleHe) })
                    }
                }
                Text("טווח זמן", style = MaterialTheme.typography.titleSmall)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoalHorizon.entries.forEach { h ->
                        FilterChip(selected = horizon == h, onClick = { horizon = h }, label = { Text(h.titleHe) })
                    }
                }
                Text("תחום התפתחות", style = MaterialTheme.typography.titleSmall)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GrowthDomain.entries.forEach { d ->
                        FilterChip(selected = domain == d, onClick = { domain = d }, label = { Text(d.titleHe) })
                    }
                }
                OutlinedTextField(
                    value = deadline,
                    onValueChange = { deadline = it },
                    label = { Text("מועד יעד (למשל 2026-12-31, לא חובה)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("הערות (אופציונלי)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(title, description, horizon, domain, deadline.trim().ifBlank { null }, priority, notes)
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_goal_button")
            ) { Text("שמור מטרה") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ביטול") } }
    )
}

@Composable
private fun AddChallengeDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, GrowthDomain, Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var domain by remember { mutableStateOf(GrowthDomain.SELF_MASTERY) }
    var days by remember { mutableIntStateOf(7) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("אתגר אישי חדש") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("שם האתגר (למשל: 7 ימים בלי מסכים לפני שינה)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("תיאור וכלל הצלחה") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
                Text("תחום", style = MaterialTheme.typography.titleSmall)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GrowthDomain.entries.forEach { d ->
                        FilterChip(selected = domain == d, onClick = { domain = d }, label = { Text(d.titleHe) })
                    }
                }
                Text("משך האתגר: $days ימים", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = days.toFloat(),
                    onValueChange = { days = it.toInt().coerceIn(3, 30) },
                    valueRange = 3f..30f
                )
            }
        },
        confirmButton = {
            Button(onClick = { if (title.isNotBlank()) onSave(title, description, domain, days) }, enabled = title.isNotBlank()) {
                Text("התחל אתגר")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ביטול") } }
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
        mutableStateMapOf<Int, Boolean>().apply { suggestions.indices.forEach { put(it, true) } }
    }
    var addFirstToToday by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("אישור צעדים למטרה: ${goal.title}") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("בחר אילו אבני דרך להוסיף בפועל:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                suggestions.forEachIndexed { idx, step ->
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
            val chosen = suggestions.filterIndexed { idx, _ -> selected[idx] == true }
            Button(onClick = { onConfirm(chosen, addFirstToToday) }, enabled = chosen.isNotEmpty()) {
                Text("אשר והוסף (${chosen.size})")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ביטול") } }
    )
}

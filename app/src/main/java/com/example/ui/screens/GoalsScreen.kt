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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.SubdirectoryArrowLeft
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.analytics.AnalyticsEngine
import com.example.data.local.ChallengeEntity
import com.example.data.local.GoalEntity
import com.example.data.local.GoalStepEntity
import com.example.data.local.TaskEntity
import com.example.data.model.ChallengeCategory
import com.example.data.model.ChallengePreset
import com.example.data.model.GoalHorizon
import com.example.data.model.GoalLevel
import com.example.data.model.GoalProgressMode
import com.example.data.model.GoalStatus
import com.example.data.model.GrowthDomain
import com.example.data.model.TaskPriority
import com.example.ui.components.ChallengesSectionContent
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.MaxLime
import com.example.ui.theme.MaxOnLime
import com.example.ui.theme.MaxSkyBlue
import com.example.ui.theme.MaxSuccess

@Composable
fun GoalsScreen(
    todayKey: String,
    goals: List<GoalEntity>,
    goalSteps: List<GoalStepEntity>,
    tasks: List<TaskEntity>,
    challenges: List<ChallengeEntity>,
    challengeAiError: String?,
    onOpenGoalDetail: (Long) -> Unit,
    onAddGoal: (
        String, String, GoalHorizon, GrowthDomain, String?, TaskPriority,
        String, GoalLevel, Long?, String, GoalProgressMode
    ) -> Unit,
    onStartPresetChallenge: (ChallengePreset, Boolean) -> Unit,
    onAddChallenge: (String, String, GrowthDomain, Int, ChallengeCategory, String, String, Boolean) -> Unit,
    onRequestAiChallenge: () -> Unit,
    onApproveChallenge: (ChallengeEntity) -> Unit,
    onPauseChallenge: (ChallengeEntity) -> Unit,
    onResumeChallenge: (ChallengeEntity) -> Unit,
    onStopChallenge: (ChallengeEntity) -> Unit,
    onToggleChallengeToday: (ChallengeEntity) -> Unit,
    onIntegrateChallengeToday: (ChallengeEntity) -> Unit,
    onDeleteChallenge: (Long) -> Unit,
    onDismissChallengeAiError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSection by remember { mutableIntStateOf(0) } // 0 = Goals Hierarchy, 1 = Challenges
    var selectedLevelFilter by remember { mutableStateOf<GoalLevel?>(null) }
    var selectedHorizon by remember { mutableStateOf<GoalHorizon?>(null) }
    var showAddGoalDialog by remember { mutableStateOf(false) }

    val superGoals = remember(goals) { goals.filter { GoalLevel.fromKey(it.level) == GoalLevel.SUPER_GOAL } }
    val filteredGoals = remember(goals, selectedLevelFilter, selectedHorizon) {
        goals.filter { g ->
            (selectedLevelFilter == null || GoalLevel.fromKey(g.level) == selectedLevelFilter) &&
                (selectedHorizon == null || GoalHorizon.fromKey(g.horizon) == selectedHorizon)
        }.sortedWith(
            compareBy<GoalEntity> { it.isCompleted }
                .thenBy { if (GoalLevel.fromKey(it.level) == GoalLevel.SUPER_GOAL) 0 else 1 }
                .thenBy { it.parentGoalId ?: Long.MAX_VALUE }
        )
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
                Column(modifier = Modifier.weight(1f)) {
                    Text("מטרות ואתגרים", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "מטרות על ← יעדים ← משימות · לחץ על מטרה למסך הפירוט",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaxLime,
                    modifier = Modifier
                        .size(42.dp)
                        .clickable { showAddGoalDialog = true }
                        .testTag("add_goal_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "מטרה חדשה", tint = MaxOnLime)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = activeSection == 0,
                    onClick = { activeSection = 0 },
                    label = { Text("היררכיית מטרות (${goals.size})") },
                    modifier = Modifier.testTag("goals_section_chip")
                )
                FilterChip(
                    selected = activeSection == 1,
                    onClick = { activeSection = 1 },
                    label = { Text("אתגרים וספרייה (${challenges.size})") },
                    modifier = Modifier.testTag("challenges_section_chip")
                )
            }
        }

        if (activeSection == 0) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GoalFilterPill("הכל", selectedLevelFilter == null) { selectedLevelFilter = null }
                        GoalFilterPill("מטרות על", selectedLevelFilter == GoalLevel.SUPER_GOAL) {
                            selectedLevelFilter = GoalLevel.SUPER_GOAL
                        }
                        GoalFilterPill("יעדים", selectedLevelFilter == GoalLevel.GOAL) {
                            selectedLevelFilter = GoalLevel.GOAL
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GoalFilterPill("כל הטווחים", selectedHorizon == null) { selectedHorizon = null }
                        GoalHorizon.entries.forEach { horizon ->
                            GoalFilterPill(horizon.titleHe, selectedHorizon == horizon) {
                                selectedHorizon = horizon
                            }
                        }
                    }
                }
            }

            if (filteredGoals.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Flag,
                        title = "אין מטרות עדיין",
                        subtitle = "התחל בהגדרת מטרת על או יעד ברור, ופרוס אותו לצעדים ומשימות.",
                        actionLabel = "הוסף מטרה",
                        onAction = { showAddGoalDialog = true }
                    )
                }
            } else {
                items(filteredGoals, key = { it.id }) { goal ->
                    val (pct, detail) = AnalyticsEngine.computeGoalProgress(goal, goalSteps, tasks, goals)
                    val domain = GrowthDomain.fromKey(goal.domain)
                    val status = GoalStatus.fromKey(goal.status)
                    val level = GoalLevel.fromKey(goal.level)
                    val parentTitle = goal.parentGoalId?.let { pid -> goals.firstOrNull { it.id == pid }?.title }
                    val childCount = goals.count { it.parentGoalId == goal.id }

                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            1.dp,
                            when {
                                goal.isCompleted -> MaxSuccess.copy(alpha = 0.45f)
                                level == GoalLevel.SUPER_GOAL -> MaxLime.copy(alpha = 0.55f)
                                else -> MaterialTheme.colorScheme.outline
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = if (goal.parentGoalId != null && selectedLevelFilter == null) 14.dp else 0.dp)
                            .clickable { onOpenGoalDetail(goal.id) }
                            .testTag("goal_card_${goal.id}")
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (goal.parentGoalId != null) {
                                            Icon(Icons.Rounded.SubdirectoryArrowLeft, contentDescription = null, tint = MaxSkyBlue, modifier = Modifier.size(14.dp))
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (level == GoalLevel.SUPER_GOAL) MaxLime.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = level.titleHe,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (level == GoalLevel.SUPER_GOAL) MaxLime else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (childCount > 0) {
                                            Text("· $childCount יעדים", style = MaterialTheme.typography.labelSmall, color = MaxSkyBlue)
                                        }
                                    }

                                    Text(
                                        text = goal.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        textDecoration = if (goal.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    if (parentTitle != null) {
                                        Text("תחת: $parentTitle", style = MaterialTheme.typography.labelSmall, color = MaxSkyBlue)
                                    }
                                    Text(
                                        text = "${domain.titleHe} · ${GoalHorizon.fromKey(goal.horizon).titleHe} · ${status.titleHe}" +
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
                                    progress = { (pct / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = if (goal.isCompleted) MaxSuccess else domain.accentColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                                Text(
                                    text = "$pct% · $detail",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        } else {
            item {
                ChallengesSectionContent(
                    todayKey = todayKey,
                    challenges = challenges,
                    onStartPreset = onStartPresetChallenge,
                    onAddCustomChallenge = onAddChallenge,
                    onRequestAiChallenge = onRequestAiChallenge,
                    onApproveChallenge = onApproveChallenge,
                    onPauseChallenge = onPauseChallenge,
                    onResumeChallenge = onResumeChallenge,
                    onStopChallenge = onStopChallenge,
                    onToggleChallengeToday = onToggleChallengeToday,
                    onIntegrateToday = onIntegrateChallengeToday,
                    onDeleteChallenge = onDeleteChallenge
                )
            }
        }
    }

    if (showAddGoalDialog) {
        AddGoalV2Dialog(
            superGoals = superGoals,
            onDismiss = { showAddGoalDialog = false },
            onSave = { title, desc, horizon, domain, deadline, priority, notes, level, parentId, metric, mode ->
                onAddGoal(title, desc, horizon, domain, deadline, priority, notes, level, parentId, metric, mode)
                showAddGoalDialog = false
            }
        )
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
private fun GoalFilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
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
private fun AddGoalV2Dialog(
    superGoals: List<GoalEntity>,
    onDismiss: () -> Unit,
    onSave: (
        String, String, GoalHorizon, GrowthDomain, String?, TaskPriority,
        String, GoalLevel, Long?, String, GoalProgressMode
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var successMetric by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var level by remember { mutableStateOf(GoalLevel.GOAL) }
    var parentGoalId by remember { mutableStateOf<Long?>(null) }
    var progressMode by remember { mutableStateOf(GoalProgressMode.AUTO) }
    var horizon by remember { mutableStateOf(GoalHorizon.SHORT) }
    var domain by remember { mutableStateOf(GrowthDomain.CAREER_MONEY) }
    var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var deadline by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("מטרה / יעד חדש") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("רמה בהיררכיה", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoalLevel.entries.forEach { lvl ->
                        FilterChip(
                            selected = level == lvl,
                            onClick = {
                                level = lvl
                                if (lvl == GoalLevel.SUPER_GOAL) {
                                    parentGoalId = null
                                    horizon = GoalHorizon.LONG
                                }
                            },
                            label = { Text(lvl.titleHe) }
                        )
                    }
                }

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
                OutlinedTextField(
                    value = successMetric,
                    onValueChange = { successMetric = it },
                    label = { Text("איך תדע שהצלחת? (מדד הצלחה)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                if (level == GoalLevel.GOAL && superGoals.isNotEmpty()) {
                    Text("שיוך למטרת על (אופציונלי)", style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = parentGoalId == null, onClick = { parentGoalId = null }, label = { Text("יעד עצמאי") })
                        superGoals.forEach { sg ->
                            FilterChip(selected = parentGoalId == sg.id, onClick = { parentGoalId = sg.id }, label = { Text(sg.title.take(18)) })
                        }
                    }
                }

                Text("שיטת חישוב התקדמות", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoalProgressMode.entries.forEach { pm ->
                        FilterChip(selected = progressMode == pm, onClick = { progressMode = pm }, label = { Text(pm.titleHe) })
                    }
                }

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
                    label = { Text("מועד יעד (YYYY-MM-DD, לא חובה)") },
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
                        onSave(
                            title, description, horizon, domain, deadline.trim().ifBlank { null },
                            priority, notes, level, parentGoalId, successMetric.trim(), progressMode
                        )
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_goal_button")
            ) { Text("שמור מטרה") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ביטול") } }
    )
}

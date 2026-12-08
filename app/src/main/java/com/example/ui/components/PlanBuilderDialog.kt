package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ai.CoachPlanDraft
import com.example.ai.CoachPlanTaskDraft
import com.example.ui.CoachPlanUiState
import com.example.ui.theme.MaxLime
import com.example.ui.theme.MaxOnLime
import com.example.ui.theme.MaxSkyBlue
import com.example.ui.theme.MaxWarning
import com.example.util.DateUtils

@Composable
fun CoachPlanBuilderDialog(
    planState: CoachPlanUiState,
    onRequestPlan: (goalRequest: String, clarificationAnswers: String) -> Unit,
    onUpdateDraft: (CoachPlanDraft) -> Unit,
    onConfirmSavePlan: (CoachPlanDraft) -> Unit,
    onDismiss: () -> Unit
) {
    var goalRequest by remember { mutableStateOf("") }
    var clarificationReply by remember { mutableStateOf("") }
    var newStepInput by remember { mutableStateOf("") }
    var newTaskInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaxLime, modifier = Modifier.size(20.dp))
                Text("בניית תוכנית עבודה (AI)")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (planState) {
                    CoachPlanUiState.Idle -> {
                        Text(
                            "ספר למאמן מה המטרה שלך, והוא יכין הצעה מלאה הכוללת אבני דרך ומשימות ראשונות שניתן לערוך לפני שמירה.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = goalRequest,
                            onValueChange = { goalRequest = it },
                            label = { Text("מה המטרה שברצונך לבנות לה תוכנית?") },
                            placeholder = { Text("למשל: להגיע לרמת שיחה טובה באנגלית ב-60 יום") },
                            modifier = Modifier.fillMaxWidth().testTag("plan_builder_goal_input"),
                            maxLines = 3
                        )
                    }

                    CoachPlanUiState.Loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = MaxLime)
                            Text("המאמן בונה תוכנית עבודה מותאמת...")
                        }
                    }

                    is CoachPlanUiState.Error -> {
                        Text(planState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    is CoachPlanUiState.Ready -> {
                        val draft = planState.draft
                        if (draft.coachSummary.isNotBlank()) {
                            Text(draft.coachSummary, style = MaterialTheme.typography.bodySmall, color = MaxLime)
                        }

                        if (!draft.clarifyingQuestion.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaxWarning.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, MaxWarning.copy(alpha = 0.45f))
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.QuestionAnswer, contentDescription = null, tint = MaxWarning, modifier = Modifier.size(16.dp))
                                        Text("שאלת הבהרה לדיוק התוכנית:", style = MaterialTheme.typography.labelMedium, color = MaxWarning)
                                    }
                                    Text(draft.clarifyingQuestion, style = MaterialTheme.typography.bodySmall)
                                    OutlinedTextField(
                                        value = clarificationReply,
                                        onValueChange = { clarificationReply = it },
                                        label = { Text("תשובתך (אופציונלי)") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            if (clarificationReply.isNotBlank()) {
                                                onRequestPlan(goalRequest.ifBlank { draft.goalTitle }, clarificationReply)
                                                clarificationReply = ""
                                            }
                                        },
                                        enabled = clarificationReply.isNotBlank(),
                                        shape = CircleShape
                                    ) { Text("דייק תוכנית לפי תשובתי") }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = draft.goalTitle,
                            onValueChange = { onUpdateDraft(draft.copy(goalTitle = it)) },
                            label = { Text("שם המטרה") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = draft.successMetric,
                            onValueChange = { onUpdateDraft(draft.copy(successMetric = it)) },
                            label = { Text("מדד הצלחה") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Text("אבני דרך (${draft.steps.size})", style = MaterialTheme.typography.titleSmall, color = MaxSkyBlue)
                        draft.steps.forEachIndexed { idx, step ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = step,
                                    onValueChange = { edited ->
                                        val updated = draft.steps.toMutableList().apply { set(idx, edited) }
                                        onUpdateDraft(draft.copy(steps = updated))
                                    },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                IconButton(onClick = {
                                    val updated = draft.steps.toMutableList().apply { removeAt(idx) }
                                    onUpdateDraft(draft.copy(steps = updated))
                                }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "הסר צעד", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = newStepInput,
                                onValueChange = { newStepInput = it },
                                placeholder = { Text("הוסף אבן דרך...") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            IconButton(
                                onClick = {
                                    if (newStepInput.isNotBlank()) {
                                        onUpdateDraft(draft.copy(steps = draft.steps + newStepInput.trim()))
                                        newStepInput = ""
                                    }
                                },
                                enabled = newStepInput.isNotBlank()
                            ) { Icon(Icons.Rounded.Add, contentDescription = "הוסף") }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Text("משימות מתוכננות (${draft.tasks.count { it.included }})", style = MaterialTheme.typography.titleSmall, color = MaxLime)
                        draft.tasks.forEachIndexed { idx, taskDraft ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = taskDraft.included,
                                    onCheckedChange = { checked ->
                                        val updated = draft.tasks.toMutableList().apply {
                                            set(idx, taskDraft.copy(included = checked))
                                        }
                                        onUpdateDraft(draft.copy(tasks = updated))
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    OutlinedTextField(
                                        value = taskDraft.title,
                                        onValueChange = { edited ->
                                            val updated = draft.tasks.toMutableList().apply {
                                                set(idx, taskDraft.copy(title = edited))
                                            }
                                            onUpdateDraft(draft.copy(tasks = updated))
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                    Text(
                                        text = "${taskDraft.scheduledDate} · ${taskDraft.scheduledTime ?: "ללא שעה"} · ${taskDraft.estimatedMinutes} דק׳",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = newTaskInput,
                                onValueChange = { newTaskInput = it },
                                placeholder = { Text("הוסף משימה לתוכנית...") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            IconButton(
                                onClick = {
                                    if (newTaskInput.isNotBlank()) {
                                        val added = CoachPlanTaskDraft(
                                            id = "manual_${System.currentTimeMillis()}",
                                            title = newTaskInput.trim(),
                                            scheduledDate = DateUtils.todayKey(),
                                            domain = draft.domain
                                        )
                                        onUpdateDraft(draft.copy(tasks = draft.tasks + added))
                                        newTaskInput = ""
                                    }
                                },
                                enabled = newTaskInput.isNotBlank()
                            ) { Icon(Icons.Rounded.Add, contentDescription = "הוסף משימה") }
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (planState) {
                CoachPlanUiState.Idle -> {
                    Button(
                        onClick = { onRequestPlan(goalRequest, "") },
                        enabled = goalRequest.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaxLime, contentColor = MaxOnLime),
                        modifier = Modifier.testTag("plan_builder_generate_button")
                    ) { Text("בנה הצעה") }
                }
                is CoachPlanUiState.Ready -> {
                    Button(
                        onClick = { onConfirmSavePlan(planState.draft) },
                        enabled = planState.draft.goalTitle.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaxLime, contentColor = MaxOnLime),
                        modifier = Modifier.testTag("plan_builder_confirm_save_button")
                    ) { Text("אשר ושמור למערכת") }
                }
                is CoachPlanUiState.Error -> {
                    Button(onClick = onDismiss) { Text("סגור") }
                }
                CoachPlanUiState.Loading -> {}
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("סגור") }
        }
    )
}

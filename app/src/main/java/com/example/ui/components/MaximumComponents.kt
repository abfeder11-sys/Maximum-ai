package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DailyCheckInEntity
import com.example.data.local.SummaryEntity
import com.example.data.model.GrowthDomain
import com.example.ui.SummaryGenerationState

@Composable
fun DomainTag(domain: GrowthDomain, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = domain.accentColor.copy(alpha = 0.12f)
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
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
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
                    singleLine = false,
                    maxLines = 2
                )
                OutlinedTextField(
                    value = obstacle,
                    onValueChange = { obstacle = it },
                    label = { Text("מה עלול להפריע היום? (אופציונלי)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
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
fun AddTaskDialog(
    defaultDateLabel: String,
    defaultScheduledDate: String,
    tomorrowDate: String,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        notes: String,
        domain: GrowthDomain,
        scheduledDate: String,
        scheduledTime: String?,
        isMostImportant: Boolean,
        isRecurring: Boolean,
        reminderTime: String?
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedDomain by remember { mutableStateOf(GrowthDomain.SELF_MASTERY) }
    var forTomorrow by remember { mutableStateOf(defaultDateLabel == "מחר") }
    var scheduledTime by remember { mutableStateOf("") }
    var reminderTime by remember { mutableStateOf("") }
    var isMit by remember { mutableStateOf(false) }
    var isRecurring by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("משימה חדשה") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("מה הצעד הבא?") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("הערה קצרה (אופציונלי)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !forTomorrow,
                        onClick = { forTomorrow = false },
                        label = { Text("להיום") }
                    )
                    FilterChip(
                        selected = forTomorrow,
                        onClick = { forTomorrow = true },
                        label = { Text("למחר") }
                    )
                }
                OutlinedTextField(
                    value = scheduledTime,
                    onValueChange = { scheduledTime = it },
                    label = { Text("שעה מתוכננת (למשל 18:30, לא חובה)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = reminderTime,
                    onValueChange = { reminderTime = it },
                    label = { Text("שעת תזכורת עדינה (למשל 18:15, לא חובה)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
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
                    Text("משימה קבועה", style = MaterialTheme.typography.bodyMedium)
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
                            if (forTomorrow) tomorrowDate else defaultScheduledDate,
                            scheduledTime.trim().ifBlank { null },
                            isMit,
                            isRecurring,
                            reminderTime.trim().ifBlank { null }
                        )
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_task_button")
            ) {
                Text("הוסף משימה")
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
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (isWeekly) "סיכום שבועי" else "סיכום יום")
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "סגירה")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (generationState is SummaryGenerationState.Loading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("המאמן מנסח תובנות קצרות מהנתונים שלך...")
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
                    SummaryField("מה עשיתי", latestSummary.doneSummary)
                    SummaryField("במה התקדמתי", latestSummary.progressSummary)
                    SummaryField("מה לא הספקתי", latestSummary.missedSummary)
                    SummaryField("מה למדתי (1–2 תובנות)", latestSummary.learnedInsight)
                    SummaryField(
                        if (isWeekly) "מה כדאי לשנות בשבוע הבא" else "מה כדאי לשנות מחר",
                        latestSummary.tomorrowChange
                    )
                } else {
                    Text(
                        text = "לחץ כדי להפיק סיכום מתוך המשימות, ההרגלים ובדיקות המצב האמיתיות שלך.",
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
                Text("סיכום מקומי מהיר")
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

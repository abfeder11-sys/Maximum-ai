package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.unit.dp
import com.example.data.local.ChallengeEntity
import com.example.data.model.ChallengeCategory
import com.example.data.model.ChallengeLibrary
import com.example.data.model.ChallengePreset
import com.example.data.model.ChallengeStatus
import com.example.data.model.GrowthDomain
import com.example.ui.theme.MaxLime
import com.example.ui.theme.MaxOnLime
import com.example.ui.theme.MaxSkyBlue
import com.example.ui.theme.MaxSuccess
import com.example.ui.theme.MaxWarning

@Composable
fun ChallengesSectionContent(
    todayKey: String,
    challenges: List<ChallengeEntity>,
    onStartPreset: (ChallengePreset, Boolean) -> Unit,
    onAddCustomChallenge: (String, String, GrowthDomain, Int, ChallengeCategory, String, String, Boolean) -> Unit,
    onRequestAiChallenge: () -> Unit,
    onApproveChallenge: (ChallengeEntity) -> Unit,
    onPauseChallenge: (ChallengeEntity) -> Unit,
    onResumeChallenge: (ChallengeEntity) -> Unit,
    onStopChallenge: (ChallengeEntity) -> Unit,
    onToggleChallengeToday: (ChallengeEntity) -> Unit,
    onIntegrateToday: (ChallengeEntity) -> Unit,
    onDeleteChallenge: (Long) -> Unit
) {
    var selectedCategoryFilter by remember { mutableStateOf<ChallengeCategory?>(null) }
    var showHistoryOnly by remember { mutableStateOf(false) }
    var showCustomDialog by remember { mutableStateOf(false) }

    val displayedChallenges = remember(challenges, showHistoryOnly) {
        if (showHistoryOnly) {
            challenges.filter {
                val st = ChallengeStatus.fromKey(it.status)
                st == ChallengeStatus.COMPLETED || st == ChallengeStatus.STOPPED
            }
        } else {
            challenges.filter {
                val st = ChallengeStatus.fromKey(it.status)
                st == ChallengeStatus.ACTIVE || st == ChallengeStatus.PROPOSED || st == ChallengeStatus.PAUSED
            }
        }
    }

    val filteredPresets = remember(selectedCategoryFilter) {
        if (selectedCategoryFilter == null) ChallengeLibrary.presets
        else ChallengeLibrary.presets.filter { it.category == selectedCategoryFilter }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Header + Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("אתגרים פעילים", style = MaterialTheme.typography.titleLarge)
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
                    onClick = { showCustomDialog = true },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("add_challenge_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("מותאם אישית", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Active vs History toggle
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !showHistoryOnly,
                onClick = { showHistoryOnly = false },
                label = { Text("פעילים והצעות") }
            )
            FilterChip(
                selected = showHistoryOnly,
                onClick = { showHistoryOnly = true },
                label = { Text("היסטוריית אתגרים") }
            )
        }

        if (displayedChallenges.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.EmojiEvents,
                title = if (showHistoryOnly) "אין עדיין היסטוריית אתגרים" else "אין אתגרים פעילים",
                subtitle = "בחר אתגר מוכן מספריית האתגרים למטה, צור אתגר מותאם אישית, או בקש הצעה ממאמן ה-AI.",
                actionLabel = if (!showHistoryOnly) "צור אתגר מותאם" else null,
                onAction = if (!showHistoryOnly) ({ showCustomDialog = true }) else null
            )
        } else {
            displayedChallenges.forEach { challenge ->
                val status = ChallengeStatus.fromKey(challenge.status)
                val cat = ChallengeCategory.fromKey(challenge.category)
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
                            ChallengeStatus.PAUSED -> MaxWarning.copy(alpha = 0.45f)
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
                                    "${cat.titleHe} · ${status.titleHe} · ${completedDates.size}/${challenge.durationDays} ימים",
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
                            color = if (status == ChallengeStatus.PAUSED) MaxWarning else MaxLime,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                                    OutlinedButton(
                                        onClick = { onIntegrateToday(challenge) },
                                        shape = CircleShape,
                                        modifier = Modifier.testTag("challenge_integrate_${challenge.id}")
                                    ) {
                                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("שלב בלו״ז היום")
                                    }
                                    OutlinedButton(onClick = { onPauseChallenge(challenge) }, shape = CircleShape) {
                                        Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("השהה")
                                    }
                                    OutlinedButton(onClick = { onStopChallenge(challenge) }, shape = CircleShape) {
                                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("הפסק")
                                    }
                                }
                                ChallengeStatus.PAUSED -> {
                                    Button(
                                        onClick = { onResumeChallenge(challenge) },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = MaxLime, contentColor = MaxOnLime)
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("המשך אתגר")
                                    }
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

        // Preset Challenges Library (8 Categories)
        Spacer(Modifier.height(6.dp))
        Text("ספריית אתגרים לפי קטגוריות", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedCategoryFilter == null,
                onClick = { selectedCategoryFilter = null },
                label = { Text("כל הקטגוריות") }
            )
            ChallengeCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategoryFilter == cat,
                    onClick = { selectedCategoryFilter = cat },
                    label = { Text(cat.titleHe) }
                )
            }
        }

        filteredPresets.forEach { preset ->
            val alreadyActive = challenges.any { it.presetId == preset.id && it.status == ChallengeStatus.ACTIVE.name }
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(preset.category.titleHe, style = MaterialTheme.typography.labelSmall, color = MaxSkyBlue)
                            Text(preset.title, style = MaterialTheme.typography.titleSmall)
                        }
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                            Text("${preset.durationDays} ימים", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                    Text(preset.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("פעולה יומית: ${preset.dailyTaskTitle}", style = MaterialTheme.typography.labelMedium, color = MaxLime)
                    Button(
                        onClick = { onStartPreset(preset, true) },
                        enabled = !alreadyActive,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = MaxLime, contentColor = MaxOnLime),
                        modifier = Modifier.fillMaxWidth().testTag("start_preset_${preset.id}")
                    ) {
                        Text(if (alreadyActive) "כבר פעיל אצלך" else "התחל אתגר ושלב בלו״ז")
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        AddCustomChallengeDialog(
            onDismiss = { showCustomDialog = false },
            onSave = { title, desc, domain, days, cat, goalDesc, dailyTask, integrate ->
                onAddCustomChallenge(title, desc, domain, days, cat, goalDesc, dailyTask, integrate)
                showCustomDialog = false
            }
        )
    }
}

@Composable
private fun AddCustomChallengeDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, GrowthDomain, Int, ChallengeCategory, String, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var goalDesc by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var dailyTaskTitle by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ChallengeCategory.SELF_DISCIPLINE) }
    var days by remember { mutableIntStateOf(7) }
    var integrateInSchedule by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("אתגר אישי חדש") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("שם האתגר") },
                    modifier = Modifier.fillMaxWidth().testTag("custom_challenge_title_input"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = goalDesc,
                    onValueChange = { goalDesc = it },
                    label = { Text("מטרת האתגר (מה זה בונה?)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("כלל הצלחה ותיאור") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
                OutlinedTextField(
                    value = dailyTaskTitle,
                    onValueChange = { dailyTaskTitle = it },
                    label = { Text("פעולה יומית לשיבוץ בלו״ז") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Text("קטגוריה", style = MaterialTheme.typography.titleSmall)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChallengeCategory.entries.forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.titleHe) })
                    }
                }
                Text("משך האתגר: $days ימים", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = days.toFloat(),
                    onValueChange = { days = it.toInt().coerceIn(3, 60) },
                    valueRange = 3f..30f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("הוסף אוטומטית למשימות היום", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = integrateInSchedule, onCheckedChange = { integrateInSchedule = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            title.trim(),
                            description.trim(),
                            category.defaultDomain,
                            days,
                            category,
                            goalDesc.trim(),
                            dailyTaskTitle.trim().ifBlank { title.trim() },
                            integrateInSchedule
                        )
                    }
                },
                enabled = title.isNotBlank()
            ) { Text("התחל אתגר") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ביטול") } }
    )
}

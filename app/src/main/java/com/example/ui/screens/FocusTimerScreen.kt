package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FocusSessionEntity
import com.example.data.local.TaskEntity
import com.example.ui.FocusTimerUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.MaxEmerald
import com.example.ui.theme.MaxLime
import com.example.ui.theme.MaxOnLime
import com.example.ui.theme.MaxSkyBlue
import com.example.util.DateUtils
import java.util.Locale

@Composable
fun FocusTimerScreen(
    timerState: FocusTimerUiState,
    todayTasks: List<TaskEntity>,
    focusHistory: List<FocusSessionEntity>,
    onConfigure: (minutes: Int, isBreak: Boolean, task: TaskEntity?) -> Unit,
    onSelectTask: (TaskEntity?) -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onStop: (savePartial: Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var customMinutes by remember(timerState.durationMinutes) { mutableIntStateOf(timerState.durationMinutes) }
    var isBreakMode by remember(timerState.isBreak) { mutableStateOf(timerState.isBreak) }
    val presets = listOf(15, 25, 45, 60)

    val totalSeconds = (timerState.durationMinutes * 60).coerceAtLeast(1)
    val progress = 1f - (timerState.remainingSeconds.toFloat() / totalSeconds).coerceIn(0f, 1f)
    val mins = timerState.remainingSeconds / 60
    val secs = timerState.remainingSeconds % 60
    val formattedClock = String.format(Locale.US, "%02d:%02d", mins, secs)

    val completedFocusSessions = focusHistory.filter { !it.isBreak }
    val totalFocusMinutes = completedFocusSessions.sumOf { it.actualMinutes }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "חזרה")
                    }
                    Column {
                        Text("טיימר מיקוד", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "סה״כ $totalFocusMinutes דקות מיקוד מתועדות",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Circular Timer Hero Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (timerState.isRunning) MaxLime.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = if (timerState.isBreak) "זמן הפסקה יזומה" else "סשן עבודה עמוקה",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (timerState.isBreak) MaxSkyBlue else MaxLime
                    )

                    Box(modifier = Modifier.size(200.dp), contentAlignment = Alignment.Center) {
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        val arcColor = if (timerState.isBreak) MaxSkyBlue else MaxLime
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = arcColor,
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formattedClock,
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (timerState.associatedTaskTitle.isNotBlank()) {
                                Text(
                                    text = timerState.associatedTaskTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!timerState.isRunning) {
                            Button(
                                onClick = onStartOrResume,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = MaxLime, contentColor = MaxOnLime),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("focus_start_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (timerState.remainingSeconds < totalSeconds) "המשך" else "התחל מיקוד")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onPause,
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("focus_pause_button")
                            ) {
                                Icon(Icons.Rounded.Pause, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("השהה")
                            }
                        }
                        if (timerState.isRunning || timerState.remainingSeconds < totalSeconds) {
                            OutlinedButton(
                                onClick = { onStop(true) },
                                shape = CircleShape,
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("focus_stop_button")
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("סיים ושמור")
                            }
                        }
                    }
                }
            }
        }

        // Configuration (only when not actively running)
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("הגדרת משך וקישור למשימה", style = MaterialTheme.typography.titleMedium)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        presets.forEach { preset ->
                            FilterChip(
                                selected = customMinutes == preset && !timerState.isRunning,
                                onClick = {
                                    if (!timerState.isRunning) {
                                        customMinutes = preset
                                        onConfigure(preset, isBreakMode, null)
                                    }
                                },
                                label = { Text("$preset דק׳") }
                            )
                        }
                    }

                    Text("משך מותאם: $customMinutes דקות", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = customMinutes.toFloat(),
                        onValueChange = {
                            if (!timerState.isRunning) {
                                customMinutes = it.toInt().coerceIn(5, 90)
                            }
                        },
                        onValueChangeFinished = {
                            if (!timerState.isRunning) {
                                onConfigure(customMinutes, isBreakMode, null)
                            }
                        },
                        valueRange = 5f..90f,
                        enabled = !timerState.isRunning
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("מצב הפסקה (במקום סשן עבודה)", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = isBreakMode,
                            enabled = !timerState.isRunning,
                            onCheckedChange = {
                                isBreakMode = it
                                val breakMin = if (it) 5 else 25
                                customMinutes = breakMin
                                onConfigure(breakMin, it, null)
                            }
                        )
                    }

                    val openTasks = todayTasks.filter { !it.isCompleted }
                    if (openTasks.isNotEmpty()) {
                        Text("שייך למשימה מהיום:", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = timerState.associatedTaskId == null,
                                onClick = { onSelectTask(null) },
                                label = { Text("מיקוד חופשי") }
                            )
                            openTasks.forEach { task ->
                                FilterChip(
                                    selected = timerState.associatedTaskId == task.id,
                                    onClick = { onSelectTask(task) },
                                    label = { Text(task.title.take(20)) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Session History
        item {
            Text("היסטוריית סשנים", style = MaterialTheme.typography.titleMedium)
        }
        if (focusHistory.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.CenterFocusStrong,
                    title = "אין סשני מיקוד מתועדים עדיין",
                    subtitle = "הפעל טיימר כדי לתעד דקות עבודה עמוקה — נשמר גם אם תצא מהאפליקציה."
                )
            }
        } else {
            items(focusHistory.take(15), key = { it.id }) { session ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.taskTitle.ifBlank { if (session.isBreak) "הפסקה" else "סשן מיקוד" },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = DateUtils.formatDateTimeHe(session.endedAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${session.actualMinutes} דק׳",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (session.completed) MaxEmerald else MaxSkyBlue
                        )
                    }
                }
            }
        }
    }
}

package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.TaskEntity
import com.example.data.model.GrowthDomain
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.ui.theme.MaxLime
import com.example.ui.theme.MaxOnLime
import com.example.ui.theme.MaxSkyBlue
import com.example.ui.theme.MaxSuccess
import com.example.ui.theme.MaxWarning
import com.example.util.DateUtils
import java.util.Locale

private sealed interface TimelineBlock {
    val startMinutes: Int

    data class TaskBlock(val task: TaskEntity, override val startMinutes: Int) : TimelineBlock
    data class HabitBlock(val habit: HabitEntity, val doneOnDate: Boolean, override val startMinutes: Int) : TimelineBlock
}

@Composable
fun VerticalDayTimelineCard(
    selectedDateKey: String,
    todayKey: String,
    dayTasks: List<TaskEntity>,
    scheduledHabits: List<HabitEntity>,
    habitLogs: List<HabitLogEntity>,
    showHabitsInTimeline: Boolean,
    showFullHours: Boolean,
    onToggleShowFullHours: () -> Unit,
    onToggleShowHabits: () -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    onStartFocusForTask: (TaskEntity) -> Unit,
    onToggleHabitForDate: (Long) -> Unit,
    onAddActivityAtHour: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isToday = selectedDateKey == todayKey
    val currentMinutes = remember(isToday, dayTasks.size) { DateUtils.currentMinutesOfDay() }
    val currentHour = currentMinutes / 60

    val activeTasksWithTime = remember(dayTasks) {
        dayTasks
            .filter { it.resolvedStatus != TaskStatus.CANCELLED && !it.scheduledTime.isNullOrBlank() }
            .mapNotNull { t ->
                val mins = DateUtils.parseTimeMinutes(t.scheduledTime) ?: return@mapNotNull null
                TimelineBlock.TaskBlock(t, mins)
            }
            .sortedBy { it.startMinutes }
    }

    val dow = remember(selectedDateKey) { DateUtils.dayOfWeekNumber(selectedDateKey).toString() }
    val habitBlocks = remember(scheduledHabits, habitLogs, selectedDateKey, showHabitsInTimeline, dow) {
        if (!showHabitsInTimeline) emptyList()
        else scheduledHabits.mapNotNull { h ->
            val timeStr = h.scheduledTime?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val days = h.scheduledDaysCsv.split(",").filter { it.isNotBlank() }
            if (days.isNotEmpty() && dow !in days) return@mapNotNull null
            val mins = DateUtils.parseTimeMinutes(timeStr) ?: return@mapNotNull null
            val done = habitLogs.any { it.habitId == h.id && it.date == selectedDateKey && it.completed }
            TimelineBlock.HabitBlock(h, done, mins)
        }
    }

    val blocksByHour = remember(activeTasksWithTime, habitBlocks) {
        (activeTasksWithTime + habitBlocks).groupBy { (it.startMinutes / 60).coerceIn(0, 23) }
    }

    val hoursToShow = remember(showFullHours, blocksByHour, isToday, currentHour) {
        val baseRange = 6..23
        if (showFullHours) {
            (0..23).toList()
        } else {
            val occupied = blocksByHour.keys
            val compact = baseRange.filter { hour ->
                hour in occupied ||
                    (isToday && kotlin.math.abs(hour - currentHour) <= 2) ||
                    hour in listOf(8, 12, 16, 20)
            }
            (compact + occupied.filter { it in 0..23 }).distinct().sorted()
        }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("vertical_day_timeline")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaxLime, modifier = Modifier.size(18.dp))
                        Text("ציר זמן יומי (06:00–23:00)", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = if (activeTasksWithTime.isEmpty() && habitBlocks.isEmpty()) {
                            "הקש על כל שעה לשיבוץ פעילות מדויקת"
                        } else {
                            "${activeTasksWithTime.size} פעולות משובצות בציר"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = if (showHabitsInTimeline) MaxLime.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (showHabitsInTimeline) MaxLime.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline),
                        onClick = onToggleShowHabits
                    ) {
                        Text(
                            text = "הרגלים",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (showHabitsInTimeline) MaxLime else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        onClick = onToggleShowFullHours
                    ) {
                        Text(
                            text = if (showFullHours) "ממוקד" else "כל 24 השעות",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                hoursToShow.forEach { hour ->
                    val hourStr = String.format(Locale.US, "%02d:00", hour)
                    val blocks = blocksByHour[hour].orEmpty()
                    val isCurrentHour = isToday && hour == currentHour

                    if (isCurrentHour) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(MaxLime))
                            Text(
                                text = "עכשיו · ${DateUtils.formatTimeMinutes(currentMinutes)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaxLime
                            )
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                thickness = 1.5.dp,
                                color = MaxLime.copy(alpha = 0.7f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .width(50.dp)
                                .clickable { onAddActivityAtHour(hourStr) }
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = hourStr,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (blocks.isNotEmpty() || isCurrentHour) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isCurrentHour) MaxLime else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (blocks.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isCurrentHour) MaxLime.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onAddActivityAtHour(hourStr) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "חלון פנוי",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                    )
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = "הוסף בשעה $hourStr",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                blocks.forEach { block ->
                                    when (block) {
                                        is TimelineBlock.TaskBlock -> {
                                            val task = block.task
                                            val endTime = DateUtils.addMinutesToTime(
                                                task.scheduledTime ?: hourStr,
                                                task.estimatedMinutes
                                            )
                                            val endMin = block.startMinutes + task.estimatedMinutes
                                            val isHappeningNow = isToday && !task.isCompleted &&
                                                currentMinutes in block.startMinutes until endMin
                                            val domain = GrowthDomain.fromKey(task.domain)
                                            val priority = TaskPriority.fromKey(task.priority)

                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = when {
                                                    task.isCompleted -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                                    isHappeningNow -> MaxLime.copy(alpha = 0.14f)
                                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                                                },
                                                border = BorderStroke(
                                                    width = if (isHappeningNow) 1.5.dp else 1.dp,
                                                    color = when {
                                                        task.isCompleted -> MaxSuccess.copy(alpha = 0.35f)
                                                        isHappeningNow -> MaxLime
                                                        else -> domain.accentColor.copy(alpha = 0.55f)
                                                    }
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .alpha(if (task.isCompleted) 0.62f else 1f)
                                                    .clickable { onEditTask(task) }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    IconButton(
                                                        onClick = { onToggleTask(task) },
                                                        modifier = Modifier.minimumInteractiveComponentSize()
                                                    ) {
                                                        Icon(
                                                            imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                            contentDescription = "סימון ${task.title}",
                                                            tint = if (task.isCompleted) MaxSuccess else domain.accentColor
                                                        )
                                                    }
                                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            Text(
                                                                text = "${task.scheduledTime}${endTime?.let { "–$it" } ?: ""}",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = if (isHappeningNow) MaxLime else MaxSkyBlue
                                                            )
                                                            if (isHappeningNow) {
                                                                Text("קורה עכשיו", style = MaterialTheme.typography.labelSmall, color = MaxLime)
                                                            } else if (priority == TaskPriority.HIGH) {
                                                                Text("עדיפות גבוהה", style = MaterialTheme.typography.labelSmall, color = MaxWarning)
                                                            }
                                                        }
                                                        Text(
                                                            text = task.title,
                                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                                        )
                                                        Text(
                                                            text = "${domain.titleHe} · ${task.estimatedMinutes} דק׳",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    if (!task.isCompleted) {
                                                        IconButton(onClick = { onStartFocusForTask(task) }) {
                                                            Icon(
                                                                Icons.Rounded.PlayArrow,
                                                                contentDescription = "התחל מיקוד",
                                                                tint = MaxLime,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        is TimelineBlock.HabitBlock -> {
                                            val habit = block.habit
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                                border = BorderStroke(1.dp, MaxSkyBlue.copy(alpha = 0.4f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .alpha(if (block.doneOnDate) 0.65f else 1f)
                                                    .clickable { onToggleHabitForDate(habit.id) }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (block.doneOnDate) Icons.Rounded.CheckCircle else Icons.Rounded.Loop,
                                                        contentDescription = "הרגל ${habit.title}",
                                                        tint = if (block.doneOnDate) MaxSuccess else MaxSkyBlue,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "${habit.scheduledTime} · הרגל קבוע",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaxSkyBlue
                                                        )
                                                        Text(
                                                            text = habit.title,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            textDecoration = if (block.doneOnDate) TextDecoration.LineThrough else TextDecoration.None
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { onAddActivityAtHour("18:00") },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.fillMaxWidth().testTag("timeline_add_activity_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaxLime)
                Spacer(Modifier.width(6.dp))
                Text("הוסף פעילות לציר הזמן")
            }
        }
    }
}

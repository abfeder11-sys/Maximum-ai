package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.GoalEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.SummaryEntity
import com.example.data.local.TaskEntity
import com.example.data.model.GrowthDomain
import com.example.ui.SummaryGenerationState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SummaryReviewDialog
import com.example.ui.theme.MaxAmberText
import com.example.ui.theme.MaxEmerald
import com.example.ui.theme.MaxLime
import com.example.ui.theme.MaxOnLime
import com.example.ui.theme.MaxSkyBlue
import com.example.ui.theme.MaxSuccess
import com.example.util.DateUtils
import java.util.Calendar
import java.util.Locale

@Composable
fun ProgressScreen(
    todayKey: String,
    tasks: List<TaskEntity>,
    goals: List<GoalEntity>,
    habits: List<HabitEntity>,
    habitLogs: List<HabitLogEntity>,
    summaries: List<SummaryEntity>,
    summaryGenState: SummaryGenerationState,
    onAddHabit: (String, GrowthDomain, String, Int) -> Unit,
    onToggleHabitToday: (Long) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onGenerateSummary: (isWeekly: Boolean, useAi: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddHabitDialog by remember { mutableStateOf(false) }
    var summaryDialogWeekly by remember { mutableStateOf<Boolean?>(null) }

    val weekKeys = remember { DateUtils.lastNDaysKeys(7) }

    val activeCountByDate = remember(tasks, habitLogs) {
        val map = mutableMapOf<String, Int>()
        tasks.filter { it.isCompleted }.forEach { t ->
            map[t.scheduledDate] = (map[t.scheduledDate] ?: 0) + 1
        }
        habitLogs.filter { it.completed }.forEach { l ->
            map[l.date] = (map[l.date] ?: 0) + 1
        }
        map
    }

    val currentActiveStreak = remember(activeCountByDate) {
        calculateOverallStreak(activeCountByDate.keys)
    }

    val weeklyTasksTotal = remember(tasks, weekKeys) { tasks.count { it.scheduledDate in weekKeys } }
    val weeklyTasksDone = remember(tasks, weekKeys) { tasks.count { it.isCompleted && it.scheduledDate in weekKeys } }
    val weeklyHabitTarget = habits.sumOf { it.targetPerWeek }.coerceAtLeast(0)
    val weeklyHabitDone = remember(habitLogs, weekKeys) { habitLogs.count { it.completed && it.date in weekKeys } }
    val combinedWeeklyTotal = weeklyTasksTotal + weeklyHabitTarget
    val combinedWeeklyDone = weeklyTasksDone + weeklyHabitDone
    val weeklyRate = if (combinedWeeklyTotal > 0) {
        (combinedWeeklyDone.toFloat() / combinedWeeklyTotal).coerceIn(0f, 1f)
    } else 0f

    val domainCounts = remember(tasks, habits, habitLogs, goals) {
        GrowthDomain.entries.associateWith { domain ->
            val tCount = tasks.count { it.isCompleted && GrowthDomain.fromKey(it.domain) == domain }
            val hIds = habits.filter { GrowthDomain.fromKey(it.domain) == domain }.map { it.id }.toSet()
            val lCount = habitLogs.count { it.completed && it.habitId in hIds }
            val gCount = goals.count { it.isCompleted && GrowthDomain.fromKey(it.domain) == domain }
            tCount + lCount + gCount
        }
    }
    val maxDomainCount = (domainCounts.values.maxOrNull() ?: 1).coerceAtLeast(1)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Clean Title + Compact Summary Trigger
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("התקדמות", style = MaterialTheme.typography.headlineMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { summaryDialogWeekly = false },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("open_daily_summary_button")
                    ) {
                        Icon(Icons.Rounded.Summarize, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("סיכום יום", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { summaryDialogWeekly = true },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("open_weekly_summary_button")
                    ) {
                        Text("שבועי", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // 2. ONE Clean Hero Summary Card: Emerald Ring + Streak + Weekly Actions
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Box(modifier = Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = MaxEmerald,
                                startAngle = -90f,
                                sweepAngle = 360f * weeklyRate,
                                useCenter = false,
                                style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "${(weeklyRate * 100).toInt()}%",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$currentActiveStreak",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaxAmberText
                            )
                            Text("ימים ברצף", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$combinedWeeklyDone",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaxSkyBlue
                            )
                            Text("פעולות השבוע", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // 3. Clean Monthly Consistency Calendar
        item {
            MonthlyStreakCalendarCard(activeCountByDate = activeCountByDate, todayKey = todayKey)
        }

        // 4. Compact 2-Column Six Domains Grid (Easy to scan without long vertical scrolling!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("6 תחומי חיים", style = MaterialTheme.typography.titleMedium)
                val rows = GrowthDomain.entries.chunked(2)
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { domain ->
                            val count = domainCounts[domain] ?: 0
                            val ratio = count.toFloat() / maxDomainCount
                            Card(
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = domain.titleHe,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "$count",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = domain.accentColor
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = domain.accentColor,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Daily Habits Section (Clean single-card list)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("הרגלים יומיים", style = MaterialTheme.typography.titleMedium)
                Surface(
                    shape = CircleShape,
                    color = MaxLime,
                    modifier = Modifier
                        .size(34.dp)
                        .clickable { showAddHabitDialog = true }
                        .testTag("add_habit_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "הוספת הרגל",
                            tint = MaxOnLime,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (habits.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Loop,
                    title = "אין עדיין הרגלים קבועים",
                    subtitle = "התחל בהרגל אחד קטן שקל לקיים גם ביום עמוס.",
                    actionLabel = "הוסף הרגל",
                    onAction = { showAddHabitDialog = true }
                )
            }
        } else {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        habits.forEachIndexed { idx, habit ->
                            val doneToday = habitLogs.any { it.habitId == habit.id && it.date == todayKey && it.completed }
                            val weekDone = habitLogs.count { it.habitId == habit.id && it.completed && it.date in weekKeys }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onToggleHabitToday(habit.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = if (doneToday) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = "סימון הרגל",
                                        tint = if (doneToday) MaxSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(habit.title, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        text = "${GrowthDomain.fromKey(habit.domain).titleHe} · $weekDone/${habit.targetPerWeek} השבוע",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteHabit(habit.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "מחיקת הרגל",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (idx < habits.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddHabitDialog) {
        AddHabitDialog(
            onDismiss = { showAddHabitDialog = false },
            onSave = { title, domain, note, target ->
                onAddHabit(title, domain, note, target)
                showAddHabitDialog = false
            }
        )
    }

    summaryDialogWeekly?.let { isWeekly ->
        val latest = summaries.firstOrNull { it.type == if (isWeekly) "WEEKLY" else "DAILY" }
        SummaryReviewDialog(
            isWeekly = isWeekly,
            latestSummary = latest,
            generationState = summaryGenState,
            onGenerate = { useAi -> onGenerateSummary(isWeekly, useAi) },
            onDismiss = { summaryDialogWeekly = null }
        )
    }
}

@Composable
private fun MonthlyStreakCalendarCard(
    activeCountByDate: Map<String, Int>,
    todayKey: String
) {
    val cal = remember { Calendar.getInstance() }
    val monthNames = arrayOf(
        "ינואר", "פברואר", "מרץ", "אפריל", "מאי", "יוני",
        "יולי", "אוגוסט", "ספטמבר", "אוקטובר", "נובמבר", "דצמבר"
    )
    val monthTitle = "${monthNames[cal.get(Calendar.MONTH)]} ${cal.get(Calendar.YEAR)}"

    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayCal = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
    val leadingEmpty = firstDayCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    val yearMonthPrefix = remember {
        String.format(Locale.US, "%04d-%02d-", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    val totalCells = leadingEmpty + daysInMonth
    val rows = (totalCells + 6) / 7
    val dayHeaders = listOf("א׳", "ב׳", "ג׳", "ד׳", "ה׳", "ו׳", "ש׳")

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(monthTitle, style = MaterialTheme.typography.titleMedium)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(MaxSkyBlue))
                    Text("יום פעיל", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                dayHeaders.forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(32.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            for (r in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    for (c in 0 until 7) {
                        val dayNum = r * 7 + c - leadingEmpty + 1
                        if (dayNum !in 1..daysInMonth) {
                            Spacer(modifier = Modifier.size(32.dp))
                        } else {
                            val dateKey = yearMonthPrefix + String.format(Locale.US, "%02d", dayNum)
                            val count = activeCountByDate[dateKey] ?: 0
                            val isToday = dateKey == todayKey
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (count > 0) MaxSkyBlue else Color.Transparent)
                                    .then(
                                        if (isToday && count == 0) Modifier.border(1.5.dp, MaxLime, CircleShape)
                                        else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$dayNum",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (count > 0 || isToday) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (count > 0) Color(0xFF0B1016) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun calculateOverallStreak(activeDates: Set<String>): Int {
    if (activeDates.isEmpty()) return 0
    val recent = DateUtils.lastNDaysKeys(60).reversed()
    var streak = 0
    val startIdx = if (recent.first() in activeDates) 0 else 1
    for (i in startIdx until recent.size) {
        if (recent[i] in activeDates) streak++ else break
    }
    return streak
}

@Composable
private fun AddHabitDialog(
    onDismiss: () -> Unit,
    onSave: (String, GrowthDomain, String, Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedDomain by remember { mutableStateOf(GrowthDomain.BODY_ENERGY) }
    var targetPerWeek by remember { mutableIntStateOf(5) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("הרגל חדש") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("מה ההרגל? (למשל: 15 דקות קריאה)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("מתי זה קורה? (אופציונלי)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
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
                Text("יעד שבועי: $targetPerWeek ימים בשבוע", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = targetPerWeek.toFloat(),
                    onValueChange = { targetPerWeek = it.toInt().coerceIn(1, 7) },
                    valueRange = 1f..7f,
                    steps = 5
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank()) onSave(title, selectedDomain, note, targetPerWeek) },
                enabled = title.isNotBlank()
            ) { Text("שמור הרגל") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ביטול") }
        }
    )
}

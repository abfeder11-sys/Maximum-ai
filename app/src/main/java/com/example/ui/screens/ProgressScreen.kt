package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.analytics.PerformanceReport
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.SummaryEntity
import com.example.data.model.GrowthDomain
import com.example.data.model.HabitFrequency
import com.example.ui.SummaryGenerationState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SummaryReviewDialog
import com.example.ui.theme.MaxEmerald
import com.example.ui.theme.MaxLime
import com.example.ui.theme.MaxOnLime
import com.example.ui.theme.MaxSkyBlue
import com.example.ui.theme.MaxSuccess
import com.example.ui.theme.MaxWarning
import com.example.util.DateUtils

@Composable
fun ProgressScreen(
    todayKey: String,
    report: PerformanceReport,
    habits: List<HabitEntity>,
    habitLogs: List<HabitLogEntity>,
    summaries: List<SummaryEntity>,
    summaryGenState: SummaryGenerationState,
    onAddHabit: (String, GrowthDomain, String, Int, HabitFrequency) -> Unit,
    onToggleHabitToday: (Long) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onGenerateSummary: (isWeekly: Boolean, useAi: Boolean) -> Unit,
    onUpdateSummary: (SummaryEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddHabitDialog by remember { mutableStateOf(false) }
    var summaryDialogWeekly by remember { mutableStateOf<Boolean?>(null) }
    var showFormulaDialog by remember { mutableStateOf(false) }
    val weekKeys = remember { DateUtils.lastNDaysKeys(7) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header + Review triggers
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("ביצועים וצמיחה", style = MaterialTheme.typography.headlineMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { summaryDialogWeekly = false },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("open_daily_summary_button")
                    ) {
                        Icon(Icons.Rounded.Summarize, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("יומי", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { summaryDialogWeekly = true },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("open_weekly_summary_button")
                    ) {
                        Text("שבועי", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Overall MAXIMUM Index (only shown when sufficient real data exists)
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (report.hasSufficientData) MaxLime.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("מדד MAXIMUM הכולל", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (report.hasSufficientData) {
                                    "מבוסס על פעילות ונתונים אמיתיים שנמדדו"
                                } else {
                                    "נדרשים לפחות 2 מדדים עם נתונים כדי לחשב מדד מהימן."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { showFormulaDialog = true }) {
                            Icon(Icons.Rounded.Info, contentDescription = "נוסחת החישוב", tint = MaxSkyBlue)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                            val track = MaterialTheme.colorScheme.surfaceVariant
                            val ratio = ((report.overallIndex ?: 0) / 100f).coerceIn(0f, 1f)
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(track, -90f, 360f, false, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
                                if (report.hasSufficientData) {
                                    drawArc(MaxLime, -90f, 360f * ratio, false, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
                                }
                            }
                            Text(
                                text = report.overallIndex?.toString() ?: "—",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (report.hasSufficientData) MaxLime else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceAround) {
                            StatCol("רצף נוכחי", "${report.gamification.currentStreak} ימים", MaxLime)
                            StatCol("שיא רצף", "${report.gamification.bestStreak}", MaxSkyBlue)
                            StatCol("מיקוד", "${report.gamification.totalFocusMinutes} דק׳", MaxEmerald)
                        }
                    }
                }
            }
        }

        // 6 Performance Dimensions
        item {
            Text("6 ממדי ביצוע", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                report.dimensions.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { metric ->
                            Card(
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(metric.dimension.titleHe, style = MaterialTheme.typography.labelLarge)
                                        Text(
                                            text = if (metric.hasData) "${metric.score}%" else "אין נתונים",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (metric.hasData) MaxLime else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { if (metric.hasData) metric.score / 100f else 0f },
                                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                                        color = if (metric.hasData) MaxLime else MaterialTheme.colorScheme.outline,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    Text(metric.detailHe, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Weekly Bars & 30-Day Trend Chart
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("פעולות ב-7 הימים האחרונים", style = MaterialTheme.typography.titleSmall)
                    val maxW = (report.weeklySeries.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                    Canvas(modifier = Modifier.fillMaxWidth().height(84.dp)) {
                        val barCount = report.weeklySeries.size.coerceAtLeast(1)
                        val slotW = size.width / barCount
                        val barW = slotW * 0.45f
                        report.weeklySeries.forEachIndexed { idx, (_, count) ->
                            val ratio = count.toFloat() / maxW
                            val h = (size.height - 12f) * ratio.coerceAtLeast(0.06f)
                            val x = idx * slotW + (slotW - barW) / 2f
                            drawRoundRect(
                                color = if (count > 0) MaxLime else MaxSkyBlue.copy(alpha = 0.22f),
                                topLeft = Offset(x, size.height - h),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    Text("מגמה ב-30 הימים האחרונים", style = MaterialTheme.typography.titleSmall)
                    val maxM = (report.monthlySeries.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                    Canvas(modifier = Modifier.fillMaxWidth().height(64.dp)) {
                        val pts = report.monthlySeries
                        if (pts.size >= 2) {
                            val stepX = size.width / (pts.size - 1)
                            val path = Path()
                            pts.forEachIndexed { idx, (_, value) ->
                                val x = idx * stepX
                                val y = size.height - (value.toFloat() / maxM) * (size.height - 10f) - 5f
                                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(path, color = MaxSkyBlue, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                        }
                    }
                }
            }
        }

        // Positive Changes & Attention Areas
        if (report.positiveChangesHe.isNotEmpty() || report.attentionAreasHe.isNotEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (report.positiveChangesHe.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = MaxSuccess, modifier = Modifier.size(18.dp))
                                Text("שינויים חיוביים", style = MaterialTheme.typography.titleSmall, color = MaxSuccess)
                            }
                            report.positiveChangesHe.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                        }
                        if (report.attentionAreasHe.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaxWarning, modifier = Modifier.size(18.dp))
                                Text("דורש תשומת לב", style = MaterialTheme.typography.titleSmall, color = MaxWarning)
                            }
                            report.attentionAreasHe.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }
        }

        // XP, Level, Personal Records & Achievements
        item {
            val g = report.gamification
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaxLime)
                            Column {
                                Text("דרגה ${g.level} · ${g.levelTitleHe}", style = MaterialTheme.typography.titleSmall)
                                Text("${g.totalXp} XP מצטבר", style = MaterialTheme.typography.labelSmall, color = MaxLime)
                            }
                        }
                        Text("${g.xpInLevel}/${g.xpForNextLevel}", style = MaterialTheme.typography.labelMedium)
                    }
                    LinearProgressIndicator(
                        progress = { (g.xpInLevel.toFloat() / g.xpForNextLevel).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                        color = MaxLime,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Text(
                        "שיאים אישיים: ${g.completedTasksTotal} משימות · ${g.completedMilestonesTotal} אבני דרך · ${g.journalEntriesTotal} רשומות יומן",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        g.achievements.forEach { ach ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (ach.unlocked) MaxLime.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (ach.unlocked) MaxLime.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                    Text(
                                        ach.titleHe,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (ach.unlocked) MaxLime else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(ach.descriptionHe, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Habits Section
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("מעקב הרגלים", style = MaterialTheme.typography.titleMedium)
                Surface(
                    shape = CircleShape,
                    color = MaxLime,
                    modifier = Modifier.size(34.dp).clickable { showAddHabitDialog = true }.testTag("add_habit_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "הוספת הרגל", tint = MaxOnLime, modifier = Modifier.size(18.dp))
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
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { onToggleHabitToday(habit.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                    Icon(
                                        imageVector = if (doneToday) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = "סימון הרגל",
                                        tint = if (doneToday) MaxSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(habit.title, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        "${GrowthDomain.fromKey(habit.domain).titleHe} · ${HabitFrequency.fromKey(habit.frequencyType).titleHe} · $weekDone/${habit.targetPerWeek} השבוע",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteHabit(habit.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "מחיקת הרגל", modifier = Modifier.size(20.dp))
                                }
                            }
                            if (idx < habits.lastIndex) {
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFormulaDialog) {
        AlertDialog(
            onDismissRequest = { showFormulaDialog = false },
            title = { Text("איך מחושב מדד MAXIMUM?") },
            text = { Text(report.formulaExplanationHe) },
            confirmButton = { Button(onClick = { showFormulaDialog = false }) { Text("הבנתי") } }
        )
    }

    if (showAddHabitDialog) {
        AddHabitDialog(
            onDismiss = { showAddHabitDialog = false },
            onSave = { title, domain, note, target, freq ->
                onAddHabit(title, domain, note, target, freq)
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
            onUpdateSummary = onUpdateSummary,
            onDismiss = { summaryDialogWeekly = null }
        )
    }
}

@Composable
private fun StatCol(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AddHabitDialog(
    onDismiss: () -> Unit,
    onSave: (String, GrowthDomain, String, Int, HabitFrequency) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedDomain by remember { mutableStateOf(GrowthDomain.BODY_ENERGY) }
    var frequency by remember { mutableStateOf(HabitFrequency.WEEKLY) }
    var targetPerWeek by remember { mutableIntStateOf(5) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("הרגל חדש") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("מה ההרגל? (למשל: 15 דקות קריאה)") },
                    modifier = Modifier.fillMaxWidth().testTag("habit_title_input"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("עוגן / מתי זה קורה? (אופציונלי)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Text("תדירות", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HabitFrequency.entries.forEach { freq ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = {
                                frequency = freq
                                if (freq == HabitFrequency.DAILY) targetPerWeek = 7
                            },
                            label = { Text(freq.titleHe) }
                        )
                    }
                }
                Text("תחום התפתחות", style = MaterialTheme.typography.titleSmall)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GrowthDomain.entries.forEach { domain ->
                        FilterChip(selected = selectedDomain == domain, onClick = { selectedDomain = domain }, label = { Text(domain.titleHe) })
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
                onClick = { if (title.isNotBlank()) onSave(title, selectedDomain, note, targetPerWeek, frequency) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_habit_button")
            ) { Text("שמור הרגל") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ביטול") } }
    )
}

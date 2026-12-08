package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.data.model.DayOfWeekHe
import com.example.data.model.GrowthDomain
import com.example.data.model.HabitFrequency
import com.example.ui.ProgressInsightsUiState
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
    progressInsightsState: ProgressInsightsUiState,
    onAddHabit: (String, GrowthDomain, String, Int, HabitFrequency, String, String?) -> Unit,
    onUpdateHabit: (HabitEntity) -> Unit,
    onToggleHabitToday: (Long) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onGenerateSummary: (isWeekly: Boolean, useAi: Boolean) -> Unit,
    onUpdateSummary: (SummaryEntity) -> Unit,
    onRequestAiProgressInsights: () -> Unit,
    onDismissProgressInsights: () -> Unit,
    onOpenDayReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddHabitDialog by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("התקדמות וצמיחה", style = MaterialTheme.typography.headlineMedium)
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

                OutlinedButton(
                    onClick = onOpenDayReview,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().testTag("progress_open_day_review_button")
                ) {
                    Icon(Icons.Rounded.NightlightRound, contentDescription = null, tint = MaxLime, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("פתח סקירת סוף יום (משימות פתוחות וסיכום)")
                }
            }
        }

        // Overall MAXIMUM Index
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

        // Weekly Comparison Metrics
        item {
            val wk = report.weeklyComparison
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("השוואה שבועית", style = MaterialTheme.typography.titleMedium)
                        if (wk.hasComparisonData) {
                            val sign = if (wk.weekOverWeekDeltaPercent >= 0) "+" else ""
                            Text(
                                text = "$sign${wk.weekOverWeekDeltaPercent}% מול שבוע קודם",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (wk.weekOverWeekDeltaPercent >= 0) MaxSuccess else MaxWarning
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        StatCol("הושלמו השבוע", "${wk.thisWeekCompletedTasks}/${wk.thisWeekTotalTasks}", MaxLime)
                        StatCol("שיעור השלמה", "${wk.thisWeekCompletionRate}%", MaxSkyBlue)
                        StatCol("הרגלים השבוע", "${wk.thisWeekHabitChecks}", MaxSuccess)
                    }
                    if (wk.bestDayLabel != null || wk.weakestDayLabel != null) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("יום חזק: ${wk.bestDayLabel ?: "—"}", style = MaterialTheme.typography.labelSmall, color = MaxSuccess)
                            Text("יום חלש: ${wk.weakestDayLabel ?: "—"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        Text("צבור נתוני פעילות השבוע כדי לראות השוואה אמינה.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // AI Progress Insights
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaxLime.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("תובנות AI מהנתונים שלך", style = MaterialTheme.typography.titleMedium)
                        Button(
                            onClick = onRequestAiProgressInsights,
                            enabled = progressInsightsState !is ProgressInsightsUiState.Loading,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = MaxLime, contentColor = MaxOnLime),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("request_ai_progress_insights_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("נתח עם AI", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    when (progressInsightsState) {
                        ProgressInsightsUiState.Idle -> {
                            Text(
                                "קבל ניתוח אמיתי של החוזקות, צוואר הבקבוק והצעד הבא מתוך הביצועים שלך.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        ProgressInsightsUiState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaxLime)
                                Text("מנתח את הנתונים...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is ProgressInsightsUiState.Error -> {
                            Text(progressInsightsState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            TextButton(onClick = onDismissProgressInsights) { Text("סגור") }
                        }
                        is ProgressInsightsUiState.Ready -> {
                            val res = progressInsightsState.result
                            Text(res.summary, style = MaterialTheme.typography.bodyMedium)
                            if (res.strengths.isNotEmpty()) {
                                Text("חוזקות בולטות:", style = MaterialTheme.typography.labelMedium, color = MaxSuccess)
                                res.strengths.forEach { s -> Text("• $s", style = MaterialTheme.typography.bodySmall) }
                            }
                            if (res.bottleneck.isNotBlank()) {
                                Text("צוואר בקבוק: ${res.bottleneck}", style = MaterialTheme.typography.bodySmall, color = MaxWarning)
                            }
                            if (res.recommendation.isNotBlank()) {
                                Text("המלצה לשבוע הקרוב: ${res.recommendation}", style = MaterialTheme.typography.bodySmall, color = MaxLime)
                            }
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

        // Weekly Bars & 30-Day Trend Chart (with Honest Empty State)
        item {
            val totalWeekActions = report.weeklySeries.sumOf { it.second }
            val totalMonthActions = report.monthlySeries.sumOf { it.second }
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("פעולות ב-7 הימים האחרונים", style = MaterialTheme.typography.titleSmall)
                    if (totalWeekActions == 0) {
                        Text(
                            "אין עדיין פעולות שהושלמו ב-7 הימים האחרונים להצגת גרף.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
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
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            report.weeklySeries.forEach { (dateKey, count) ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("$count", style = MaterialTheme.typography.labelSmall, color = if (count > 0) MaxLime else MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(DateUtils.hebrewShortDayLabel(dateKey), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    Text("מגמה ב-30 הימים האחרונים", style = MaterialTheme.typography.titleSmall)
                    if (totalMonthActions < 2) {
                        Text(
                            "מגמת 30 יום תופיע לאחר לפחות יומיים של פעילות מתועדת.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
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

        // Daily Habits Section (Cleanly separated from one-time tasks, with weekdays + optional timeline hour)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("מעקב הרגלים", style = MaterialTheme.typography.titleMedium)
                    Text("מופרד ממשימות חד-פעמיות · ניתן לשלב בציר הזמן", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(
                    shape = CircleShape,
                    color = MaxLime,
                    modifier = Modifier.size(36.dp).clickable { showAddHabitDialog = true }.testTag("add_habit_button")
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
                            val timeLabel = habit.scheduledTime?.let { " · בשעה $it" } ?: ""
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
                                        "${GrowthDomain.fromKey(habit.domain).titleHe} · ${HabitFrequency.fromKey(habit.frequencyType).titleHe}$timeLabel · $weekDone/${habit.targetPerWeek} השבוע",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { editingHabit = habit }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "עריכת הרגל", modifier = Modifier.size(18.dp))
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
        HabitEditorDialog(
            initialHabit = null,
            onDismiss = { showAddHabitDialog = false },
            onSave = { title, domain, note, target, freq, daysCsv, schedTime ->
                onAddHabit(title, domain, note, target, freq, daysCsv, schedTime)
                showAddHabitDialog = false
            }
        )
    }

    editingHabit?.let { habit ->
        HabitEditorDialog(
            initialHabit = habit,
            onDismiss = { editingHabit = null },
            onSave = { title, domain, note, target, freq, daysCsv, schedTime ->
                onUpdateHabit(
                    habit.copy(
                        title = title,
                        domain = domain.name,
                        cueOrNote = note,
                        targetPerWeek = target,
                        frequencyType = freq.name,
                        scheduledDaysCsv = daysCsv,
                        scheduledTime = schedTime
                    )
                )
                editingHabit = null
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
private fun HabitEditorDialog(
    initialHabit: HabitEntity?,
    onDismiss: () -> Unit,
    onSave: (String, GrowthDomain, String, Int, HabitFrequency, String, String?) -> Unit
) {
    var title by remember(initialHabit) { mutableStateOf(initialHabit?.title.orEmpty()) }
    var note by remember(initialHabit) { mutableStateOf(initialHabit?.cueOrNote.orEmpty()) }
    var selectedDomain by remember(initialHabit) { mutableStateOf(GrowthDomain.fromKey(initialHabit?.domain)) }
    var frequency by remember(initialHabit) { mutableStateOf(HabitFrequency.fromKey(initialHabit?.frequencyType)) }
    var targetPerWeek by remember(initialHabit) { mutableIntStateOf(initialHabit?.targetPerWeek ?: 5) }
    var scheduledTime by remember(initialHabit) { mutableStateOf(initialHabit?.scheduledTime.orEmpty()) }
    var selectedDays by remember(initialHabit) {
        mutableStateOf(
            initialHabit?.scheduledDaysCsv?.split(",")?.mapNotNull { it.toIntOrNull() }?.toSet()
                ?: DayOfWeekHe.entries.map { it.calendarDay }.toSet()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialHabit == null) "הרגל חדש" else "עריכת הרגל") },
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
                    label = { Text("עוגן / הקשר (אופציונלי)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = scheduledTime,
                    onValueChange = { scheduledTime = it.trim() },
                    label = { Text("שעה קבועה להצגה בציר הזמן (למשל 07:30, לא חובה)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Text("ימים בשבוע", style = MaterialTheme.typography.titleSmall)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayOfWeekHe.entries.forEach { d ->
                        val active = d.calendarDay in selectedDays
                        FilterChip(
                            selected = active,
                            onClick = {
                                val next = if (active && selectedDays.size > 1) selectedDays - d.calendarDay else selectedDays + d.calendarDay
                                selectedDays = next
                                targetPerWeek = next.size.coerceIn(1, 7)
                            },
                            label = { Text(d.shortLabel) }
                        )
                    }
                }
                Text("תדירות", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HabitFrequency.entries.forEach { freq ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = {
                                frequency = freq
                                if (freq == HabitFrequency.DAILY) {
                                    targetPerWeek = 7
                                    selectedDays = DayOfWeekHe.entries.map { it.calendarDay }.toSet()
                                }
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
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            title,
                            selectedDomain,
                            note,
                            targetPerWeek,
                            frequency,
                            selectedDays.sorted().joinToString(","),
                            scheduledTime.ifBlank { null }
                        )
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_habit_button")
            ) { Text("שמור הרגל") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ביטול") } }
    )
}

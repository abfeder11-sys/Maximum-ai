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
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.ProposedAction
import com.example.data.analytics.PerformanceReport
import com.example.data.local.DailyCheckInEntity
import com.example.data.local.DomainNoteEntity
import com.example.data.local.GoalEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.TaskEntity
import com.example.data.model.DailyThreeSlot
import com.example.data.model.GrowthDomain
import com.example.data.model.TaskPriority
import com.example.ui.DailyThreeSuggestState
import com.example.ui.components.DailyCheckInDialog
import com.example.ui.components.TaskEditorDialog
import com.example.ui.theme.MaxLime
import com.example.ui.theme.MaxOnLime
import com.example.ui.theme.MaxSkyBlue
import com.example.ui.theme.MaxSuccess
import com.example.ui.theme.MaxWarning
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    userName: String,
    todayKey: String,
    tomorrowKey: String,
    todayCheckIn: DailyCheckInEntity?,
    todayTasks: List<TaskEntity>,
    tomorrowTasks: List<TaskEntity>,
    activeGoals: List<GoalEntity>,
    activeHabits: List<HabitEntity>,
    habitLogs: List<HabitLogEntity>,
    domainNotes: List<DomainNoteEntity>,
    performanceReport: PerformanceReport,
    coachInsight: String,
    isMinimumDayActive: Boolean,
    dailyThreeSuggestState: DailyThreeSuggestState,
    onSaveCheckIn: (Int, String, String, String) -> Unit,
    onAddTask: (
        String, String, GrowthDomain, String, String?, Boolean, Boolean, String?,
        DailyThreeSlot, TaskPriority, Int, String?, Long?, Boolean
    ) -> Unit,
    onUpdateTask: (TaskEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onRequestAiDailyThree: () -> Unit,
    onConfirmDailyThree: (List<ProposedAction>) -> Unit,
    onDismissDailyThree: () -> Unit,
    onSaveDomainNote: (GrowthDomain, String) -> Unit,
    onToggleMinimumDay: () -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenCoachWithPrompt: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCheckInDialog by remember { mutableStateOf(false) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var defaultSlotForDialog by remember { mutableStateOf(DailyThreeSlot.NONE) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var selectedDomainForSheet by remember { mutableStateOf<GrowthDomain?>(null) }

    val completedTodayTasks = todayTasks.count { it.isCompleted }
    val remainingTodayTasks = todayTasks.count { !it.isCompleted }
    val todayHabitsDone = habitLogs.count { it.date == todayKey && it.completed }
    val totalCommitments = todayTasks.size + activeHabits.size
    val completedCommitments = completedTodayTasks + todayHabitsDone
    val dailyProgress = if (totalCommitments > 0) {
        (completedCommitments.toFloat() / totalCommitments).coerceIn(0f, 1f)
    } else 0f

    val nextAction = remember(todayTasks) {
        todayTasks
            .filter { !it.isCompleted }
            .sortedWith(
                compareBy<TaskEntity> { it.scheduledTime.isNullOrBlank() }
                    .thenBy { it.scheduledTime ?: "99:99" }
                    .thenByDescending { TaskPriority.fromKey(it.priority).weight }
            )
            .firstOrNull()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_lazy_column"),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // A. Greeting + Check-in Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = DateUtils.currentGreetingHe(userName),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = DateUtils.hebrewTodayFormatted(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (todayCheckIn == null) MaxLime.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .clickable { showCheckInDialog = true }
                        .testTag("daily_checkin_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.WbSunny,
                            contentDescription = "בדיקת מצב",
                            tint = if (todayCheckIn == null) MaxLime else MaxSkyBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = todayCheckIn?.let { "${it.moodState} · ${it.energyLevel}/5" } ?: "צ׳ק-אין יומי",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        // B. Daily Progress Hero + H. Daily Status strip
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(modifier = Modifier.size(74.dp), contentAlignment = Alignment.Center) {
                            val track = MaterialTheme.colorScheme.surfaceVariant
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(
                                    color = track,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = MaxLime,
                                    startAngle = -90f,
                                    sweepAngle = 360f * dailyProgress,
                                    useCenter = false,
                                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Text(
                                text = "${(dailyProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaxLime
                            )
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("התקדמות יומית", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (totalCommitments == 0) {
                                    "הוסף משימות או Daily 3 כדי להתחיל למדוד."
                                } else {
                                    "$completedCommitments מתוך $totalCommitments מחויבויות הושלמו היום"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isMinimumDayActive) {
                                Text(
                                    text = "מצב יום מינימום פעיל",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaxLime
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusCounter("הושלמו", "$completedTodayTasks", MaxSuccess)
                        StatusCounter("נותרו", "$remainingTodayTasks", MaxSkyBlue)
                        StatusCounter("רצף ימים", "${performanceReport.gamification.currentStreak}", MaxLime)
                        StatusCounter("מחר", "${tomorrowTasks.size}", MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // G. Quick Actions Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionPill(Icons.Rounded.Add, "משימה", tag = "home_add_task_button") {
                    defaultSlotForDialog = DailyThreeSlot.NONE
                    showTaskDialog = true
                }
                QuickActionPill(Icons.Rounded.CalendarMonth, "מתכנן יומי", tag = "home_open_planner_button", onClick = onOpenPlanner)
                QuickActionPill(Icons.Rounded.CenterFocusStrong, "פוקוס", tag = "home_open_focus_button", onClick = onOpenFocus)
                QuickActionPill(Icons.AutoMirrored.Rounded.Chat, "מאמן AI", tag = "home_open_coach_button") {
                    onOpenCoachWithPrompt(null)
                }
                QuickActionPill(Icons.Rounded.Book, "יומן", tag = "home_open_journal_button", onClick = onOpenJournal)
                QuickActionPill(Icons.Rounded.Flag, "מטרה", tag = "home_open_goals_button", onClick = onOpenGoals)
                QuickActionPill(
                    Icons.Rounded.BatteryChargingFull,
                    if (isMinimumDayActive) "צא ממינימום" else "יום מינימום",
                    tag = "home_minimum_day_button",
                    onClick = onToggleMinimumDay
                )
            }
        }

        // C. DAILY 3 (FUTURE, RESPONSIBILITY, SELF)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("DAILY 3 — שלושת העיקריים", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "עתיד · אחריות · עצמי",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onRequestAiDailyThree,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("suggest_daily3_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaxLime)
                    Spacer(Modifier.width(4.dp))
                    Text("הצע עם AI", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DailyThreeSlot.activeSlots.forEach { slot ->
                    val slotTask = todayTasks.firstOrNull { it.dailyThreeSlot == slot.name }
                    DailyThreeSlotCard(
                        slot = slot,
                        task = slotTask,
                        onAddOrEdit = {
                            if (slotTask != null) {
                                editingTask = slotTask
                            } else {
                                defaultSlotForDialog = slot
                                showTaskDialog = true
                            }
                        },
                        onToggle = { slotTask?.let(onToggleTask) }
                    )
                }
            }
        }

        // D. Next Action
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (nextAction != null) editingTask = nextAction else onOpenPlanner()
                    }
                    .testTag("next_action_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaxSkyBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("הפעולה הבאה", style = MaterialTheme.typography.labelMedium, color = MaxSkyBlue)
                        Text(
                            text = nextAction?.title ?: "אין משימות פתוחות להיום",
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (nextAction != null) {
                            val timePart = nextAction.scheduledTime?.let { "בשעה $it · " } ?: ""
                            Text(
                                text = "${timePart}עדיפות ${TaskPriority.fromKey(nextAction.priority).titleHe} · ${nextAction.estimatedMinutes} דק׳",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (nextAction != null) {
                        IconButton(onClick = { onToggleTask(nextAction) }) {
                            Icon(Icons.Rounded.RadioButtonUnchecked, contentDescription = "סמן כהושלם", tint = MaxLime)
                        }
                    }
                }
            }
        }

        // F. Coach Insight
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaxLime.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenCoachWithPrompt("בהמשך למצב שלי היום, מה הצעד הכי מדויק כרגע?") }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Psychology, contentDescription = null, tint = MaxLime, modifier = Modifier.size(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("תובנת המאמן (מנתוני האמת שלך)", style = MaterialTheme.typography.labelMedium, color = MaxLime)
                        Text(coachInsight, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // E. 6 Life Domains
        item {
            Text("6 תחומי החיים שלך", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GrowthDomain.entries.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { domain ->
                            val stats = performanceReport.domainAnalytics[domain]
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedDomainForSheet = domain }
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(domain.icon, contentDescription = null, tint = domain.accentColor, modifier = Modifier.size(16.dp))
                                        Text(
                                            domain.titleHe,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { stats?.progress ?: 0f },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = domain.accentColor,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    Text(
                                        text = stats?.recentActivityHe ?: "ללא פעילות עדיין",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Domain Detail Sheet with Goals, Activity, and Editable Note
    selectedDomainForSheet?.let { domain ->
        val stats = performanceReport.domainAnalytics[domain]
        val relatedGoals = activeGoals.filter { GrowthDomain.fromKey(it.domain) == domain }
        val existingNote = domainNotes.firstOrNull { it.domain == domain.name }?.note.orEmpty()
        var noteText by remember(domain, existingNote) { mutableStateOf(existingNote) }

        ModalBottomSheet(
            onDismissRequest = { selectedDomainForSheet = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(domain.icon, contentDescription = null, tint = domain.accentColor)
                    Column {
                        Text(domain.titleHe, style = MaterialTheme.typography.titleLarge)
                        Text(domain.subtitleHe, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text("פעילות אחרונה: ${stats?.recentActivityHe ?: "אין עדיין"}", style = MaterialTheme.typography.bodyMedium)
                Text("מטרות קשורות (${relatedGoals.size}):", style = MaterialTheme.typography.titleSmall)
                if (relatedGoals.isEmpty()) {
                    Text("אין כרגע מטרות פעילות בתחום זה.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    relatedGoals.forEach { g ->
                        Text("• ${g.title}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("הערה אישית לתחום (אופציונלי)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
                Button(
                    onClick = {
                        onSaveDomainNote(domain, noteText)
                        selectedDomainForSheet = null
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MaxLime, contentColor = MaxOnLime),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("שמור הערה")
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showCheckInDialog) {
        DailyCheckInDialog(
            initial = todayCheckIn,
            onDismiss = { showCheckInDialog = false },
            onSave = { energy, mood, focus, obstacle ->
                onSaveCheckIn(energy, mood, focus, obstacle)
                showCheckInDialog = false
            }
        )
    }

    if (showTaskDialog) {
        TaskEditorDialog(
            initialTask = null,
            defaultScheduledDate = todayKey,
            tomorrowDate = tomorrowKey,
            defaultSlot = defaultSlotForDialog,
            activeGoals = activeGoals,
            onDismiss = { showTaskDialog = false },
            onSave = { title, notes, domain, schedDate, schedTime, isMit, isRec, remTime, slot, priority, estMin, deadline, goalId, isMinDay ->
                onAddTask(title, notes, domain, schedDate, schedTime, isMit, isRec, remTime, slot, priority, estMin, deadline, goalId, isMinDay)
                showTaskDialog = false
            }
        )
    }

    editingTask?.let { existing ->
        TaskEditorDialog(
            initialTask = existing,
            defaultScheduledDate = todayKey,
            tomorrowDate = tomorrowKey,
            activeGoals = activeGoals,
            onDismiss = { editingTask = null },
            onSave = { title, notes, domain, schedDate, schedTime, isMit, isRec, remTime, slot, priority, estMin, deadline, goalId, isMinDay ->
                onUpdateTask(
                    existing.copy(
                        title = title,
                        notes = notes,
                        domain = domain.name,
                        scheduledDate = schedDate,
                        scheduledTime = schedTime,
                        isMostImportant = isMit,
                        isRecurring = isRec,
                        reminderTime = remTime,
                        dailyThreeSlot = slot.name,
                        priority = priority.name,
                        estimatedMinutes = estMin,
                        deadlineDate = deadline,
                        goalId = goalId,
                        isMinimumDayAction = isMinDay
                    )
                )
                editingTask = null
            }
        )
    }

    when (dailyThreeSuggestState) {
        DailyThreeSuggestState.Loading -> {
            AlertDialog(
                onDismissRequest = onDismissDailyThree,
                title = { Text("מגבש הצעת Daily 3") },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp))
                        Text("המאמן מתאים פעולה לעתיד, אחריות ועצמי...")
                    }
                },
                confirmButton = {}
            )
        }
        is DailyThreeSuggestState.Error -> {
            AlertDialog(
                onDismissRequest = onDismissDailyThree,
                title = { Text("לא ניתן להציע כרגע") },
                text = { Text(dailyThreeSuggestState.message) },
                confirmButton = { Button(onClick = onDismissDailyThree) { Text("סגור") } }
            )
        }
        is DailyThreeSuggestState.Ready -> {
            AlertDialog(
                onDismissRequest = onDismissDailyThree,
                title = { Text("אישור Daily 3 מהמאמן") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        dailyThreeSuggestState.actions.forEach { act ->
                            val slot = DailyThreeSlot.fromKey(act.dailyThreeSlot)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                    Text(slot.titleHe, style = MaterialTheme.typography.labelSmall, color = slot.accentColor)
                                    Text(act.title, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { onConfirmDailyThree(dailyThreeSuggestState.actions) }) { Text("אשר והגדר להיום") }
                },
                dismissButton = {
                    TextButton(onClick = onDismissDailyThree) { Text("ביטול") }
                }
            )
        }
        DailyThreeSuggestState.Idle -> Unit
    }
}

@Composable
private fun StatusCounter(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun QuickActionPill(icon: ImageVector, label: String, tag: String, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = MaxLime, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun DailyThreeSlotCard(
    slot: DailyThreeSlot,
    task: TaskEntity?,
    onAddOrEdit: () -> Unit,
    onToggle: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (task != null && task.isCompleted) MaxSuccess.copy(alpha = 0.5f) else slot.accentColor.copy(alpha = 0.4f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onAddOrEdit)
            .testTag("daily3_slot_${slot.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (task != null) {
                IconButton(onClick = onToggle, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(
                        imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = "סמן",
                        tint = if (task.isCompleted) MaxSuccess else slot.accentColor
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(slot.accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "הגדר", tint = slot.accentColor, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(8.dp))
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(slot.titleHe, style = MaterialTheme.typography.labelMedium, color = slot.accentColor)
                Text(
                    text = task?.title ?: slot.subtitleHe,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (task != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    textDecoration = if (task?.isCompleted == true) TextDecoration.LineThrough else TextDecoration.None
                )
                if (task != null && !task.scheduledTime.isNullOrBlank()) {
                    Text(
                        text = "שעה ${task.scheduledTime} · עדיפות ${TaskPriority.fromKey(task.priority).titleHe}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (task != null) {
                IconButton(onClick = onAddOrEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "עריכה", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

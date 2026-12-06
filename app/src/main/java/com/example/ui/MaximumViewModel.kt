package com.example.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.MaximumAiService
import com.example.ai.ProposedAction
import com.example.ai.ProposedActionJson
import com.example.ai.ProposedActionType
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DailyCheckInEntity
import com.example.data.local.GoalEntity
import com.example.data.local.GoalStepEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.MaximumDatabase
import com.example.data.local.MemoryItemEntity
import com.example.data.local.SummaryEntity
import com.example.data.local.TaskEntity
import com.example.data.model.GoalHorizon
import com.example.data.model.GrowthDomain
import com.example.data.model.MemoryCategory
import com.example.data.preferences.TextScaleOption
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.MaximumRepository
import com.example.reminders.ReminderScheduler
import com.example.util.DateUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CoachUiState {
    data object Idle : CoachUiState
    data object Loading : CoachUiState
    data class Streaming(val partialText: String) : CoachUiState
    data class Error(val message: String) : CoachUiState
}

sealed interface BreakdownUiState {
    data object Idle : BreakdownUiState
    data object Loading : BreakdownUiState
    data class Ready(val goal: GoalEntity, val suggestedSteps: List<String>) : BreakdownUiState
    data class Error(val message: String) : BreakdownUiState
}

sealed interface SummaryGenerationState {
    data object Idle : SummaryGenerationState
    data object Loading : SummaryGenerationState
    data class Error(val message: String) : SummaryGenerationState
}

class MaximumViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Context = application.applicationContext
    private val db = MaximumDatabase.getInstance(context)
    private val repository = MaximumRepository(db)
    private val prefsRepo = UserPreferencesRepository(context)
    private val aiService = MaximumAiService()

    val todayKey: String = DateUtils.todayKey()
    val tomorrowKey: String = DateUtils.tomorrowKey()

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    val allTasks: StateFlow<List<TaskEntity>> = repository.allTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val todayTasks: StateFlow<List<TaskEntity>> = repository.tasksForDate(todayKey)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val tomorrowTasks: StateFlow<List<TaskEntity>> = repository.tasksForDate(tomorrowKey)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val todayCheckIn: StateFlow<DailyCheckInEntity?> = repository.checkInForDate(todayKey)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val allCheckIns: StateFlow<List<DailyCheckInEntity>> = repository.allCheckIns
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allGoals: StateFlow<List<GoalEntity>> = repository.allGoals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allGoalSteps: StateFlow<List<GoalStepEntity>> = repository.allGoalSteps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeHabits: StateFlow<List<HabitEntity>> = repository.activeHabits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allHabitLogs: StateFlow<List<HabitLogEntity>> = repository.allHabitLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allMemoryItems: StateFlow<List<MemoryItemEntity>> = repository.allMemoryItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allSummaries: StateFlow<List<SummaryEntity>> = repository.allSummaries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val chatMessages: StateFlow<List<ChatMessageEntity>> = repository.chatMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _coachUiState = MutableStateFlow<CoachUiState>(CoachUiState.Idle)
    val coachUiState: StateFlow<CoachUiState> = _coachUiState.asStateFlow()

    private val _breakdownState = MutableStateFlow<BreakdownUiState>(BreakdownUiState.Idle)
    val breakdownState: StateFlow<BreakdownUiState> = _breakdownState.asStateFlow()

    private val _summaryGenState = MutableStateFlow<SummaryGenerationState>(SummaryGenerationState.Idle)
    val summaryGenState: StateFlow<SummaryGenerationState> = _summaryGenState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val weeklyCompletedCount: StateFlow<Int> = combine(allTasks, allHabitLogs) { tasks, logs ->
        val weekKeys = DateUtils.lastNDaysKeys(7).toSet()
        val taskCount = tasks.count { it.isCompleted && it.scheduledDate in weekKeys }
        val habitCount = logs.count { it.completed && it.date in weekKeys }
        taskCount + habitCount
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    // --- Tasks ---
    fun addTask(
        title: String,
        notes: String = "",
        domain: GrowthDomain = GrowthDomain.SELF_MASTERY,
        scheduledDate: String = todayKey,
        scheduledTime: String? = null,
        isMostImportant: Boolean = false,
        isRecurring: Boolean = false,
        reminderTime: String? = null
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val id = repository.addTask(
                title = title,
                notes = notes,
                domain = domain,
                scheduledDate = scheduledDate,
                scheduledTime = scheduledTime,
                isMostImportant = isMostImportant,
                isRecurring = isRecurring,
                reminderTime = reminderTime
            )
            if (!reminderTime.isNullOrBlank()) {
                parseHourMinute(reminderTime)?.let { (h, m) ->
                    ReminderScheduler.scheduleTaskReminder(context, id, title.trim(), h, m)
                }
            }
        }
    }

    fun toggleTaskCompleted(task: TaskEntity) {
        viewModelScope.launch { repository.toggleTaskCompleted(task) }
    }

    fun setMostImportantTask(task: TaskEntity) {
        viewModelScope.launch { repository.setMostImportantTask(task) }
    }

    fun postponeTaskToTomorrow(task: TaskEntity) {
        viewModelScope.launch {
            repository.postponeTaskToDate(task, tomorrowKey)
            _statusBanner.value = "המשימה נדחתה למחר."
        }
    }

    fun moveTaskOrder(task: TaskEntity, moveUp: Boolean) {
        viewModelScope.launch {
            val list = todayTasks.value
            val idx = list.indexOfFirst { it.id == task.id }
            if (idx == -1) return@launch
            val swapIdx = if (moveUp) idx - 1 else idx + 1
            if (swapIdx in list.indices) {
                repository.swapTaskOrder(list[idx], list[swapIdx])
            }
        }
    }

    fun deleteTask(id: Long) {
        viewModelScope.launch { repository.deleteTask(id) }
    }

    // --- Daily Check-In ---
    fun saveTodayCheckIn(energyLevel: Int, moodState: String, mainFocus: String, obstacleNote: String) {
        viewModelScope.launch {
            repository.saveDailyCheckIn(todayKey, energyLevel, moodState, mainFocus, obstacleNote)
            _statusBanner.value = "בדיקת המצב להיום נשמרה."
        }
    }

    // --- Goals & Breakdown ---
    fun addGoal(
        title: String,
        description: String,
        horizon: GoalHorizon,
        domain: GrowthDomain,
        deadlineDate: String?
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addGoal(title, description, horizon, domain, deadlineDate)
        }
    }

    fun toggleGoalCompleted(goal: GoalEntity) {
        viewModelScope.launch { repository.toggleGoalCompleted(goal) }
    }

    fun deleteGoal(id: Long) {
        viewModelScope.launch { repository.deleteGoal(id) }
    }

    fun addGoalStep(goalId: Long, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch { repository.addGoalStep(goalId, title) }
    }

    fun toggleGoalStep(step: GoalStepEntity) {
        viewModelScope.launch { repository.toggleGoalStep(step) }
    }

    fun deleteGoalStep(id: Long) {
        viewModelScope.launch { repository.deleteGoalStep(id) }
    }

    fun requestAiGoalBreakdown(goal: GoalEntity) {
        if (!isOnline()) {
            _breakdownState.value = BreakdownUiState.Error("אין חיבור לאינטרנט. ניתן להוסיף צעדים ידנית גם ללא רשת.")
            return
        }
        viewModelScope.launch {
            _breakdownState.value = BreakdownUiState.Loading
            try {
                val existing = allGoalSteps.value.filter { it.goalId == goal.id }.map { it.title }
                val suggestions = aiService.suggestGoalBreakdown(goal, existing)
                _breakdownState.value = BreakdownUiState.Ready(goal, suggestions)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Goal breakdown timed out", e)
                _breakdownState.value = BreakdownUiState.Error("פירוק המטרה ארך יותר מדי זמן. נסה שוב.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Goal breakdown failed", e)
                _breakdownState.value = BreakdownUiState.Error(e.localizedMessage ?: "לא הצלחנו לפרק את המטרה כרגע.")
            }
        }
    }

    fun confirmBreakdownSteps(goal: GoalEntity, approvedSteps: List<String>, alsoAddTodayTask: Boolean) {
        viewModelScope.launch {
            approvedSteps.forEach { step ->
                repository.addGoalStep(goal.id, step)
            }
            if (alsoAddTodayTask && approvedSteps.isNotEmpty()) {
                repository.addTask(
                    title = approvedSteps.first(),
                    notes = "צעד ראשון מתוך המטרה: ${goal.title}",
                    domain = GrowthDomain.fromKey(goal.domain),
                    scheduledDate = todayKey
                )
            }
            _breakdownState.value = BreakdownUiState.Idle
            _statusBanner.value = "נוספו ${approvedSteps.size} צעדים למטרה."
        }
    }

    fun dismissBreakdown() {
        _breakdownState.value = BreakdownUiState.Idle
    }

    // --- Habits ---
    fun addHabit(title: String, domain: GrowthDomain, cueOrNote: String, targetPerWeek: Int) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addHabit(title, domain, cueOrNote, targetPerWeek)
        }
    }

    fun toggleHabitToday(habitId: Long) {
        viewModelScope.launch {
            val doneToday = allHabitLogs.value.any { it.habitId == habitId && it.date == todayKey && it.completed }
            repository.toggleHabitForDate(habitId, todayKey, doneToday)
        }
    }

    fun deleteHabit(id: Long) {
        viewModelScope.launch { repository.deleteHabit(id) }
    }

    // --- Memory / Profile ---
    fun addMemoryItem(category: MemoryCategory, content: String) {
        if (content.isBlank()) return
        viewModelScope.launch { repository.addMemoryItem(category, content) }
    }

    fun updateMemoryItem(item: MemoryItemEntity) {
        viewModelScope.launch { repository.updateMemoryItem(item) }
    }

    fun promoteHypothesisToInsight(item: MemoryItemEntity) {
        viewModelScope.launch {
            repository.promoteHypothesisToInsight(item)
            _statusBanner.value = "ההשערה אושרה ונשמרה כתובנה."
        }
    }

    fun deleteMemoryItem(id: Long) {
        viewModelScope.launch { repository.deleteMemoryItem(id) }
    }

    // --- AI Coach Chat ---
    fun sendCoachMessage(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return
        if (_coachUiState.value is CoachUiState.Loading || _coachUiState.value is CoachUiState.Streaming) return

        viewModelScope.launch {
            val historySnapshot = repository.getAllMessagesOnce()
            repository.insertChatMessage(ChatMessageEntity(role = "user", text = trimmed))

            if (!isOnline()) {
                _coachUiState.value = CoachUiState.Error("אין כרגע חיבור לאינטרנט. ההודעה נשמרה, ואפשר להמשיך להשתמש בכל הכלים המקומיים.")
                return@launch
            }

            _coachUiState.value = CoachUiState.Loading
            try {
                val result = aiService.sendCoachMessage(
                    userMessage = trimmed,
                    historyMessages = historySnapshot,
                    userName = preferences.value.userName,
                    todayCheckIn = todayCheckIn.value,
                    todayTasks = todayTasks.value,
                    tomorrowTasks = tomorrowTasks.value,
                    activeGoals = allGoals.value.filter { !it.isCompleted },
                    activeHabits = activeHabits.value,
                    memoryItems = allMemoryItems.value,
                    onStreamingPartialReply = { partial ->
                        _coachUiState.value = CoachUiState.Streaming(partial)
                    }
                )
                repository.insertChatMessage(
                    ChatMessageEntity(
                        role = "model",
                        text = result.reply,
                        pendingActionsJson = ProposedActionJson.encode(result.proposedActions),
                        actionsResolved = result.proposedActions.isEmpty()
                    )
                )
                _coachUiState.value = CoachUiState.Idle
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Coach message timed out", e)
                _coachUiState.value = CoachUiState.Error("המאמן התעכב מעבר לזמן הצפוי. נסה שוב בעוד רגע.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Coach message failed", e)
                _coachUiState.value = CoachUiState.Error(
                    e.localizedMessage ?: "אירעה שגיאה בחיבור למאמן. נסה שוב."
                )
            }
        }
    }

    fun dismissCoachError() {
        _coachUiState.value = CoachUiState.Idle
    }

    fun approveProposedActions(message: ChatMessageEntity, selectedActions: List<ProposedAction>) {
        viewModelScope.launch {
            selectedActions.forEach { action ->
                applySingleAction(action)
            }
            repository.updateChatMessage(message.copy(actionsResolved = true))
            if (selectedActions.isNotEmpty()) {
                _statusBanner.value = "יושמו ${selectedActions.size} שינויים בתוכנית שלך."
            }
        }
    }

    fun rejectProposedActions(message: ChatMessageEntity) {
        viewModelScope.launch {
            repository.updateChatMessage(message.copy(actionsResolved = true))
        }
    }

    private suspend fun applySingleAction(action: ProposedAction) {
        val domain = GrowthDomain.fromKey(action.domain)
        when (action.type) {
            ProposedActionType.CREATE_TASK -> {
                repository.addTask(
                    title = action.title,
                    notes = action.description,
                    domain = domain,
                    scheduledDate = action.scheduledDate ?: todayKey,
                    scheduledTime = action.scheduledTime,
                    isMostImportant = action.isMostImportant
                )
            }
            ProposedActionType.PLAN_TOMORROW -> {
                repository.addTask(
                    title = action.title,
                    notes = action.description,
                    domain = domain,
                    scheduledDate = action.scheduledDate ?: tomorrowKey,
                    scheduledTime = action.scheduledTime,
                    isMostImportant = action.isMostImportant
                )
            }
            ProposedActionType.UPDATE_TASK -> {
                val targetName = action.targetTaskTitle ?: action.title
                val existing = repository.getAllTasksOnce().firstOrNull {
                    it.title.contains(targetName, ignoreCase = true) || targetName.contains(it.title, ignoreCase = true)
                }
                if (existing != null) {
                    repository.updateTask(
                        existing.copy(
                            title = action.title,
                            notes = action.description.ifBlank { existing.notes },
                            scheduledDate = action.scheduledDate ?: existing.scheduledDate,
                            scheduledTime = action.scheduledTime ?: existing.scheduledTime,
                            domain = domain.name
                        )
                    )
                } else {
                    repository.addTask(
                        title = action.title,
                        notes = action.description,
                        domain = domain,
                        scheduledDate = action.scheduledDate ?: todayKey,
                        scheduledTime = action.scheduledTime
                    )
                }
            }
            ProposedActionType.DELETE_TASK -> {
                val targetName = action.targetTaskTitle ?: action.title
                val existing = repository.getAllTasksOnce().firstOrNull {
                    it.title.contains(targetName, ignoreCase = true) || targetName.contains(it.title, ignoreCase = true)
                }
                if (existing != null) {
                    repository.deleteTask(existing.id)
                }
            }
            ProposedActionType.ADD_HABIT -> {
                repository.addHabit(
                    title = action.title,
                    domain = domain,
                    cueOrNote = action.description,
                    targetPerWeek = 5
                )
            }
            ProposedActionType.CREATE_GOAL -> {
                repository.addGoal(
                    title = action.title,
                    description = action.description,
                    horizon = GoalHorizon.fromKey(action.horizon),
                    domain = domain,
                    deadlineDate = action.scheduledDate
                )
            }
            ProposedActionType.SAVE_FACT -> {
                repository.addMemoryItem(MemoryCategory.FACT, action.title, confirmed = true)
            }
            ProposedActionType.SAVE_INSIGHT -> {
                repository.addMemoryItem(MemoryCategory.APPROVED_INSIGHT, action.title, confirmed = true)
            }
            ProposedActionType.SAVE_HYPOTHESIS -> {
                repository.addMemoryItem(MemoryCategory.COACH_HYPOTHESIS, action.title, confirmed = false)
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch { repository.clearChatHistory() }
    }

    // --- Daily & Weekly Summaries ---
    fun generateSummary(isWeekly: Boolean, useAi: Boolean) {
        viewModelScope.launch {
            val tasks = repository.getAllTasksOnce()
            val logs = repository.getAllHabitLogsOnce()
            val habits = repository.getAllHabitsOnce()
            val checkIns = repository.getAllCheckInsOnce()
            val dateRange = if (isWeekly) DateUtils.lastNDaysKeys(7).toSet() else setOf(todayKey)

            val periodTasks = tasks.filter { it.scheduledDate in dateRange }
            val completedTasks = periodTasks.filter { it.isCompleted }
            val missedTasks = periodTasks.filter { !it.isCompleted }
            val periodLogs = logs.filter { it.date in dateRange && it.completed }
            val periodCheckIns = checkIns.filter { it.date in dateRange }

            val doneText = buildString {
                if (completedTasks.isNotEmpty()) {
                    append("הושלמו ${completedTasks.size} משימות: ${completedTasks.take(5).joinToString(", ") { it.title }}")
                } else {
                    append("לא סומנו משימות כהושלמו")
                }
                if (periodLogs.isNotEmpty()) {
                    append(". בוצעו ${periodLogs.size} סימוני הרגלים (${habits.size} הרגלים פעילים).")
                }
            }

            val domainBreakdown = completedTasks
                .groupBy { GrowthDomain.fromKey(it.domain).titleHe }
                .entries
                .joinToString(", ") { "${it.key} (${it.value.size})" }
                .ifBlank { "טרם נרשמה התקדמות מסומנת בתחומים" }

            val missedText = if (missedTasks.isNotEmpty()) {
                missedTasks.take(5).joinToString(", ") { it.title }
            } else {
                "כל המשימות המתוכננות הושלמו או טופלו"
            }

            val checkInText = periodCheckIns.joinToString(" | ") {
                "${it.date}: אנרגיה ${it.energyLevel}/5, מצב ${it.moodState}, מיקוד: ${it.mainFocus}"
            }.ifBlank { "ללא בדיקת מצב שמורה" }

            var insightText = if (completedTasks.isNotEmpty()) {
                "עקביות בצעדים קטנים יצרה תנועה ממשית."
            } else {
                "ימים שקטים הם מידע — אפשר לבחור מחר משימה אחת זעירה וברורה."
            }
            var changeText = if (missedTasks.size > 2) {
                "לצמצם את העומס ל-2 משימות מרכזיות בלבד."
            } else {
                "להתחיל עם המשימה החשובה ביותר בשעה ברורה."
            }

            if (useAi) {
                if (!isOnline()) {
                    _summaryGenState.value = SummaryGenerationState.Error("אין חיבור לאינטרנט להפקת תובנות AI. נשמר סיכום מקומי.")
                } else {
                    _summaryGenState.value = SummaryGenerationState.Loading
                    try {
                        val aiRes = aiService.generateReflectionSummary(
                            isWeekly = isWeekly,
                            doneSummary = doneText,
                            progressSummary = domainBreakdown,
                            missedSummary = missedText,
                            checkInNotes = checkInText
                        )
                        if (aiRes.learnedInsight.isNotBlank()) insightText = aiRes.learnedInsight
                        if (aiRes.tomorrowChange.isNotBlank()) changeText = aiRes.tomorrowChange
                        _summaryGenState.value = SummaryGenerationState.Idle
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "AI summary failed", e)
                        _summaryGenState.value = SummaryGenerationState.Error(
                            e.localizedMessage ?: "שגיאה בחיבור ל-AI. נשמרו הנתונים המקומיים."
                        )
                    }
                }
            }

            repository.saveSummary(
                SummaryEntity(
                    type = if (isWeekly) "WEEKLY" else "DAILY",
                    periodKey = if (isWeekly) DateUtils.currentWeekKey() else todayKey,
                    doneSummary = doneText,
                    progressSummary = domainBreakdown,
                    missedSummary = missedText,
                    learnedInsight = insightText,
                    tomorrowChange = changeText
                )
            )
            _statusBanner.value = if (isWeekly) "הסיכום השבועי נשמר." else "סיכום היום נשמר."
        }
    }

    fun deleteSummary(id: Long) {
        viewModelScope.launch { repository.deleteSummary(id) }
    }

    fun resetSummaryGenError() {
        _summaryGenState.value = SummaryGenerationState.Idle
    }

    // --- Preferences & Reminders ---
    fun updateUserName(name: String) {
        viewModelScope.launch { prefsRepo.updateUserName(name) }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.updateThemeMode(mode) }
    }

    fun updateTextScale(scale: TextScaleOption) {
        viewModelScope.launch { prefsRepo.updateTextScale(scale) }
    }

    fun updateReduceAnimations(reduce: Boolean) {
        viewModelScope.launch { prefsRepo.updateReduceAnimations(reduce) }
    }

    fun updateDailyCheckInReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            prefsRepo.updateDailyCheckInReminder(enabled, hour, minute)
            syncReminders()
        }
    }

    fun updateDailySummaryReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            prefsRepo.updateDailySummaryReminder(enabled, hour, minute)
            syncReminders()
        }
    }

    fun updateWeeklySummaryReminder(enabled: Boolean, dayOfWeek: Int, hour: Int, minute: Int) {
        viewModelScope.launch {
            prefsRepo.updateWeeklySummaryReminder(enabled, dayOfWeek, hour, minute)
            syncReminders()
        }
    }

    private suspend fun syncReminders() {
        val p = prefsRepo.getSnapshot()
        ReminderScheduler.scheduleAllFromPreferences(
            context = context,
            checkInEnabled = p.dailyCheckInReminderEnabled,
            checkInHour = p.dailyCheckInHour,
            checkInMinute = p.dailyCheckInMinute,
            summaryEnabled = p.dailySummaryReminderEnabled,
            summaryHour = p.dailySummaryHour,
            summaryMinute = p.dailySummaryMinute,
            weeklyEnabled = p.weeklySummaryReminderEnabled,
            weeklyDay = p.weeklySummaryDayOfWeek,
            weeklyHour = p.weeklySummaryHour,
            weeklyMinute = p.weeklySummaryMinute
        )
    }

    // --- Backup & Restore ---
    suspend fun exportBackupJson(): String {
        return repository.exportBackupJson(preferences.value.userName)
    }

    fun importBackupJson(jsonString: String) {
        viewModelScope.launch {
            try {
                val restoredName = repository.importBackupJson(jsonString)
                if (!restoredName.isNullOrBlank()) {
                    prefsRepo.updateUserName(restoredName)
                }
                _statusBanner.value = "הגיבוי שוחזר בהצלחה."
            } catch (e: Exception) {
                Log.e(TAG, "Backup import failed", e)
                _statusBanner.value = "שגיאה בשחזור הגיבוי: קובץ לא תקין."
            }
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            repository.clearAllData()
            _statusBanner.value = "כל הנתונים המקומיים נמחקו."
        }
    }

    private fun parseHourMinute(hhmm: String): Pair<Int, Int>? {
        val parts = hhmm.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h to m
    }

    companion object {
        private const val TAG = "MaximumViewModel"
    }
}

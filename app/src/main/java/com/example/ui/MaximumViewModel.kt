package com.example.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AppCheckProviderStatus
import com.example.ai.AppCheckStatusHolder
import com.example.ai.MaximumAiService
import com.example.ai.OfflineCoachFallback
import com.example.ai.ProposedAction
import com.example.ai.ProposedActionJson
import com.example.ai.ProposedActionType
import com.example.ai.ensureFirebaseInitialized
import com.example.data.analytics.AnalyticsEngine
import com.example.data.analytics.PerformanceReport
import com.example.data.local.ChallengeEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DailyCheckInEntity
import com.example.data.local.DomainNoteEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.GoalEntity
import com.example.data.local.GoalStepEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.MaximumDatabase
import com.example.data.local.MemoryItemEntity
import com.example.data.local.SummaryEntity
import com.example.data.local.TaskEntity
import com.example.data.model.ChallengeStatus
import com.example.data.model.CoachMode
import com.example.data.model.DailyThreeSlot
import com.example.data.model.GoalHorizon
import com.example.data.model.GoalStatus
import com.example.data.model.GrowthDomain
import com.example.data.model.HabitFrequency
import com.example.data.model.MemoryCategory
import com.example.data.model.MemorySource
import com.example.data.model.TaskPriority
import com.example.data.preferences.AppLanguageOption
import com.example.data.preferences.TextScaleOption
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.BackupPreview
import com.example.data.repository.MaximumRepository
import com.example.reminders.ReminderScheduler
import com.example.util.DateUtils
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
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

sealed interface DailyThreeSuggestState {
    data object Idle : DailyThreeSuggestState
    data object Loading : DailyThreeSuggestState
    data class Ready(val actions: List<ProposedAction>) : DailyThreeSuggestState
    data class Error(val message: String) : DailyThreeSuggestState
}

sealed interface SummaryGenerationState {
    data object Idle : SummaryGenerationState
    data object Loading : SummaryGenerationState
    data class Error(val message: String) : SummaryGenerationState
}

sealed interface AiTestState {
    data object Idle : AiTestState
    data object Testing : AiTestState
    data class Success(val message: String) : AiTestState
    data class Error(val message: String) : AiTestState
}

data class FocusTimerUiState(
    val durationMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val isBreak: Boolean = false,
    val associatedTaskId: Long? = null,
    val associatedTaskTitle: String = "",
    val startedAtEpochMs: Long = 0L
)

class MaximumViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Context = application.applicationContext
    private val db = MaximumDatabase.getInstance(context)
    private val repository = MaximumRepository(db)
    private val prefsRepo = UserPreferencesRepository(context)
    private val aiService = MaximumAiService(context)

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

    val allJournalEntries: StateFlow<List<JournalEntryEntity>> = repository.allJournalEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allChallenges: StateFlow<List<ChallengeEntity>> = repository.allChallenges
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allFocusSessions: StateFlow<List<FocusSessionEntity>> = repository.allFocusSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allDomainNotes: StateFlow<List<DomainNoteEntity>> = repository.allDomainNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val performanceReport: StateFlow<PerformanceReport> = combine(
        combine(allTasks, allGoals, allGoalSteps, activeHabits, allHabitLogs) { t, g, gs, h, hl ->
            arrayOf(t, g, gs, h, hl)
        },
        combine(allCheckIns, allJournalEntries, allFocusSessions, allChallenges) { c, j, f, ch ->
            arrayOf(c, j, f, ch)
        }
    ) { part1, part2 ->
        @Suppress("UNCHECKED_CAST")
        AnalyticsEngine.calculateReport(
            tasks = part1[0] as List<TaskEntity>,
            goals = part1[1] as List<GoalEntity>,
            goalSteps = part1[2] as List<GoalStepEntity>,
            habits = part1[3] as List<HabitEntity>,
            habitLogs = part1[4] as List<HabitLogEntity>,
            checkIns = part2[0] as List<DailyCheckInEntity>,
            journalEntries = part2[1] as List<JournalEntryEntity>,
            focusSessions = part2[2] as List<FocusSessionEntity>,
            challenges = part2[3] as List<ChallengeEntity>,
            todayKey = todayKey
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AnalyticsEngine.calculateReport(
            emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
            emptyList(), emptyList(), emptyList(), emptyList(), todayKey
        )
    )

    val coachInsight: StateFlow<String> = combine(
        todayTasks, allTasks, activeHabits, allHabitLogs, todayCheckIn
    ) { tt, at, h, hl, ci ->
        AnalyticsEngine.buildRealCoachInsight(tt, at, h, hl, ci, allGoals.value, todayKey)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        "בחר פעולה אחת ברורה להיום — תנועה קדימה חשובה משלמות."
    )

    private val _coachUiState = MutableStateFlow<CoachUiState>(CoachUiState.Idle)
    val coachUiState: StateFlow<CoachUiState> = _coachUiState.asStateFlow()

    private val _breakdownState = MutableStateFlow<BreakdownUiState>(BreakdownUiState.Idle)
    val breakdownState: StateFlow<BreakdownUiState> = _breakdownState.asStateFlow()

    private val _dailyThreeSuggestState = MutableStateFlow<DailyThreeSuggestState>(DailyThreeSuggestState.Idle)
    val dailyThreeSuggestState: StateFlow<DailyThreeSuggestState> = _dailyThreeSuggestState.asStateFlow()

    private val _summaryGenState = MutableStateFlow<SummaryGenerationState>(SummaryGenerationState.Idle)
    val summaryGenState: StateFlow<SummaryGenerationState> = _summaryGenState.asStateFlow()

    private val _aiTestState = MutableStateFlow<AiTestState>(AiTestState.Idle)
    val aiTestState: StateFlow<AiTestState> = _aiTestState.asStateFlow()

    private val _challengeAiError = MutableStateFlow<String?>(null)
    val challengeAiError: StateFlow<String?> = _challengeAiError.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _navigateToFocusEvent = MutableStateFlow(false)
    val navigateToFocusEvent: StateFlow<Boolean> = _navigateToFocusEvent.asStateFlow()

    private val _focusTimerState = MutableStateFlow(FocusTimerUiState())
    val focusTimerState: StateFlow<FocusTimerUiState> = _focusTimerState.asStateFlow()
    private var timerJob: Job? = null

    val weeklyCompletedCount: StateFlow<Int> = combine(allTasks, allHabitLogs) { tasks, logs ->
        val weekKeys = DateUtils.lastNDaysKeys(7).toSet()
        val taskCount = tasks.count { it.isCompleted && it.scheduledDate in weekKeys }
        val habitCount = logs.count { it.completed && it.date in weekKeys }
        taskCount + habitCount
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    init {
        restoreFocusTimerOnLaunch()
    }

    private fun restoreFocusTimerOnLaunch() {
        viewModelScope.launch {
            val prefs = prefsRepo.getSnapshot()
            if (prefs.activeFocusRunning && prefs.activeFocusEndEpochMs > 0L) {
                val now = System.currentTimeMillis()
                val remainingMs = prefs.activeFocusEndEpochMs - now
                val taskId = prefs.activeFocusTaskId.takeIf { it > 0L }
                if (remainingMs > 1000L) {
                    _focusTimerState.value = FocusTimerUiState(
                        durationMinutes = prefs.activeFocusDurationMin,
                        remainingSeconds = (remainingMs / 1000L).toInt(),
                        isRunning = true,
                        isBreak = prefs.activeFocusIsBreak,
                        associatedTaskId = taskId,
                        associatedTaskTitle = prefs.activeFocusTaskTitle,
                        startedAtEpochMs = prefs.activeFocusEndEpochMs - (prefs.activeFocusDurationMin * 60_000L)
                    )
                    startTickerLoop()
                } else {
                    // Finished while app was minimized/closed
                    repository.logFocusSession(
                        taskId = taskId,
                        taskTitle = prefs.activeFocusTaskTitle,
                        plannedMinutes = prefs.activeFocusDurationMin,
                        actualMinutes = prefs.activeFocusDurationMin,
                        isBreak = prefs.activeFocusIsBreak,
                        completed = true,
                        startedAt = prefs.activeFocusEndEpochMs - (prefs.activeFocusDurationMin * 60_000L)
                    )
                    prefsRepo.saveFocusTimerState(0L, prefs.activeFocusDurationMin, prefs.activeFocusDurationMin * 60, false, prefs.activeFocusIsBreak, taskId, prefs.activeFocusTaskTitle)
                    _focusTimerState.value = FocusTimerUiState(
                        durationMinutes = prefs.activeFocusDurationMin,
                        remainingSeconds = prefs.activeFocusDurationMin * 60,
                        isRunning = false,
                        isBreak = prefs.activeFocusIsBreak,
                        associatedTaskId = taskId,
                        associatedTaskTitle = prefs.activeFocusTaskTitle
                    )
                }
            } else {
                _focusTimerState.value = FocusTimerUiState(
                    durationMinutes = prefs.activeFocusDurationMin,
                    remainingSeconds = prefs.activeFocusRemainingSec.coerceAtLeast(60),
                    isRunning = false,
                    isBreak = prefs.activeFocusIsBreak,
                    associatedTaskId = prefs.activeFocusTaskId.takeIf { it > 0L },
                    associatedTaskTitle = prefs.activeFocusTaskTitle
                )
            }
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun consumeFocusNavEvent() {
        _navigateToFocusEvent.value = false
    }

    fun isOnline(): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    fun isFirebaseReady(): Boolean = ensureFirebaseInitialized(context)

    fun getFirebaseConnectionSummary(): Pair<Boolean, AppCheckProviderStatus> {
        return isFirebaseReady() to AppCheckStatusHolder.status
    }

    fun getAppCheckLastError(): String? = AppCheckStatusHolder.lastError

    // --- Onboarding ---
    fun completeOnboarding(
        userName: String,
        goalTitle: String,
        focusDomain: GrowthDomain,
        morningHour: Int,
        morningMinute: Int,
        enableReminder: Boolean
    ) {
        viewModelScope.launch {
            prefsRepo.completeOnboarding(
                userName = userName,
                focusDomain = focusDomain,
                morningHour = morningHour,
                morningMinute = morningMinute,
                enableMorningReminder = enableReminder
            )
            if (goalTitle.isNotBlank()) {
                repository.addGoal(
                    title = goalTitle,
                    description = "מטרה ראשונה מתהליך ההתחלה",
                    horizon = GoalHorizon.SHORT,
                    domain = focusDomain,
                    deadlineDate = null,
                    priority = TaskPriority.HIGH
                )
            }
            if (enableReminder) {
                syncReminders()
            }
        }
    }

    fun skipOnboarding() {
        viewModelScope.launch {
            prefsRepo.setOnboardingCompleted(true)
        }
    }

    // --- Tasks & Daily 3 & Minimum Day ---
    fun addTask(
        title: String,
        notes: String = "",
        domain: GrowthDomain = GrowthDomain.SELF_MASTERY,
        scheduledDate: String = todayKey,
        scheduledTime: String? = null,
        isMostImportant: Boolean = false,
        isRecurring: Boolean = false,
        reminderTime: String? = null,
        dailyThreeSlot: DailyThreeSlot = DailyThreeSlot.NONE,
        priority: TaskPriority = TaskPriority.MEDIUM,
        estimatedMinutes: Int = 25,
        deadlineDate: String? = null,
        goalId: Long? = null,
        isMinimumDayAction: Boolean = false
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
                reminderTime = reminderTime,
                dailyThreeSlot = dailyThreeSlot,
                priority = priority,
                estimatedMinutes = estimatedMinutes,
                deadlineDate = deadlineDate,
                goalId = goalId,
                isMinimumDayAction = isMinimumDayAction
            )
            if (!reminderTime.isNullOrBlank()) {
                parseHourMinute(reminderTime)?.let { (h, m) ->
                    ReminderScheduler.scheduleTaskReminder(context, id, title.trim(), h, m)
                }
            }
        }
    }

    fun updateTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.updateTask(task)
            if (!task.reminderTime.isNullOrBlank()) {
                parseHourMinute(task.reminderTime)?.let { (h, m) ->
                    ReminderScheduler.scheduleTaskReminder(context, task.id, task.title, h, m)
                }
            }
            _statusBanner.value = "המשימה עודכנה."
        }
    }

    fun toggleTaskCompleted(task: TaskEntity) {
        viewModelScope.launch { repository.toggleTaskCompleted(task) }
    }

    fun setMostImportantTask(task: TaskEntity) {
        viewModelScope.launch { repository.setMostImportantTask(task) }
    }

    fun assignDailyThreeSlot(task: TaskEntity, slot: DailyThreeSlot) {
        viewModelScope.launch { repository.assignDailyThreeSlot(task, slot) }
    }

    fun postponeTaskToTomorrow(task: TaskEntity) {
        viewModelScope.launch {
            repository.postponeTaskToDate(task, tomorrowKey)
            _statusBanner.value = "המשימה נדחתה למחר."
        }
    }

    fun rescheduleTaskToDate(task: TaskEntity, dateKey: String, newTime: String?) {
        viewModelScope.launch {
            repository.updateTask(
                task.copy(
                    scheduledDate = dateKey,
                    scheduledTime = newTime?.takeIf { it.isNotBlank() }
                )
            )
            _statusBanner.value = "הלו״ז עודכן לתאריך $dateKey."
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

    fun toggleMinimumDayMode() {
        viewModelScope.launch {
            val currentlyActive = preferences.value.minimumDayActiveDate == todayKey
            val next = if (currentlyActive) "" else todayKey
            prefsRepo.updateMinimumDayActiveDate(next)
            if (!currentlyActive) {
                // Auto-mark top 1-2 unfinished tasks or Daily 3 as Minimum Day actions if none set
                val current = todayTasks.value
                if (current.none { it.isMinimumDayAction }) {
                    current.filter { !it.isCompleted }
                        .sortedByDescending {
                            (if (it.dailyThreeSlot != DailyThreeSlot.NONE.name) 10 else 0) +
                                TaskPriority.fromKey(it.priority).weight
                        }
                        .take(2)
                        .forEach { t ->
                            repository.updateTask(t.copy(isMinimumDayAction = true))
                        }
                }
                _statusBanner.value = "מצב יום מינימום הופעל — מתמקדים בצעדים הקטנים ביותר לשמירה על תנועה."
            } else {
                _statusBanner.value = "חזרת לתצוגת יום מלאה."
            }
        }
    }

    fun toggleMinimumDayAction(task: TaskEntity) {
        viewModelScope.launch {
            repository.updateTask(task.copy(isMinimumDayAction = !task.isMinimumDayAction))
        }
    }

    // --- Coach Suggest Daily 3 ---
    fun requestAiDailyThree() {
        if (!preferences.value.aiEnabled) {
            _dailyThreeSuggestState.value = DailyThreeSuggestState.Error("תכונות ה-AI כבויות בהגדרות (AI_DISABLED).")
            return
        }
        if (!isFirebaseReady()) {
            _dailyThreeSuggestState.value = DailyThreeSuggestState.Error(
                AppCheckStatusHolder.lastError ?: MaximumAiService.MISSING_FIREBASE_CONFIG_MESSAGE
            )
            return
        }
        if (!isOnline()) {
            _dailyThreeSuggestState.value = DailyThreeSuggestState.Error("אין חיבור אינטרנט כרגע (OFFLINE). ניתן להגדיר Daily 3 ידנית.")
            return
        }
        viewModelScope.launch {
            _dailyThreeSuggestState.value = DailyThreeSuggestState.Loading
            try {
                val actions = aiService.suggestDailyThree(
                    userName = preferences.value.userName,
                    todayCheckIn = todayCheckIn.value,
                    todayTasks = todayTasks.value,
                    activeGoals = allGoals.value.filter { !it.isCompleted }
                )
                _dailyThreeSuggestState.value = DailyThreeSuggestState.Ready(actions)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Daily 3 suggestion timed out", e)
                _dailyThreeSuggestState.value = DailyThreeSuggestState.Error(MaximumAiService.formatAiError(e, isFirebaseReady()))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Daily 3 suggestion failed", e)
                _dailyThreeSuggestState.value = DailyThreeSuggestState.Error(
                    MaximumAiService.formatAiError(e, isFirebaseReady())
                )
            }
        }
    }

    fun confirmDailyThreeSuggestions(actions: List<ProposedAction>) {
        viewModelScope.launch {
            actions.forEach { applySingleAction(it) }
            _dailyThreeSuggestState.value = DailyThreeSuggestState.Idle
            _statusBanner.value = "ה-Daily 3 להיום נשמרו."
        }
    }

    fun dismissDailyThreeSuggestion() {
        _dailyThreeSuggestState.value = DailyThreeSuggestState.Idle
    }

    // --- Daily Check-In ---
    fun saveTodayCheckIn(energyLevel: Int, moodState: String, mainFocus: String, obstacleNote: String) {
        viewModelScope.launch {
            repository.saveDailyCheckIn(todayKey, energyLevel, moodState, mainFocus, obstacleNote)
            _statusBanner.value = "בדיקת המצב להיום נשמרה."
        }
    }

    // --- Goals, Steps & Challenges ---
    fun addGoal(
        title: String,
        description: String,
        horizon: GoalHorizon,
        domain: GrowthDomain,
        deadlineDate: String?,
        priority: TaskPriority = TaskPriority.MEDIUM,
        notes: String = ""
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addGoal(title, description, horizon, domain, deadlineDate, priority, notes)
        }
    }

    fun updateGoal(goal: GoalEntity) {
        viewModelScope.launch {
            repository.updateGoal(goal)
            _statusBanner.value = "המטרה עודכנה."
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
        if (!preferences.value.aiEnabled) {
            _breakdownState.value = BreakdownUiState.Error("תכונות ה-AI כבויות בהגדרות (AI_DISABLED).")
            return
        }
        if (!isFirebaseReady()) {
            _breakdownState.value = BreakdownUiState.Error(
                AppCheckStatusHolder.lastError ?: MaximumAiService.MISSING_FIREBASE_CONFIG_MESSAGE
            )
            return
        }
        if (!isOnline()) {
            _breakdownState.value = BreakdownUiState.Error("אין חיבור לאינטרנט (OFFLINE). ניתן להוסיף צעדים ידנית גם ללא רשת.")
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
                _breakdownState.value = BreakdownUiState.Error(MaximumAiService.formatAiError(e, isFirebaseReady()))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Goal breakdown failed", e)
                _breakdownState.value = BreakdownUiState.Error(MaximumAiService.formatAiError(e, isFirebaseReady()))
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
                    scheduledDate = todayKey,
                    goalId = goal.id
                )
            }
            _breakdownState.value = BreakdownUiState.Idle
            _statusBanner.value = "נוספו ${approvedSteps.size} צעדים למטרה."
        }
    }

    fun dismissBreakdown() {
        _breakdownState.value = BreakdownUiState.Idle
    }

    // Challenges
    fun addChallenge(title: String, description: String, domain: GrowthDomain, durationDays: Int) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addChallenge(title, description, domain, durationDays, todayKey, ChallengeStatus.ACTIVE, false)
            _statusBanner.value = "האתגר נוסף בהצלחה."
        }
    }

    fun requestAiChallengeProposal() {
        if (!preferences.value.aiEnabled) {
            _challengeAiError.value = "תכונות AI כבויות בהגדרות (AI_DISABLED)."
            return
        }
        if (!isFirebaseReady()) {
            _challengeAiError.value = AppCheckStatusHolder.lastError ?: MaximumAiService.MISSING_FIREBASE_CONFIG_MESSAGE
            return
        }
        if (!isOnline()) {
            _challengeAiError.value = "אין חיבור אינטרנט להצעת אתגר AI (OFFLINE)."
            return
        }
        viewModelScope.launch {
            try {
                val proposal = aiService.suggestChallenge(
                    activeGoals = allGoals.value.filter { !it.isCompleted },
                    attentionAreas = performanceReport.value.attentionAreasHe
                )
                repository.addChallenge(
                    title = proposal.title,
                    description = proposal.description,
                    domain = GrowthDomain.fromKey(proposal.domain),
                    durationDays = proposal.durationDays,
                    startDate = todayKey,
                    status = ChallengeStatus.PROPOSED,
                    isCoachProposed = true
                )
                _statusBanner.value = "המאמן הציע אתגר חדש — מחכה לאישורך."
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Challenge proposal timed out", e)
                _challengeAiError.value = MaximumAiService.formatAiError(e, isFirebaseReady())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Challenge proposal failed", e)
                _challengeAiError.value = MaximumAiService.formatAiError(e, isFirebaseReady())
            }
        }
    }

    fun dismissChallengeAiError() {
        _challengeAiError.value = null
    }

    fun approveChallenge(challenge: ChallengeEntity) {
        viewModelScope.launch {
            repository.updateChallenge(challenge.copy(status = ChallengeStatus.ACTIVE.name, startDate = todayKey))
            _statusBanner.value = "האתגר אושר והתחיל!"
        }
    }

    fun stopChallenge(challenge: ChallengeEntity) {
        viewModelScope.launch {
            repository.updateChallenge(challenge.copy(status = ChallengeStatus.STOPPED.name))
        }
    }

    fun toggleChallengeToday(challenge: ChallengeEntity) {
        viewModelScope.launch { repository.toggleChallengeDay(challenge, todayKey) }
    }

    fun deleteChallenge(id: Long) {
        viewModelScope.launch { repository.deleteChallenge(id) }
    }

    // --- Habits ---
    fun addHabit(
        title: String,
        domain: GrowthDomain,
        cueOrNote: String,
        targetPerWeek: Int,
        frequencyType: HabitFrequency = HabitFrequency.WEEKLY
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addHabit(title, domain, cueOrNote, targetPerWeek, frequencyType)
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

    // --- Journal (Private Local by Default) ---
    fun addJournalEntry(title: String, content: String, mood: String, tags: String, promptUsed: String) {
        if (content.isBlank()) return
        viewModelScope.launch {
            repository.addJournalEntry(title, content, mood, tags, promptUsed)
            _statusBanner.value = "הרשומה נשמרה מקומית ביומן הפרטי."
        }
    }

    fun updateJournalEntry(entry: JournalEntryEntity) {
        viewModelScope.launch {
            repository.updateJournalEntry(entry)
            _statusBanner.value = "רשומת היומן עודכנה."
        }
    }

    fun deleteJournalEntry(id: Long) {
        viewModelScope.launch { repository.deleteJournalEntry(id) }
    }

    // --- Domain Notes ---
    fun saveDomainNote(domain: GrowthDomain, note: String) {
        viewModelScope.launch {
            repository.saveDomainNote(domain, note)
            _statusBanner.value = "הערות התחום '${domain.titleHe}' נשמרו."
        }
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

    // --- Focus Timer (Background-safe) ---
    fun configureFocusDuration(minutes: Int, isBreak: Boolean, task: TaskEntity?) {
        if (_focusTimerState.value.isRunning) return
        val clamped = minutes.coerceIn(1, 120)
        val taskId = task?.id
        val taskTitle = task?.title ?: _focusTimerState.value.associatedTaskTitle
        _focusTimerState.value = FocusTimerUiState(
            durationMinutes = clamped,
            remainingSeconds = clamped * 60,
            isRunning = false,
            isBreak = isBreak,
            associatedTaskId = taskId ?: _focusTimerState.value.associatedTaskId,
            associatedTaskTitle = if (task != null) task.title else taskTitle
        )
        viewModelScope.launch {
            prefsRepo.saveFocusTimerState(
                endEpochMs = 0L,
                durationMin = clamped,
                remainingSec = clamped * 60,
                running = false,
                isBreak = isBreak,
                taskId = _focusTimerState.value.associatedTaskId,
                taskTitle = _focusTimerState.value.associatedTaskTitle
            )
        }
    }

    fun selectFocusTask(task: TaskEntity?) {
        if (_focusTimerState.value.isRunning) return
        _focusTimerState.value = _focusTimerState.value.copy(
            associatedTaskId = task?.id,
            associatedTaskTitle = task?.title.orEmpty()
        )
    }

    fun startOrResumeFocusTimer() {
        val current = _focusTimerState.value
        if (current.isRunning) return
        val remainingSec = current.remainingSeconds.coerceAtLeast(1)
        val now = System.currentTimeMillis()
        val endEpoch = now + remainingSec * 1000L
        val startedAt = if (current.startedAtEpochMs > 0L) current.startedAtEpochMs else now

        _focusTimerState.value = current.copy(isRunning = true, startedAtEpochMs = startedAt)
        val notifyMin = (remainingSec / 60).coerceAtLeast(1)
        ReminderScheduler.scheduleFocusTimerCompletion(context, notifyMin, current.associatedTaskTitle, current.isBreak)

        viewModelScope.launch {
            prefsRepo.saveFocusTimerState(
                endEpochMs = endEpoch,
                durationMin = current.durationMinutes,
                remainingSec = remainingSec,
                running = true,
                isBreak = current.isBreak,
                taskId = current.associatedTaskId,
                taskTitle = current.associatedTaskTitle
            )
        }
        startTickerLoop(endEpoch)
    }

    private fun startTickerLoop(overrideEndEpoch: Long? = null) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            val prefs = prefsRepo.getSnapshot()
            val targetEnd = overrideEndEpoch ?: prefs.activeFocusEndEpochMs
            while (true) {
                val now = System.currentTimeMillis()
                val remSec = ((targetEnd - now) / 1000L).toInt()
                if (remSec <= 0) {
                    completeFocusSession()
                    break
                }
                _focusTimerState.value = _focusTimerState.value.copy(remainingSeconds = remSec)
                delay(1000L)
            }
        }
    }

    fun pauseFocusTimer() {
        val current = _focusTimerState.value
        if (!current.isRunning) return
        timerJob?.cancel()
        ReminderScheduler.cancelFocusTimerCompletion(context)
        _focusTimerState.value = current.copy(isRunning = false)
        viewModelScope.launch {
            prefsRepo.saveFocusTimerState(
                endEpochMs = 0L,
                durationMin = current.durationMinutes,
                remainingSec = current.remainingSeconds,
                running = false,
                isBreak = current.isBreak,
                taskId = current.associatedTaskId,
                taskTitle = current.associatedTaskTitle
            )
        }
    }

    fun stopFocusTimer(savePartial: Boolean) {
        val current = _focusTimerState.value
        timerJob?.cancel()
        ReminderScheduler.cancelFocusTimerCompletion(context)
        val elapsedMin = ((current.durationMinutes * 60 - current.remainingSeconds) / 60).coerceAtLeast(0)
        viewModelScope.launch {
            if (savePartial && elapsedMin >= 1 && !current.isBreak) {
                repository.logFocusSession(
                    taskId = current.associatedTaskId,
                    taskTitle = current.associatedTaskTitle,
                    plannedMinutes = current.durationMinutes,
                    actualMinutes = elapsedMin,
                    isBreak = false,
                    completed = false,
                    startedAt = current.startedAtEpochMs.takeIf { it > 0L } ?: System.currentTimeMillis()
                )
                _statusBanner.value = "נשמרו $elapsedMin דקות מיקוד."
            }
            val resetSec = current.durationMinutes * 60
            _focusTimerState.value = current.copy(
                remainingSeconds = resetSec,
                isRunning = false,
                startedAtEpochMs = 0L
            )
            prefsRepo.saveFocusTimerState(
                endEpochMs = 0L,
                durationMin = current.durationMinutes,
                remainingSec = resetSec,
                running = false,
                isBreak = current.isBreak,
                taskId = current.associatedTaskId,
                taskTitle = current.associatedTaskTitle
            )
        }
    }

    private suspend fun completeFocusSession() {
        val current = _focusTimerState.value
        repository.logFocusSession(
            taskId = current.associatedTaskId,
            taskTitle = current.associatedTaskTitle,
            plannedMinutes = current.durationMinutes,
            actualMinutes = current.durationMinutes,
            isBreak = current.isBreak,
            completed = true,
            startedAt = current.startedAtEpochMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        )
        val resetSec = current.durationMinutes * 60
        _focusTimerState.value = current.copy(
            remainingSeconds = resetSec,
            isRunning = false,
            startedAtEpochMs = 0L
        )
        prefsRepo.saveFocusTimerState(
            endEpochMs = 0L,
            durationMin = current.durationMinutes,
            remainingSec = resetSec,
            running = false,
            isBreak = current.isBreak,
            taskId = current.associatedTaskId,
            taskTitle = current.associatedTaskTitle
        )
        _statusBanner.value = if (current.isBreak) "ההפסקה הסתיימה!" else "סשן המיקוד הושלם (${current.durationMinutes} דק׳)!"
    }

    // --- AI Coach Chat ---
    fun setCoachMode(mode: CoachMode) {
        viewModelScope.launch { prefsRepo.updateCoachMode(mode) }
    }

    fun sendCoachMessage(
        rawInput: String,
        sharedJournalEntry: JournalEntryEntity? = null,
        useLocalFallback: Boolean = false
    ) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return
        if (_coachUiState.value is CoachUiState.Loading || _coachUiState.value is CoachUiState.Streaming) return

        val currentMode = CoachMode.fromKey(preferences.value.coachMode)

        viewModelScope.launch {
            val historySnapshot = repository.getAllMessagesOnce()
            val displayMessage = if (sharedJournalEntry != null) {
                "$trimmed\n[צורפה רשומת יומן: ${sharedJournalEntry.title}]"
            } else trimmed
            repository.insertChatMessage(
                ChatMessageEntity(
                    role = "user",
                    text = displayMessage,
                    coachMode = currentMode.name
                )
            )

            if (useLocalFallback || !preferences.value.aiEnabled || !isFirebaseReady() || !isOnline()) {
                when {
                    !preferences.value.aiEnabled || useLocalFallback -> {
                        val fallback = OfflineCoachFallback.buildGuidance(
                            mode = currentMode,
                            userMessage = trimmed,
                            todayTasks = todayTasks.value,
                            todayCheckIn = todayCheckIn.value,
                            activeGoals = allGoals.value.filter { !it.isCompleted }
                        )
                        repository.insertChatMessage(
                            ChatMessageEntity(
                                role = "model",
                                text = fallback.reply,
                                pendingActionsJson = ProposedActionJson.encode(fallback.proposedActions),
                                actionsResolved = fallback.proposedActions.isEmpty(),
                                coachMode = currentMode.name
                            )
                        )
                        _coachUiState.value = CoachUiState.Idle
                    }
                    !isFirebaseReady() -> {
                        _coachUiState.value = CoachUiState.Error(
                            AppCheckStatusHolder.lastError ?: MaximumAiService.MISSING_FIREBASE_CONFIG_MESSAGE
                        )
                    }
                    else -> {
                        _coachUiState.value = CoachUiState.Error(
                            "אין כרגע חיבור לאינטרנט (OFFLINE). ההודעה נשמרה — ניתן ללחוץ על 'קבל הכוונה מקומית' או להמשיך בכל הכלים המקומיים."
                        )
                    }
                }
                return@launch
            }

            _coachUiState.value = CoachUiState.Loading
            try {
                val result = aiService.sendCoachMessage(
                    mode = currentMode,
                    userMessage = trimmed,
                    historyMessages = historySnapshot,
                    userName = preferences.value.userName,
                    compactContextSummary = preferences.value.compactContextSummary,
                    todayCheckIn = todayCheckIn.value,
                    todayTasks = todayTasks.value,
                    tomorrowTasks = tomorrowTasks.value,
                    activeGoals = allGoals.value.filter { !it.isCompleted },
                    activeHabits = activeHabits.value,
                    memoryItems = allMemoryItems.value,
                    sharedJournalEntry = sharedJournalEntry,
                    onStreamingPartialReply = { partial ->
                        _coachUiState.value = CoachUiState.Streaming(partial)
                    }
                )
                repository.insertChatMessage(
                    ChatMessageEntity(
                        role = "model",
                        text = result.reply,
                        pendingActionsJson = ProposedActionJson.encode(result.proposedActions),
                        actionsResolved = result.proposedActions.isEmpty(),
                        coachMode = currentMode.name
                    )
                )
                _coachUiState.value = CoachUiState.Idle
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Coach message timed out", e)
                _coachUiState.value = CoachUiState.Error(
                    MaximumAiService.formatAiError(e, isFirebaseReady())
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Coach message failed", e)
                _coachUiState.value = CoachUiState.Error(
                    MaximumAiService.formatAiError(e, isFirebaseReady())
                )
            }
        }
    }

    fun requestLocalFallbackForLastMessage() {
        val currentMode = CoachMode.fromKey(preferences.value.coachMode)
        viewModelScope.launch {
            val lastUser = repository.getAllMessagesOnce().lastOrNull { it.role == "user" }?.text ?: ""
            val fallback = OfflineCoachFallback.buildGuidance(
                mode = currentMode,
                userMessage = lastUser,
                todayTasks = todayTasks.value,
                todayCheckIn = todayCheckIn.value,
                activeGoals = allGoals.value.filter { !it.isCompleted }
            )
            repository.insertChatMessage(
                ChatMessageEntity(
                    role = "model",
                    text = fallback.reply,
                    pendingActionsJson = ProposedActionJson.encode(fallback.proposedActions),
                    actionsResolved = fallback.proposedActions.isEmpty(),
                    coachMode = currentMode.name
                )
            )
            _coachUiState.value = CoachUiState.Idle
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
            ProposedActionType.CREATE_DAILY_3 -> {
                val slot = DailyThreeSlot.fromKey(action.dailyThreeSlot)
                    .let { if (it == DailyThreeSlot.NONE) DailyThreeSlot.FUTURE else it }
                repository.addTask(
                    title = action.title,
                    notes = action.description,
                    domain = domain,
                    scheduledDate = action.scheduledDate ?: todayKey,
                    scheduledTime = action.scheduledTime,
                    dailyThreeSlot = slot,
                    priority = TaskPriority.HIGH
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
            ProposedActionType.START_CHALLENGE -> {
                repository.addChallenge(
                    title = action.title,
                    description = action.description,
                    domain = domain,
                    durationDays = action.durationDays,
                    startDate = todayKey,
                    status = ChallengeStatus.ACTIVE,
                    isCoachProposed = true
                )
            }
            ProposedActionType.START_FOCUS -> {
                configureFocusDuration(action.durationMinutes, isBreak = false, task = null)
                _focusTimerState.value = _focusTimerState.value.copy(associatedTaskTitle = action.title)
                startOrResumeFocusTimer()
                _navigateToFocusEvent.value = true
            }
            ProposedActionType.SAVE_FACT -> {
                repository.addMemoryItem(MemoryCategory.FACT, action.title, confirmed = true, source = MemorySource.USER_CONFIRMED)
            }
            ProposedActionType.SAVE_INSIGHT -> {
                repository.addMemoryItem(MemoryCategory.APPROVED_INSIGHT, action.title, confirmed = true, source = MemorySource.BEHAVIOR_OBSERVATION)
            }
            ProposedActionType.SAVE_HYPOTHESIS -> {
                repository.addMemoryItem(MemoryCategory.COACH_HYPOTHESIS, action.title, confirmed = false, source = MemorySource.AI_HYPOTHESIS)
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch { repository.clearChatHistory() }
    }

    // --- Daily & Weekly Summaries / Reviews ---
    fun generateSummary(isWeekly: Boolean, useAi: Boolean) {
        viewModelScope.launch {
            val tasks = repository.getAllTasksOnce()
            val logs = repository.getAllHabitLogsOnce()
            val habits = repository.getAllHabitsOnce()
            val checkIns = repository.getAllCheckInsOnce()
            val goals = repository.getAllGoalsOnce()
            val dateRange = if (isWeekly) DateUtils.lastNDaysKeys(7).toSet() else setOf(todayKey)

            val periodTasks = tasks.filter { it.scheduledDate in dateRange }
            val completedTasks = periodTasks.filter { it.isCompleted }
            val missedTasks = periodTasks.filter { !it.isCompleted }
            val periodLogs = logs.filter { it.date in dateRange && it.completed }
            val periodCheckIns = checkIns.filter { it.date in dateRange }

            val hasSufficientData = (periodTasks.size + periodLogs.size + periodCheckIns.size) >= (if (isWeekly) 2 else 1)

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

            val activeDomainCounts = completedTasks
                .groupBy { GrowthDomain.fromKey(it.domain) }
                .mapValues { it.value.size }
            val neglectedDomains = GrowthDomain.entries
                .filter { (activeDomainCounts[it] ?: 0) == 0 }
                .joinToString(", ") { it.titleHe }

            val domainBreakdown = buildString {
                val activeStr = activeDomainCounts.entries.joinToString(", ") { "${it.key.titleHe} (${it.value})" }
                append(activeStr.ifBlank { "טרם נרשמה התקדמות מסומנת בתחומים" })
                if (isWeekly && neglectedDomains.isNotBlank()) {
                    append(" | תחומים שלא זכו לתשומת לב: $neglectedDomains")
                }
                val activeGoalsCount = goals.count { !it.isCompleted }
                if (activeGoalsCount > 0) append(" | מטרות פעילות: $activeGoalsCount")
            }

            val missedText = if (missedTasks.isNotEmpty()) {
                missedTasks.take(5).joinToString(", ") { it.title }
            } else {
                "כל המשימות המתוכננות הושלמו או טופלו"
            }

            val checkInText = periodCheckIns.joinToString(" | ") {
                "${it.date}: אנרגיה ${it.energyLevel}/5, מצב ${it.moodState}, חסם: ${it.obstacleNote}"
            }.ifBlank { "ללא בדיקת מצב שמורה" }

            var insightText = if (!hasSufficientData) {
                "אין עדיין מספיק נתונים מהתקופה כדי להסיק מסקנות עומק. המשך לתעד משימות והרגלים עוד כמה ימים."
            } else if (completedTasks.isNotEmpty()) {
                "עקביות בצעדים קטנים יצרה תנועה ממשית."
            } else {
                "ימים שקטים הם מידע — כדאי לצמצם מחר למשימה אחת ברורה."
            }
            var changeText = if (missedTasks.size > 2) {
                "לצמצם את העומס ל-2 עד 3 התחייבויות מרכזיות בלבד."
            } else {
                "להתחיל עם צעד ה-Daily 3 הראשון בשעה קבועה."
            }
            var obstaclesText = periodCheckIns.mapNotNull { it.obstacleNote.takeIf { n -> n.isNotBlank() } }
                .distinct().joinToString("; ")
            var patternsText = if (!hasSufficientData) "נדרשים נתונים נוספים לזיהוי דפוסים." else ""
            var prioritiesText = goals.filter { !it.isCompleted }.take(2).joinToString(", ") { it.title }

            if (useAi) {
                if (!preferences.value.aiEnabled) {
                    _summaryGenState.value = SummaryGenerationState.Error("תכונות AI כבויות בהגדרות (AI_DISABLED). נשמר סיכום מקומי.")
                } else if (!isFirebaseReady()) {
                    val reason = AppCheckStatusHolder.lastError ?: MaximumAiService.MISSING_FIREBASE_CONFIG_MESSAGE
                    _summaryGenState.value = SummaryGenerationState.Error("$reason (נשמר סיכום מקומי)")
                } else if (!isOnline()) {
                    _summaryGenState.value = SummaryGenerationState.Error("אין חיבור לאינטרנט להפקת תובנות AI (OFFLINE). נשמר סיכום מקומי.")
                } else if (!hasSufficientData) {
                    _summaryGenState.value = SummaryGenerationState.Error("אין עדיין מספיק נתונים להפקת דוח AI מבוסס. נשמר סיכום מקומי.")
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
                        if (aiRes.obstaclesSummary.isNotBlank()) obstaclesText = aiRes.obstaclesSummary
                        if (aiRes.repeatingPatterns.isNotBlank()) patternsText = aiRes.repeatingPatterns
                        if (aiRes.nextWeekPriorities.isNotBlank()) prioritiesText = aiRes.nextWeekPriorities
                        _summaryGenState.value = SummaryGenerationState.Idle
                    } catch (e: TimeoutCancellationException) {
                        Log.e(TAG, "AI summary timed out", e)
                        _summaryGenState.value = SummaryGenerationState.Error(
                            "${MaximumAiService.formatAiError(e, isFirebaseReady())} — נשמר סיכום מקומי."
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "AI summary failed", e)
                        _summaryGenState.value = SummaryGenerationState.Error(
                            "${MaximumAiService.formatAiError(e, isFirebaseReady())} — נשמר סיכום מקומי."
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
                    tomorrowChange = changeText,
                    obstaclesSummary = obstaclesText,
                    repeatingPatterns = patternsText,
                    nextWeekPriorities = prioritiesText
                )
            )
            _statusBanner.value = if (isWeekly) "הסקירה השבועית נשמרה." else "סיכום היום נשמר."
        }
    }

    fun updateSummary(summary: SummaryEntity) {
        viewModelScope.launch {
            repository.updateSummary(summary)
            _statusBanner.value = "התוכנית עודכנה ונשמרה."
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

    fun updateCompactContextSummary(summary: String) {
        viewModelScope.launch {
            prefsRepo.updateCompactContextSummary(summary)
            _statusBanner.value = "תקציר ההקשר האישי עודכן."
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.updateThemeMode(mode) }
    }

    fun updateTextScale(scale: TextScaleOption) {
        viewModelScope.launch { prefsRepo.updateTextScale(scale) }
    }

    fun updateLanguageOption(option: AppLanguageOption) {
        viewModelScope.launch { prefsRepo.updateLanguageOption(option) }
    }

    fun updateReduceAnimations(reduce: Boolean) {
        viewModelScope.launch { prefsRepo.updateReduceAnimations(reduce) }
    }

    fun updateAiEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.updateAiEnabled(enabled) }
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

    fun updateHabitReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            prefsRepo.updateHabitReminder(enabled, hour, minute)
            syncReminders()
        }
    }

    fun updateChallengeReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            prefsRepo.updateChallengeReminder(enabled, hour, minute)
            syncReminders()
        }
    }

    fun updateQuietHours(
        enabled: Boolean,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        maxDailyNotifications: Int
    ) {
        viewModelScope.launch {
            prefsRepo.updateQuietHours(enabled, startHour, startMinute, endHour, endMinute, maxDailyNotifications)
        }
    }

    private suspend fun syncReminders() {
        val p = prefsRepo.getSnapshot()
        ReminderScheduler.scheduleAllFromPreferences(context, p)
    }

    // --- AI Connection Test ---
    fun testAiConnection() {
        if (!preferences.value.aiEnabled) {
            _aiTestState.value = AiTestState.Error("תכונות AI כבויות בהגדרות (AI_DISABLED).")
            return
        }
        if (!isFirebaseReady()) {
            _aiTestState.value = AiTestState.Error(
                AppCheckStatusHolder.lastError ?: MaximumAiService.MISSING_FIREBASE_CONFIG_MESSAGE
            )
            return
        }
        if (!isOnline()) {
            _aiTestState.value = AiTestState.Error("אין חיבור אינטרנט כרגע (OFFLINE).")
            return
        }
        viewModelScope.launch {
            _aiTestState.value = AiTestState.Testing
            try {
                val res = aiService.testAiConnection()
                _aiTestState.value = AiTestState.Success("חיבור Gemini + App Check תקין: $res")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI connection test timed out", e)
                _aiTestState.value = AiTestState.Error(MaximumAiService.formatAiError(e, isFirebaseReady()))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI connection test failed", e)
                _aiTestState.value = AiTestState.Error(MaximumAiService.formatAiError(e, isFirebaseReady()))
            }
        }
    }

    fun resetAiTestState() {
        _aiTestState.value = AiTestState.Idle
    }

    // --- Backup & Restore ---
    suspend fun exportBackupJson(): String {
        return repository.exportBackupJson(
            userName = preferences.value.userName,
            compactContextSummary = preferences.value.compactContextSummary
        )
    }

    fun inspectBackupJson(jsonString: String): Result<BackupPreview> {
        return runCatching { repository.inspectBackupJson(jsonString) }
    }

    fun importBackupJson(jsonString: String) {
        viewModelScope.launch {
            try {
                val (restoredName, restoredSummary) = repository.importBackupJson(jsonString)
                if (!restoredName.isNullOrBlank()) {
                    prefsRepo.updateUserName(restoredName)
                }
                if (!restoredSummary.isNullOrBlank()) {
                    prefsRepo.updateCompactContextSummary(restoredSummary)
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
            prefsRepo.clearAllPreferences()
            prefsRepo.setOnboardingCompleted(true)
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

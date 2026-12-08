package com.example.data.repository

import com.example.data.local.ChallengeEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DailyCheckInEntity
import com.example.data.local.DomainNoteEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.GoalEntity
import com.example.data.local.GoalProgressLogEntity
import com.example.data.local.GoalStepEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.MaximumDatabase
import com.example.data.local.MemoryItemEntity
import com.example.data.local.PersonalReminderEntity
import com.example.data.local.SummaryEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskStatusHistoryEntity
import com.example.data.model.ChallengeCategory
import com.example.data.model.ChallengeStatus
import com.example.data.model.DailyThreeSlot
import com.example.data.model.GoalHorizon
import com.example.data.model.GoalLevel
import com.example.data.model.GoalProgressMode
import com.example.data.model.GoalStatus
import com.example.data.model.GrowthDomain
import com.example.data.model.HabitFrequency
import com.example.data.model.MemoryCategory
import com.example.data.model.MemorySource
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

data class BackupPreview(
    val userName: String,
    val tasksCount: Int,
    val goalsCount: Int,
    val habitsCount: Int,
    val journalCount: Int,
    val challengesCount: Int,
    val version: Int
)

class MaximumRepository(private val db: MaximumDatabase) {

    private val taskDao = db.taskDao()
    private val goalDao = db.goalDao()
    private val habitDao = db.habitDao()
    private val checkInDao = db.checkInDao()
    private val memoryDao = db.memoryDao()
    private val summaryDao = db.summaryDao()
    private val chatDao = db.chatDao()
    private val journalDao = db.journalDao()
    private val challengeDao = db.challengeDao()
    private val focusSessionDao = db.focusSessionDao()
    private val domainNoteDao = db.domainNoteDao()
    private val personalReminderDao = db.personalReminderDao()

    fun todayKey(): String = DateUtils.todayKey()
    fun tomorrowKey(): String = DateUtils.tomorrowKey()

    // Reactive streams
    val allTasks: Flow<List<TaskEntity>> = taskDao.observeAllTasks()
    fun tasksForDate(date: String): Flow<List<TaskEntity>> = taskDao.observeTasksForDate(date)
    val allTaskStatusHistory: Flow<List<TaskStatusHistoryEntity>> = taskDao.observeAllStatusHistory()
    val allGoals: Flow<List<GoalEntity>> = goalDao.observeAllGoals()
    val allGoalSteps: Flow<List<GoalStepEntity>> = goalDao.observeAllGoalSteps()
    val allGoalProgressLogs: Flow<List<GoalProgressLogEntity>> = goalDao.observeAllGoalProgressLogs()
    val activeHabits: Flow<List<HabitEntity>> = habitDao.observeActiveHabits()
    val allHabitLogs: Flow<List<HabitLogEntity>> = habitDao.observeAllHabitLogs()
    fun checkInForDate(date: String): Flow<DailyCheckInEntity?> = checkInDao.observeCheckInForDate(date)
    val allCheckIns: Flow<List<DailyCheckInEntity>> = checkInDao.observeAllCheckIns()
    val allMemoryItems: Flow<List<MemoryItemEntity>> = memoryDao.observeAllMemoryItems()
    val allSummaries: Flow<List<SummaryEntity>> = summaryDao.observeAllSummaries()
    val chatMessages: Flow<List<ChatMessageEntity>> = chatDao.observeAllMessages()
    val allJournalEntries: Flow<List<JournalEntryEntity>> = journalDao.observeAllEntries()
    val allChallenges: Flow<List<ChallengeEntity>> = challengeDao.observeAllChallenges()
    val allFocusSessions: Flow<List<FocusSessionEntity>> = focusSessionDao.observeAllSessions()
    val allDomainNotes: Flow<List<DomainNoteEntity>> = domainNoteDao.observeAllDomainNotes()
    val allPersonalReminders: Flow<List<PersonalReminderEntity>> = personalReminderDao.observeAllReminders()

    // Tasks, Daily 3 & Status History
    suspend fun addTask(
        title: String,
        notes: String = "",
        domain: GrowthDomain = GrowthDomain.SELF_MASTERY,
        scheduledDate: String = todayKey(),
        scheduledTime: String? = null,
        isMostImportant: Boolean = false,
        isRecurring: Boolean = false,
        reminderTime: String? = null,
        dailyThreeSlot: DailyThreeSlot = DailyThreeSlot.NONE,
        priority: TaskPriority = TaskPriority.MEDIUM,
        estimatedMinutes: Int = 25,
        deadlineDate: String? = null,
        goalId: Long? = null,
        isMinimumDayAction: Boolean = false,
        challengeId: Long? = null
    ): Long {
        if (scheduledDate.isNotBlank()) {
            if (isMostImportant) {
                taskDao.clearMostImportantForDate(scheduledDate)
            }
            if (dailyThreeSlot != DailyThreeSlot.NONE) {
                taskDao.clearDailyThreeSlotForDate(scheduledDate, dailyThreeSlot.name)
            }
        }
        val existing = taskDao.getAllTasksOnce().filter { it.scheduledDate == scheduledDate }
        val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val id = taskDao.insertTask(
            TaskEntity(
                title = title.trim(),
                notes = notes.trim(),
                domain = domain.name,
                scheduledDate = scheduledDate,
                scheduledTime = scheduledTime?.takeIf { it.isNotBlank() },
                isMostImportant = isMostImportant,
                isRecurring = isRecurring,
                sortOrder = nextOrder,
                reminderTime = reminderTime?.takeIf { it.isNotBlank() },
                dailyThreeSlot = dailyThreeSlot.name,
                priority = priority.name,
                estimatedMinutes = estimatedMinutes.coerceIn(5, 480),
                deadlineDate = deadlineDate?.takeIf { it.isNotBlank() },
                goalId = goalId,
                isMinimumDayAction = isMinimumDayAction,
                status = TaskStatus.OPEN.name,
                challengeId = challengeId
            )
        )
        taskDao.insertStatusHistory(
            TaskStatusHistoryEntity(
                taskId = id,
                fromStatus = "",
                toStatus = TaskStatus.OPEN.name,
                note = if (scheduledDate.isBlank()) "נוצרה ללא תאריך" else "נוצרה לתאריך $scheduledDate"
            )
        )
        return id
    }

    suspend fun toggleTaskCompleted(task: TaskEntity) {
        val currentStatus = task.resolvedStatus
        val nowCompleted = currentStatus != TaskStatus.COMPLETED
        val nextStatus = if (nowCompleted) TaskStatus.COMPLETED else TaskStatus.OPEN
        taskDao.updateTask(
            task.copy(
                isCompleted = nowCompleted,
                completedAt = if (nowCompleted) System.currentTimeMillis() else null,
                status = nextStatus.name
            )
        )
        taskDao.insertStatusHistory(
            TaskStatusHistoryEntity(
                taskId = task.id,
                fromStatus = currentStatus.name,
                toStatus = nextStatus.name,
                note = if (nowCompleted) "סומנה כהושלמה" else "נפתחה מחדש"
            )
        )
    }

    suspend fun cancelTask(task: TaskEntity, reason: String = "בוטלה בסקירת יום") {
        val prev = task.resolvedStatus
        taskDao.updateTask(
            task.copy(
                isCompleted = false,
                completedAt = null,
                isMostImportant = false,
                dailyThreeSlot = DailyThreeSlot.NONE.name,
                status = TaskStatus.CANCELLED.name
            )
        )
        taskDao.insertStatusHistory(
            TaskStatusHistoryEntity(
                taskId = task.id,
                fromStatus = prev.name,
                toStatus = TaskStatus.CANCELLED.name,
                note = reason
            )
        )
    }

    suspend fun reopenTask(task: TaskEntity, dateKey: String = todayKey()) {
        val prev = task.resolvedStatus
        taskDao.updateTask(
            task.copy(
                isCompleted = false,
                completedAt = null,
                scheduledDate = dateKey,
                status = TaskStatus.OPEN.name
            )
        )
        taskDao.insertStatusHistory(
            TaskStatusHistoryEntity(
                taskId = task.id,
                fromStatus = prev.name,
                toStatus = TaskStatus.OPEN.name,
                note = if (dateKey.isBlank()) "נפתחה ללא תאריך" else "נפתחה לתאריך $dateKey"
            )
        )
    }

    suspend fun moveTaskToUndated(task: TaskEntity) {
        val prev = task.resolvedStatus
        taskDao.updateTask(
            task.copy(
                scheduledDate = "",
                scheduledTime = null,
                isMostImportant = false,
                dailyThreeSlot = DailyThreeSlot.NONE.name,
                isCompleted = false,
                completedAt = null,
                status = TaskStatus.OPEN.name
            )
        )
        taskDao.insertStatusHistory(
            TaskStatusHistoryEntity(
                taskId = task.id,
                fromStatus = prev.name,
                toStatus = TaskStatus.OPEN.name,
                note = "הועברה לרשימה ללא תאריך"
            )
        )
    }

    suspend fun setMostImportantTask(task: TaskEntity) {
        if (task.scheduledDate.isNotBlank()) {
            taskDao.clearMostImportantForDate(task.scheduledDate)
        }
        taskDao.updateTask(task.copy(isMostImportant = true))
    }

    suspend fun assignDailyThreeSlot(task: TaskEntity, slot: DailyThreeSlot) {
        if (slot != DailyThreeSlot.NONE && task.scheduledDate.isNotBlank()) {
            taskDao.clearDailyThreeSlotForDate(task.scheduledDate, slot.name)
        }
        taskDao.updateTask(task.copy(dailyThreeSlot = slot.name))
    }

    suspend fun postponeTaskToDate(task: TaskEntity, newDate: String = tomorrowKey()) {
        val prev = task.resolvedStatus
        taskDao.updateTask(
            task.copy(
                scheduledDate = newDate,
                isMostImportant = false,
                dailyThreeSlot = DailyThreeSlot.NONE.name,
                isCompleted = false,
                completedAt = null,
                status = TaskStatus.OPEN.name
            )
        )
        taskDao.insertStatusHistory(
            TaskStatusHistoryEntity(
                taskId = task.id,
                fromStatus = prev.name,
                toStatus = TaskStatus.OPEN.name,
                note = "הועברה לתאריך $newDate"
            )
        )
    }

    suspend fun updateTask(task: TaskEntity) {
        if (task.scheduledDate.isNotBlank()) {
            if (task.isMostImportant) {
                taskDao.clearMostImportantForDate(task.scheduledDate)
            }
            if (task.dailyThreeSlot != DailyThreeSlot.NONE.name) {
                taskDao.clearDailyThreeSlotForDate(task.scheduledDate, task.dailyThreeSlot)
            }
        }
        val normalized = task.copy(
            isCompleted = task.resolvedStatus == TaskStatus.COMPLETED,
            status = task.resolvedStatus.name
        )
        taskDao.updateTask(normalized)
    }

    suspend fun swapTaskOrder(first: TaskEntity, second: TaskEntity) {
        taskDao.updateTask(first.copy(sortOrder = second.sortOrder))
        taskDao.updateTask(second.copy(sortOrder = first.sortOrder))
    }

    suspend fun deleteTask(id: Long) = taskDao.deleteTaskById(id)

    // Goals, Steps & Progress Logs (V2 3-level hierarchy)
    suspend fun addGoal(
        title: String,
        description: String,
        horizon: GoalHorizon,
        domain: GrowthDomain,
        deadlineDate: String?,
        priority: TaskPriority = TaskPriority.MEDIUM,
        notes: String = "",
        level: GoalLevel = GoalLevel.GOAL,
        parentGoalId: Long? = null,
        successMetric: String = "",
        progressMode: GoalProgressMode = GoalProgressMode.AUTO,
        startDate: String = todayKey()
    ): Long {
        return goalDao.insertGoal(
            GoalEntity(
                title = title.trim(),
                description = description.trim(),
                horizon = horizon.name,
                domain = domain.name,
                deadlineDate = deadlineDate?.takeIf { it.isNotBlank() },
                priority = priority.name,
                status = GoalStatus.ACTIVE.name,
                notes = notes.trim(),
                level = level.name,
                parentGoalId = if (level == GoalLevel.GOAL) parentGoalId else null,
                successMetric = successMetric.trim(),
                progressMode = progressMode.name,
                manualProgressPercent = 0,
                startDate = startDate.ifBlank { todayKey() }
            )
        )
    }

    suspend fun updateGoal(goal: GoalEntity) = goalDao.updateGoal(goal)

    suspend fun logManualGoalProgress(goal: GoalEntity, percent: Int, note: String) {
        val clamped = percent.coerceIn(0, 100)
        val completed = clamped >= 100
        goalDao.updateGoal(
            goal.copy(
                progressMode = GoalProgressMode.MANUAL.name,
                manualProgressPercent = clamped,
                isCompleted = completed,
                status = if (completed) GoalStatus.COMPLETED.name else GoalStatus.ACTIVE.name,
                completedAt = if (completed) System.currentTimeMillis() else null
            )
        )
        goalDao.insertProgressLog(
            GoalProgressLogEntity(
                goalId = goal.id,
                progressPercent = clamped,
                note = note.trim()
            )
        )
    }

    suspend fun toggleGoalCompleted(goal: GoalEntity) {
        val next = !goal.isCompleted
        goalDao.updateGoal(
            goal.copy(
                isCompleted = next,
                status = if (next) GoalStatus.COMPLETED.name else GoalStatus.ACTIVE.name,
                completedAt = if (next) System.currentTimeMillis() else null,
                manualProgressPercent = if (next && goal.progressMode == GoalProgressMode.MANUAL.name) 100 else goal.manualProgressPercent
            )
        )
        goalDao.insertProgressLog(
            GoalProgressLogEntity(
                goalId = goal.id,
                progressPercent = if (next) 100 else goal.manualProgressPercent,
                note = if (next) "המטרה סומנה כהושלמה" else "המטרה נפתחה מחדש"
            )
        )
    }

    suspend fun deleteGoal(id: Long) {
        taskDao.unlinkTasksFromGoal(id)
        goalDao.unlinkChildGoals(id)
        goalDao.deleteGoalById(id)
    }

    suspend fun addGoalStep(goalId: Long, title: String) {
        val steps = goalDao.getAllGoalStepsOnce().filter { it.goalId == goalId }
        val nextOrder = (steps.maxOfOrNull { it.sortOrder } ?: -1) + 1
        goalDao.insertGoalStep(
            GoalStepEntity(goalId = goalId, title = title.trim(), sortOrder = nextOrder)
        )
    }

    suspend fun toggleGoalStep(step: GoalStepEntity) {
        goalDao.updateGoalStep(step.copy(isCompleted = !step.isCompleted))
    }

    suspend fun deleteGoalStep(id: Long) = goalDao.deleteGoalStepById(id)

    // Habits
    suspend fun addHabit(
        title: String,
        domain: GrowthDomain,
        cueOrNote: String,
        targetPerWeek: Int,
        frequencyType: HabitFrequency = HabitFrequency.WEEKLY,
        reminderEnabled: Boolean = false,
        reminderHour: Int = 19,
        reminderMinute: Int = 0,
        scheduledDaysCsv: String = "1,2,3,4,5,6,7",
        scheduledTime: String? = null
    ): Long {
        return habitDao.insertHabit(
            HabitEntity(
                title = title.trim(),
                domain = domain.name,
                cueOrNote = cueOrNote.trim(),
                targetPerWeek = if (frequencyType == HabitFrequency.DAILY) 7 else targetPerWeek.coerceIn(1, 7),
                frequencyType = frequencyType.name,
                reminderEnabled = reminderEnabled,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                scheduledDaysCsv = scheduledDaysCsv.ifBlank { "1,2,3,4,5,6,7" },
                scheduledTime = scheduledTime?.takeIf { it.isNotBlank() }
            )
        )
    }

    suspend fun updateHabit(habit: HabitEntity) = habitDao.updateHabit(habit)

    suspend fun deleteHabit(id: Long) = habitDao.deleteHabitById(id)

    suspend fun toggleHabitForDate(habitId: Long, date: String, currentlyCompleted: Boolean) {
        if (currentlyCompleted) {
            habitDao.deleteHabitLog(habitId, date)
        } else {
            habitDao.upsertHabitLog(HabitLogEntity(habitId = habitId, date = date, completed = true))
        }
    }

    // Challenges V2
    suspend fun addChallenge(
        title: String,
        description: String,
        domain: GrowthDomain,
        durationDays: Int = 7,
        startDate: String = todayKey(),
        status: ChallengeStatus = ChallengeStatus.ACTIVE,
        isCoachProposed: Boolean = false,
        category: ChallengeCategory = ChallengeCategory.SELF_DISCIPLINE,
        goalDescription: String = "",
        presetId: String? = null,
        dailyTaskTitle: String = "",
        tasksCsv: String = "",
        integrateInSchedule: Boolean = true
    ): Long {
        return challengeDao.insertChallenge(
            ChallengeEntity(
                title = title.trim(),
                description = description.trim(),
                domain = domain.name,
                durationDays = durationDays.coerceIn(1, 90),
                startDate = startDate,
                status = status.name,
                isCoachProposed = isCoachProposed,
                category = category.name,
                goalDescription = goalDescription.trim(),
                presetId = presetId,
                dailyTaskTitle = dailyTaskTitle.trim().ifBlank { title.trim() },
                tasksCsv = tasksCsv,
                integrateInSchedule = integrateInSchedule
            )
        )
    }

    suspend fun updateChallenge(challenge: ChallengeEntity) = challengeDao.updateChallenge(challenge)

    suspend fun integrateChallengeTaskForDate(challenge: ChallengeEntity, dateKey: String = todayKey()): Boolean {
        val existing = taskDao.findTaskForChallengeAndDate(challenge.id, dateKey)
        if (existing != null) return false
        val taskTitle = challenge.dailyTaskTitle.ifBlank { "אתגר: ${challenge.title}" }
        addTask(
            title = taskTitle,
            notes = challenge.description.ifBlank { "פעולת אתגר יומית" },
            domain = GrowthDomain.fromKey(challenge.domain),
            scheduledDate = dateKey,
            priority = TaskPriority.MEDIUM,
            estimatedMinutes = 20,
            challengeId = challenge.id
        )
        return true
    }

    suspend fun toggleChallengeDay(challenge: ChallengeEntity, dateKey: String = todayKey()) {
        val dates = challenge.completedDatesCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toMutableSet()
        if (dateKey in dates) dates.remove(dateKey) else dates.add(dateKey)
        val sortedCsv = dates.sorted().joinToString(",")
        val nextStatus = if (dates.size >= challenge.durationDays) {
            ChallengeStatus.COMPLETED.name
        } else if (challenge.status == ChallengeStatus.COMPLETED.name) {
            ChallengeStatus.ACTIVE.name
        } else {
            challenge.status
        }
        challengeDao.updateChallenge(challenge.copy(completedDatesCsv = sortedCsv, status = nextStatus))
    }

    suspend fun deleteChallenge(id: Long) = challengeDao.deleteChallengeById(id)

    // Personal Reminders
    suspend fun addPersonalReminder(
        title: String,
        note: String,
        hour: Int,
        minute: Int,
        daysCsv: String = "1,2,3,4,5,6,7"
    ): Long {
        return personalReminderDao.insertReminder(
            PersonalReminderEntity(
                title = title.trim(),
                note = note.trim(),
                hour = hour.coerceIn(0, 23),
                minute = minute.coerceIn(0, 59),
                daysCsv = daysCsv.ifBlank { "1,2,3,4,5,6,7" },
                isEnabled = true
            )
        )
    }

    suspend fun updatePersonalReminder(reminder: PersonalReminderEntity) =
        personalReminderDao.updateReminder(reminder)

    suspend fun deletePersonalReminder(id: Long) = personalReminderDao.deleteReminderById(id)

    suspend fun getAllPersonalRemindersOnce(): List<PersonalReminderEntity> =
        personalReminderDao.getAllRemindersOnce()

    // Journal
    suspend fun addJournalEntry(
        title: String,
        content: String,
        mood: String,
        tags: String,
        promptUsed: String = ""
    ): Long {
        val now = System.currentTimeMillis()
        return journalDao.insertEntry(
            JournalEntryEntity(
                title = title.trim().ifBlank { "רשומה יומית" },
                content = content.trim(),
                mood = mood,
                tags = tags.trim(),
                promptUsed = promptUsed.trim(),
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateJournalEntry(entry: JournalEntryEntity) {
        journalDao.updateEntry(entry.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteJournalEntry(id: Long) = journalDao.deleteEntryById(id)

    // Focus Sessions
    suspend fun logFocusSession(
        taskId: Long?,
        taskTitle: String,
        plannedMinutes: Int,
        actualMinutes: Int,
        isBreak: Boolean,
        completed: Boolean,
        startedAt: Long
    ): Long {
        return focusSessionDao.insertSession(
            FocusSessionEntity(
                taskId = taskId,
                taskTitle = taskTitle.trim(),
                plannedMinutes = plannedMinutes,
                actualMinutes = actualMinutes,
                isBreak = isBreak,
                completed = completed,
                startedAt = startedAt,
                endedAt = System.currentTimeMillis()
            )
        )
    }

    // Domain Notes
    suspend fun saveDomainNote(domain: GrowthDomain, note: String) {
        domainNoteDao.upsertDomainNote(
            DomainNoteEntity(
                domain = domain.name,
                note = note.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    // Check-in
    suspend fun saveDailyCheckIn(
        date: String,
        energyLevel: Int,
        moodState: String,
        mainFocus: String,
        obstacleNote: String
    ) {
        checkInDao.upsertCheckIn(
            DailyCheckInEntity(
                date = date,
                energyLevel = energyLevel.coerceIn(1, 5),
                moodState = moodState,
                mainFocus = mainFocus.trim(),
                obstacleNote = obstacleNote.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    // Memory Items
    suspend fun addMemoryItem(
        category: MemoryCategory,
        content: String,
        confirmed: Boolean = category.isUserConfirmedDefault,
        source: MemorySource = category.defaultSource
    ): Long {
        return memoryDao.insertMemoryItem(
            MemoryItemEntity(
                category = category.name,
                content = content.trim(),
                isUserConfirmed = confirmed,
                sourceType = source.name
            )
        )
    }

    suspend fun updateMemoryItem(item: MemoryItemEntity) {
        memoryDao.updateMemoryItem(item.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun promoteHypothesisToInsight(item: MemoryItemEntity) {
        memoryDao.updateMemoryItem(
            item.copy(
                category = MemoryCategory.APPROVED_INSIGHT.name,
                isUserConfirmed = true,
                sourceType = MemorySource.USER_CONFIRMED.name,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteMemoryItem(id: Long) = memoryDao.deleteMemoryItemById(id)

    // Summaries
    suspend fun saveSummary(summary: SummaryEntity): Long = summaryDao.insertSummary(summary)
    suspend fun updateSummary(summary: SummaryEntity) = summaryDao.updateSummary(summary)
    suspend fun deleteSummary(id: Long) = summaryDao.deleteSummaryById(id)

    // Chat
    suspend fun insertChatMessage(message: ChatMessageEntity): Long = chatDao.insertMessage(message)
    suspend fun updateChatMessage(message: ChatMessageEntity) = chatDao.updateMessage(message)
    suspend fun clearChatHistory() = chatDao.deleteAllMessages()

    suspend fun getAllMessagesOnce(): List<ChatMessageEntity> = chatDao.getAllMessagesOnce()
    suspend fun getAllTasksOnce(): List<TaskEntity> = taskDao.getAllTasksOnce()
    suspend fun getAllGoalsOnce(): List<GoalEntity> = goalDao.getAllGoalsOnce()
    suspend fun getAllGoalStepsOnce(): List<GoalStepEntity> = goalDao.getAllGoalStepsOnce()
    suspend fun getAllGoalProgressLogsOnce(): List<GoalProgressLogEntity> = goalDao.getAllGoalProgressLogsOnce()
    suspend fun getAllHabitsOnce(): List<HabitEntity> = habitDao.getAllHabitsOnce()
    suspend fun getAllHabitLogsOnce(): List<HabitLogEntity> = habitDao.getAllHabitLogsOnce()
    suspend fun getAllCheckInsOnce(): List<DailyCheckInEntity> = checkInDao.getAllCheckInsOnce()
    suspend fun getAllMemoryItemsOnce(): List<MemoryItemEntity> = memoryDao.getAllMemoryItemsOnce()
    suspend fun getAllSummariesOnce(): List<SummaryEntity> = summaryDao.getAllSummariesOnce()
    suspend fun getAllJournalEntriesOnce(): List<JournalEntryEntity> = journalDao.getAllEntriesOnce()
    suspend fun getAllChallengesOnce(): List<ChallengeEntity> = challengeDao.getAllChallengesOnce()
    suspend fun getAllFocusSessionsOnce(): List<FocusSessionEntity> = focusSessionDao.getAllSessionsOnce()
    suspend fun getAllDomainNotesOnce(): List<DomainNoteEntity> = domainNoteDao.getAllDomainNotesOnce()

    // Validate backup without modifying DB
    fun inspectBackupJson(jsonString: String): BackupPreview {
        val root = JSONObject(jsonString)
        require(root.optString("app") == "MAXIMUM") { "קובץ הגיבוי אינו שייך ל-MAXIMUM" }
        val version = root.optInt("version", 1)
        require(version in 1..3) { "גרסת גיבוי לא נתמכת: $version" }
        return BackupPreview(
            userName = root.optString("userName"),
            tasksCount = root.optJSONArray("tasks")?.length() ?: 0,
            goalsCount = root.optJSONArray("goals")?.length() ?: 0,
            habitsCount = root.optJSONArray("habits")?.length() ?: 0,
            journalCount = root.optJSONArray("journalEntries")?.length() ?: 0,
            challengesCount = root.optJSONArray("challenges")?.length() ?: 0,
            version = version
        )
    }

    // Full JSON Export & Restore (v3, compatible with v1/v2)
    suspend fun exportBackupJson(userName: String, compactContextSummary: String = ""): String {
        val root = JSONObject()
        root.put("app", "MAXIMUM")
        root.put("version", 3)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("userName", userName)
        root.put("compactContextSummary", compactContextSummary)

        root.put("tasks", JSONArray().apply {
            taskDao.getAllTasksOnce().forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("notes", t.notes)
                    put("domain", t.domain)
                    put("scheduledDate", t.scheduledDate)
                    put("scheduledTime", t.scheduledTime)
                    put("isMostImportant", t.isMostImportant)
                    put("isCompleted", t.isCompleted)
                    put("completedAt", t.completedAt)
                    put("isRecurring", t.isRecurring)
                    put("sortOrder", t.sortOrder)
                    put("reminderTime", t.reminderTime)
                    put("createdAt", t.createdAt)
                    put("dailyThreeSlot", t.dailyThreeSlot)
                    put("priority", t.priority)
                    put("estimatedMinutes", t.estimatedMinutes)
                    put("deadlineDate", t.deadlineDate)
                    put("goalId", t.goalId)
                    put("isMinimumDayAction", t.isMinimumDayAction)
                    put("status", t.status)
                    put("challengeId", t.challengeId)
                })
            }
        })

        root.put("goals", JSONArray().apply {
            goalDao.getAllGoalsOnce().forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id)
                    put("title", g.title)
                    put("description", g.description)
                    put("horizon", g.horizon)
                    put("domain", g.domain)
                    put("deadlineDate", g.deadlineDate)
                    put("isCompleted", g.isCompleted)
                    put("completedAt", g.completedAt)
                    put("createdAt", g.createdAt)
                    put("priority", g.priority)
                    put("status", g.status)
                    put("notes", g.notes)
                    put("level", g.level)
                    put("parentGoalId", g.parentGoalId)
                    put("successMetric", g.successMetric)
                    put("progressMode", g.progressMode)
                    put("manualProgressPercent", g.manualProgressPercent)
                    put("startDate", g.startDate)
                })
            }
        })

        root.put("goalSteps", JSONArray().apply {
            goalDao.getAllGoalStepsOnce().forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("goalId", s.goalId)
                    put("title", s.title)
                    put("isCompleted", s.isCompleted)
                    put("sortOrder", s.sortOrder)
                })
            }
        })

        root.put("goalProgressLogs", JSONArray().apply {
            goalDao.getAllGoalProgressLogsOnce().forEach { l ->
                put(JSONObject().apply {
                    put("goalId", l.goalId)
                    put("progressPercent", l.progressPercent)
                    put("note", l.note)
                    put("createdAt", l.createdAt)
                })
            }
        })

        root.put("habits", JSONArray().apply {
            habitDao.getAllHabitsOnce().forEach { h ->
                put(JSONObject().apply {
                    put("id", h.id)
                    put("title", h.title)
                    put("domain", h.domain)
                    put("cueOrNote", h.cueOrNote)
                    put("targetPerWeek", h.targetPerWeek)
                    put("isActive", h.isActive)
                    put("createdAt", h.createdAt)
                    put("frequencyType", h.frequencyType)
                    put("reminderEnabled", h.reminderEnabled)
                    put("reminderHour", h.reminderHour)
                    put("reminderMinute", h.reminderMinute)
                    put("scheduledDaysCsv", h.scheduledDaysCsv)
                    put("scheduledTime", h.scheduledTime)
                })
            }
        })

        root.put("habitLogs", JSONArray().apply {
            habitDao.getAllHabitLogsOnce().forEach { l ->
                put(JSONObject().apply {
                    put("habitId", l.habitId)
                    put("date", l.date)
                    put("completed", l.completed)
                })
            }
        })

        root.put("checkIns", JSONArray().apply {
            checkInDao.getAllCheckInsOnce().forEach { c ->
                put(JSONObject().apply {
                    put("date", c.date)
                    put("energyLevel", c.energyLevel)
                    put("moodState", c.moodState)
                    put("mainFocus", c.mainFocus)
                    put("obstacleNote", c.obstacleNote)
                    put("updatedAt", c.updatedAt)
                })
            }
        })

        root.put("memoryItems", JSONArray().apply {
            memoryDao.getAllMemoryItemsOnce().forEach { m ->
                put(JSONObject().apply {
                    put("category", m.category)
                    put("content", m.content)
                    put("isUserConfirmed", m.isUserConfirmed)
                    put("sourceType", m.sourceType)
                    put("createdAt", m.createdAt)
                    put("updatedAt", m.updatedAt)
                })
            }
        })

        root.put("summaries", JSONArray().apply {
            summaryDao.getAllSummariesOnce().forEach { s ->
                put(JSONObject().apply {
                    put("type", s.type)
                    put("periodKey", s.periodKey)
                    put("doneSummary", s.doneSummary)
                    put("progressSummary", s.progressSummary)
                    put("missedSummary", s.missedSummary)
                    put("learnedInsight", s.learnedInsight)
                    put("tomorrowChange", s.tomorrowChange)
                    put("createdAt", s.createdAt)
                    put("obstaclesSummary", s.obstaclesSummary)
                    put("repeatingPatterns", s.repeatingPatterns)
                    put("nextWeekPriorities", s.nextWeekPriorities)
                })
            }
        })

        root.put("chatMessages", JSONArray().apply {
            chatDao.getAllMessagesOnce().forEach { m ->
                put(JSONObject().apply {
                    put("role", m.role)
                    put("text", m.text)
                    put("timestamp", m.timestamp)
                    put("coachMode", m.coachMode)
                })
            }
        })

        root.put("journalEntries", JSONArray().apply {
            journalDao.getAllEntriesOnce().forEach { j ->
                put(JSONObject().apply {
                    put("title", j.title)
                    put("content", j.content)
                    put("mood", j.mood)
                    put("tags", j.tags)
                    put("promptUsed", j.promptUsed)
                    put("createdAt", j.createdAt)
                    put("updatedAt", j.updatedAt)
                })
            }
        })

        root.put("challenges", JSONArray().apply {
            challengeDao.getAllChallengesOnce().forEach { ch ->
                put(JSONObject().apply {
                    put("id", ch.id)
                    put("title", ch.title)
                    put("description", ch.description)
                    put("domain", ch.domain)
                    put("durationDays", ch.durationDays)
                    put("startDate", ch.startDate)
                    put("completedDatesCsv", ch.completedDatesCsv)
                    put("status", ch.status)
                    put("isCoachProposed", ch.isCoachProposed)
                    put("createdAt", ch.createdAt)
                    put("category", ch.category)
                    put("goalDescription", ch.goalDescription)
                    put("presetId", ch.presetId)
                    put("dailyTaskTitle", ch.dailyTaskTitle)
                    put("tasksCsv", ch.tasksCsv)
                    put("integrateInSchedule", ch.integrateInSchedule)
                })
            }
        })

        root.put("focusSessions", JSONArray().apply {
            focusSessionDao.getAllSessionsOnce().forEach { f ->
                put(JSONObject().apply {
                    put("taskTitle", f.taskTitle)
                    put("plannedMinutes", f.plannedMinutes)
                    put("actualMinutes", f.actualMinutes)
                    put("isBreak", f.isBreak)
                    put("completed", f.completed)
                    put("startedAt", f.startedAt)
                    put("endedAt", f.endedAt)
                })
            }
        })

        root.put("domainNotes", JSONArray().apply {
            domainNoteDao.getAllDomainNotesOnce().forEach { dn ->
                put(JSONObject().apply {
                    put("domain", dn.domain)
                    put("note", dn.note)
                    put("updatedAt", dn.updatedAt)
                })
            }
        })

        root.put("personalReminders", JSONArray().apply {
            personalReminderDao.getAllRemindersOnce().forEach { pr ->
                put(JSONObject().apply {
                    put("title", pr.title)
                    put("note", pr.note)
                    put("hour", pr.hour)
                    put("minute", pr.minute)
                    put("daysCsv", pr.daysCsv)
                    put("isEnabled", pr.isEnabled)
                    put("createdAt", pr.createdAt)
                })
            }
        })

        return root.toString(2)
    }

    suspend fun importBackupJson(jsonString: String): Pair<String?, String?> {
        val preview = inspectBackupJson(jsonString)
        val root = JSONObject(jsonString)

        clearAllData()

        // First insert SUPER_GOALs then child GOALs (two-pass parent mapping)
        val goalIdMap = mutableMapOf<Long, Long>()
        val goalsArr = root.optJSONArray("goals")
        val pendingParentPairs = mutableListOf<Pair<Long, Long>>()
        if (goalsArr != null) {
            for (i in 0 until goalsArr.length()) {
                val o = goalsArr.getJSONObject(i)
                val oldId = o.optLong("id", 0L)
                val oldParentId = if (o.isNull("parentGoalId")) null else o.optLong("parentGoalId").takeIf { it > 0L }
                val newId = goalDao.insertGoal(
                    GoalEntity(
                        title = o.getString("title"),
                        description = o.optString("description"),
                        horizon = o.optString("horizon", GoalHorizon.SHORT.name),
                        domain = o.optString("domain", GrowthDomain.SELF_MASTERY.name),
                        deadlineDate = o.optString("deadlineDate").takeIf { it.isNotBlank() && it != "null" },
                        isCompleted = o.optBoolean("isCompleted", false),
                        completedAt = if (o.isNull("completedAt")) null else o.optLong("completedAt"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        priority = o.optString("priority", TaskPriority.MEDIUM.name),
                        status = o.optString("status", GoalStatus.ACTIVE.name),
                        notes = o.optString("notes"),
                        level = o.optString("level", GoalLevel.GOAL.name),
                        parentGoalId = null,
                        successMetric = o.optString("successMetric"),
                        progressMode = o.optString("progressMode", GoalProgressMode.AUTO.name),
                        manualProgressPercent = o.optInt("manualProgressPercent", 0),
                        startDate = o.optString("startDate")
                    )
                )
                if (oldId != 0L) goalIdMap[oldId] = newId
                if (oldParentId != null) pendingParentPairs.add(newId to oldParentId)
            }
            if (pendingParentPairs.isNotEmpty()) {
                val currentGoals = goalDao.getAllGoalsOnce().associateBy { it.id }
                pendingParentPairs.forEach { (newChildId, oldParentId) ->
                    val newParentId = goalIdMap[oldParentId] ?: return@forEach
                    currentGoals[newChildId]?.let { child ->
                        goalDao.updateGoal(child.copy(parentGoalId = newParentId))
                    }
                }
            }
        }

        val stepsArr = root.optJSONArray("goalSteps")
        if (stepsArr != null) {
            for (i in 0 until stepsArr.length()) {
                val o = stepsArr.getJSONObject(i)
                val mappedGoalId = goalIdMap[o.optLong("goalId")] ?: continue
                goalDao.insertGoalStep(
                    GoalStepEntity(
                        goalId = mappedGoalId,
                        title = o.getString("title"),
                        isCompleted = o.optBoolean("isCompleted", false),
                        sortOrder = o.optInt("sortOrder", i)
                    )
                )
            }
        }

        val logsGoalArr = root.optJSONArray("goalProgressLogs")
        if (logsGoalArr != null) {
            for (i in 0 until logsGoalArr.length()) {
                val o = logsGoalArr.getJSONObject(i)
                val mappedGoalId = goalIdMap[o.optLong("goalId")] ?: continue
                goalDao.insertProgressLog(
                    GoalProgressLogEntity(
                        goalId = mappedGoalId,
                        progressPercent = o.optInt("progressPercent", 0),
                        note = o.optString("note"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val challengeIdMap = mutableMapOf<Long, Long>()
        val challengesArr = root.optJSONArray("challenges")
        if (challengesArr != null) {
            for (i in 0 until challengesArr.length()) {
                val o = challengesArr.getJSONObject(i)
                val oldId = o.optLong("id", 0L)
                val newId = challengeDao.insertChallenge(
                    ChallengeEntity(
                        title = o.getString("title"),
                        description = o.optString("description"),
                        domain = o.optString("domain", GrowthDomain.SELF_MASTERY.name),
                        durationDays = o.optInt("durationDays", 7),
                        startDate = o.optString("startDate", todayKey()),
                        completedDatesCsv = o.optString("completedDatesCsv"),
                        status = o.optString("status", ChallengeStatus.ACTIVE.name),
                        isCoachProposed = o.optBoolean("isCoachProposed", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        category = o.optString("category", ChallengeCategory.SELF_DISCIPLINE.name),
                        goalDescription = o.optString("goalDescription"),
                        presetId = o.optString("presetId").takeIf { it.isNotBlank() && it != "null" },
                        dailyTaskTitle = o.optString("dailyTaskTitle"),
                        tasksCsv = o.optString("tasksCsv"),
                        integrateInSchedule = o.optBoolean("integrateInSchedule", true)
                    )
                )
                if (oldId != 0L) challengeIdMap[oldId] = newId
            }
        }

        val tasksArr = root.optJSONArray("tasks")
        if (tasksArr != null) {
            for (i in 0 until tasksArr.length()) {
                val o = tasksArr.getJSONObject(i)
                val oldGoalId = if (o.isNull("goalId")) null else o.optLong("goalId").takeIf { it > 0L }
                val oldChallengeId = if (o.isNull("challengeId")) null else o.optLong("challengeId").takeIf { it > 0L }
                val completed = o.optBoolean("isCompleted", false)
                val rawStatus = o.optString("status", if (completed) TaskStatus.COMPLETED.name else TaskStatus.OPEN.name)
                taskDao.insertTask(
                    TaskEntity(
                        title = o.getString("title"),
                        notes = o.optString("notes"),
                        domain = o.optString("domain", GrowthDomain.SELF_MASTERY.name),
                        scheduledDate = o.optString("scheduledDate", todayKey()),
                        scheduledTime = o.optString("scheduledTime").takeIf { it.isNotBlank() && it != "null" },
                        isMostImportant = o.optBoolean("isMostImportant", false),
                        isCompleted = completed,
                        completedAt = if (o.isNull("completedAt")) null else o.optLong("completedAt"),
                        isRecurring = o.optBoolean("isRecurring", false),
                        sortOrder = o.optInt("sortOrder", i),
                        reminderTime = o.optString("reminderTime").takeIf { it.isNotBlank() && it != "null" },
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        dailyThreeSlot = o.optString("dailyThreeSlot", DailyThreeSlot.NONE.name),
                        priority = o.optString("priority", TaskPriority.MEDIUM.name),
                        estimatedMinutes = o.optInt("estimatedMinutes", 25),
                        deadlineDate = o.optString("deadlineDate").takeIf { it.isNotBlank() && it != "null" },
                        goalId = oldGoalId?.let { goalIdMap[it] },
                        isMinimumDayAction = o.optBoolean("isMinimumDayAction", false),
                        status = rawStatus,
                        challengeId = oldChallengeId?.let { challengeIdMap[it] }
                    )
                )
            }
        }

        val habitIdMap = mutableMapOf<Long, Long>()
        val habitsArr = root.optJSONArray("habits")
        if (habitsArr != null) {
            for (i in 0 until habitsArr.length()) {
                val o = habitsArr.getJSONObject(i)
                val oldId = o.optLong("id", 0L)
                val newId = habitDao.insertHabit(
                    HabitEntity(
                        title = o.getString("title"),
                        domain = o.optString("domain", GrowthDomain.SELF_MASTERY.name),
                        cueOrNote = o.optString("cueOrNote"),
                        targetPerWeek = o.optInt("targetPerWeek", 5),
                        isActive = o.optBoolean("isActive", true),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        frequencyType = o.optString("frequencyType", HabitFrequency.WEEKLY.name),
                        reminderEnabled = o.optBoolean("reminderEnabled", false),
                        reminderHour = o.optInt("reminderHour", 19),
                        reminderMinute = o.optInt("reminderMinute", 0),
                        scheduledDaysCsv = o.optString("scheduledDaysCsv", "1,2,3,4,5,6,7"),
                        scheduledTime = o.optString("scheduledTime").takeIf { it.isNotBlank() && it != "null" }
                    )
                )
                if (oldId != 0L) habitIdMap[oldId] = newId
            }
        }

        val logsArr = root.optJSONArray("habitLogs")
        if (logsArr != null) {
            for (i in 0 until logsArr.length()) {
                val o = logsArr.getJSONObject(i)
                val mappedHabitId = habitIdMap[o.optLong("habitId")] ?: continue
                habitDao.upsertHabitLog(
                    HabitLogEntity(
                        habitId = mappedHabitId,
                        date = o.getString("date"),
                        completed = o.optBoolean("completed", true)
                    )
                )
            }
        }

        val checkInsArr = root.optJSONArray("checkIns")
        if (checkInsArr != null) {
            for (i in 0 until checkInsArr.length()) {
                val o = checkInsArr.getJSONObject(i)
                checkInDao.upsertCheckIn(
                    DailyCheckInEntity(
                        date = o.getString("date"),
                        energyLevel = o.optInt("energyLevel", 3),
                        moodState = o.optString("moodState", "מאוזן"),
                        mainFocus = o.optString("mainFocus"),
                        obstacleNote = o.optString("obstacleNote"),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val memoryArr = root.optJSONArray("memoryItems")
        if (memoryArr != null) {
            for (i in 0 until memoryArr.length()) {
                val o = memoryArr.getJSONObject(i)
                val cat = MemoryCategory.fromKey(o.optString("category", MemoryCategory.FACT.name))
                memoryDao.insertMemoryItem(
                    MemoryItemEntity(
                        category = cat.name,
                        content = o.getString("content"),
                        isUserConfirmed = o.optBoolean("isUserConfirmed", cat.isUserConfirmedDefault),
                        sourceType = o.optString("sourceType", cat.defaultSource.name),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val summariesArr = root.optJSONArray("summaries")
        if (summariesArr != null) {
            for (i in 0 until summariesArr.length()) {
                val o = summariesArr.getJSONObject(i)
                summaryDao.insertSummary(
                    SummaryEntity(
                        type = o.optString("type", "DAILY"),
                        periodKey = o.optString("periodKey", todayKey()),
                        doneSummary = o.optString("doneSummary"),
                        progressSummary = o.optString("progressSummary"),
                        missedSummary = o.optString("missedSummary"),
                        learnedInsight = o.optString("learnedInsight"),
                        tomorrowChange = o.optString("tomorrowChange"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        obstaclesSummary = o.optString("obstaclesSummary"),
                        repeatingPatterns = o.optString("repeatingPatterns"),
                        nextWeekPriorities = o.optString("nextWeekPriorities")
                    )
                )
            }
        }

        val chatArr = root.optJSONArray("chatMessages")
        if (chatArr != null) {
            for (i in 0 until chatArr.length()) {
                val o = chatArr.getJSONObject(i)
                chatDao.insertMessage(
                    ChatMessageEntity(
                        role = o.optString("role", "user"),
                        text = o.optString("text"),
                        timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                        coachMode = o.optString("coachMode", "MORNING")
                    )
                )
            }
        }

        val journalArr = root.optJSONArray("journalEntries")
        if (journalArr != null) {
            for (i in 0 until journalArr.length()) {
                val o = journalArr.getJSONObject(i)
                journalDao.insertEntry(
                    JournalEntryEntity(
                        title = o.optString("title", "רשומה"),
                        content = o.getString("content"),
                        mood = o.optString("mood", "מאוזן"),
                        tags = o.optString("tags"),
                        promptUsed = o.optString("promptUsed"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val focusArr = root.optJSONArray("focusSessions")
        if (focusArr != null) {
            for (i in 0 until focusArr.length()) {
                val o = focusArr.getJSONObject(i)
                focusSessionDao.insertSession(
                    FocusSessionEntity(
                        taskTitle = o.optString("taskTitle"),
                        plannedMinutes = o.optInt("plannedMinutes", 25),
                        actualMinutes = o.optInt("actualMinutes", 25),
                        isBreak = o.optBoolean("isBreak", false),
                        completed = o.optBoolean("completed", true),
                        startedAt = o.optLong("startedAt", System.currentTimeMillis()),
                        endedAt = o.optLong("endedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val domainNotesArr = root.optJSONArray("domainNotes")
        if (domainNotesArr != null) {
            for (i in 0 until domainNotesArr.length()) {
                val o = domainNotesArr.getJSONObject(i)
                domainNoteDao.upsertDomainNote(
                    DomainNoteEntity(
                        domain = o.getString("domain"),
                        note = o.optString("note"),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val personalRemindersArr = root.optJSONArray("personalReminders")
        if (personalRemindersArr != null) {
            for (i in 0 until personalRemindersArr.length()) {
                val o = personalRemindersArr.getJSONObject(i)
                personalReminderDao.insertReminder(
                    PersonalReminderEntity(
                        title = o.getString("title"),
                        note = o.optString("note"),
                        hour = o.optInt("hour", 9),
                        minute = o.optInt("minute", 0),
                        daysCsv = o.optString("daysCsv", "1,2,3,4,5,6,7"),
                        isEnabled = o.optBoolean("isEnabled", true),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        return preview.userName.takeIf { it.isNotBlank() } to
            root.optString("compactContextSummary").takeIf { it.isNotBlank() }
    }

    suspend fun clearAllData() {
        taskDao.deleteAllStatusHistory()
        taskDao.deleteAllTasks()
        goalDao.deleteAllProgressLogs()
        goalDao.deleteAllGoals()
        habitDao.deleteAllHabits()
        checkInDao.deleteAllCheckIns()
        memoryDao.deleteAllMemoryItems()
        summaryDao.deleteAllSummaries()
        chatDao.deleteAllMessages()
        journalDao.deleteAllEntries()
        challengeDao.deleteAllChallenges()
        focusSessionDao.deleteAllSessions()
        domainNoteDao.deleteAllDomainNotes()
        personalReminderDao.deleteAllReminders()
    }
}

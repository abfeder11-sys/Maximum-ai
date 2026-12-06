package com.example.data.repository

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
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class MaximumRepository(private val db: MaximumDatabase) {

    private val taskDao = db.taskDao()
    private val goalDao = db.goalDao()
    private val habitDao = db.habitDao()
    private val checkInDao = db.checkInDao()
    private val memoryDao = db.memoryDao()
    private val summaryDao = db.summaryDao()
    private val chatDao = db.chatDao()

    fun todayKey(): String = DateUtils.todayKey()
    fun tomorrowKey(): String = DateUtils.tomorrowKey()

    // Reactive streams
    val allTasks: Flow<List<TaskEntity>> = taskDao.observeAllTasks()
    fun tasksForDate(date: String): Flow<List<TaskEntity>> = taskDao.observeTasksForDate(date)
    val allGoals: Flow<List<GoalEntity>> = goalDao.observeAllGoals()
    val allGoalSteps: Flow<List<GoalStepEntity>> = goalDao.observeAllGoalSteps()
    val activeHabits: Flow<List<HabitEntity>> = habitDao.observeActiveHabits()
    val allHabitLogs: Flow<List<HabitLogEntity>> = habitDao.observeAllHabitLogs()
    fun checkInForDate(date: String): Flow<DailyCheckInEntity?> = checkInDao.observeCheckInForDate(date)
    val allCheckIns: Flow<List<DailyCheckInEntity>> = checkInDao.observeAllCheckIns()
    val allMemoryItems: Flow<List<MemoryItemEntity>> = memoryDao.observeAllMemoryItems()
    val allSummaries: Flow<List<SummaryEntity>> = summaryDao.observeAllSummaries()
    val chatMessages: Flow<List<ChatMessageEntity>> = chatDao.observeAllMessages()

    // Tasks
    suspend fun addTask(
        title: String,
        notes: String = "",
        domain: GrowthDomain = GrowthDomain.SELF_MASTERY,
        scheduledDate: String = todayKey(),
        scheduledTime: String? = null,
        isMostImportant: Boolean = false,
        isRecurring: Boolean = false,
        reminderTime: String? = null
    ): Long {
        if (isMostImportant) {
            taskDao.clearMostImportantForDate(scheduledDate)
        }
        val existing = taskDao.getAllTasksOnce().filter { it.scheduledDate == scheduledDate }
        val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        return taskDao.insertTask(
            TaskEntity(
                title = title.trim(),
                notes = notes.trim(),
                domain = domain.name,
                scheduledDate = scheduledDate,
                scheduledTime = scheduledTime?.takeIf { it.isNotBlank() },
                isMostImportant = isMostImportant,
                isRecurring = isRecurring,
                sortOrder = nextOrder,
                reminderTime = reminderTime?.takeIf { it.isNotBlank() }
            )
        )
    }

    suspend fun toggleTaskCompleted(task: TaskEntity) {
        val nowCompleted = !task.isCompleted
        taskDao.updateTask(
            task.copy(
                isCompleted = nowCompleted,
                completedAt = if (nowCompleted) System.currentTimeMillis() else null
            )
        )
    }

    suspend fun setMostImportantTask(task: TaskEntity) {
        taskDao.clearMostImportantForDate(task.scheduledDate)
        taskDao.updateTask(task.copy(isMostImportant = true))
    }

    suspend fun postponeTaskToDate(task: TaskEntity, newDate: String = tomorrowKey()) {
        taskDao.updateTask(
            task.copy(
                scheduledDate = newDate,
                isMostImportant = false,
                isCompleted = false,
                completedAt = null
            )
        )
    }

    suspend fun updateTask(task: TaskEntity) = taskDao.updateTask(task)

    suspend fun swapTaskOrder(first: TaskEntity, second: TaskEntity) {
        taskDao.updateTask(first.copy(sortOrder = second.sortOrder))
        taskDao.updateTask(second.copy(sortOrder = first.sortOrder))
    }

    suspend fun deleteTask(id: Long) = taskDao.deleteTaskById(id)

    // Goals & Steps
    suspend fun addGoal(
        title: String,
        description: String,
        horizon: GoalHorizon,
        domain: GrowthDomain,
        deadlineDate: String?
    ): Long {
        return goalDao.insertGoal(
            GoalEntity(
                title = title.trim(),
                description = description.trim(),
                horizon = horizon.name,
                domain = domain.name,
                deadlineDate = deadlineDate?.takeIf { it.isNotBlank() }
            )
        )
    }

    suspend fun updateGoal(goal: GoalEntity) = goalDao.updateGoal(goal)

    suspend fun toggleGoalCompleted(goal: GoalEntity) {
        val next = !goal.isCompleted
        goalDao.updateGoal(
            goal.copy(
                isCompleted = next,
                completedAt = if (next) System.currentTimeMillis() else null
            )
        )
    }

    suspend fun deleteGoal(id: Long) = goalDao.deleteGoalById(id)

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
    suspend fun addHabit(title: String, domain: GrowthDomain, cueOrNote: String, targetPerWeek: Int): Long {
        return habitDao.insertHabit(
            HabitEntity(
                title = title.trim(),
                domain = domain.name,
                cueOrNote = cueOrNote.trim(),
                targetPerWeek = targetPerWeek.coerceIn(1, 7)
            )
        )
    }

    suspend fun deleteHabit(id: Long) = habitDao.deleteHabitById(id)

    suspend fun toggleHabitForDate(habitId: Long, date: String, currentlyCompleted: Boolean) {
        if (currentlyCompleted) {
            habitDao.deleteHabitLog(habitId, date)
        } else {
            habitDao.upsertHabitLog(HabitLogEntity(habitId = habitId, date = date, completed = true))
        }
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
    suspend fun addMemoryItem(category: MemoryCategory, content: String, confirmed: Boolean = category.isUserConfirmedDefault): Long {
        return memoryDao.insertMemoryItem(
            MemoryItemEntity(
                category = category.name,
                content = content.trim(),
                isUserConfirmed = confirmed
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
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteMemoryItem(id: Long) = memoryDao.deleteMemoryItemById(id)

    // Summaries
    suspend fun saveSummary(summary: SummaryEntity): Long = summaryDao.insertSummary(summary)
    suspend fun deleteSummary(id: Long) = summaryDao.deleteSummaryById(id)

    // Chat
    suspend fun insertChatMessage(message: ChatMessageEntity): Long = chatDao.insertMessage(message)
    suspend fun updateChatMessage(message: ChatMessageEntity) = chatDao.updateMessage(message)
    suspend fun clearChatHistory() = chatDao.deleteAllMessages()

    suspend fun getAllMessagesOnce(): List<ChatMessageEntity> = chatDao.getAllMessagesOnce()
    suspend fun getAllTasksOnce(): List<TaskEntity> = taskDao.getAllTasksOnce()
    suspend fun getAllGoalsOnce(): List<GoalEntity> = goalDao.getAllGoalsOnce()
    suspend fun getAllGoalStepsOnce(): List<GoalStepEntity> = goalDao.getAllGoalStepsOnce()
    suspend fun getAllHabitsOnce(): List<HabitEntity> = habitDao.getAllHabitsOnce()
    suspend fun getAllHabitLogsOnce(): List<HabitLogEntity> = habitDao.getAllHabitLogsOnce()
    suspend fun getAllCheckInsOnce(): List<DailyCheckInEntity> = checkInDao.getAllCheckInsOnce()
    suspend fun getAllMemoryItemsOnce(): List<MemoryItemEntity> = memoryDao.getAllMemoryItemsOnce()
    suspend fun getAllSummariesOnce(): List<SummaryEntity> = summaryDao.getAllSummariesOnce()

    // Full JSON Export & Restore
    suspend fun exportBackupJson(userName: String): String {
        val root = JSONObject()
        root.put("app", "MAXIMUM")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("userName", userName)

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
                })
            }
        })

        root.put("chatMessages", JSONArray().apply {
            chatDao.getAllMessagesOnce().forEach { m ->
                put(JSONObject().apply {
                    put("role", m.role)
                    put("text", m.text)
                    put("timestamp", m.timestamp)
                })
            }
        })

        return root.toString(2)
    }

    suspend fun importBackupJson(jsonString: String): String? {
        val root = JSONObject(jsonString)
        require(root.optString("app") == "MAXIMUM") { "קובץ הגיבוי אינו שייך ל-MAXIMUM" }

        clearAllData()

        val tasksArr = root.optJSONArray("tasks")
        if (tasksArr != null) {
            for (i in 0 until tasksArr.length()) {
                val o = tasksArr.getJSONObject(i)
                taskDao.insertTask(
                    TaskEntity(
                        title = o.getString("title"),
                        notes = o.optString("notes"),
                        domain = o.optString("domain", GrowthDomain.SELF_MASTERY.name),
                        scheduledDate = o.optString("scheduledDate", todayKey()),
                        scheduledTime = o.optString("scheduledTime").takeIf { it.isNotBlank() && it != "null" },
                        isMostImportant = o.optBoolean("isMostImportant", false),
                        isCompleted = o.optBoolean("isCompleted", false),
                        completedAt = if (o.isNull("completedAt")) null else o.optLong("completedAt"),
                        isRecurring = o.optBoolean("isRecurring", false),
                        sortOrder = o.optInt("sortOrder", i),
                        reminderTime = o.optString("reminderTime").takeIf { it.isNotBlank() && it != "null" },
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val goalIdMap = mutableMapOf<Long, Long>()
        val goalsArr = root.optJSONArray("goals")
        if (goalsArr != null) {
            for (i in 0 until goalsArr.length()) {
                val o = goalsArr.getJSONObject(i)
                val oldId = o.optLong("id", 0L)
                val newId = goalDao.insertGoal(
                    GoalEntity(
                        title = o.getString("title"),
                        description = o.optString("description"),
                        horizon = o.optString("horizon", GoalHorizon.SHORT.name),
                        domain = o.optString("domain", GrowthDomain.SELF_MASTERY.name),
                        deadlineDate = o.optString("deadlineDate").takeIf { it.isNotBlank() && it != "null" },
                        isCompleted = o.optBoolean("isCompleted", false),
                        completedAt = if (o.isNull("completedAt")) null else o.optLong("completedAt"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                if (oldId != 0L) goalIdMap[oldId] = newId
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
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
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
                memoryDao.insertMemoryItem(
                    MemoryItemEntity(
                        category = o.optString("category", MemoryCategory.FACT.name),
                        content = o.getString("content"),
                        isUserConfirmed = o.optBoolean("isUserConfirmed", true),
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
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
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
                        timestamp = o.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
        }

        return root.optString("userName").takeIf { it.isNotBlank() }
    }

    suspend fun clearAllData() {
        taskDao.deleteAllTasks()
        goalDao.deleteAllGoals()
        habitDao.deleteAllHabits()
        checkInDao.deleteAllCheckIns()
        memoryDao.deleteAllMemoryItems()
        summaryDao.deleteAllSummaries()
        chatDao.deleteAllMessages()
    }
}

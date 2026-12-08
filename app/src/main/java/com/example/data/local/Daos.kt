package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY scheduledDate ASC, isCompleted ASC, isMostImportant DESC, sortOrder ASC, id ASC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY scheduledDate ASC, sortOrder ASC, id ASC")
    suspend fun getAllTasksOnce(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE scheduledDate = :date ORDER BY isCompleted ASC, isMostImportant DESC, sortOrder ASC, id ASC")
    fun observeTasksForDate(date: String): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long)

    @Query("UPDATE tasks SET isMostImportant = 0 WHERE scheduledDate = :date")
    suspend fun clearMostImportantForDate(date: String)

    @Query("UPDATE tasks SET dailyThreeSlot = 'NONE' WHERE scheduledDate = :date AND dailyThreeSlot = :slot")
    suspend fun clearDailyThreeSlotForDate(date: String, slot: String)

    @Query("UPDATE tasks SET goalId = NULL WHERE goalId = :goalId")
    suspend fun unlinkTasksFromGoal(goalId: Long)

    @Query("SELECT * FROM tasks WHERE challengeId = :challengeId AND scheduledDate = :date LIMIT 1")
    suspend fun findTaskForChallengeAndDate(challengeId: Long, date: String): TaskEntity?

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()

    @Query("SELECT * FROM task_status_history ORDER BY changedAt DESC")
    fun observeAllStatusHistory(): Flow<List<TaskStatusHistoryEntity>>

    @Query("SELECT * FROM task_status_history WHERE taskId = :taskId ORDER BY changedAt DESC")
    fun observeHistoryForTask(taskId: Long): Flow<List<TaskStatusHistoryEntity>>

    @Query("SELECT * FROM task_status_history ORDER BY changedAt DESC")
    suspend fun getAllStatusHistoryOnce(): List<TaskStatusHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStatusHistory(entry: TaskStatusHistoryEntity): Long

    @Query("DELETE FROM task_status_history")
    suspend fun deleteAllStatusHistory()
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY isCompleted ASC, createdAt DESC")
    fun observeAllGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals ORDER BY createdAt DESC")
    suspend fun getAllGoalsOnce(): List<GoalEntity>

    @Query("SELECT * FROM goal_steps ORDER BY sortOrder ASC, id ASC")
    fun observeAllGoalSteps(): Flow<List<GoalStepEntity>>

    @Query("SELECT * FROM goal_steps ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllGoalStepsOnce(): List<GoalStepEntity>

    @Query("SELECT * FROM goal_progress_logs ORDER BY createdAt DESC")
    fun observeAllGoalProgressLogs(): Flow<List<GoalProgressLogEntity>>

    @Query("SELECT * FROM goal_progress_logs ORDER BY createdAt DESC")
    suspend fun getAllGoalProgressLogsOnce(): List<GoalProgressLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: GoalEntity): Long

    @Update
    suspend fun updateGoal(goal: GoalEntity)

    @Query("UPDATE goals SET parentGoalId = NULL WHERE parentGoalId = :parentId")
    suspend fun unlinkChildGoals(parentId: Long)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoalById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoalStep(step: GoalStepEntity): Long

    @Update
    suspend fun updateGoalStep(step: GoalStepEntity)

    @Query("DELETE FROM goal_steps WHERE id = :id")
    suspend fun deleteGoalStepById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgressLog(log: GoalProgressLogEntity): Long

    @Query("DELETE FROM goal_progress_logs")
    suspend fun deleteAllProgressLogs()

    @Query("DELETE FROM goals")
    suspend fun deleteAllGoals()
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE isActive = 1 ORDER BY createdAt ASC")
    fun observeActiveHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY createdAt ASC")
    suspend fun getAllHabitsOnce(): List<HabitEntity>

    @Query("SELECT * FROM habit_logs ORDER BY date DESC")
    fun observeAllHabitLogs(): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs ORDER BY date DESC")
    suspend fun getAllHabitLogsOnce(): List<HabitLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabitById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabitLog(log: HabitLogEntity)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND date = :date")
    suspend fun deleteHabitLog(habitId: Long, date: String)

    @Query("DELETE FROM habits")
    suspend fun deleteAllHabits()
}

@Dao
interface CheckInDao {
    @Query("SELECT * FROM daily_checkins WHERE date = :date LIMIT 1")
    fun observeCheckInForDate(date: String): Flow<DailyCheckInEntity?>

    @Query("SELECT * FROM daily_checkins ORDER BY date DESC")
    fun observeAllCheckIns(): Flow<List<DailyCheckInEntity>>

    @Query("SELECT * FROM daily_checkins ORDER BY date DESC")
    suspend fun getAllCheckInsOnce(): List<DailyCheckInEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCheckIn(checkIn: DailyCheckInEntity)

    @Query("DELETE FROM daily_checkins")
    suspend fun deleteAllCheckIns()
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memory_items ORDER BY updatedAt DESC, id DESC")
    fun observeAllMemoryItems(): Flow<List<MemoryItemEntity>>

    @Query("SELECT * FROM memory_items ORDER BY updatedAt DESC, id DESC")
    suspend fun getAllMemoryItemsOnce(): List<MemoryItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemoryItem(item: MemoryItemEntity): Long

    @Update
    suspend fun updateMemoryItem(item: MemoryItemEntity)

    @Query("DELETE FROM memory_items WHERE id = :id")
    suspend fun deleteMemoryItemById(id: Long)

    @Query("DELETE FROM memory_items")
    suspend fun deleteAllMemoryItems()
}

@Dao
interface SummaryDao {
    @Query("SELECT * FROM summaries ORDER BY createdAt DESC")
    fun observeAllSummaries(): Flow<List<SummaryEntity>>

    @Query("SELECT * FROM summaries ORDER BY createdAt DESC")
    suspend fun getAllSummariesOnce(): List<SummaryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSummary(summary: SummaryEntity): Long

    @Update
    suspend fun updateSummary(summary: SummaryEntity)

    @Query("DELETE FROM summaries WHERE id = :id")
    suspend fun deleteSummaryById(id: Long)

    @Query("DELETE FROM summaries")
    suspend fun deleteAllSummaries()
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC, id ASC")
    fun observeAllMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC, id ASC")
    suspend fun getAllMessagesOnce(): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Update
    suspend fun updateMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun deleteAllMessages()
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries ORDER BY createdAt DESC, id DESC")
    fun observeAllEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries ORDER BY createdAt DESC, id DESC")
    suspend fun getAllEntriesOnce(): List<JournalEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: JournalEntryEntity): Long

    @Update
    suspend fun updateEntry(entry: JournalEntryEntity)

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun deleteEntryById(id: Long)

    @Query("DELETE FROM journal_entries")
    suspend fun deleteAllEntries()
}

@Dao
interface ChallengeDao {
    @Query("SELECT * FROM challenges ORDER BY createdAt DESC, id DESC")
    fun observeAllChallenges(): Flow<List<ChallengeEntity>>

    @Query("SELECT * FROM challenges ORDER BY createdAt DESC, id DESC")
    suspend fun getAllChallengesOnce(): List<ChallengeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChallenge(challenge: ChallengeEntity): Long

    @Update
    suspend fun updateChallenge(challenge: ChallengeEntity)

    @Query("DELETE FROM challenges WHERE id = :id")
    suspend fun deleteChallengeById(id: Long)

    @Query("DELETE FROM challenges")
    suspend fun deleteAllChallenges()
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC, id DESC")
    fun observeAllSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC, id DESC")
    suspend fun getAllSessionsOnce(): List<FocusSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: FocusSessionEntity): Long

    @Query("DELETE FROM focus_sessions")
    suspend fun deleteAllSessions()
}

@Dao
interface DomainNoteDao {
    @Query("SELECT * FROM domain_notes")
    fun observeAllDomainNotes(): Flow<List<DomainNoteEntity>>

    @Query("SELECT * FROM domain_notes")
    suspend fun getAllDomainNotesOnce(): List<DomainNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDomainNote(note: DomainNoteEntity)

    @Query("DELETE FROM domain_notes")
    suspend fun deleteAllDomainNotes()
}

@Dao
interface PersonalReminderDao {
    @Query("SELECT * FROM personal_reminders ORDER BY hour ASC, minute ASC, id ASC")
    fun observeAllReminders(): Flow<List<PersonalReminderEntity>>

    @Query("SELECT * FROM personal_reminders ORDER BY hour ASC, minute ASC, id ASC")
    suspend fun getAllRemindersOnce(): List<PersonalReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: PersonalReminderEntity): Long

    @Update
    suspend fun updateReminder(reminder: PersonalReminderEntity)

    @Query("DELETE FROM personal_reminders WHERE id = :id")
    suspend fun deleteReminderById(id: Long)

    @Query("DELETE FROM personal_reminders")
    suspend fun deleteAllReminders()
}

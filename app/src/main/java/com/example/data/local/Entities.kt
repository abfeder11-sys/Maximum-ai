package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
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

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val domain: String = GrowthDomain.SELF_MASTERY.name,
    val scheduledDate: String, // YYYY-MM-DD or "" when unscheduled backlog
    val scheduledTime: String? = null, // HH:mm or null
    val isMostImportant: Boolean = false,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val isRecurring: Boolean = false,
    val sortOrder: Int = 0,
    val reminderTime: String? = null, // HH:mm or null
    val createdAt: Long = System.currentTimeMillis(),
    val dailyThreeSlot: String = DailyThreeSlot.NONE.name,
    val priority: String = TaskPriority.MEDIUM.name,
    val estimatedMinutes: Int = 25,
    val deadlineDate: String? = null,
    val goalId: Long? = null,
    val isMinimumDayAction: Boolean = false,
    val status: String = TaskStatus.OPEN.name,
    val challengeId: Long? = null
) {
    val resolvedStatus: TaskStatus
        get() = TaskStatus.fromKey(status, isCompletedFallback = isCompleted)
}

@Entity(
    tableName = "task_status_history",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId")]
)
data class TaskStatusHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val fromStatus: String,
    val toStatus: String,
    val note: String = "",
    val changedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val horizon: String = GoalHorizon.SHORT.name,
    val domain: String = GrowthDomain.SELF_MASTERY.name,
    val deadlineDate: String? = null,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val priority: String = TaskPriority.MEDIUM.name,
    val status: String = GoalStatus.ACTIVE.name,
    val notes: String = "",
    val level: String = GoalLevel.GOAL.name,
    val parentGoalId: Long? = null,
    val successMetric: String = "",
    val progressMode: String = GoalProgressMode.AUTO.name,
    val manualProgressPercent: Int = 0,
    val startDate: String = ""
)

@Entity(
    tableName = "goal_steps",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("goalId")]
)
data class GoalStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val title: String,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "goal_progress_logs",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("goalId")]
)
data class GoalProgressLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val progressPercent: Int,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val domain: String = GrowthDomain.SELF_MASTERY.name,
    val cueOrNote: String = "",
    val targetPerWeek: Int = 5,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val frequencyType: String = HabitFrequency.WEEKLY.name,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 19,
    val reminderMinute: Int = 0,
    val scheduledDaysCsv: String = "1,2,3,4,5,6,7",
    val scheduledTime: String? = null
)

@Entity(
    tableName = "habit_logs",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["habitId", "date"], unique = true)]
)
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val date: String, // YYYY-MM-DD
    val completed: Boolean = true
)

@Entity(tableName = "daily_checkins")
data class DailyCheckInEntity(
    @PrimaryKey val date: String, // YYYY-MM-DD
    val energyLevel: Int = 3,
    val moodState: String = "מאוזן",
    val mainFocus: String = "",
    val obstacleNote: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "memory_items")
data class MemoryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String = MemoryCategory.FACT.name,
    val content: String,
    val isUserConfirmed: Boolean = true,
    val sourceType: String = MemorySource.USER_CONFIRMED.name,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "summaries")
data class SummaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // DAILY or WEEKLY
    val periodKey: String, // YYYY-MM-DD or YYYY-Www
    val doneSummary: String,
    val progressSummary: String,
    val missedSummary: String,
    val learnedInsight: String,
    val tomorrowChange: String,
    val createdAt: Long = System.currentTimeMillis(),
    val obstaclesSummary: String = "",
    val repeatingPatterns: String = "",
    val nextWeekPriorities: String = ""
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // user or model
    val text: String,
    val pendingActionsJson: String? = null,
    val actionsResolved: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
    val coachMode: String = "MORNING"
)

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val mood: String = "מאוזן",
    val tags: String = "",
    val promptUsed: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "challenges")
data class ChallengeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val domain: String = GrowthDomain.SELF_MASTERY.name,
    val durationDays: Int = 7,
    val startDate: String, // YYYY-MM-DD
    val completedDatesCsv: String = "",
    val status: String = ChallengeStatus.ACTIVE.name,
    val isCoachProposed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val category: String = ChallengeCategory.SELF_DISCIPLINE.name,
    val goalDescription: String = "",
    val presetId: String? = null,
    val dailyTaskTitle: String = "",
    val tasksCsv: String = "",
    val integrateInSchedule: Boolean = true
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long? = null,
    val taskTitle: String = "",
    val plannedMinutes: Int = 25,
    val actualMinutes: Int = 25,
    val isBreak: Boolean = false,
    val completed: Boolean = true,
    val startedAt: Long = System.currentTimeMillis(),
    val endedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "domain_notes")
data class DomainNoteEntity(
    @PrimaryKey val domain: String,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "personal_reminders")
data class PersonalReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val note: String = "",
    val hour: Int = 9,
    val minute: Int = 0,
    val daysCsv: String = "1,2,3,4,5,6,7",
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

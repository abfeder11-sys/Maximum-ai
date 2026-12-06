package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.GoalHorizon
import com.example.data.model.GrowthDomain
import com.example.data.model.MemoryCategory

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val domain: String = GrowthDomain.SELF_MASTERY.name,
    val scheduledDate: String, // YYYY-MM-DD
    val scheduledTime: String? = null, // HH:mm or null
    val isMostImportant: Boolean = false,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val isRecurring: Boolean = false,
    val sortOrder: Int = 0,
    val reminderTime: String? = null, // HH:mm or null
    val createdAt: Long = System.currentTimeMillis()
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
    val createdAt: Long = System.currentTimeMillis()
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

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val domain: String = GrowthDomain.SELF_MASTERY.name,
    val cueOrNote: String = "",
    val targetPerWeek: Int = 5,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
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
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // user or model
    val text: String,
    val pendingActionsJson: String? = null,
    val actionsResolved: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

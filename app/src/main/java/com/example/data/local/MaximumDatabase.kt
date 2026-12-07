package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TaskEntity::class,
        GoalEntity::class,
        GoalStepEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        DailyCheckInEntity::class,
        MemoryItemEntity::class,
        SummaryEntity::class,
        ChatMessageEntity::class,
        JournalEntryEntity::class,
        ChallengeEntity::class,
        FocusSessionEntity::class,
        DomainNoteEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class MaximumDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun goalDao(): GoalDao
    abstract fun habitDao(): HabitDao
    abstract fun checkInDao(): CheckInDao
    abstract fun memoryDao(): MemoryDao
    abstract fun summaryDao(): SummaryDao
    abstract fun chatDao(): ChatDao
    abstract fun journalDao(): JournalDao
    abstract fun challengeDao(): ChallengeDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun domainNoteDao(): DomainNoteDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN dailyThreeSlot TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE tasks ADD COLUMN priority TEXT NOT NULL DEFAULT 'MEDIUM'")
                db.execSQL("ALTER TABLE tasks ADD COLUMN estimatedMinutes INTEGER NOT NULL DEFAULT 25")
                db.execSQL("ALTER TABLE tasks ADD COLUMN deadlineDate TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN goalId INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN isMinimumDayAction INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE goals ADD COLUMN priority TEXT NOT NULL DEFAULT 'MEDIUM'")
                db.execSQL("ALTER TABLE goals ADD COLUMN status TEXT NOT NULL DEFAULT 'ACTIVE'")
                db.execSQL("ALTER TABLE goals ADD COLUMN notes TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE habits ADD COLUMN frequencyType TEXT NOT NULL DEFAULT 'WEEKLY'")
                db.execSQL("ALTER TABLE habits ADD COLUMN reminderEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE habits ADD COLUMN reminderHour INTEGER NOT NULL DEFAULT 19")
                db.execSQL("ALTER TABLE habits ADD COLUMN reminderMinute INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE memory_items ADD COLUMN sourceType TEXT NOT NULL DEFAULT 'USER_CONFIRMED'")

                db.execSQL("ALTER TABLE summaries ADD COLUMN obstaclesSummary TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE summaries ADD COLUMN repeatingPatterns TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE summaries ADD COLUMN nextWeekPriorities TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE chat_messages ADD COLUMN coachMode TEXT NOT NULL DEFAULT 'MORNING'")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS journal_entries (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        content TEXT NOT NULL,
                        mood TEXT NOT NULL DEFAULT 'מאוזן',
                        tags TEXT NOT NULL DEFAULT '',
                        promptUsed TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS challenges (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL DEFAULT '',
                        domain TEXT NOT NULL DEFAULT 'SELF_MASTERY',
                        durationDays INTEGER NOT NULL DEFAULT 7,
                        startDate TEXT NOT NULL,
                        completedDatesCsv TEXT NOT NULL DEFAULT '',
                        status TEXT NOT NULL DEFAULT 'ACTIVE',
                        isCoachProposed INTEGER NOT NULL DEFAULT 0,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS focus_sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        taskId INTEGER,
                        taskTitle TEXT NOT NULL DEFAULT '',
                        plannedMinutes INTEGER NOT NULL DEFAULT 25,
                        actualMinutes INTEGER NOT NULL DEFAULT 25,
                        isBreak INTEGER NOT NULL DEFAULT 0,
                        completed INTEGER NOT NULL DEFAULT 1,
                        startedAt INTEGER NOT NULL,
                        endedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS domain_notes (
                        domain TEXT NOT NULL PRIMARY KEY,
                        note TEXT NOT NULL DEFAULT '',
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: MaximumDatabase? = null

        fun getInstance(context: Context): MaximumDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MaximumDatabase::class.java,
                    "maximum_database"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

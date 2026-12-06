package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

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
        ChatMessageEntity::class
    ],
    version = 1,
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

    companion object {
        @Volatile
        private var INSTANCE: MaximumDatabase? = null

        fun getInstance(context: Context): MaximumDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MaximumDatabase::class.java,
                    "maximum_database"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

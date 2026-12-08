package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.example.ai.ProposedAction
import com.example.ai.ProposedActionJson
import com.example.ai.ProposedActionType
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MaximumDatabase
import com.example.data.model.ChallengeCategory
import com.example.data.model.ChallengeStatus
import com.example.data.model.DailyThreeSlot
import com.example.data.model.GoalHorizon
import com.example.data.model.GoalLevel
import com.example.data.model.GrowthDomain
import com.example.data.model.MemoryCategory
import com.example.data.model.MemorySource
import com.example.data.model.TaskStatus
import com.example.data.repository.MaximumRepository
import com.example.reminders.MaximumReminderWorker
import com.example.reminders.ReminderConstants
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `app name is MAXIMUM`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("MAXIMUM", context.getString(R.string.app_name))
    }

    @Test
    fun `google services resources match applicationId and firebase initializes safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("com.aistudio.maximum.kqvzrx", context.packageName)

        com.example.ai.AppCheckStatusHolder.reset()
        val diagnostics = com.example.ai.diagnoseFirebaseConfig(context)
        val initialized = com.example.ai.ensureFirebaseInitialized(context)

        if (diagnostics.hasGoogleAppId && diagnostics.hasGoogleApiKey) {
            assertTrue("Expected project_id resource from app/google-services.json", diagnostics.hasProjectId)
            assertEquals("gen-lang-client-0235349105", diagnostics.projectId)
            assertTrue("Expected FirebaseApp to initialize safely", initialized)
            assertTrue(com.example.ai.isFirebaseConfigured(context))
        } else {
            assertFalse("Expected false when google-services.json is absent in CI", initialized)
            assertFalse(com.example.ai.isFirebaseConfigured(context))
            val error = com.example.ai.AppCheckStatusHolder.lastError.orEmpty()
            assertTrue(error.startsWith("FIREBASE_NOT_INITIALIZED"))
        }

        // Verify explicit FirebaseOptions initialization works independently of google-services.json
        val testOptions = com.google.firebase.FirebaseOptions.Builder()
            .setApplicationId("1:1234567890:android:abcdef123456")
            .setApiKey("AIzaSyTestKeyForUnitVerificationOnly12345")
            .setProjectId("test-project-id")
            .build()
        val namedApp = com.google.firebase.FirebaseApp.initializeApp(context, testOptions, "unit-test-app")
        try {
            assertEquals("unit-test-app", namedApp.name)
        } finally {
            namedApp.delete()
        }
    }

    @Test
    fun `room migration 2 to 3 preserves all existing user data non destructively`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_v2_to_v3_test_${System.nanoTime()}.db"
        context.deleteDatabase(dbName)

        val sqliteFile = context.getDatabasePath(dbName)
        sqliteFile.parentFile?.mkdirs()
        val legacyDb = SQLiteDatabase.openOrCreateDatabase(sqliteFile, null)
        legacyDb.execSQL("PRAGMA user_version = 2;")
        legacyDb.execSQL(
            """
            CREATE TABLE IF NOT EXISTS tasks (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                notes TEXT NOT NULL,
                domain TEXT NOT NULL,
                scheduledDate TEXT NOT NULL,
                scheduledTime TEXT,
                isMostImportant INTEGER NOT NULL,
                isCompleted INTEGER NOT NULL,
                completedAt INTEGER,
                isRecurring INTEGER NOT NULL,
                sortOrder INTEGER NOT NULL,
                reminderTime TEXT,
                createdAt INTEGER NOT NULL,
                dailyThreeSlot TEXT NOT NULL,
                priority TEXT NOT NULL,
                estimatedMinutes INTEGER NOT NULL,
                deadlineDate TEXT,
                goalId INTEGER,
                isMinimumDayAction INTEGER NOT NULL
            )
            """.trimIndent()
        )
        legacyDb.execSQL(
            """
            CREATE TABLE IF NOT EXISTS goals (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                description TEXT NOT NULL,
                horizon TEXT NOT NULL,
                domain TEXT NOT NULL,
                deadlineDate TEXT,
                isCompleted INTEGER NOT NULL,
                completedAt INTEGER,
                createdAt INTEGER NOT NULL,
                priority TEXT NOT NULL,
                status TEXT NOT NULL,
                notes TEXT NOT NULL
            )
            """.trimIndent()
        )
        legacyDb.execSQL("CREATE TABLE IF NOT EXISTS goal_steps (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, goalId INTEGER NOT NULL, title TEXT NOT NULL, isCompleted INTEGER NOT NULL, sortOrder INTEGER NOT NULL, FOREIGN KEY(goalId) REFERENCES goals(id) ON DELETE CASCADE)")
        legacyDb.execSQL("CREATE INDEX IF NOT EXISTS index_goal_steps_goalId ON goal_steps(goalId)")
        legacyDb.execSQL("CREATE TABLE IF NOT EXISTS habits (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, domain TEXT NOT NULL, cueOrNote TEXT NOT NULL, targetPerWeek INTEGER NOT NULL, isActive INTEGER NOT NULL, createdAt INTEGER NOT NULL, frequencyType TEXT NOT NULL, reminderEnabled INTEGER NOT NULL, reminderHour INTEGER NOT NULL, reminderMinute INTEGER NOT NULL)")
        legacyDb.execSQL("CREATE TABLE IF NOT EXISTS habit_logs (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, habitId INTEGER NOT NULL, date TEXT NOT NULL, completed INTEGER NOT NULL, FOREIGN KEY(habitId) REFERENCES habits(id) ON DELETE CASCADE)")
        legacyDb.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_habit_logs_habitId_date ON habit_logs(habitId, date)")
        legacyDb.execSQL("CREATE TABLE IF NOT EXISTS daily_checkins (date TEXT NOT NULL PRIMARY KEY, energyLevel INTEGER NOT NULL, moodState TEXT NOT NULL, mainFocus TEXT NOT NULL, obstacleNote TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
        legacyDb.execSQL("CREATE TABLE IF NOT EXISTS memory_items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, category TEXT NOT NULL, content TEXT NOT NULL, isUserConfirmed INTEGER NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, sourceType TEXT NOT NULL)")
        legacyDb.execSQL("CREATE TABLE IF NOT EXISTS summaries (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, type TEXT NOT NULL, periodKey TEXT NOT NULL, doneSummary TEXT NOT NULL, progressSummary TEXT NOT NULL, missedSummary TEXT NOT NULL, learnedInsight TEXT NOT NULL, tomorrowChange TEXT NOT NULL, createdAt INTEGER NOT NULL, obstaclesSummary TEXT NOT NULL, repeatingPatterns TEXT NOT NULL, nextWeekPriorities TEXT NOT NULL)")
        legacyDb.execSQL("CREATE TABLE IF NOT EXISTS chat_messages (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, role TEXT NOT NULL, text TEXT NOT NULL, timestamp INTEGER NOT NULL, pendingActionsJson TEXT, actionsResolved INTEGER NOT NULL, coachMode TEXT NOT NULL)")
        legacyDb.execSQL("CREATE TABLE IF NOT EXISTS journal_entries (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, content TEXT NOT NULL, mood TEXT NOT NULL, tags TEXT NOT NULL, promptUsed TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
        legacyDb.execSQL("CREATE TABLE IF NOT EXISTS challenges (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, description TEXT NOT NULL, domain TEXT NOT NULL, durationDays INTEGER NOT NULL, startDate TEXT NOT NULL, completedDatesCsv TEXT NOT NULL, status TEXT NOT NULL, isCoachProposed INTEGER NOT NULL, createdAt INTEGER NOT NULL)")
        legacyDb.execSQL("CREATE TABLE IF NOT EXISTS focus_sessions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, taskId INTEGER, taskTitle TEXT NOT NULL, plannedMinutes INTEGER NOT NULL, actualMinutes INTEGER NOT NULL, isBreak INTEGER NOT NULL, completed INTEGER NOT NULL, startedAt INTEGER NOT NULL, endedAt INTEGER NOT NULL)")
        legacyDb.execSQL("CREATE TABLE IF NOT EXISTS domain_notes (domain TEXT NOT NULL PRIMARY KEY, note TEXT NOT NULL, updatedAt INTEGER NOT NULL)")

        legacyDb.execSQL("INSERT INTO tasks (title, notes, domain, scheduledDate, scheduledTime, isMostImportant, isCompleted, completedAt, isRecurring, sortOrder, reminderTime, createdAt, dailyThreeSlot, priority, estimatedMinutes, deadlineDate, goalId, isMinimumDayAction) VALUES ('משימה ותיקה', 'הערה', 'CAREER_MONEY', '2026-12-08', '10:00', 1, 1, 123456, 0, 0, NULL, 1000, 'FUTURE', 'HIGH', 30, NULL, NULL, 0)")
        legacyDb.execSQL("INSERT INTO goals (title, description, horizon, domain, deadlineDate, isCompleted, completedAt, createdAt, priority, status, notes) VALUES ('מטרה ותיקה', 'תיאור', 'SHORT', 'CAREER_MONEY', NULL, 0, NULL, 1000, 'HIGH', 'ACTIVE', '')")
        legacyDb.execSQL("INSERT INTO habits (title, domain, cueOrNote, targetPerWeek, isActive, createdAt, frequencyType, reminderEnabled, reminderHour, reminderMinute) VALUES ('הרגל ותיק', 'BODY_ENERGY', '', 5, 1, 1000, 'WEEKLY', 0, 19, 0)")
        legacyDb.execSQL("INSERT INTO challenges (title, description, domain, durationDays, startDate, completedDatesCsv, status, isCoachProposed, createdAt) VALUES ('אתגר ותיק', 'תיאור', 'SELF_MASTERY', 7, '2026-12-01', '', 'ACTIVE', 0, 1000)")
        legacyDb.close()

        val upgradedDb = Room.databaseBuilder(context, MaximumDatabase::class.java, dbName)
            .addMigrations(MaximumDatabase.MIGRATION_1_2, MaximumDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = MaximumRepository(upgradedDb)
            val tasks = repo.getAllTasksOnce()
            assertEquals(1, tasks.size)
            assertEquals("משימה ותיקה", tasks.first().title)
            assertEquals(TaskStatus.COMPLETED, tasks.first().resolvedStatus)

            val goals = repo.getAllGoalsOnce()
            assertEquals(1, goals.size)
            assertEquals(GoalLevel.GOAL.name, goals.first().level)

            repo.addPersonalReminder("בדיקת ערב", "תזכורת", 20, 30)
            assertEquals(1, repo.getAllPersonalRemindersOnce().size)
        } finally {
            upgradedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `full v2 repository crud daily3 review hierarchy challenges and backup v3 roundtrip`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MaximumDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = MaximumRepository(db)
            val today = repo.todayKey()

            // 1. Tasks, Daily 3, Cancel & Move to Undated with status history
            val t1 = repo.addTask(
                title = "לימוד 20 דקות",
                domain = GrowthDomain.LEARNING_GROWTH,
                dailyThreeSlot = DailyThreeSlot.FUTURE,
                isMostImportant = true
            )
            val t2 = repo.addTask(
                title = "לימוד אלגוריתמים 30 דקות",
                domain = GrowthDomain.LEARNING_GROWTH,
                dailyThreeSlot = DailyThreeSlot.FUTURE
            )
            val tasks = repo.getAllTasksOnce()
            assertEquals(2, tasks.size)
            assertEquals(DailyThreeSlot.NONE.name, tasks.first { it.id == t1 }.dailyThreeSlot)
            assertEquals(DailyThreeSlot.FUTURE.name, tasks.first { it.id == t2 }.dailyThreeSlot)

            val task1 = tasks.first { it.id == t1 }
            repo.cancelTask(task1, "נדחה להמשך השבוע")
            assertEquals(TaskStatus.CANCELLED.name, repo.getAllTasksOnce().first { it.id == t1 }.status)
            repo.moveTaskToUndated(tasks.first { it.id == t2 })
            val movedTask = repo.getAllTasksOnce().first { it.id == t2 }
            assertEquals("", movedTask.scheduledDate)
            assertEquals(TaskStatus.OPEN.name, movedTask.status)

            // 2. Goal Hierarchy (Super Goal -> Goal), Manual Progress Logs & Safe Unlink Delete
            val superGoalId = repo.addGoal(
                title = "שדרוג קריירה",
                description = "יעד על לשנה הקרובה",
                horizon = GoalHorizon.LONG,
                domain = GrowthDomain.CAREER_MONEY,
                deadlineDate = "2027-06-30",
                level = GoalLevel.SUPER_GOAL
            )
            val childGoalId = repo.addGoal(
                title = "סיום פרויקט אישי",
                description = "בצעדים קטנים",
                horizon = GoalHorizon.SHORT,
                domain = GrowthDomain.CAREER_MONEY,
                deadlineDate = "2026-12-31",
                level = GoalLevel.GOAL,
                parentGoalId = superGoalId,
                successMetric = "אפליקציה מוכנה להורדה"
            )
            repo.addGoalStep(childGoalId, "הגדרת משימה ראשונה")
            val childGoal = repo.getAllGoalsOnce().first { it.id == childGoalId }
            repo.logManualGoalProgress(childGoal, 65, "התקדמות משמעותית")
            assertEquals(65, repo.getAllGoalsOnce().first { it.id == childGoalId }.manualProgressPercent)

            repo.deleteGoal(superGoalId)
            val unlinkedChild = repo.getAllGoalsOnce().first { it.id == childGoalId }
            assertNull(unlinkedChild.parentGoalId)

            // 3. Challenges + Deduplicated Schedule Integration
            val challengeId = repo.addChallenge(
                title = "7 ימי הליכה",
                description = "20 דקות ביום",
                domain = GrowthDomain.BODY_ENERGY,
                durationDays = 7,
                startDate = today,
                status = ChallengeStatus.ACTIVE,
                isCoachProposed = false,
                category = ChallengeCategory.FITNESS,
                dailyTaskTitle = "הליכת בוקר 20 דקות"
            )
            val challenge = repo.getAllChallengesOnce().first { it.id == challengeId }
            assertTrue(repo.integrateChallengeTaskForDate(challenge, today))
            assertFalse(repo.integrateChallengeTaskForDate(challenge, today))
            assertEquals(1, repo.getAllTasksOnce().count { it.challengeId == challengeId })

            repo.toggleChallengeDay(challenge, today)
            assertTrue(repo.getAllChallengesOnce().first().completedDatesCsv.contains(today))

            // 4. Journal, Focus, Domain Notes & Personal Reminders
            repo.addJournalEntry("מחשבת ערב", "התקדמתי טוב היום", "בהיר", "פוקוס", "מה הלך טוב היום?")
            repo.logFocusSession(t1, "לימוד 20 דקות", 25, 25, isBreak = false, completed = true, startedAt = 1000L)
            repo.saveDomainNote(GrowthDomain.CAREER_MONEY, "ממוקד בלמידה")
            val reminderId = repo.addPersonalReminder("כתיבת סיכום", "לפני שינה", 21, 0)
            assertEquals(1, repo.getAllPersonalRemindersOnce().size)
            val reminder = repo.getAllPersonalRemindersOnce().first { it.id == reminderId }
            repo.updatePersonalReminder(reminder.copy(isEnabled = false))
            assertFalse(repo.getAllPersonalRemindersOnce().first().isEnabled)

            // 5. Memory separation (Hypothesis -> Approved Insight)
            repo.addMemoryItem(MemoryCategory.COACH_HYPOTHESIS, "נוטה לדחות כשעייף")
            val hypothesis = repo.getAllMemoryItemsOnce().first()
            assertFalse(hypothesis.isUserConfirmed)
            assertEquals(MemorySource.AI_HYPOTHESIS.name, hypothesis.sourceType)
            repo.promoteHypothesisToInsight(hypothesis)
            val promoted = repo.getAllMemoryItemsOnce().first()
            assertEquals(MemoryCategory.APPROVED_INSIGHT.name, promoted.category)
            assertTrue(promoted.isUserConfirmed)

            // 6. Chat message + ProposedAction JSON
            val action = ProposedAction(
                id = "a1",
                type = ProposedActionType.CREATE_DAILY_3,
                title = "הליכה של 15 דקות",
                domain = GrowthDomain.BODY_ENERGY.name,
                dailyThreeSlot = DailyThreeSlot.SELF.name
            )
            val encoded = ProposedActionJson.encode(listOf(action))
            repo.insertChatMessage(
                ChatMessageEntity(role = "model", text = "הנה הצעה", pendingActionsJson = encoded)
            )

            // 7. Backup Inspection & Full v3 Export/Import Roundtrip
            val backupJson = repo.exportBackupJson("דניאל", "מפתח אנדרואיד")
            val preview = repo.inspectBackupJson(backupJson)
            assertEquals(3, preview.version)
            assertEquals(3, preview.tasksCount)
            assertEquals(1, preview.journalCount)
            assertEquals(1, preview.challengesCount)

            repo.clearAllData()
            assertTrue(repo.getAllTasksOnce().isEmpty())
            val (restoredName, restoredSummary) = repo.importBackupJson(backupJson)
            assertEquals("דניאל", restoredName)
            assertEquals("מפתח אנדרואיד", restoredSummary)
            assertEquals(3, repo.getAllTasksOnce().size)
            assertEquals(1, repo.getAllGoalsOnce().size)
            assertEquals(1, repo.getAllJournalEntriesOnce().size)
            assertEquals(1, repo.getAllChallengesOnce().size)
            assertEquals(1, repo.getAllFocusSessionsOnce().size)
            assertEquals(1, repo.getAllDomainNotesOnce().size)
            assertEquals(1, repo.getAllPersonalRemindersOnce().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `inspectBackupJson rejects invalid backup payload`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MaximumDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = MaximumRepository(db)
            try {
                repo.inspectBackupJson("{ \"not_a_backup\": true }")
                fail("Expected IllegalArgumentException for invalid backup JSON")
            } catch (_: IllegalArgumentException) {
                // expected
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun `parseCoachTurnJson extracts new action types cleanly`() {
        val raw = """
            {
              "reply": "עדכנתי עבורך הצעה מסודרת ל-Daily 3 ולאתגר.",
              "proposedActions": [
                {
                  "type": "CREATE_DAILY_3",
                  "title": "עבודה של 30 דקות על תיק העבודות",
                  "domain": "CAREER_MONEY",
                  "dailyThreeSlot": "FUTURE"
                },
                {
                  "type": "START_CHALLENGE",
                  "title": "שבוע בלי רשתות לפני 10:00",
                  "domain": "SELF_MASTERY",
                  "durationDays": 7
                },
                {
                  "type": "START_FOCUS",
                  "title": "סשן עבודה עמוקה",
                  "durationMinutes": 25
                }
              ]
            }
        """.trimIndent()

        val result = com.example.ai.MaximumAiService.parseCoachTurnJson(raw)
        assertEquals("עדכנתי עבורך הצעה מסודרת ל-Daily 3 ולאתגר.", result.reply)
        assertEquals(3, result.proposedActions.size)
        assertEquals(ProposedActionType.CREATE_DAILY_3, result.proposedActions[0].type)
        assertEquals("FUTURE", result.proposedActions[0].dailyThreeSlot)
        assertEquals(ProposedActionType.START_CHALLENGE, result.proposedActions[1].type)
        assertEquals(7, result.proposedActions[1].durationDays)
        assertEquals(ProposedActionType.START_FOCUS, result.proposedActions[2].type)
        assertEquals(25, result.proposedActions[2].durationMinutes)
    }

    @Test
    fun `reminder worker succeeds cleanly`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val worker = TestListenableWorkerBuilder<MaximumReminderWorker>(context)
            .setInputData(
                workDataOf(
                    ReminderConstants.EXTRA_TYPE to ReminderConstants.TYPE_FOCUS_DONE,
                    ReminderConstants.EXTRA_TITLE to "סשן המיקוד הושלם",
                    ReminderConstants.EXTRA_BODY to "25 דקות הושלמו"
                )
            )
            .build()
        val result = worker.doWork()
        assertEquals(ListenableWorker.Result.success(), result)
    }
}

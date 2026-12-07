package com.example

import android.content.Context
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
import com.example.data.model.ChallengeStatus
import com.example.data.model.DailyThreeSlot
import com.example.data.model.GoalHorizon
import com.example.data.model.GrowthDomain
import com.example.data.model.MemoryCategory
import com.example.data.model.MemorySource
import com.example.data.repository.MaximumRepository
import com.example.reminders.MaximumReminderWorker
import com.example.reminders.ReminderConstants
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun `full v2 repository crud daily3 challenges journal focus and backup roundtrip`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MaximumDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = MaximumRepository(db)
            val today = repo.todayKey()

            // 1. Tasks & Daily 3 unique slot enforcement
            val t1 = repo.addTask(
                title = "לימוד 20 דקות",
                domain = GrowthDomain.LEARNING_GROWTH,
                dailyThreeSlot = DailyThreeSlot.FUTURE,
                isMostImportant = true
            )
            // Replacing FUTURE slot clears previous slot on same date
            repo.addTask(
                title = "לימוד אלגוריתמים 30 דקות",
                domain = GrowthDomain.LEARNING_GROWTH,
                dailyThreeSlot = DailyThreeSlot.FUTURE
            )
            val tasks = repo.getAllTasksOnce()
            assertEquals(2, tasks.size)
            assertEquals(DailyThreeSlot.NONE.name, tasks.first { it.id == t1 }.dailyThreeSlot)
            assertEquals(DailyThreeSlot.FUTURE.name, tasks.first { it.id != t1 }.dailyThreeSlot)

            // 2. Goals & Steps
            val goalId = repo.addGoal(
                title = "סיום פרויקט אישי",
                description = "בצעדים קטנים",
                horizon = GoalHorizon.SHORT,
                domain = GrowthDomain.CAREER_MONEY,
                deadlineDate = "2026-12-31"
            )
            repo.addGoalStep(goalId, "הגדרת משימה ראשונה")
            assertEquals(1, repo.getAllGoalsOnce().size)
            assertEquals(1, repo.getAllGoalStepsOnce().size)

            // 3. Challenges
            repo.addChallenge(
                title = "7 ימי הליכה",
                description = "20 דקות ביום",
                domain = GrowthDomain.BODY_ENERGY,
                durationDays = 7,
                startDate = today,
                status = ChallengeStatus.ACTIVE,
                isCoachProposed = false
            )
            val challenge = repo.getAllChallengesOnce().first()
            repo.toggleChallengeDay(challenge, today)
            assertTrue(repo.getAllChallengesOnce().first().completedDatesCsv.contains(today))

            // 4. Journal & Focus & Domain Notes
            repo.addJournalEntry("מחשבת ערב", "התקדמתי טוב היום", "בהיר", "פוקוס", "מה הלך טוב היום?")
            repo.logFocusSession(t1, "לימוד 20 דקות", 25, 25, isBreak = false, completed = true, startedAt = 1000L)
            repo.saveDomainNote(GrowthDomain.CAREER_MONEY, "ממוקד בלמידה")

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

            // 7. Backup Inspection & Full v2 Export/Import Roundtrip
            val backupJson = repo.exportBackupJson("דניאל", "מפתח אנדרואיד")
            val preview = repo.inspectBackupJson(backupJson)
            assertEquals(2, preview.version)
            assertEquals(2, preview.tasksCount)
            assertEquals(1, preview.journalCount)
            assertEquals(1, preview.challengesCount)

            repo.clearAllData()
            assertTrue(repo.getAllTasksOnce().isEmpty())
            val (restoredName, restoredSummary) = repo.importBackupJson(backupJson)
            assertEquals("דניאל", restoredName)
            assertEquals("מפתח אנדרואיד", restoredSummary)
            assertEquals(2, repo.getAllTasksOnce().size)
            assertEquals(1, repo.getAllGoalsOnce().size)
            assertEquals(1, repo.getAllJournalEntriesOnce().size)
            assertEquals(1, repo.getAllChallengesOnce().size)
            assertEquals(1, repo.getAllFocusSessionsOnce().size)
            assertEquals(1, repo.getAllDomainNotesOnce().size)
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

package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.ProposedAction
import com.example.ai.ProposedActionJson
import com.example.ai.ProposedActionType
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MaximumDatabase
import com.example.data.model.GoalHorizon
import com.example.data.model.GrowthDomain
import com.example.data.model.MemoryCategory
import com.example.data.repository.MaximumRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name is MAXIMUM`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("MAXIMUM", context.getString(R.string.app_name))
    }

    @Test
    fun `tasks goals habits memory and backup roundtrip work locally`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MaximumDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = MaximumRepository(db)

            // 1. Tasks
            val taskId = repo.addTask(
                title = "לימוד 20 דקות",
                domain = GrowthDomain.LEARNING_GROWTH,
                isMostImportant = true
            )
            var tasks = repo.getAllTasksOnce()
            assertEquals(1, tasks.size)
            assertTrue(tasks.first().isMostImportant)
            repo.toggleTaskCompleted(tasks.first())
            tasks = repo.getAllTasksOnce()
            assertTrue(tasks.first().isCompleted)
            repo.postponeTaskToDate(tasks.first(), repo.tomorrowKey())
            assertFalse(repo.getAllTasksOnce().first().isCompleted)
            assertEquals(repo.tomorrowKey(), repo.getAllTasksOnce().first().scheduledDate)
            assertEquals(taskId, tasks.first().id)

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

            // 3. Memory separation (Hypothesis -> Approved Insight)
            repo.addMemoryItem(MemoryCategory.COACH_HYPOTHESIS, "נוטה לדחות כשעייף")
            val hypothesis = repo.getAllMemoryItemsOnce().first()
            assertFalse(hypothesis.isUserConfirmed)
            repo.promoteHypothesisToInsight(hypothesis)
            val promoted = repo.getAllMemoryItemsOnce().first()
            assertEquals(MemoryCategory.APPROVED_INSIGHT.name, promoted.category)
            assertTrue(promoted.isUserConfirmed)

            // 4. Chat message + ProposedAction JSON
            val action = ProposedAction(
                id = "a1",
                type = ProposedActionType.CREATE_TASK,
                title = "הליכה של 15 דקות",
                domain = GrowthDomain.BODY_ENERGY.name
            )
            val encoded = ProposedActionJson.encode(listOf(action))
            repo.insertChatMessage(
                ChatMessageEntity(role = "model", text = "הנה הצעה", pendingActionsJson = encoded)
            )
            val decoded = ProposedActionJson.decode(encoded)
            assertEquals(1, decoded.size)
            assertEquals("הליכה של 15 דקות", decoded.first().title)

            // 5. Full Backup Export & Restore
            val backupJson = repo.exportBackupJson("דניאל")
            repo.clearAllData()
            assertTrue(repo.getAllTasksOnce().isEmpty())
            val restoredName = repo.importBackupJson(backupJson)
            assertEquals("דניאל", restoredName)
            assertEquals(1, repo.getAllTasksOnce().size)
            assertEquals(1, repo.getAllGoalsOnce().size)
            assertEquals(1, repo.getAllMemoryItemsOnce().size)
            assertEquals(1, repo.getAllMessagesOnce().size)
        } finally {
            db.close()
        }
    }
}

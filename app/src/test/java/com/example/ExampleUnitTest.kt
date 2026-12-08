package com.example

import com.example.ai.MaximumAiService
import com.example.ai.OfflineCoachFallback
import com.example.ai.ProposedActionType
import com.example.data.analytics.AnalyticsEngine
import com.example.data.analytics.PerformanceDimension
import com.example.data.local.ChallengeEntity
import com.example.data.local.DailyCheckInEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.GoalEntity
import com.example.data.local.GoalStepEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.TaskEntity
import com.example.data.model.ChallengeLibrary
import com.example.data.model.ChallengeStatus
import com.example.data.model.CoachMode
import com.example.data.model.DailyThreeSlot
import com.example.data.model.GoalHorizon
import com.example.data.model.GoalLevel
import com.example.data.model.GoalProgressMode
import com.example.data.model.GrowthDomain
import com.example.data.model.MemoryCategory
import com.example.data.model.NaturalLanguageTaskParser
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.reminders.QuietHoursPolicy
import com.example.reminders.ReminderScheduler
import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun growthDomains_andCoachModes_coverAllRequiredAreas() {
        assertEquals(6, GrowthDomain.entries.size)
        assertEquals(GrowthDomain.SELF_MASTERY, GrowthDomain.fromKey("שליטה עצמית"))
        assertEquals(GrowthDomain.LEARNING_GROWTH, GrowthDomain.fromKey("LEARNING_GROWTH"))
        assertEquals(GrowthDomain.BODY_ENERGY, GrowthDomain.fromKey("גוף ואנרגיה"))
        assertEquals(GrowthDomain.CAREER_MONEY, GrowthDomain.fromKey("קריירה וכסף"))
        assertEquals(GrowthDomain.RELATIONSHIPS, GrowthDomain.fromKey("מערכות יחסים"))
        assertEquals(GrowthDomain.IDENTITY_MEANING, GrowthDomain.fromKey("זהות ומשמעות"))

        assertEquals(5, CoachMode.entries.size)
        assertEquals(3, DailyThreeSlot.activeSlots.size)
        assertEquals(8, ChallengeLibrary.presets.size)
    }

    @Test
    fun goalHorizons_andMemoryCategories_behaveCorrectly() {
        assertEquals(GoalHorizon.SHORT, GoalHorizon.fromKey("SHORT"))
        assertEquals(GoalHorizon.MEDIUM, GoalHorizon.fromKey("טווח בינוני"))
        assertEquals(GoalHorizon.LONG, GoalHorizon.fromKey("LONG"))

        assertTrue(MemoryCategory.FACT.isUserConfirmedDefault)
        assertTrue(MemoryCategory.APPROVED_INSIGHT.isUserConfirmedDefault)
        assertFalse(MemoryCategory.COACH_HYPOTHESIS.isUserConfirmedDefault)
    }

    @Test
    fun naturalLanguageTaskParser_extractsDateTimeDurationAndDomainAccurately() {
        val baseDate = "2026-12-08"
        val parsed = NaturalLanguageTaskParser.parse(
            rawText = "לרוץ מחר ב-18:30 במשך 45 דקות",
            defaultDate = baseDate
        )
        assertEquals("2026-12-09", parsed.scheduledDate)
        assertEquals("18:30", parsed.scheduledTime)
        assertEquals(45, parsed.estimatedMinutes)
        assertEquals(GrowthDomain.BODY_ENERGY, parsed.domain)
        assertFalse(parsed.needsClarification)
        assertTrue(parsed.title.contains("לרוץ"))

        val ambiguous = NaturalLanguageTaskParser.parse(
            rawText = "שיחה עם דנה מחר ב-8",
            defaultDate = baseDate
        )
        assertEquals("2026-12-09", ambiguous.scheduledDate)
        assertEquals("20:00", ambiguous.scheduledTime)
        assertTrue(ambiguous.needsClarification)
        assertNotNull(ambiguous.clarificationQuestion)

        val empty = NaturalLanguageTaskParser.parse("   ", defaultDate = baseDate)
        assertTrue(empty.needsClarification)
    }

    @Test
    fun analyticsEngine_returnsNullOverallIndex_whenInsufficientData() {
        val report = AnalyticsEngine.calculateReport(
            tasks = emptyList(),
            goals = emptyList(),
            goalSteps = emptyList(),
            habits = emptyList(),
            habitLogs = emptyList(),
            checkIns = emptyList(),
            journalEntries = emptyList(),
            focusSessions = emptyList(),
            challenges = emptyList()
        )
        assertFalse(report.hasSufficientData)
        assertNull(report.overallIndex)
        assertEquals(6, report.dimensions.size)
        assertTrue(report.dimensions.all { !it.hasData })
        assertEquals(1, report.gamification.level)
        assertEquals(0, report.gamification.totalXp)
        assertFalse(report.weeklyComparison.hasComparisonData)
    }

    @Test
    fun analyticsEngine_calculatesSixDimensions_weeklyComparison_andXpFromRealData() {
        val today = DateUtils.todayKey()
        val lastWeekDay = DateUtils.offsetDateKey(-8, today)
        val tasks = listOf(
            TaskEntity(
                id = 1,
                title = "אימון בוקר",
                domain = GrowthDomain.BODY_ENERGY.name,
                scheduledDate = today,
                isCompleted = true,
                status = TaskStatus.COMPLETED.name,
                dailyThreeSlot = DailyThreeSlot.SELF.name,
                priority = TaskPriority.HIGH.name,
                estimatedMinutes = 30
            ),
            TaskEntity(
                id = 2,
                title = "פיתוח פרויקט",
                domain = GrowthDomain.CAREER_MONEY.name,
                scheduledDate = today,
                isCompleted = false,
                status = TaskStatus.OPEN.name,
                dailyThreeSlot = DailyThreeSlot.FUTURE.name
            ),
            TaskEntity(
                id = 3,
                title = "משימה משבוע שעבר",
                domain = GrowthDomain.LEARNING_GROWTH.name,
                scheduledDate = lastWeekDay,
                isCompleted = false,
                status = TaskStatus.OPEN.name
            )
        )
        val goals = listOf(GoalEntity(id = 10, title = "אנגלית שוטפת", domain = GrowthDomain.LEARNING_GROWTH.name))
        val steps = listOf(GoalStepEntity(id = 1, goalId = 10, title = "שיעור 1", isCompleted = true))
        val habits = listOf(HabitEntity(id = 5, title = "קריאה", domain = GrowthDomain.LEARNING_GROWTH.name))
        val habitLogs = listOf(HabitLogEntity(id = 1, habitId = 5, date = today, completed = true))
        val focusSessions = listOf(FocusSessionEntity(id = 1, plannedMinutes = 25, actualMinutes = 25, completed = true))
        val journal = listOf(JournalEntryEntity(id = 1, title = "רפלקציה", content = "היה יום ממוקד"))
        val challenges = listOf(ChallengeEntity(id = 1, title = "7 ימי מיקוד", startDate = today, status = ChallengeStatus.COMPLETED.name))

        val report = AnalyticsEngine.calculateReport(
            tasks = tasks,
            goals = goals,
            goalSteps = steps,
            habits = habits,
            habitLogs = habitLogs,
            checkIns = listOf(DailyCheckInEntity(date = today, energyLevel = 4, moodState = "ממוקד")),
            journalEntries = journal,
            focusSessions = focusSessions,
            challenges = challenges,
            todayKey = today
        )

        assertTrue(report.hasSufficientData)
        assertNotNull(report.overallIndex)
        assertTrue(report.weeklyComparison.hasComparisonData)
        assertEquals(1, report.weeklyComparison.thisWeekCompletedTasks)
        assertEquals(2, report.weeklyComparison.thisWeekTotalTasks)
        assertEquals(50, report.weeklyComparison.thisWeekCompletionRate)
        assertEquals(0, report.weeklyComparison.prevWeekCompletionRate)
        assertEquals(50, report.weeklyComparison.weekOverWeekDeltaPercent)
        assertTrue(report.gamification.totalXp > 0)
        assertTrue(report.gamification.achievements.first { it.id == "first_step" }.unlocked)
    }

    @Test
    fun computeGoalProgress_supportsAutoMilestonesManualAndSuperGoals() {
        val superGoal = GoalEntity(
            id = 1,
            title = "שליטה באנגלית ובקריירה",
            level = GoalLevel.SUPER_GOAL.name,
            progressMode = GoalProgressMode.AUTO.name
        )
        val childManual = GoalEntity(
            id = 2,
            title = "קריאת ספרים",
            level = GoalLevel.GOAL.name,
            parentGoalId = 1L,
            progressMode = GoalProgressMode.MANUAL.name,
            manualProgressPercent = 80
        )
        val childAuto = GoalEntity(
            id = 3,
            title = "שיעורי אנגלית",
            level = GoalLevel.GOAL.name,
            parentGoalId = 1L,
            progressMode = GoalProgressMode.AUTO.name
        )
        val steps = listOf(
            GoalStepEntity(id = 1, goalId = 3, title = "צעד 1", isCompleted = true),
            GoalStepEntity(id = 2, goalId = 3, title = "צעד 2", isCompleted = false)
        )
        val allGoals = listOf(superGoal, childManual, childAuto)

        val (manualPct, _) = AnalyticsEngine.computeGoalProgress(childManual, steps, emptyList(), allGoals)
        assertEquals(80, manualPct)

        val (autoPct, _) = AnalyticsEngine.computeGoalProgress(childAuto, steps, emptyList(), allGoals)
        assertEquals(50, autoPct)

        val (superPct, _) = AnalyticsEngine.computeGoalProgress(superGoal, steps, emptyList(), allGoals)
        assertEquals(65, superPct)
    }

    @Test
    fun offlineCoachFallback_providesUsefulResetGuidanceWithoutNetwork() {
        val today = DateUtils.todayKey()
        val tasks = listOf(TaskEntity(id = 1, title = "סידור מסמכים", scheduledDate = today))
        val res = OfflineCoachFallback.buildGuidance(
            mode = CoachMode.RESET,
            userMessage = "אני עייף היום",
            todayTasks = tasks,
            todayCheckIn = null,
            activeGoals = emptyList()
        )
        assertTrue(res.reply.contains("מצב מקומי"))
        assertEquals(1, res.proposedActions.size)
        assertEquals(ProposedActionType.START_FOCUS, res.proposedActions.first().type)
    }

    @Test
    fun quietHoursPolicy_andNextOccurrenceDelay_handleOvernightWindow() {
        assertTrue(
            QuietHoursPolicy.isWithinQuietHours(
                currentHour = 23, currentMinute = 15, quietEnabled = true,
                startHour = 22, startMinute = 30, endHour = 7, endMinute = 0
            )
        )
        assertTrue(
            QuietHoursPolicy.isWithinQuietHours(
                currentHour = 6, currentMinute = 45, quietEnabled = true,
                startHour = 22, startMinute = 30, endHour = 7, endMinute = 0
            )
        )
        assertFalse(
            QuietHoursPolicy.isWithinQuietHours(
                currentHour = 14, currentMinute = 0, quietEnabled = true,
                startHour = 22, startMinute = 30, endHour = 7, endMinute = 0
            )
        )
        val fixedNow = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 7, 8, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        val delay = ReminderScheduler.computeDelayUntilNextOccurrence(hour = 8, minute = 30, nowMillis = fixedNow)
        assertEquals(30L * 60L * 1000L, delay)
    }

    @Test
    fun formatAiError_mapsFirebaseAppCheckQuotaAndNetworkErrorsClearly() {
        com.example.ai.AppCheckStatusHolder.reset()
        try {
            val missingMsg = MaximumAiService.formatAiError(
                IllegalStateException("Default FirebaseApp is not initialized"),
                firebaseInitialized = false
            )
            assertTrue(missingMsg.contains("FIREBASE_NOT_INITIALIZED"))
            assertTrue(missingMsg.contains("google-services.json"))

            val appCheckMsg = MaximumAiService.formatAiError(
                RuntimeException("HTTP 403 App Check token is invalid"),
                firebaseInitialized = true
            )
            assertTrue(appCheckMsg.contains("HTTP 403 / APP_CHECK"))

            val quotaMsg = MaximumAiService.formatAiError(
                RuntimeException("429 RESOURCE_EXHAUSTED quota exceeded"),
                firebaseInitialized = true
            )
            assertTrue(quotaMsg.contains("HTTP 429 / QUOTA_EXCEEDED"))

            val networkMsg = MaximumAiService.formatAiError(
                java.net.UnknownHostException("firebasevertexai.googleapis.com"),
                firebaseInitialized = true
            )
            assertTrue(networkMsg.contains("NETWORK_ERROR"))

            val notFoundMsg = MaximumAiService.formatAiError(
                RuntimeException("404 NOT_FOUND model not found"),
                firebaseInitialized = true
            )
            assertTrue(notFoundMsg.contains("HTTP 404 / NOT_FOUND"))

            val nestedCauseMsg = MaximumAiService.formatAiError(
                IllegalStateException("Request failed", RuntimeException("Error returned from API. code: 403 body: App attestation failed")),
                firebaseInitialized = true
            )
            assertTrue(nestedCauseMsg.contains("HTTP 403 / APP_CHECK"))
            assertTrue(nestedCauseMsg.contains("App attestation failed"))

            val disabledMsg = MaximumAiService.formatAiError(
                RuntimeException("Firebase AI API has not been used in project gen-lang-client-0235349105"),
                firebaseInitialized = true
            )
            assertTrue(disabledMsg.contains("SERVICE_DISABLED"))

            val invalidKeyMsg = MaximumAiService.formatAiError(
                RuntimeException("API key not valid"),
                firebaseInitialized = true
            )
            assertTrue(invalidKeyMsg.contains("INVALID_API_KEY"))

            assertEquals("gemini-4-hydrogen", MaximumAiService.PRIMARY_MODEL)
            assertEquals("gemini-3.5-flash-lite", MaximumAiService.FALLBACK_MODEL)
        } finally {
            com.example.ai.AppCheckStatusHolder.reset()
        }
    }
}

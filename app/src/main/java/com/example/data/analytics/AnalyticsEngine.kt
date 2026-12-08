package com.example.data.analytics

import com.example.data.local.ChallengeEntity
import com.example.data.local.DailyCheckInEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.GoalEntity
import com.example.data.local.GoalStepEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.TaskEntity
import com.example.data.model.ChallengeStatus
import com.example.data.model.DailyThreeSlot
import com.example.data.model.GoalProgressMode
import com.example.data.model.GrowthDomain
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.util.DateUtils
import kotlin.math.roundToInt

enum class PerformanceDimension(
    val titleHe: String,
    val descriptionHe: String
) {
    CONSISTENCY("עקביות", "תדירות הופעה ופעילות יומית לאורך זמן"),
    EXECUTION("ביצוע", "השלמה בפועל של משימות שתוכננו"),
    SELF_TRUST("אמון עצמי", "עמידה בהתחייבויות מציאותיות שהבטחת לעצמך (Daily 3 ויעדים מרכזיים)"),
    GROWTH("צמיחה", "התקדמות באבני דרך של מטרות, מיקוד ורפלקציה"),
    BALANCE("איזון", "חלוקת תשומת לב בין ששת תחומי החיים"),
    RECOVERY("התאוששות", "חזרה לתנועה אחרי ימים קשים או פערים בלי גישת הכל-או-כלום")
}

data class DimensionMetric(
    val dimension: PerformanceDimension,
    val score: Int,
    val hasData: Boolean,
    val detailHe: String
)

data class DomainAnalytics(
    val domain: GrowthDomain,
    val progress: Float,
    val completedCount: Int,
    val activeGoalsCount: Int,
    val recentActivityHe: String
)

data class AchievementItem(
    val id: String,
    val titleHe: String,
    val descriptionHe: String,
    val unlocked: Boolean
)

data class GamificationSnapshot(
    val totalXp: Int,
    val level: Int,
    val xpInLevel: Int,
    val xpForNextLevel: Int,
    val levelTitleHe: String,
    val currentStreak: Int,
    val bestStreak: Int,
    val streakDefinitionHe: String,
    val totalFocusMinutes: Int,
    val completedTasksTotal: Int,
    val completedMilestonesTotal: Int,
    val journalEntriesTotal: Int,
    val achievements: List<AchievementItem>
)

data class WeeklyComparisonMetrics(
    val thisWeekCompletedTasks: Int,
    val thisWeekTotalTasks: Int,
    val thisWeekCompletionRate: Int,
    val prevWeekCompletedTasks: Int,
    val prevWeekTotalTasks: Int,
    val prevWeekCompletionRate: Int,
    val weekOverWeekDeltaPercent: Int,
    val thisWeekHabitChecks: Int,
    val thisWeekActivityMinutes: Int,
    val bestDayLabel: String?,
    val weakestDayLabel: String?,
    val hasComparisonData: Boolean
)

data class PerformanceReport(
    val dimensions: List<DimensionMetric>,
    val overallIndex: Int?,
    val hasSufficientData: Boolean,
    val formulaExplanationHe: String,
    val weeklySeries: List<Pair<String, Int>>,
    val monthlySeries: List<Pair<String, Int>>,
    val weeklyComparison: WeeklyComparisonMetrics,
    val domainAnalytics: Map<GrowthDomain, DomainAnalytics>,
    val positiveChangesHe: List<String>,
    val attentionAreasHe: List<String>,
    val gamification: GamificationSnapshot
)

object DailyQuoteProvider {
    private val quotes = listOf(
        "עקביות רגועה של 15 דקות ביום מנצחת התלהבות של יום אחד.",
        "בהירות נוצרת מתוך פעולה קטנה — לא מלחכות למוטיבציה מושלמת.",
        "לא מודדים רק מה הספקת היום, אלא מי אתה בוחר להפוך להיות.",
        "יום קשה לא מבטל מגמה; חזרה קטנה למחרת היא הכוח האמיתי.",
        "משימה אחת שנסגרת בשלמותה שווה יותר מעשר משימות שנפתחו במקביל.",
        "המשמעת שומר על הכיוון גם כשהאנרגיה נמוכה.",
        "פוקוס הוא היכולת להגיד לא לדבר טוב כדי להשלים את הדבר החשוב.",
        "השגרה שלך היא ההצבעה היומית שלך על העתיד שלך."
    )

    fun quoteForDate(dateKey: String = DateUtils.todayKey()): String {
        val hash = dateKey.fold(0) { acc, c -> acc * 31 + c.code }
        val idx = ((hash % quotes.size) + quotes.size) % quotes.size
        return quotes[idx]
    }
}

object AnalyticsEngine {

    fun calculateReport(
        tasks: List<TaskEntity>,
        goals: List<GoalEntity>,
        goalSteps: List<GoalStepEntity>,
        habits: List<HabitEntity>,
        habitLogs: List<HabitLogEntity>,
        checkIns: List<DailyCheckInEntity>,
        journalEntries: List<JournalEntryEntity>,
        focusSessions: List<FocusSessionEntity>,
        challenges: List<ChallengeEntity>,
        todayKey: String = DateUtils.todayKey()
    ): PerformanceReport {
        val last7 = DateUtils.lastNDaysKeys(7, todayKey)
        val prev7 = DateUtils.lastNDaysKeys(7, DateUtils.offsetDateKey(-7, todayKey))
        val last14 = DateUtils.lastNDaysKeys(14, todayKey)
        val last30 = DateUtils.lastNDaysKeys(30, todayKey)
        val last7Set = last7.toSet()
        val prev7Set = prev7.toSet()
        val last14Set = last14.toSet()
        val last30Set = last30.toSet()

        val activeTasks = tasks.filter { it.resolvedStatus != TaskStatus.CANCELLED }
        val activeDates = buildActiveDateSet(activeTasks, habitLogs, checkIns, focusSessions, journalEntries)
        val currentStreak = calculateCurrentStreak(activeDates, last30)
        val bestStreak = calculateBestStreak(activeDates)

        // 1. CONSISTENCY: active days out of 14
        val activeLast14 = last14.count { it in activeDates }
        val hasConsistencyData = activeDates.isNotEmpty()
        val consistencyScore = if (hasConsistencyData) {
            ((activeLast14.toFloat() / 14f) * 100f).roundToInt().coerceIn(0, 100)
        } else 0

        // 2. EXECUTION: completed tasks / scheduled non-cancelled tasks in last 14 days
        val recentTasks = activeTasks.filter { it.scheduledDate.isNotBlank() && it.scheduledDate in last14Set }
        val hasExecutionData = recentTasks.isNotEmpty()
        val completedRecentTasks = recentTasks.count { it.isCompleted }
        val executionScore = if (hasExecutionData) {
            ((completedRecentTasks.toFloat() / recentTasks.size) * 100f).roundToInt().coerceIn(0, 100)
        } else 0

        // 3. SELF_TRUST: Daily 3 + MIT + High-priority completion
        val commitments = activeTasks.filter {
            it.scheduledDate in last30Set &&
                (it.dailyThreeSlot != DailyThreeSlot.NONE.name || it.isMostImportant || it.priority == TaskPriority.HIGH.name)
        }
        val hasSelfTrustData = commitments.isNotEmpty()
        val completedCommitments = commitments.count { it.isCompleted }
        val selfTrustScore = if (hasSelfTrustData) {
            ((completedCommitments.toFloat() / commitments.size) * 100f).roundToInt().coerceIn(0, 100)
        } else 0

        // 4. GROWTH: milestones + focus + journal
        val completedSteps = goalSteps.count { it.isCompleted }
        val completedGoals = goals.count { it.isCompleted }
        val completedFocus = focusSessions.count { it.completed && !it.isBreak }
        val hasGrowthData = goalSteps.isNotEmpty() || goals.isNotEmpty() || focusSessions.isNotEmpty() || journalEntries.isNotEmpty()
        val growthScore = if (hasGrowthData) {
            val stepPart = if (goalSteps.isNotEmpty()) (completedSteps.toFloat() / goalSteps.size) * 50f else 0f
            val practicePart = ((completedFocus * 8 + journalEntries.size * 8 + completedGoals * 15).coerceAtMost(50)).toFloat()
            (stepPart + practicePart).roundToInt().coerceIn(0, 100)
        } else 0

        // 5. BALANCE: active domains in last 14 days out of 6
        val domainStats = buildDomainAnalytics(activeTasks, goals, goalSteps, habits, habitLogs, last14Set)
        val activeDomainsCount = domainStats.values.count { it.completedCount > 0 || it.activeGoalsCount > 0 }
        val hasBalanceData = activeDomainsCount > 0
        val balanceScore = if (hasBalanceData) {
            ((activeDomainsCount.toFloat() / GrowthDomain.entries.size) * 100f).roundToInt().coerceIn(0, 100)
        } else 0

        // 6. RECOVERY: returning within 1-2 days after gaps + minimum day completions
        val minDayCompleted = activeTasks.count { it.isMinimumDayAction && it.isCompleted }
        val recoveryMetrics = computeRecoveryScore(activeDates, last30, minDayCompleted)

        val dimensions = listOf(
            DimensionMetric(
                PerformanceDimension.CONSISTENCY,
                consistencyScore,
                hasConsistencyData,
                if (hasConsistencyData) "$activeLast14 מתוך 14 ימים פעילים" else "אין עדיין היסטוריית פעילות"
            ),
            DimensionMetric(
                PerformanceDimension.EXECUTION,
                executionScore,
                hasExecutionData,
                if (hasExecutionData) "$completedRecentTasks מתוך ${recentTasks.size} משימות בוצעו" else "לא תוכננו משימות ב-14 הימים האחרונים"
            ),
            DimensionMetric(
                PerformanceDimension.SELF_TRUST,
                selfTrustScore,
                hasSelfTrustData,
                if (hasSelfTrustData) "$completedCommitments מתוך ${commitments.size} התחייבויות מרכזיות" else "הגדר Daily 3 או משימה מרכזית כדי למדוד"
            ),
            DimensionMetric(
                PerformanceDimension.GROWTH,
                growthScore,
                hasGrowthData,
                if (hasGrowthData) "$completedSteps אבני דרך · $completedFocus סשני מיקוד · ${journalEntries.size} רשומות יומן" else "הוסף מטרות, מיקוד או יומן למדידה"
            ),
            DimensionMetric(
                PerformanceDimension.BALANCE,
                balanceScore,
                hasBalanceData,
                if (hasBalanceData) "$activeDomainsCount מתוך 6 תחומי חיים בפעילות" else "טרם נרשמה פעילות בתחומים"
            ),
            DimensionMetric(
                PerformanceDimension.RECOVERY,
                recoveryMetrics.first,
                recoveryMetrics.second,
                recoveryMetrics.third
            )
        )

        val activeDimensions = dimensions.filter { it.hasData }
        val hasSufficientData = activeDimensions.size >= 2 && (activeTasks.size + habitLogs.size + focusSessions.size) >= 2
        val overallIndex = if (hasSufficientData) {
            activeDimensions.map { it.score }.average().roundToInt().coerceIn(0, 100)
        } else null

        val completedByDate = mutableMapOf<String, Int>()
        activeTasks.filter { it.isCompleted && it.scheduledDate.isNotBlank() }.forEach { t ->
            completedByDate[t.scheduledDate] = (completedByDate[t.scheduledDate] ?: 0) + 1
        }
        habitLogs.filter { it.completed }.forEach { l ->
            completedByDate[l.date] = (completedByDate[l.date] ?: 0) + 1
        }
        focusSessions.filter { it.completed && !it.isBreak }.forEach { f ->
            val key = DateUtils.epochToDateKey(f.endedAt)
            completedByDate[key] = (completedByDate[key] ?: 0) + 1
        }

        val weeklySeries = last7.map { it to (completedByDate[it] ?: 0) }
        val monthlySeries = last30.map { it to (completedByDate[it] ?: 0) }

        val thisWeekTasks = activeTasks.filter { it.scheduledDate in last7Set }
        val thisWeekCompleted = thisWeekTasks.count { it.isCompleted }
        val thisWeekRate = if (thisWeekTasks.isNotEmpty()) {
            ((thisWeekCompleted.toFloat() / thisWeekTasks.size) * 100f).roundToInt()
        } else 0

        val prevWeekTasks = activeTasks.filter { it.scheduledDate in prev7Set }
        val prevWeekCompleted = prevWeekTasks.count { it.isCompleted }
        val prevWeekRate = if (prevWeekTasks.isNotEmpty()) {
            ((prevWeekCompleted.toFloat() / prevWeekTasks.size) * 100f).roundToInt()
        } else 0

        val thisWeekHabits = habitLogs.count { it.completed && it.date in last7Set }
        val taskMinutesThisWeek = thisWeekTasks.filter { it.isCompleted }.sumOf { it.estimatedMinutes }
        val focusMinutesThisWeek = focusSessions
            .filter { it.completed && !it.isBreak && DateUtils.epochToDateKey(it.endedAt) in last7Set }
            .sumOf { it.actualMinutes }

        val nonZeroDays = weeklySeries.filter { it.second > 0 }
        val bestDay = nonZeroDays.maxByOrNull { it.second }?.let { DateUtils.hebrewShortDayLabel(it.first) + " (${it.second})" }
        val weakestDay = if (weeklySeries.any { it.second > 0 }) {
            weeklySeries.minByOrNull { it.second }?.let { DateUtils.hebrewShortDayLabel(it.first) + " (${it.second})" }
        } else null

        val weeklyComparison = WeeklyComparisonMetrics(
            thisWeekCompletedTasks = thisWeekCompleted,
            thisWeekTotalTasks = thisWeekTasks.size,
            thisWeekCompletionRate = thisWeekRate,
            prevWeekCompletedTasks = prevWeekCompleted,
            prevWeekTotalTasks = prevWeekTasks.size,
            prevWeekCompletionRate = prevWeekRate,
            weekOverWeekDeltaPercent = thisWeekRate - prevWeekRate,
            thisWeekHabitChecks = thisWeekHabits,
            thisWeekActivityMinutes = maxOf(taskMinutesThisWeek, focusMinutesThisWeek),
            bestDayLabel = bestDay,
            weakestDayLabel = weakestDay,
            hasComparisonData = thisWeekTasks.isNotEmpty() && prevWeekTasks.isNotEmpty()
        )

        val positiveChanges = buildList {
            if (currentStreak >= 3) add("רצף עקבי של $currentStreak ימי פעילות")
            if (executionScore >= 70 && hasExecutionData) add("ביצוע משימות גבוה ($executionScore% השלמה)")
            if (completedSteps > 0) add("הושלמו $completedSteps אבני דרך במטרות")
            if (focusSessions.count { it.completed && !it.isBreak } >= 2) {
                val mins = focusSessions.filter { it.completed && !it.isBreak }.sumOf { it.actualMinutes }
                add("צברת $mins דקות של מיקוד עמוק")
            }
            if (minDayCompleted > 0) add("שמרת על תנועה גם בימי מינימום ($minDayCompleted פעולות)")
            val completedChallenges = challenges.count { it.status == ChallengeStatus.COMPLETED.name }
            if (completedChallenges > 0) add("השלמת $completedChallenges אתגרי התפתחות")
        }

        val attentionAreas = buildList {
            val neglectedDomains = domainStats.values.filter { it.completedCount == 0 && it.activeGoalsCount == 0 }
            if (neglectedDomains.isNotEmpty() && hasSufficientData) {
                add("תחומים ללא פעילות לאחרונה: ${neglectedDomains.take(2).joinToString(", ") { it.domain.titleHe }}")
            }
            if (hasExecutionData && executionScore < 50) {
                add("שיעור השלמת המשימות נמוך ($executionScore%) — שקול לצמצם עומס יומי")
            }
            if (hasSelfTrustData && selfTrustScore < 50) {
                add("אמון עצמי דורש דיוק: חלק מהתחייבויות ה-Daily 3 נדחות — הצב יעדים קטנים יותר")
            }
            val openOverdue = activeTasks.count {
                it.resolvedStatus == TaskStatus.OPEN && it.scheduledDate.isNotBlank() && it.scheduledDate < todayKey
            }
            if (openOverdue >= 3) {
                add("יש $openOverdue משימות פתוחות מתאריכים קודמים שכדאי לתעדף בסקירת היום")
            }
        }

        val gamification = computeGamification(
            tasks = activeTasks,
            goalSteps = goalSteps,
            goals = goals,
            habitLogs = habitLogs,
            journalEntries = journalEntries,
            focusSessions = focusSessions,
            challenges = challenges,
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            recoveryScore = recoveryMetrics.first
        )

        return PerformanceReport(
            dimensions = dimensions,
            overallIndex = overallIndex,
            hasSufficientData = hasSufficientData,
            formulaExplanationHe = "המדד מחושב כממוצע הממדים הפעילים מתוך הנתונים השמורים שלך (עקביות, ביצוע, אמון עצמי, צמיחה, איזון והתאוששות). משימות שבוטלו אינן פוגעות בציון הביצוע.",
            weeklySeries = weeklySeries,
            monthlySeries = monthlySeries,
            weeklyComparison = weeklyComparison,
            domainAnalytics = domainStats,
            positiveChangesHe = positiveChanges,
            attentionAreasHe = attentionAreas,
            gamification = gamification
        )
    }

    fun computeGoalProgress(
        goal: GoalEntity,
        allSteps: List<GoalStepEntity>,
        allTasks: List<TaskEntity>,
        allGoals: List<GoalEntity> = emptyList()
    ): Pair<Int, String> {
        if (goal.isCompleted) return 100 to "הושלמה"
        if (goal.progressMode == GoalProgressMode.MANUAL.name) {
            return goal.manualProgressPercent.coerceIn(0, 100) to "עדכון ידני (${goal.manualProgressPercent}%)"
        }
        val steps = allSteps.filter { it.goalId == goal.id }
        val linkedTasks = allTasks.filter { it.goalId == goal.id && it.resolvedStatus != TaskStatus.CANCELLED }
        val childGoals = allGoals.filter { it.parentGoalId == goal.id }

        val totalUnits = steps.size + linkedTasks.size + childGoals.size
        if (totalUnits == 0) {
            return 0 to "טרם נוספו צעדים או משימות"
        }
        val doneSteps = steps.count { it.isCompleted }
        val doneTasks = linkedTasks.count { it.isCompleted }
        val doneChildren = childGoals.count { it.isCompleted }

        if (childGoals.isNotEmpty() && steps.isEmpty() && linkedTasks.isEmpty()) {
            val avgChildrenPct = childGoals
                .map { child -> computeGoalProgress(child, allSteps, allTasks, emptyList()).first }
                .average()
                .roundToInt()
                .coerceIn(0, 100)
            return avgChildrenPct to "${doneChildren} מתוך ${childGoals.size} מטרות משנה הושלמו"
        }

        val childProgressSum = childGoals.sumOf { child ->
            computeGoalProgress(child, allSteps, allTasks, emptyList()).first / 100.0
        }
        val pct = (((doneSteps + doneTasks + childProgressSum) / totalUnits) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)
        return pct to "${doneSteps + doneTasks + doneChildren} מתוך $totalUnits הושלמו"
    }

    private fun buildActiveDateSet(
        tasks: List<TaskEntity>,
        habitLogs: List<HabitLogEntity>,
        checkIns: List<DailyCheckInEntity>,
        focusSessions: List<FocusSessionEntity>,
        journalEntries: List<JournalEntryEntity>
    ): Set<String> {
        val dates = mutableSetOf<String>()
        tasks.filter { it.isCompleted && it.scheduledDate.isNotBlank() }.forEach { dates.add(it.scheduledDate) }
        habitLogs.filter { it.completed }.forEach { dates.add(it.date) }
        checkIns.forEach { dates.add(it.date) }
        focusSessions.filter { it.completed && !it.isBreak }.forEach { dates.add(DateUtils.epochToDateKey(it.endedAt)) }
        journalEntries.forEach { dates.add(DateUtils.epochToDateKey(it.createdAt)) }
        return dates
    }

    fun calculateCurrentStreak(activeDates: Set<String>, recentDays: List<String> = DateUtils.lastNDaysKeys(60)): Int {
        if (activeDates.isEmpty()) return 0
        val reversed = recentDays.reversed()
        var streak = 0
        val startIdx = if (reversed.first() in activeDates) 0 else 1
        for (i in startIdx until reversed.size) {
            if (reversed[i] in activeDates) streak++ else break
        }
        return streak
    }

    private fun calculateBestStreak(activeDates: Set<String>): Int {
        if (activeDates.isEmpty()) return 0
        val sorted = activeDates.sorted()
        var best = 1
        var current = 1
        for (i in 1 until sorted.size) {
            val prev = DateUtils.daysBetween(sorted[i - 1], sorted[i])
            if (prev == 1) {
                current++
                if (current > best) best = current
            } else if (prev > 1) {
                current = 1
            }
        }
        return best
    }

    private fun computeRecoveryScore(
        activeDates: Set<String>,
        last30: List<String>,
        minDayCompleted: Int
    ): Triple<Int, Boolean, String> {
        if (activeDates.size < 2) {
            return if (minDayCompleted > 0) {
                Triple(80, true, "השלמת $minDayCompleted פעולות יום מינימום")
            } else {
                Triple(0, false, "נדרשים יומיים פעילים לפחות כדי למדוד התאוששות")
            }
        }
        var gaps = 0
        var quickRecoveries = 0
        var inGap = false
        var gapLen = 0
        for (day in last30) {
            if (day in activeDates) {
                if (inGap) {
                    gaps++
                    if (gapLen <= 2) quickRecoveries++
                    inGap = false
                    gapLen = 0
                }
            } else if (activeDates.any { it < day }) {
                inGap = true
                gapLen++
            }
        }
        if (gaps == 0) {
            return Triple(100, true, "רצף פעילות ללא פערים משמעותיים")
        }
        val base = ((quickRecoveries.toFloat() / gaps) * 100f).roundToInt()
        val bonus = (minDayCompleted * 5).coerceAtMost(20)
        val score = (base + bonus).coerceIn(0, 100)
        return Triple(score, true, "חזרה לפעולה ב-$quickRecoveries מתוך $gaps הפסקות")
    }

    private fun buildDomainAnalytics(
        tasks: List<TaskEntity>,
        goals: List<GoalEntity>,
        goalSteps: List<GoalStepEntity>,
        habits: List<HabitEntity>,
        habitLogs: List<HabitLogEntity>,
        recentSet: Set<String>
    ): Map<GrowthDomain, DomainAnalytics> {
        return GrowthDomain.entries.associateWith { domain ->
            val domainTasks = tasks.filter { GrowthDomain.fromKey(it.domain) == domain }
            val completedTasks = domainTasks.count { it.isCompleted }
            val recentTasksDone = domainTasks.count { it.isCompleted && it.scheduledDate in recentSet }

            val domainGoals = goals.filter { GrowthDomain.fromKey(it.domain) == domain }
            val activeGoals = domainGoals.count { !it.isCompleted }
            val domainGoalIds = domainGoals.map { it.id }.toSet()
            val domainSteps = goalSteps.filter { it.goalId in domainGoalIds }
            val completedSteps = domainSteps.count { it.isCompleted }

            val domainHabitIds = habits.filter { GrowthDomain.fromKey(it.domain) == domain }.map { it.id }.toSet()
            val completedHabitLogs = habitLogs.count { it.completed && it.habitId in domainHabitIds }

            val totalCompleted = completedTasks + completedSteps + completedHabitLogs
            val totalItems = (domainTasks.size + domainSteps.size + (domainHabitIds.size * 5)).coerceAtLeast(1)
            val progress = if (totalCompleted == 0) 0f else (totalCompleted.toFloat() / totalItems).coerceIn(0.08f, 1f)

            val recentActivity = when {
                recentTasksDone > 0 -> "$recentTasksDone משימות בוצעו לאחרונה"
                completedHabitLogs > 0 -> "$completedHabitLogs סימוני הרגלים"
                activeGoals > 0 -> "$activeGoals מטרות פעילות ממתינות לצעד הבא"
                else -> "ללא פעילות רשומה עדיין"
            }

            DomainAnalytics(
                domain = domain,
                progress = progress,
                completedCount = totalCompleted,
                activeGoalsCount = activeGoals,
                recentActivityHe = recentActivity
            )
        }
    }

    private fun computeGamification(
        tasks: List<TaskEntity>,
        goalSteps: List<GoalStepEntity>,
        goals: List<GoalEntity>,
        habitLogs: List<HabitLogEntity>,
        journalEntries: List<JournalEntryEntity>,
        focusSessions: List<FocusSessionEntity>,
        challenges: List<ChallengeEntity>,
        currentStreak: Int,
        bestStreak: Int,
        recoveryScore: Int
    ): GamificationSnapshot {
        val completedTasks = tasks.count { it.isCompleted }
        val completedDaily3 = tasks.count { it.isCompleted && it.dailyThreeSlot != DailyThreeSlot.NONE.name }
        val completedMilestones = goalSteps.count { it.isCompleted }
        val completedGoals = goals.count { it.isCompleted }
        val completedHabits = habitLogs.count { it.completed }
        val completedFocus = focusSessions.count { it.completed && !it.isBreak }
        val totalFocusMin = focusSessions.filter { it.completed && !it.isBreak }.sumOf { it.actualMinutes }
        val completedChallenges = challenges.count { it.status == ChallengeStatus.COMPLETED.name }

        val xp = (completedTasks * 15) +
            (completedDaily3 * 10) +
            (completedHabits * 10) +
            (completedMilestones * 25) +
            (completedGoals * 60) +
            (journalEntries.size * 20) +
            (completedFocus * 20) +
            (completedChallenges * 80)

        val levelSize = 150
        val level = (xp / levelSize) + 1
        val xpInLevel = xp % levelSize
        val levelTitle = when {
            level <= 2 -> "מתחיל בתנועה"
            level <= 5 -> "בונה משמעת"
            level <= 9 -> "מבצע עקבי"
            level <= 14 -> "שולט בקצב"
            else -> "אדריכל עצמי"
        }

        val achievements = listOf(
            AchievementItem("first_step", "צעד ראשון", "השלמת מחויבות ראשונה במערכת", completedTasks + completedHabits >= 1),
            AchievementItem("daily_three", "שלושת העיקריים", "השלמת את שלושת ה-Daily 3 ביום אחד", hasCompletedFullDaily3(tasks)),
            AchievementItem("streak_3", "מומנטום של 3 ימים", "שמירה על תנועה במשך 3 ימים רצופים", bestStreak >= 3),
            AchievementItem("streak_7", "שבוע של משמעת", "רצף של 7 ימים של פעילות", bestStreak >= 7),
            AchievementItem("deep_focus", "מיקוד עמוק", "השלמת לפחות 3 סשנים של מיקוד", completedFocus >= 3),
            AchievementItem("reflector", "מראה בהירה", "כתיבת לפחות 3 רשומות רפלקציה ביומן", journalEntries.size >= 3),
            AchievementItem("builder", "בונה מטרות", "השלמת 5 אבני דרך של מטרות", completedMilestones >= 5),
            AchievementItem("comeback", "חזרה לתנועה", "חזרה עקבית לפעילות אחרי הפסקה", recoveryScore >= 70 && bestStreak >= 2)
        )

        return GamificationSnapshot(
            totalXp = xp,
            level = level,
            xpInLevel = xpInLevel,
            xpForNextLevel = levelSize,
            levelTitleHe = levelTitle,
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            streakDefinitionHe = "רצף נספר על כל יום עם משימה שהושלמה, הרגל שבוצע, סשן מיקוד, צ׳ק-אין או רשומת יומן.",
            totalFocusMinutes = totalFocusMin,
            completedTasksTotal = completedTasks,
            completedMilestonesTotal = completedMilestones,
            journalEntriesTotal = journalEntries.size,
            achievements = achievements
        )
    }

    private fun hasCompletedFullDaily3(tasks: List<TaskEntity>): Boolean {
        val byDate = tasks.filter { it.isCompleted && it.dailyThreeSlot != DailyThreeSlot.NONE.name }
            .groupBy { it.scheduledDate }
        return byDate.values.any { dayTasks ->
            val slots = dayTasks.map { it.dailyThreeSlot }.toSet()
            DailyThreeSlot.FUTURE.name in slots &&
                DailyThreeSlot.RESPONSIBILITY.name in slots &&
                DailyThreeSlot.SELF.name in slots
        }
    }

    fun buildRealCoachInsight(
        todayTasks: List<TaskEntity>,
        allTasks: List<TaskEntity>,
        habits: List<HabitEntity>,
        habitLogs: List<HabitLogEntity>,
        todayCheckIn: DailyCheckInEntity?,
        goals: List<GoalEntity>,
        todayKey: String = DateUtils.todayKey()
    ): String {
        val activeToday = todayTasks.filter { it.resolvedStatus != TaskStatus.CANCELLED }
        val completedToday = activeToday.count { it.isCompleted }
        val openToday = activeToday.count { !it.isCompleted }
        val scheduledToday = activeToday.count { !it.isCompleted && !it.scheduledTime.isNullOrBlank() }

        if (activeToday.isEmpty() && goals.isEmpty()) {
            return "התחל בהגדרת צעד אחד קטן להיום — פעולה אחת ברורה מייצרת בהירות מהר יותר מתכנון אינסופי."
        }
        if (todayCheckIn != null && todayCheckIn.energyLevel <= 2 && openToday > 2) {
            return "רמת האנרגיה היום נמוכה (${todayCheckIn.energyLevel}/5) ויש $openToday משימות פתוחות. כדאי לעבור ליום מינימום ולהתמקד בפעולה אחת."
        }
        val openOverdue = allTasks.count {
            it.resolvedStatus == TaskStatus.OPEN && it.scheduledDate.isNotBlank() && it.scheduledDate < todayKey
        }
        if (openOverdue >= 3) {
            return "יש $openOverdue משימות פתוחות מתאריכים קודמים. בסקירת היום תוכל להחליט מה להעביר, לבטל או להשאיר ללא תאריך."
        }
        if (completedToday > 0 && openToday == 0) {
            return "השלמת את כל $completedToday המשימות להיום. שמור על הקצב ואל תעמיס סתם."
        }
        if (openToday > 0 && scheduledToday == 0) {
            return "יש לך $openToday משימות פתוחות להיום בלי שעה משובצת — בחר אחת ושבץ אותה בציר הזמן."
        }
        val activeGoal = goals.firstOrNull { !it.isCompleted }
        if (activeGoal != null) {
            return "המטרה '${activeGoal.title}' תתקדם הכי טוב דרך צעד ממוקד של 20 דקות היום."
        }
        if (habits.isNotEmpty() && habitLogs.none { it.date == todayKey && it.completed }) {
            return "סימון של הרגל אחד קטן היום שומר על הרצף שלך יציב בלי מאמץ גדול."
        }
        return "בחר פעולה אחת ברורה להיום — התקדמות עקבית בונה מומנטום אמיתי."
    }
}

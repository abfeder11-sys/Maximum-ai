package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.JournalEntryEntity
import com.example.data.model.CoachMode
import com.example.ui.screens.CoachScreen
import com.example.ui.screens.DailyPlannerScreen
import com.example.ui.screens.EndOfDayReviewScreen
import com.example.ui.screens.FocusTimerScreen
import com.example.ui.screens.GoalDetailScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MaximumTheme

enum class MaximumTab(
    val route: String,
    val labelHe: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "בית", Icons.Filled.Home, Icons.Outlined.Home),
    COACH("coach", "מאמן AI", Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat),
    PERFORMANCE("performance", "התקדמות", Icons.Filled.Insights, Icons.Outlined.Insights),
    GOALS("goals", "מטרות", Icons.Filled.Flag, Icons.Outlined.Flag),
    PROFILE("profile", "אני", Icons.Filled.Person, Icons.Outlined.Person)
}

object MaximumRoutes {
    const val PLANNER = "planner"
    const val FOCUS = "focus"
    const val JOURNAL = "journal"
    const val SETTINGS = "settings"
    const val DAY_REVIEW = "day_review"
    const val GOAL_DETAIL = "goal_detail/{goalId}"

    fun goalDetailRoute(goalId: Long): String = "goal_detail/$goalId"
}

@Composable
fun MaximumApp(
    viewModel: MaximumViewModel,
    deepLinkRoute: String? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val selectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val todayTasks by viewModel.todayTasks.collectAsStateWithLifecycle()
    val allTasks by viewModel.allTasks.collectAsStateWithLifecycle()
    val todayCheckIn by viewModel.todayCheckIn.collectAsStateWithLifecycle()
    val allGoals by viewModel.allGoals.collectAsStateWithLifecycle()
    val allGoalSteps by viewModel.allGoalSteps.collectAsStateWithLifecycle()
    val allGoalProgressLogs by viewModel.allGoalProgressLogs.collectAsStateWithLifecycle()
    val activeHabits by viewModel.activeHabits.collectAsStateWithLifecycle()
    val allHabitLogs by viewModel.allHabitLogs.collectAsStateWithLifecycle()
    val allMemoryItems by viewModel.allMemoryItems.collectAsStateWithLifecycle()
    val allSummaries by viewModel.allSummaries.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val journalEntries by viewModel.allJournalEntries.collectAsStateWithLifecycle()
    val challenges by viewModel.allChallenges.collectAsStateWithLifecycle()
    val focusSessions by viewModel.allFocusSessions.collectAsStateWithLifecycle()
    val domainNotes by viewModel.allDomainNotes.collectAsStateWithLifecycle()
    val personalReminders by viewModel.allPersonalReminders.collectAsStateWithLifecycle()
    val performanceReport by viewModel.performanceReport.collectAsStateWithLifecycle()
    val coachInsight by viewModel.coachInsight.collectAsStateWithLifecycle()

    val coachUiState by viewModel.coachUiState.collectAsStateWithLifecycle()
    val coachPlanState by viewModel.coachPlanState.collectAsStateWithLifecycle()
    val breakdownState by viewModel.breakdownState.collectAsStateWithLifecycle()
    val dailyThreeSuggestState by viewModel.dailyThreeSuggestState.collectAsStateWithLifecycle()
    val summaryGenState by viewModel.summaryGenState.collectAsStateWithLifecycle()
    val progressInsightsState by viewModel.progressInsightsState.collectAsStateWithLifecycle()
    val aiTestState by viewModel.aiTestState.collectAsStateWithLifecycle()
    val challengeAiError by viewModel.challengeAiError.collectAsStateWithLifecycle()
    val naturalTaskPreview by viewModel.naturalTaskPreview.collectAsStateWithLifecycle()
    val naturalTaskParsing by viewModel.naturalTaskParsing.collectAsStateWithLifecycle()
    val focusTimerState by viewModel.focusTimerState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val navigateToFocusEvent by viewModel.navigateToFocusEvent.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var coachPrefillPrompt by remember { mutableStateOf<String?>(null) }
    var attachedJournalEntry by remember { mutableStateOf<JournalEntryEntity?>(null) }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            val duration = if ("שגיאה" in msg || "HTTP " in msg || "FIREBASE_" in msg) {
                SnackbarDuration.Long
            } else {
                SnackbarDuration.Short
            }
            snackbarHostState.showSnackbar(message = msg, duration = duration)
            viewModel.clearStatusBanner()
        }
    }

    MaximumTheme(
        themeMode = preferences.themeMode,
        textScale = preferences.textScale
    ) {
        if (!preferences.onboardingCompleted) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    OnboardingScreen(
                        onComplete = viewModel::completeOnboarding,
                        onSkip = viewModel::skipOnboarding,
                        modifier = Modifier.widthIn(max = 720.dp)
                    )
                }
            }
            return@MaximumTheme
        }

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: MaximumTab.HOME.route
        val isMainTab = MaximumTab.entries.any { it.route == currentRoute }

        LaunchedEffect(navigateToFocusEvent) {
            if (navigateToFocusEvent) {
                viewModel.consumeFocusNavEvent()
                navController.navigate(MaximumRoutes.FOCUS)
            }
        }

        LaunchedEffect(deepLinkRoute) {
            val target = deepLinkRoute?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
            val matchingTab = MaximumTab.entries.firstOrNull { it.route == target }
            if (matchingTab != null) {
                navController.navigate(matchingTab.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            } else {
                navController.navigate(target) { launchSingleTop = true }
            }
            onDeepLinkConsumed()
        }

        fun navigateToTab(tab: MaximumTab) {
            navController.navigate(tab.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 680.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail && isMainTab) {
                        Column {
                            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp
                            ) {
                                MaximumTab.entries.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.labelHe
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.labelHe,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("nav_tab_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    if (useRail && isMainTab) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            MaximumTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.labelHe
                                        )
                                    },
                                    label = { Text(tab.labelHe) },
                                    modifier = Modifier.testTag("nav_rail_${tab.route}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        NavHost(
                            navController = navController,
                            startDestination = MaximumTab.HOME.route,
                            modifier = Modifier.fillMaxSize().widthIn(max = 760.dp)
                        ) {
                            composable(MaximumTab.HOME.route) {
                                HomeScreen(
                                    userName = preferences.userName,
                                    selectedDateKey = selectedDateKey,
                                    todayKey = viewModel.todayKey,
                                    tomorrowKey = viewModel.tomorrowKey,
                                    todayCheckIn = todayCheckIn,
                                    allTasks = allTasks,
                                    activeGoals = allGoals.filter { !it.isCompleted },
                                    allGoalSteps = allGoalSteps,
                                    activeHabits = activeHabits,
                                    habitLogs = allHabitLogs,
                                    domainNotes = domainNotes,
                                    performanceReport = performanceReport,
                                    coachInsight = coachInsight,
                                    isMinimumDayActive = preferences.minimumDayActiveDate == viewModel.todayKey,
                                    dailyThreeSuggestState = dailyThreeSuggestState,
                                    naturalTaskPreview = naturalTaskPreview,
                                    naturalTaskParsing = naturalTaskParsing,
                                    onSelectDate = viewModel::setSelectedDate,
                                    onShiftDate = viewModel::shiftSelectedDate,
                                    onSaveCheckIn = viewModel::saveTodayCheckIn,
                                    onParseNaturalTask = { raw -> viewModel.parseNaturalLanguageTask(raw, selectedDateKey) },
                                    onUpdateNaturalPreview = viewModel::updateNaturalTaskPreview,
                                    onConfirmNaturalPreview = viewModel::confirmNaturalTaskPreview,
                                    onDismissNaturalPreview = viewModel::dismissNaturalTaskPreview,
                                    onAddTask = viewModel::addTask,
                                    onUpdateTask = viewModel::updateTask,
                                    onToggleTask = viewModel::toggleTaskCompleted,
                                    onPostponeTaskToDate = viewModel::postponeTaskToDate,
                                    onToggleHabitForDate = viewModel::toggleHabitForDate,
                                    onRequestAiDailyThree = viewModel::requestAiDailyThree,
                                    onConfirmDailyThree = viewModel::confirmDailyThreeSuggestions,
                                    onDismissDailyThree = viewModel::dismissDailyThreeSuggestion,
                                    onSaveDomainNote = viewModel::saveDomainNote,
                                    onToggleMinimumDay = viewModel::toggleMinimumDayMode,
                                    onStartFocusForTask = { task ->
                                        viewModel.configureFocusDuration(
                                            minutes = task.estimatedMinutes.coerceIn(5, 90),
                                            isBreak = false,
                                            task = task
                                        )
                                        navController.navigate(MaximumRoutes.FOCUS)
                                    },
                                    onOpenDayReview = { navController.navigate(MaximumRoutes.DAY_REVIEW) },
                                    onOpenPlanner = { navController.navigate(MaximumRoutes.PLANNER) },
                                    onOpenFocus = { navController.navigate(MaximumRoutes.FOCUS) },
                                    onOpenJournal = { navController.navigate(MaximumRoutes.JOURNAL) },
                                    onOpenGoals = { navigateToTab(MaximumTab.GOALS) },
                                    onOpenGoalDetail = { gId ->
                                        navController.navigate(MaximumRoutes.goalDetailRoute(gId))
                                    },
                                    onOpenProgress = { navigateToTab(MaximumTab.PERFORMANCE) },
                                    onOpenCoachWithPrompt = { prompt ->
                                        coachPrefillPrompt = prompt
                                        navigateToTab(MaximumTab.COACH)
                                    }
                                )
                            }

                            composable(MaximumTab.COACH.route) {
                                CoachScreen(
                                    messages = chatMessages,
                                    activeMode = CoachMode.fromKey(preferences.coachMode),
                                    aiEnabled = preferences.aiEnabled,
                                    firebaseInitialized = viewModel.isFirebaseReady(),
                                    coachUiState = coachUiState,
                                    coachPlanState = coachPlanState,
                                    isOnline = viewModel.isOnline(),
                                    prefillPrompt = coachPrefillPrompt,
                                    attachedJournalEntry = attachedJournalEntry,
                                    onClearPrefill = { coachPrefillPrompt = null },
                                    onClearAttachedJournal = { attachedJournalEntry = null },
                                    onSelectMode = viewModel::setCoachMode,
                                    onSendMessage = viewModel::sendCoachMessage,
                                    onRequestLocalFallback = viewModel::requestLocalFallbackForLastMessage,
                                    onApproveActions = viewModel::approveProposedActions,
                                    onRejectActions = viewModel::rejectProposedActions,
                                    onDismissError = viewModel::dismissCoachError,
                                    onClearChat = viewModel::clearChatHistory,
                                    onRequestCoachPlan = viewModel::requestCoachPlan,
                                    onUpdateCoachPlanDraft = viewModel::updateCoachPlanDraft,
                                    onConfirmCoachPlan = viewModel::confirmAndSaveCoachPlan,
                                    onDismissCoachPlan = viewModel::dismissCoachPlan
                                )
                            }

                            composable(MaximumTab.PERFORMANCE.route) {
                                ProgressScreen(
                                    todayKey = viewModel.todayKey,
                                    report = performanceReport,
                                    habits = activeHabits,
                                    habitLogs = allHabitLogs,
                                    summaries = allSummaries,
                                    summaryGenState = summaryGenState,
                                    progressInsightsState = progressInsightsState,
                                    onAddHabit = viewModel::addHabit,
                                    onUpdateHabit = viewModel::updateHabit,
                                    onToggleHabitToday = viewModel::toggleHabitToday,
                                    onDeleteHabit = viewModel::deleteHabit,
                                    onGenerateSummary = viewModel::generateSummary,
                                    onUpdateSummary = viewModel::updateSummary,
                                    onRequestAiProgressInsights = viewModel::requestAiProgressInsights,
                                    onDismissProgressInsights = viewModel::dismissProgressInsightsError,
                                    onOpenDayReview = { navController.navigate(MaximumRoutes.DAY_REVIEW) }
                                )
                            }

                            composable(MaximumTab.GOALS.route) {
                                GoalsScreen(
                                    todayKey = viewModel.todayKey,
                                    goals = allGoals,
                                    goalSteps = allGoalSteps,
                                    tasks = allTasks,
                                    challenges = challenges,
                                    challengeAiError = challengeAiError,
                                    onOpenGoalDetail = { gId ->
                                        navController.navigate(MaximumRoutes.goalDetailRoute(gId))
                                    },
                                    onAddGoal = viewModel::addGoal,
                                    onStartPresetChallenge = viewModel::startPresetChallenge,
                                    onAddChallenge = viewModel::addChallenge,
                                    onRequestAiChallenge = viewModel::requestAiChallengeProposal,
                                    onApproveChallenge = viewModel::approveChallenge,
                                    onPauseChallenge = viewModel::pauseChallenge,
                                    onResumeChallenge = viewModel::resumeChallenge,
                                    onStopChallenge = viewModel::stopChallenge,
                                    onToggleChallengeToday = viewModel::toggleChallengeToday,
                                    onIntegrateChallengeToday = viewModel::integrateChallengeToday,
                                    onDeleteChallenge = viewModel::deleteChallenge,
                                    onDismissChallengeAiError = viewModel::dismissChallengeAiError
                                )
                            }

                            composable(MaximumTab.PROFILE.route) {
                                ProfileScreen(
                                    preferences = preferences,
                                    memoryItems = allMemoryItems,
                                    summaries = allSummaries,
                                    goals = allGoals,
                                    challenges = challenges,
                                    personalReminders = personalReminders,
                                    performanceReport = performanceReport,
                                    onSaveProfilePhotoUri = viewModel::saveProfilePhotoFromUri,
                                    onClearProfilePhoto = viewModel::clearProfilePhoto,
                                    onUpdateUserName = viewModel::updateUserName,
                                    onUpdateProfileBio = viewModel::updateProfileBio,
                                    onUpdateCompactSummary = viewModel::updateCompactContextSummary,
                                    onUpdateAiMemoryAllowedCategories = viewModel::updateAiMemoryAllowedCategories,
                                    onAddPersonalReminder = viewModel::addPersonalReminder,
                                    onTogglePersonalReminder = viewModel::togglePersonalReminder,
                                    onDeletePersonalReminder = viewModel::deletePersonalReminder,
                                    onAddMemory = viewModel::addMemoryItem,
                                    onUpdateMemory = viewModel::updateMemoryItem,
                                    onPromoteHypothesis = viewModel::promoteHypothesisToInsight,
                                    onDeleteMemory = viewModel::deleteMemoryItem,
                                    onDeleteSummary = viewModel::deleteSummary,
                                    onOpenSettings = { navController.navigate(MaximumRoutes.SETTINGS) },
                                    onOpenJournal = { navController.navigate(MaximumRoutes.JOURNAL) },
                                    onOpenFocus = { navController.navigate(MaximumRoutes.FOCUS) },
                                    onOpenPlanner = { navController.navigate(MaximumRoutes.PLANNER) },
                                    onOpenDayReview = { navController.navigate(MaximumRoutes.DAY_REVIEW) }
                                )
                            }

                            composable(
                                route = MaximumRoutes.GOAL_DETAIL,
                                arguments = listOf(navArgument("goalId") { type = NavType.LongType })
                            ) { entry ->
                                val goalId = entry.arguments?.getLong("goalId") ?: -1L
                                GoalDetailScreen(
                                    goalId = goalId,
                                    todayKey = viewModel.todayKey,
                                    tomorrowKey = viewModel.tomorrowKey,
                                    allGoals = allGoals,
                                    allGoalSteps = allGoalSteps,
                                    allTasks = allTasks,
                                    progressLogs = allGoalProgressLogs,
                                    breakdownState = breakdownState,
                                    onUpdateGoal = viewModel::updateGoal,
                                    onToggleGoalCompleted = viewModel::toggleGoalCompleted,
                                    onDeleteGoal = viewModel::deleteGoal,
                                    onLogManualProgress = viewModel::logManualGoalProgress,
                                    onAddStep = viewModel::addGoalStep,
                                    onToggleStep = viewModel::toggleGoalStep,
                                    onDeleteStep = viewModel::deleteGoalStep,
                                    onAddTask = viewModel::addTask,
                                    onToggleTask = viewModel::toggleTaskCompleted,
                                    onAddChildGoal = viewModel::addGoal,
                                    onRequestAiBreakdown = viewModel::requestAiGoalBreakdown,
                                    onConfirmBreakdown = viewModel::confirmBreakdownSteps,
                                    onDismissBreakdown = viewModel::dismissBreakdown,
                                    onOpenOtherGoal = { otherId ->
                                        navController.navigate(MaximumRoutes.goalDetailRoute(otherId))
                                    },
                                    onOpenCoachForGoal = { goal ->
                                        coachPrefillPrompt = "בוא נעבוד על המטרה '${goal.title}' — איך להתקדם בה הכי חכם השבוע?"
                                        navigateToTab(MaximumTab.COACH)
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MaximumRoutes.DAY_REVIEW) {
                                EndOfDayReviewScreen(
                                    todayKey = viewModel.todayKey,
                                    tomorrowKey = viewModel.tomorrowKey,
                                    allTasks = allTasks,
                                    activeHabits = activeHabits,
                                    habitLogs = allHabitLogs,
                                    focusSessions = focusSessions,
                                    summaries = allSummaries,
                                    summaryGenState = summaryGenState,
                                    onToggleCompleted = viewModel::toggleTaskCompleted,
                                    onMoveToDate = viewModel::postponeTaskToDate,
                                    onMoveToUndated = viewModel::moveTaskToUndated,
                                    onCancelTask = { t -> viewModel.cancelTask(t) },
                                    onGenerateDailySummary = { useAi -> viewModel.generateSummary(false, useAi) },
                                    onUpdateSummary = viewModel::updateSummary,
                                    onOpenJournal = { navController.navigate(MaximumRoutes.JOURNAL) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MaximumRoutes.PLANNER) {
                                DailyPlannerScreen(
                                    todayKey = viewModel.todayKey,
                                    tomorrowKey = viewModel.tomorrowKey,
                                    allTasks = allTasks,
                                    activeGoals = allGoals.filter { !it.isCompleted },
                                    isMinimumDayActive = preferences.minimumDayActiveDate == viewModel.todayKey,
                                    onToggleMinimumDay = viewModel::toggleMinimumDayMode,
                                    onToggleMinimumDayAction = viewModel::toggleMinimumDayAction,
                                    onToggleTask = viewModel::toggleTaskCompleted,
                                    onAddTask = viewModel::addTask,
                                    onUpdateTask = viewModel::updateTask,
                                    onPostponeTask = viewModel::postponeTaskToTomorrow,
                                    onMoveToUndated = viewModel::moveTaskToUndated,
                                    onCancelTask = { t -> viewModel.cancelTask(t) },
                                    onDeleteTask = viewModel::deleteTask,
                                    onOpenAdaptiveCoach = { prompt ->
                                        coachPrefillPrompt = prompt
                                        navigateToTab(MaximumTab.COACH)
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MaximumRoutes.FOCUS) {
                                FocusTimerScreen(
                                    timerState = focusTimerState,
                                    todayTasks = todayTasks,
                                    focusHistory = focusSessions,
                                    onConfigure = viewModel::configureFocusDuration,
                                    onSelectTask = viewModel::selectFocusTask,
                                    onStartOrResume = viewModel::startOrResumeFocusTimer,
                                    onPause = viewModel::pauseFocusTimer,
                                    onStop = viewModel::stopFocusTimer,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MaximumRoutes.JOURNAL) {
                                JournalScreen(
                                    entries = journalEntries,
                                    onAddEntry = viewModel::addJournalEntry,
                                    onUpdateEntry = viewModel::updateJournalEntry,
                                    onDeleteEntry = viewModel::deleteJournalEntry,
                                    onShareEntryWithCoach = { entry ->
                                        attachedJournalEntry = entry
                                        coachPrefillPrompt = "אני משתף איתך רשומה מהיומן שלי — אשמח שתעזור לי להפיק ממנה תובנה וצעד פרקטי."
                                        navigateToTab(MaximumTab.COACH)
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MaximumRoutes.SETTINGS) {
                                val (firebaseInit, appCheckStatus) = viewModel.getFirebaseConnectionSummary()
                                SettingsScreen(
                                    preferences = preferences,
                                    firebaseInitialized = firebaseInit,
                                    appCheckStatus = appCheckStatus,
                                    appCheckLastError = viewModel.getAppCheckLastError(),
                                    aiTestState = aiTestState,
                                    onThemeChange = viewModel::updateThemeMode,
                                    onTextScaleChange = viewModel::updateTextScale,
                                    onLanguageChange = viewModel::updateLanguageOption,
                                    onReduceAnimationsChange = viewModel::updateReduceAnimations,
                                    onAiEnabledChange = viewModel::updateAiEnabled,
                                    onTestAiConnection = viewModel::testAiConnection,
                                    onResetAiTestState = viewModel::resetAiTestState,
                                    onUpdateUpcomingTaskReminders = viewModel::updateUpcomingTaskReminders,
                                    onUpdatePersonalRemindersEnabled = viewModel::updatePersonalRemindersEnabled,
                                    onUpdateCheckInReminder = viewModel::updateDailyCheckInReminder,
                                    onUpdateSummaryReminder = viewModel::updateDailySummaryReminder,
                                    onUpdateWeeklyReminder = viewModel::updateWeeklySummaryReminder,
                                    onUpdateHabitReminder = viewModel::updateHabitReminder,
                                    onUpdateChallengeReminder = viewModel::updateChallengeReminder,
                                    onUpdateQuietHours = viewModel::updateQuietHours,
                                    onExportJson = viewModel::exportBackupJson,
                                    onInspectBackupJson = viewModel::inspectBackupJson,
                                    onConfirmImportJson = viewModel::importBackupJson,
                                    onClearAllData = viewModel::clearAllLocalData,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

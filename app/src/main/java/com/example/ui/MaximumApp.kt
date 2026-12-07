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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.JournalEntryEntity
import com.example.data.model.CoachMode
import com.example.ui.screens.CoachScreen
import com.example.ui.screens.DailyPlannerScreen
import com.example.ui.screens.FocusTimerScreen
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
    GOALS("goals", "מטרות", Icons.Filled.Flag, Icons.Outlined.Flag),
    COACH("coach", "מאמן", Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat),
    PERFORMANCE("performance", "ביצועים", Icons.Filled.Insights, Icons.Outlined.Insights),
    PROFILE("profile", "פרופיל", Icons.Filled.Person, Icons.Outlined.Person)
}

object MaximumRoutes {
    const val PLANNER = "planner"
    const val FOCUS = "focus"
    const val JOURNAL = "journal"
    const val SETTINGS = "settings"
}

@Composable
fun MaximumApp(viewModel: MaximumViewModel) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val todayTasks by viewModel.todayTasks.collectAsStateWithLifecycle()
    val tomorrowTasks by viewModel.tomorrowTasks.collectAsStateWithLifecycle()
    val allTasks by viewModel.allTasks.collectAsStateWithLifecycle()
    val todayCheckIn by viewModel.todayCheckIn.collectAsStateWithLifecycle()
    val allGoals by viewModel.allGoals.collectAsStateWithLifecycle()
    val allGoalSteps by viewModel.allGoalSteps.collectAsStateWithLifecycle()
    val activeHabits by viewModel.activeHabits.collectAsStateWithLifecycle()
    val allHabitLogs by viewModel.allHabitLogs.collectAsStateWithLifecycle()
    val allMemoryItems by viewModel.allMemoryItems.collectAsStateWithLifecycle()
    val allSummaries by viewModel.allSummaries.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val journalEntries by viewModel.allJournalEntries.collectAsStateWithLifecycle()
    val challenges by viewModel.allChallenges.collectAsStateWithLifecycle()
    val focusSessions by viewModel.allFocusSessions.collectAsStateWithLifecycle()
    val domainNotes by viewModel.allDomainNotes.collectAsStateWithLifecycle()
    val performanceReport by viewModel.performanceReport.collectAsStateWithLifecycle()
    val coachInsight by viewModel.coachInsight.collectAsStateWithLifecycle()

    val coachUiState by viewModel.coachUiState.collectAsStateWithLifecycle()
    val breakdownState by viewModel.breakdownState.collectAsStateWithLifecycle()
    val dailyThreeSuggestState by viewModel.dailyThreeSuggestState.collectAsStateWithLifecycle()
    val summaryGenState by viewModel.summaryGenState.collectAsStateWithLifecycle()
    val aiTestState by viewModel.aiTestState.collectAsStateWithLifecycle()
    val challengeAiError by viewModel.challengeAiError.collectAsStateWithLifecycle()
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
                                        label = { Text(tab.labelHe) },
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
                                    todayKey = viewModel.todayKey,
                                    tomorrowKey = viewModel.tomorrowKey,
                                    todayCheckIn = todayCheckIn,
                                    todayTasks = todayTasks,
                                    tomorrowTasks = tomorrowTasks,
                                    activeGoals = allGoals.filter { !it.isCompleted },
                                    activeHabits = activeHabits,
                                    habitLogs = allHabitLogs,
                                    domainNotes = domainNotes,
                                    performanceReport = performanceReport,
                                    coachInsight = coachInsight,
                                    isMinimumDayActive = preferences.minimumDayActiveDate == viewModel.todayKey,
                                    dailyThreeSuggestState = dailyThreeSuggestState,
                                    onSaveCheckIn = viewModel::saveTodayCheckIn,
                                    onAddTask = viewModel::addTask,
                                    onUpdateTask = viewModel::updateTask,
                                    onToggleTask = viewModel::toggleTaskCompleted,
                                    onRequestAiDailyThree = viewModel::requestAiDailyThree,
                                    onConfirmDailyThree = viewModel::confirmDailyThreeSuggestions,
                                    onDismissDailyThree = viewModel::dismissDailyThreeSuggestion,
                                    onSaveDomainNote = viewModel::saveDomainNote,
                                    onToggleMinimumDay = viewModel::toggleMinimumDayMode,
                                    onOpenPlanner = { navController.navigate(MaximumRoutes.PLANNER) },
                                    onOpenFocus = { navController.navigate(MaximumRoutes.FOCUS) },
                                    onOpenJournal = { navController.navigate(MaximumRoutes.JOURNAL) },
                                    onOpenGoals = { navigateToTab(MaximumTab.GOALS) },
                                    onOpenCoachWithPrompt = { prompt ->
                                        coachPrefillPrompt = prompt
                                        navigateToTab(MaximumTab.COACH)
                                    }
                                )
                            }

                            composable(MaximumTab.GOALS.route) {
                                GoalsScreen(
                                    todayKey = viewModel.todayKey,
                                    goals = allGoals,
                                    goalSteps = allGoalSteps,
                                    habits = activeHabits,
                                    tasks = allTasks,
                                    challenges = challenges,
                                    breakdownState = breakdownState,
                                    challengeAiError = challengeAiError,
                                    onAddGoal = viewModel::addGoal,
                                    onUpdateGoal = viewModel::updateGoal,
                                    onToggleGoalCompleted = viewModel::toggleGoalCompleted,
                                    onDeleteGoal = viewModel::deleteGoal,
                                    onAddStep = viewModel::addGoalStep,
                                    onToggleStep = viewModel::toggleGoalStep,
                                    onDeleteStep = viewModel::deleteGoalStep,
                                    onRequestAiBreakdown = viewModel::requestAiGoalBreakdown,
                                    onConfirmBreakdown = viewModel::confirmBreakdownSteps,
                                    onDismissBreakdown = viewModel::dismissBreakdown,
                                    onAddChallenge = viewModel::addChallenge,
                                    onRequestAiChallenge = viewModel::requestAiChallengeProposal,
                                    onApproveChallenge = viewModel::approveChallenge,
                                    onStopChallenge = viewModel::stopChallenge,
                                    onToggleChallengeToday = viewModel::toggleChallengeToday,
                                    onDeleteChallenge = viewModel::deleteChallenge,
                                    onDismissChallengeAiError = viewModel::dismissChallengeAiError
                                )
                            }

                            composable(MaximumTab.COACH.route) {
                                CoachScreen(
                                    messages = chatMessages,
                                    activeMode = CoachMode.fromKey(preferences.coachMode),
                                    aiEnabled = preferences.aiEnabled,
                                    firebaseInitialized = viewModel.isFirebaseReady(),
                                    coachUiState = coachUiState,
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
                                    onClearChat = viewModel::clearChatHistory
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
                                    onAddHabit = viewModel::addHabit,
                                    onToggleHabitToday = viewModel::toggleHabitToday,
                                    onDeleteHabit = viewModel::deleteHabit,
                                    onGenerateSummary = viewModel::generateSummary,
                                    onUpdateSummary = viewModel::updateSummary
                                )
                            }

                            composable(MaximumTab.PROFILE.route) {
                                ProfileScreen(
                                    preferences = preferences,
                                    memoryItems = allMemoryItems,
                                    summaries = allSummaries,
                                    performanceReport = performanceReport,
                                    onUpdateUserName = viewModel::updateUserName,
                                    onUpdateCompactSummary = viewModel::updateCompactContextSummary,
                                    onAddMemory = viewModel::addMemoryItem,
                                    onUpdateMemory = viewModel::updateMemoryItem,
                                    onPromoteHypothesis = viewModel::promoteHypothesisToInsight,
                                    onDeleteMemory = viewModel::deleteMemoryItem,
                                    onDeleteSummary = viewModel::deleteSummary,
                                    onOpenSettings = { navController.navigate(MaximumRoutes.SETTINGS) },
                                    onOpenJournal = { navController.navigate(MaximumRoutes.JOURNAL) },
                                    onOpenFocus = { navController.navigate(MaximumRoutes.FOCUS) },
                                    onOpenPlanner = { navController.navigate(MaximumRoutes.PLANNER) }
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

package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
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
import com.example.ui.screens.CoachScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.theme.MaximumTheme

enum class MaximumTab(
    val route: String,
    val labelHe: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "בית", Icons.Filled.Home, Icons.Outlined.Home),
    COACH("coach", "המאמן", Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat),
    PROGRESS("progress", "התקדמות", Icons.Filled.Insights, Icons.Outlined.Insights),
    GOALS("goals", "מטרות", Icons.Filled.Flag, Icons.Outlined.Flag),
    PROFILE("profile", "אני", Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
fun MaximumApp(viewModel: MaximumViewModel) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val todayTasks by viewModel.todayTasks.collectAsStateWithLifecycle()
    val tomorrowTasks by viewModel.tomorrowTasks.collectAsStateWithLifecycle()
    val allTasks by viewModel.allTasks.collectAsStateWithLifecycle()
    val todayCheckIn by viewModel.todayCheckIn.collectAsStateWithLifecycle()
    val weeklyCompletedCount by viewModel.weeklyCompletedCount.collectAsStateWithLifecycle()
    val allGoals by viewModel.allGoals.collectAsStateWithLifecycle()
    val allGoalSteps by viewModel.allGoalSteps.collectAsStateWithLifecycle()
    val activeHabits by viewModel.activeHabits.collectAsStateWithLifecycle()
    val allHabitLogs by viewModel.allHabitLogs.collectAsStateWithLifecycle()
    val allMemoryItems by viewModel.allMemoryItems.collectAsStateWithLifecycle()
    val allSummaries by viewModel.allSummaries.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val coachUiState by viewModel.coachUiState.collectAsStateWithLifecycle()
    val breakdownState by viewModel.breakdownState.collectAsStateWithLifecycle()
    val summaryGenState by viewModel.summaryGenState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var coachPrefillPrompt by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    MaximumTheme(
        themeMode = preferences.themeMode,
        textScale = preferences.textScale
    ) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: MaximumTab.HOME.route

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
                    if (!useRail) {
                        androidx.compose.foundation.layout.Column {
                            androidx.compose.material3.HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outline
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp
                            ) {
                                MaximumTab.entries.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab) },
                                        colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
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
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            MaximumTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab) },
                                    colors = androidx.compose.material3.NavigationRailItemDefaults.colors(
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

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = MaximumTab.HOME.route,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 720.dp)
                        ) {
                            composable(MaximumTab.HOME.route) {
                                HomeScreen(
                                    userName = preferences.userName,
                                    todayKey = viewModel.todayKey,
                                    tomorrowKey = viewModel.tomorrowKey,
                                    todayCheckIn = todayCheckIn,
                                    todayTasks = todayTasks,
                                    tomorrowTasks = tomorrowTasks,
                                    weeklyCompletedCount = weeklyCompletedCount,
                                    latestDailySummary = allSummaries.firstOrNull { it.type == "DAILY" },
                                    summaryGenState = summaryGenState,
                                    reduceAnimations = preferences.reduceAnimations,
                                    onSaveCheckIn = viewModel::saveTodayCheckIn,
                                    onAddTask = viewModel::addTask,
                                    onToggleTask = viewModel::toggleTaskCompleted,
                                    onSetMit = viewModel::setMostImportantTask,
                                    onPostponeTask = viewModel::postponeTaskToTomorrow,
                                    onMoveTaskOrder = viewModel::moveTaskOrder,
                                    onDeleteTask = viewModel::deleteTask,
                                    onOpenCoachWithPrompt = { prompt ->
                                        coachPrefillPrompt = prompt
                                        navigateToTab(MaximumTab.COACH)
                                    },
                                    onGenerateDailySummary = { useAi ->
                                        viewModel.generateSummary(isWeekly = false, useAi = useAi)
                                    }
                                )
                            }

                            composable(MaximumTab.COACH.route) {
                                CoachScreen(
                                    messages = chatMessages,
                                    coachUiState = coachUiState,
                                    isOnline = viewModel.isOnline(),
                                    prefillPrompt = coachPrefillPrompt,
                                    onClearPrefill = { coachPrefillPrompt = null },
                                    onSendMessage = viewModel::sendCoachMessage,
                                    onApproveActions = viewModel::approveProposedActions,
                                    onRejectActions = viewModel::rejectProposedActions,
                                    onDismissError = viewModel::dismissCoachError,
                                    onClearChat = viewModel::clearChatHistory
                                )
                            }

                            composable(MaximumTab.PROGRESS.route) {
                                ProgressScreen(
                                    todayKey = viewModel.todayKey,
                                    tasks = allTasks,
                                    goals = allGoals,
                                    habits = activeHabits,
                                    habitLogs = allHabitLogs,
                                    summaries = allSummaries,
                                    summaryGenState = summaryGenState,
                                    onAddHabit = viewModel::addHabit,
                                    onToggleHabitToday = viewModel::toggleHabitToday,
                                    onDeleteHabit = viewModel::deleteHabit,
                                    onGenerateSummary = viewModel::generateSummary
                                )
                            }

                            composable(MaximumTab.GOALS.route) {
                                GoalsScreen(
                                    goals = allGoals,
                                    goalSteps = allGoalSteps,
                                    breakdownState = breakdownState,
                                    onAddGoal = viewModel::addGoal,
                                    onToggleGoalCompleted = viewModel::toggleGoalCompleted,
                                    onDeleteGoal = viewModel::deleteGoal,
                                    onAddStep = viewModel::addGoalStep,
                                    onToggleStep = viewModel::toggleGoalStep,
                                    onDeleteStep = viewModel::deleteGoalStep,
                                    onRequestAiBreakdown = viewModel::requestAiGoalBreakdown,
                                    onConfirmBreakdown = viewModel::confirmBreakdownSteps,
                                    onDismissBreakdown = viewModel::dismissBreakdown
                                )
                            }

                            composable(MaximumTab.PROFILE.route) {
                                ProfileScreen(
                                    preferences = preferences,
                                    memoryItems = allMemoryItems,
                                    summaries = allSummaries,
                                    onUpdateUserName = viewModel::updateUserName,
                                    onAddMemory = viewModel::addMemoryItem,
                                    onUpdateMemory = viewModel::updateMemoryItem,
                                    onPromoteHypothesis = viewModel::promoteHypothesisToInsight,
                                    onDeleteMemory = viewModel::deleteMemoryItem,
                                    onDeleteSummary = viewModel::deleteSummary,
                                    onThemeChange = viewModel::updateThemeMode,
                                    onTextScaleChange = viewModel::updateTextScale,
                                    onReduceAnimationsChange = viewModel::updateReduceAnimations,
                                    onUpdateCheckInReminder = viewModel::updateDailyCheckInReminder,
                                    onUpdateSummaryReminder = viewModel::updateDailySummaryReminder,
                                    onUpdateWeeklyReminder = viewModel::updateWeeklySummaryReminder,
                                    onExportJson = viewModel::exportBackupJson,
                                    onImportJson = viewModel::importBackupJson,
                                    onClearAllData = viewModel::clearAllLocalData
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

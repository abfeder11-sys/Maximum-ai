package com.example.ui

import com.example.ai.AiProgressInsightResult
import com.example.ai.CoachPlanDraft
import com.example.ai.ProposedAction
import com.example.data.local.GoalEntity

sealed interface CoachUiState {
    data object Idle : CoachUiState
    data object Loading : CoachUiState
    data class Streaming(val partialText: String) : CoachUiState
    data class Error(val message: String) : CoachUiState
}

sealed interface BreakdownUiState {
    data object Idle : BreakdownUiState
    data object Loading : BreakdownUiState
    data class Ready(val goal: GoalEntity, val suggestedSteps: List<String>) : BreakdownUiState
    data class Error(val message: String) : BreakdownUiState
}

sealed interface CoachPlanUiState {
    data object Idle : CoachPlanUiState
    data object Loading : CoachPlanUiState
    data class Ready(val draft: CoachPlanDraft) : CoachPlanUiState
    data class Error(val message: String) : CoachPlanUiState
}

sealed interface DailyThreeSuggestState {
    data object Idle : DailyThreeSuggestState
    data object Loading : DailyThreeSuggestState
    data class Ready(val actions: List<ProposedAction>) : DailyThreeSuggestState
    data class Error(val message: String) : DailyThreeSuggestState
}

sealed interface SummaryGenerationState {
    data object Idle : SummaryGenerationState
    data object Loading : SummaryGenerationState
    data class Error(val message: String) : SummaryGenerationState
}

sealed interface ProgressInsightsUiState {
    data object Idle : ProgressInsightsUiState
    data object Loading : ProgressInsightsUiState
    data class Ready(val result: AiProgressInsightResult) : ProgressInsightsUiState
    data class Error(val message: String) : ProgressInsightsUiState
}

sealed interface AiTestState {
    data object Idle : AiTestState
    data object Testing : AiTestState
    data class Success(val message: String) : AiTestState
    data class Error(val message: String) : AiTestState
}

data class FocusTimerUiState(
    val durationMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val isBreak: Boolean = false,
    val associatedTaskId: Long? = null,
    val associatedTaskTitle: String = "",
    val startedAtEpochMs: Long = 0L
)

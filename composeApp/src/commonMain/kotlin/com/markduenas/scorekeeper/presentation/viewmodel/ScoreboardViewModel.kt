package com.markduenas.scorekeeper.presentation.viewmodel

import cafe.adriel.voyager.core.model.ScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import com.markduenas.scorekeeper.data.models.*
import com.markduenas.scorekeeper.data.repository.FirestoreRepository
import com.markduenas.scorekeeper.data.repository.ScorekeeperRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.markduenas.scorekeeper.currentTimeMs
import kotlin.random.Random

data class ScoreboardUiState(
    val scoreboard: Scoreboard? = null,
    val scoreEvents: List<ScoreEvent> = emptyList(),
    val isLoading: Boolean = false,
    val winner: Participant? = null,
    val showWinnerDialog: Boolean = false,
    val templateSaved: Boolean = false,
    val templateShareError: String? = null
)

fun normalizeScoreboardName(raw: String): String? =
    raw.trim().takeIf { it.isNotEmpty() }

/**
 * Determines the current unique winner for [scoreboard], or `null` if there is none.
 *
 * Returns `null` when:
 * - [scoreboard] is null or has no participants.
 * - [Scoreboard.winCondition] is [WinCondition.NONE] or [Scoreboard.scoringMode] is [ScoringMode.NO_WINNER].
 * - All participants are still at `0.0` (prevents an immediate false winner popup at game start).
 * - Two or more participants are tied for the winning score.
 */
fun detectWinner(scoreboard: Scoreboard?): Participant? {
    if (scoreboard == null) return null
    if (scoreboard.winCondition == WinCondition.NONE) return null
    val participants = scoreboard.participants
    if (participants.isEmpty()) return null
    if (participants.all { it.score == 0.0 }) return null
    return when (scoreboard.scoringMode) {
        ScoringMode.HIGHEST_WINS -> {
            val bestScore = participants.maxOf { it.score }
            participants.filter { it.score == bestScore }.singleOrNull()
        }
        ScoringMode.LOWEST_WINS -> {
            val bestScore = participants.minOf { it.score }
            participants.filter { it.score == bestScore }.singleOrNull()
        }
        ScoringMode.NO_WINNER -> null
    }
}

class ScoreboardViewModel(
    private val repository: ScorekeeperRepository,
    private val firestoreRepository: FirestoreRepository,
    val scoreboardId: String
) : ScreenModel {

    private val _uiState = MutableStateFlow(ScoreboardUiState())
    val uiState: StateFlow<ScoreboardUiState> = _uiState

    // Track winner IDs that the user has already dismissed so we don't re-show
    private val dismissedWinnerIds = mutableSetOf<String>()

    init {
        load()
    }

    fun load() {
        screenModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val scoreboard = repository.getScoreboard(scoreboardId)
            val events = repository.getScoreEvents(scoreboardId)
            val winner = detectWinner(scoreboard)
            val showDialog = winner != null && winner.id !in dismissedWinnerIds
            _uiState.value = ScoreboardUiState(
                scoreboard = scoreboard,
                scoreEvents = events,
                winner = winner,
                showWinnerDialog = showDialog
            )
        }
    }

    fun adjustScore(participant: Participant, delta: Double, actionType: ActionType = if (delta >= 0) ActionType.INCREMENT else ActionType.DECREMENT) {
        val sb = _uiState.value.scoreboard ?: return
        val rawScore = participant.score + delta
        val newScore = if (!sb.negativeScoresAllowed) maxOf(0.0, rawScore) else rawScore
        val event = ScoreEvent(
            id = generateId(),
            scoreboardId = scoreboardId,
            participantId = participant.id,
            timestamp = currentTimeMs(),
            previousScore = participant.score,
            newScore = newScore,
            delta = newScore - participant.score,
            actionType = actionType,
            structureIndex = sb.currentStructureIndex
        )
        screenModelScope.launch {
            repository.updateParticipantScore(participant.id, newScore, event)
            load()
        }
    }

    fun setScore(participant: Participant, newScore: Double) {
        adjustScore(participant, newScore - participant.score, ActionType.SET)
    }

    fun resetScore(participant: Participant) {
        adjustScore(participant, -participant.score, ActionType.RESET)
    }

    fun undo() {
        screenModelScope.launch {
            repository.undoLastEvent(scoreboardId)
            load()
        }
    }

    fun advanceStructure() {
        val sb = _uiState.value.scoreboard ?: return
        screenModelScope.launch {
            repository.advanceStructure(scoreboardId, sb.currentStructureIndex + 1)
            load()
        }
    }

    fun completeGame() {
        screenModelScope.launch {
            repository.completeScoreboard(scoreboardId)
            load()
        }
    }

    fun renameScoreboard(name: String) {
        val clean = normalizeScoreboardName(name) ?: return
        screenModelScope.launch {
            repository.renameScoreboard(scoreboardId, clean)
            _uiState.update { state ->
                state.copy(scoreboard = state.scoreboard?.copy(name = clean))
            }
        }
    }

    fun dismissWinnerDialog() {
        _uiState.value.winner?.id?.let { dismissedWinnerIds.add(it) }
        _uiState.value = _uiState.value.copy(showWinnerDialog = false)
    }

    private fun generateId(): String =
        (1..16).map { "abcdefghijklmnopqrstuvwxyz0123456789"[Random.nextInt(36)] }.joinToString("")

    fun saveAsTemplate(templateName: String, shareWithCommunity: Boolean = false) {
        val scoreboard = _uiState.value.scoreboard ?: return
        screenModelScope.launch {
            val template = Template(
                id = generateId(),
                name = templateName,
                category = "My Templates",
                defaultParticipantCount = scoreboard.participants.size.coerceAtLeast(2),
                scoringMode = scoreboard.scoringMode,
                defaultIncrement = scoreboard.defaultIncrement,
                customIncrements = scoreboard.customIncrements,
                structureType = scoreboard.structureType,
                structureLabel = scoreboard.structureLabel,
                winCondition = scoreboard.winCondition,
                isUserCreated = true
            )
            // Save locally — mark as pending community share if requested
            repository.saveUserTemplate(template, pendingCommunityShare = shareWithCommunity)
            _uiState.value = _uiState.value.copy(templateSaved = true, templateShareError = null)
            if (shareWithCommunity) {
                val result = firestoreRepository.shareCommunityTemplate(template)
                if (result.isSuccess) {
                    // Uploaded successfully — clear the pending flag
                    repository.clearPendingCommunityShare(template.id)
                }
                // On failure it stays marked as pending and will be retried on next auth
            }
        }
    }

    fun clearTemplateSaved() {
        _uiState.value = _uiState.value.copy(templateSaved = false, templateShareError = null)
    }
}

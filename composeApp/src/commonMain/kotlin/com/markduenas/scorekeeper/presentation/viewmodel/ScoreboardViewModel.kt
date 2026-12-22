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
    val templateSaved: Boolean = false,
    val templateShareError: String? = null
)

fun normalizeScoreboardName(raw: String): String? =
    raw.trim().takeIf { it.isNotEmpty() }

class ScoreboardViewModel(
    private val repository: ScorekeeperRepository,
    private val firestoreRepository: FirestoreRepository,
    val scoreboardId: String
) : ScreenModel {

    private val _uiState = MutableStateFlow(ScoreboardUiState())
    val uiState: StateFlow<ScoreboardUiState> = _uiState

    init {
        load()
    }

    fun load() {
        screenModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val scoreboard = repository.getScoreboard(scoreboardId)
            val events = repository.getScoreEvents(scoreboardId)
            _uiState.value = ScoreboardUiState(
                scoreboard = scoreboard,
                scoreEvents = events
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

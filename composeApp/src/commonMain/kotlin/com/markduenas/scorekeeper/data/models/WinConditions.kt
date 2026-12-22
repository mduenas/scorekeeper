package com.markduenas.scorekeeper.data.models

fun ScoringMode.toWinCondition(): WinCondition = when (this) {
    ScoringMode.HIGHEST_WINS -> WinCondition.HIGHEST_SCORE
    ScoringMode.LOWEST_WINS -> WinCondition.LOWEST_SCORE
    ScoringMode.NO_WINNER -> WinCondition.NONE
}

/**
 * Resolves the [WinCondition] for a new [Scoreboard] started from [template].
 *
 * The result always agrees with [selectedMode], the radio option the user sees. [template]'s
 * own condition is kept only when its mode still matches and it names a condition.
 */
fun resolveWinCondition(template: Template?, selectedMode: ScoringMode): WinCondition {
    val templateCondition = template?.winCondition ?: WinCondition.NONE
    val keepTemplate = template?.scoringMode == selectedMode &&
        selectedMode != ScoringMode.NO_WINNER &&
        templateCondition != WinCondition.NONE
    return if (keepTemplate) templateCondition else selectedMode.toWinCondition()
}

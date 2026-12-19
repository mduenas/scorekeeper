package com.markduenas.scorekeeper.data.models

fun ScoringMode.toWinCondition(): WinCondition = when (this) {
    ScoringMode.HIGHEST_WINS -> WinCondition.HIGHEST_SCORE
    ScoringMode.LOWEST_WINS -> WinCondition.LOWEST_SCORE
    ScoringMode.NO_WINNER -> WinCondition.NONE
}

/**
 * Resolves the [WinCondition] for a new [Scoreboard] started from [template].
 *
 * - If [selectedMode] is [ScoringMode.NO_WINNER], always returns [WinCondition.NONE].
 * - If [template] is null, derives the condition from [selectedMode].
 * - If the user overrode the template's scoring mode radio button
 *   ([selectedMode] != [template.scoringMode]), derives from [selectedMode]
 *   instead of keeping a stale [Template.winCondition].
 * - Otherwise preserves [Template.winCondition] when it is not [WinCondition.NONE].
 *   When [Template.winCondition] is [WinCondition.NONE]:
 *   - Legacy user/community templates saved before `winCondition` was persisted are
 *     backfilled via [ScoringMode.toWinCondition].
 *   - Built-in templates that intentionally use [WinCondition.NONE] (e.g. `blank`,
 *     `counter`) remain [WinCondition.NONE].
 */
fun resolveWinCondition(
    template: Template?,
    templateIsUserOwned: Boolean,
    selectedMode: ScoringMode
): WinCondition {
    if (selectedMode == ScoringMode.NO_WINNER) return WinCondition.NONE
    if (template == null) return selectedMode.toWinCondition()
    if (selectedMode != template.scoringMode) return selectedMode.toWinCondition()
    if (template.winCondition != WinCondition.NONE) return template.winCondition
    return if (templateIsUserOwned) selectedMode.toWinCondition() else WinCondition.NONE
}

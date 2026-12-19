package com.markduenas.scorekeeper

import com.markduenas.scorekeeper.data.models.Participant
import com.markduenas.scorekeeper.data.models.Scoreboard
import com.markduenas.scorekeeper.data.models.ScoringMode
import com.markduenas.scorekeeper.data.models.WinCondition
import com.markduenas.scorekeeper.presentation.viewmodel.detectWinner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DetectWinnerTest {

    private fun participant(id: String, name: String, score: Double) = Participant(
        id = id,
        scoreboardId = "sb-1",
        name = name,
        score = score
    )

    private fun scoreboard(
        scoringMode: ScoringMode = ScoringMode.HIGHEST_WINS,
        winCondition: WinCondition = WinCondition.HIGHEST_SCORE,
        participants: List<Participant>
    ) = Scoreboard(
        id = "sb-1",
        name = "Test Game",
        createdAt = 1L,
        updatedAt = 1L,
        scoringMode = scoringMode,
        winCondition = winCondition,
        participants = participants
    )

    @Test
    fun returnsNullWhenScoreboardMissingOrDisabledOrEmpty() {
        assertNull(detectWinner(null))
        assertNull(
            detectWinner(
                scoreboard(
                    scoringMode = ScoringMode.HIGHEST_WINS,
                    winCondition = WinCondition.NONE,
                    participants = listOf(participant("p1", "Alice", 10.0), participant("p2", "Bob", 2.0))
                )
            )
        )
        assertNull(
            detectWinner(
                scoreboard(
                    scoringMode = ScoringMode.NO_WINNER,
                    winCondition = WinCondition.HIGHEST_SCORE,
                    participants = listOf(participant("p1", "Alice", 10.0), participant("p2", "Bob", 2.0))
                )
            )
        )
        assertNull(
            detectWinner(
                scoreboard(
                    scoringMode = ScoringMode.HIGHEST_WINS,
                    winCondition = WinCondition.HIGHEST_SCORE,
                    participants = emptyList()
                )
            )
        )
    }

    @Test
    fun returnsNullOnInitialAllZeroScores() {
        assertNull(
            detectWinner(
                scoreboard(
                    scoringMode = ScoringMode.HIGHEST_WINS,
                    winCondition = WinCondition.HIGHEST_SCORE,
                    participants = listOf(participant("p1", "Player 1", 0.0), participant("p2", "Player 2", 0.0))
                )
            )
        )
        assertNull(
            detectWinner(
                scoreboard(
                    scoringMode = ScoringMode.LOWEST_WINS,
                    winCondition = WinCondition.LOWEST_SCORE,
                    participants = listOf(participant("p1", "Player 1", 0.0), participant("p2", "Player 2", -0.0))
                )
            )
        )
        assertNull(
            detectWinner(
                scoreboard(
                    scoringMode = ScoringMode.HIGHEST_WINS,
                    winCondition = WinCondition.FIRST_TO_TARGET,
                    participants = listOf(participant("p1", "Player 1", 0.0))
                )
            )
        )
    }

    @Test
    fun highestWinsReturnsUniqueLeaderOrNullOnTie() {
        val alice = participant("p1", "Alice", 0.0)
        val bob = participant("p2", "Bob", 5.0)
        assertEquals(
            bob,
            detectWinner(scoreboard(ScoringMode.HIGHEST_WINS, WinCondition.HIGHEST_SCORE, listOf(alice, bob)))
        )

        val tied = listOf(
            participant("p1", "Alice", 5.0),
            participant("p2", "Bob", 5.0),
            participant("p3", "Cara", 1.0)
        )
        assertNull(detectWinner(scoreboard(ScoringMode.HIGHEST_WINS, WinCondition.HIGHEST_SCORE, tied)))

        val negLeader = participant("p1", "Alice", -2.0)
        val negTrailer = participant("p2", "Bob", -5.0)
        assertEquals(
            negLeader,
            detectWinner(scoreboard(ScoringMode.HIGHEST_WINS, WinCondition.HIGHEST_SCORE, listOf(negLeader, negTrailer)))
        )
    }

    @Test
    fun lowestWinsReturnsUniqueLeaderOrNullOnTie() {
        val alice = participant("p1", "Alice", 0.0)
        val bob = participant("p2", "Bob", 5.0)
        assertEquals(
            alice,
            detectWinner(scoreboard(ScoringMode.LOWEST_WINS, WinCondition.LOWEST_SCORE, listOf(alice, bob)))
        )

        val tied = listOf(participant("p1", "Alice", 3.0), participant("p2", "Bob", 3.0))
        assertNull(detectWinner(scoreboard(ScoringMode.LOWEST_WINS, WinCondition.LOWEST_SCORE, tied)))

        val p1 = participant("p1", "Alice", 2.0)
        val p2 = participant("p2", "Bob", 5.0)
        val p3 = participant("p3", "Cara", 8.0)
        assertEquals(
            p1,
            detectWinner(scoreboard(ScoringMode.LOWEST_WINS, WinCondition.LOWEST_SCORE, listOf(p1, p2, p3)))
        )
    }

    @Test
    fun firstToTargetFollowsScoringModeAfterNonZeroScores() {
        val p1 = participant("p1", "Alice", 10.0)
        val p2 = participant("p2", "Bob", 20.0)
        assertEquals(
            p2,
            detectWinner(scoreboard(ScoringMode.HIGHEST_WINS, WinCondition.FIRST_TO_TARGET, listOf(p1, p2)))
        )
    }
}

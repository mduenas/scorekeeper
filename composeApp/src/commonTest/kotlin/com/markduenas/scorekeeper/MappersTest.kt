package com.markduenas.scorekeeper

import com.markduenas.scorekeeper.data.models.ActionType
import com.markduenas.scorekeeper.data.models.Participant
import com.markduenas.scorekeeper.data.models.ScoreEvent
import com.markduenas.scorekeeper.data.models.Scoreboard
import com.markduenas.scorekeeper.data.models.ScoreboardStatus
import com.markduenas.scorekeeper.data.models.ScoringMode
import com.markduenas.scorekeeper.data.models.StructureType
import com.markduenas.scorekeeper.data.models.Template
import com.markduenas.scorekeeper.data.models.WinCondition
import com.markduenas.scorekeeper.data.repository.toDb
import com.markduenas.scorekeeper.data.repository.toDomain
import kotlin.test.Test
import kotlin.test.assertEquals

class MappersTest {

    @Test
    fun templateRoundTripsAllWinConditions() {
        WinCondition.entries.forEach { winCondition ->
            val template = Template(
                id = "tmpl-${winCondition.name.lowercase()}",
                name = "Custom ${winCondition.name}",
                category = "My Templates",
                defaultParticipantCount = 4,
                scoringMode = ScoringMode.LOWEST_WINS,
                defaultIncrement = 2.5,
                customIncrements = listOf(0.5, 2.5, 10.0),
                structureType = StructureType.ROUNDS,
                structureLabel = "Round",
                winCondition = winCondition,
                isUserCreated = true
            )

            val db = template.toDb(createdAt = 12345L, pendingCommunityShare = true)
            assertEquals(winCondition.name.lowercase(), db.winCondition)
            assertEquals(1L, db.pendingCommunityShare)
            assertEquals(template, db.toDomain())
        }
    }

    @Test
    fun templateRoundTripsEmptyIncrementsAndAllModes() {
        ScoringMode.entries.forEach { mode ->
            StructureType.entries.forEach { structure ->
                val template = Template(
                    id = "t-${mode.name}-${structure.name}",
                    name = "Test",
                    category = "My Templates",
                    defaultParticipantCount = 2,
                    scoringMode = mode,
                    defaultIncrement = 1.0,
                    customIncrements = emptyList(),
                    structureType = structure,
                    structureLabel = "Turn",
                    winCondition = WinCondition.NONE,
                    isUserCreated = true
                )
                assertEquals(template, template.toDb(createdAt = 1L).toDomain())
            }
        }
    }

    @Test
    fun scoreboardRoundTripsAllWinConditionsAndFields() {
        WinCondition.entries.forEach { winCondition ->
            val scoreboard = Scoreboard(
                id = "sb-${winCondition.name.lowercase()}",
                name = "Friday Night",
                createdAt = 100L,
                updatedAt = 200L,
                status = ScoreboardStatus.ACTIVE,
                templateId = "tmpl-1",
                scoringMode = ScoringMode.HIGHEST_WINS,
                negativeScoresAllowed = false,
                decimalScoresAllowed = true,
                defaultIncrement = 5.0,
                customIncrements = listOf(1.0, 5.0, 12.5),
                structureType = StructureType.HANDS,
                structureLabel = "Hand",
                currentStructureIndex = 3,
                winCondition = winCondition,
                notes = "House rules",
                participants = emptyList()
            )

            val db = scoreboard.toDb()
            assertEquals(winCondition.name.lowercase(), db.winCondition)
            assertEquals(scoreboard, db.toDomain())
        }
    }

    @Test
    fun scoreboardRoundTripsStatusesAndNullTemplateId() {
        ScoreboardStatus.entries.forEach { status ->
            val scoreboard = Scoreboard(
                id = "sb-status-${status.name}",
                name = "Status Test",
                createdAt = 1L,
                updatedAt = 2L,
                status = status,
                templateId = null,
                scoringMode = ScoringMode.NO_WINNER,
                negativeScoresAllowed = true,
                decimalScoresAllowed = false,
                defaultIncrement = 1.0,
                customIncrements = emptyList(),
                structureType = StructureType.NONE,
                structureLabel = "Round",
                currentStructureIndex = 0,
                winCondition = WinCondition.NONE,
                notes = ""
            )
            assertEquals(scoreboard, scoreboard.toDb().toDomain())
        }
    }

    @Test
    fun participantRoundTrip() {
        val participant = Participant(
            id = "p1",
            scoreboardId = "sb1",
            name = "Alice",
            score = 42.5,
            color = "#2196F3",
            icon = "star",
            sortOrder = 1,
            isActive = false
        )
        assertEquals(participant, participant.toDb().toDomain())
    }

    @Test
    fun scoreEventRoundTrip() {
        val event = ScoreEvent(
            id = "e1",
            scoreboardId = "sb1",
            participantId = "p1",
            timestamp = 999L,
            previousScore = 10.0,
            newScore = 15.0,
            delta = 5.0,
            actionType = ActionType.INCREMENT,
            structureIndex = 2,
            note = "Bonus",
            undoneAt = 1005L
        )
        assertEquals(event, event.toDb().toDomain())
    }
}

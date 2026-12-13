package com.markduenas.scorekeeper.data.repository

import com.markduenas.scorekeeper.data.models.ActionType
import com.markduenas.scorekeeper.data.models.Participant
import com.markduenas.scorekeeper.data.models.ScoreEvent
import com.markduenas.scorekeeper.data.models.Scoreboard
import com.markduenas.scorekeeper.data.models.ScoreboardStatus
import com.markduenas.scorekeeper.data.models.ScoringMode
import com.markduenas.scorekeeper.data.models.StructureType
import com.markduenas.scorekeeper.data.models.Template
import com.markduenas.scorekeeper.data.models.WinCondition
import com.markduenas.scorekeeper.db.Participant as DbParticipant
import com.markduenas.scorekeeper.db.ScoreEvent as DbScoreEvent
import com.markduenas.scorekeeper.db.Scoreboard as DbScoreboard
import com.markduenas.scorekeeper.db.UserTemplate as DbUserTemplate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MappersTest {

    private val scoreboard = Scoreboard(
        id = "sb1",
        name = "Friday Hearts",
        createdAt = 1_700_000_000_000,
        updatedAt = 1_700_000_100_000,
        status = ScoreboardStatus.COMPLETED,
        templateId = "hearts",
        scoringMode = ScoringMode.LOWEST_WINS,
        negativeScoresAllowed = false,
        decimalScoresAllowed = true,
        defaultIncrement = 0.5,
        customIncrements = listOf(1.0, 5.0, 13.0, 26.0),
        structureType = StructureType.ROUNDS,
        structureLabel = "Round",
        currentStructureIndex = 3,
        winCondition = WinCondition.LOWEST_SCORE,
        notes = "Shoot the moon counts"
    )

    // Scoreboard

    @Test
    fun scoreboardToDbStoresEnumsLowercaseAndFlagsAsZeroOrOne() {
        val db = scoreboard.toDb()

        assertEquals("completed", db.status)
        assertEquals("lowest_wins", db.scoringMode)
        assertEquals("rounds", db.structureType)
        assertEquals("lowest_score", db.winCondition)
        assertEquals(0L, db.negativeScoresAllowed)
        assertEquals(1L, db.decimalScoresAllowed)
        assertEquals(3L, db.currentStructureIndex)
        assertEquals("[1.0,5.0,13.0,26.0]", db.customIncrements)
    }

    @Test
    fun scoreboardDefaultsMatchTheSqlColumnDefaults() {
        // The .sq schema defaults are 'active', 'highest_wins', 'none', 'none', '[]'.
        val db = Scoreboard(id = "x", name = "x", createdAt = 0, updatedAt = 0).toDb()

        assertEquals("active", db.status)
        assertEquals("highest_wins", db.scoringMode)
        assertEquals("none", db.structureType)
        assertEquals("none", db.winCondition)
        assertEquals("[]", db.customIncrements)
        assertEquals(1L, db.negativeScoresAllowed)
        assertEquals(0L, db.decimalScoresAllowed)
    }

    @Test
    fun scoreboardRoundTripsThroughTheDatabaseRow() {
        assertEquals(scoreboard, scoreboard.toDb().toDomain())
    }

    @Test
    fun scoreboardRoundTripKeepsNullTemplateAndEmptyIncrements() {
        val plain = scoreboard.copy(templateId = null, customIncrements = emptyList())

        assertEquals(plain, plain.toDb().toDomain())
    }

    @Test
    fun scoreboardToDomainDoesNotLoadParticipants() {
        val withPlayers = scoreboard.copy(participants = listOf(Participant("p1", "sb1", "Ann")))

        assertEquals(emptyList(), withPlayers.toDb().toDomain().participants)
    }

    @Test
    fun scoreboardToDomainTreatsAnyNonZeroFlagAsTrue() {
        val row = scoreboard.toDb().copy(negativeScoresAllowed = 2L, decimalScoresAllowed = 0L)

        val domain = row.toDomain()

        assertTrue(domain.negativeScoresAllowed)
        assertFalse(domain.decimalScoresAllowed)
    }

    @Test
    fun scoreboardToDomainReadsUppercaseEnumValues() {
        val row = scoreboard.toDb().copy(status = "ARCHIVED", scoringMode = "No_Winner")

        val domain = row.toDomain()

        assertEquals(ScoreboardStatus.ARCHIVED, domain.status)
        assertEquals(ScoringMode.NO_WINNER, domain.scoringMode)
    }

    @Test
    fun scoreboardToDomainReadsIncrementsWrittenAsKotlinListText() {
        // ScorekeeperRepository.updateScoreboardMeta writes customIncrements with List.toString(),
        // which puts a space after each comma. The reader must still accept that form.
        val row = scoreboard.toDb().copy(customIncrements = listOf(1.0, 2.5).toString())

        assertEquals(listOf(1.0, 2.5), row.toDomain().customIncrements)
    }

    @Test
    fun scoreboardToDomainReadsWholeNumberIncrements() {
        val row = scoreboard.toDb().copy(customIncrements = "[1,5,10]")

        assertEquals(listOf(1.0, 5.0, 10.0), row.toDomain().customIncrements)
    }

    // Participant

    @Test
    fun participantRoundTripsThroughTheDatabaseRow() {
        val participant = Participant(
            id = "p1", scoreboardId = "sb1", name = "Ann", score = -12.5,
            color = "#F44336", icon = "star", sortOrder = 2, isActive = false
        )

        assertEquals(participant, participant.toDb().toDomain())
    }

    @Test
    fun participantToDbStoresActiveFlagAndOrderAsLongs() {
        val db = Participant(id = "p1", scoreboardId = "sb1", name = "Ann", sortOrder = 4).toDb()

        assertEquals(1L, db.isActive)
        assertEquals(4L, db.sortOrder)
        assertEquals("#2196F3", db.color)
        assertNull(db.icon)
    }

    @Test
    fun participantToDomainTreatsZeroAsInactive() {
        val row = DbParticipant("p1", "sb1", "Ann", 3.0, "#2196F3", null, 0L, 0L)

        assertFalse(row.toDomain().isActive)
    }

    // ScoreEvent

    @Test
    fun scoreEventRoundTripsForEveryActionType() {
        ActionType.entries.forEach { type ->
            val event = ScoreEvent(
                id = "e-$type", scoreboardId = "sb1", participantId = "p1", timestamp = 1_000,
                previousScore = 10.0, newScore = 7.0, delta = -3.0, actionType = type,
                structureIndex = 2, note = "note", undoneAt = 2_000
            )

            assertEquals(event, event.toDb().toDomain(), "round trip for $type")
        }
    }

    @Test
    fun scoreEventToDbStoresActionTypeLowercase() {
        val event = ScoreEvent("e1", "sb1", "p1", 1_000, 0.0, 1.0, 1.0, ActionType.PENALTY)

        val db = event.toDb()

        assertEquals("penalty", db.actionType)
        assertEquals(0L, db.structureIndex)
        assertNull(db.note)
        assertNull(db.undoneAt)
    }

    @Test
    fun scoreEventToDomainKeepsUndoneTimestamp() {
        val row = DbScoreEvent("e1", "sb1", "p1", 1_000, 5.0, 6.0, 1.0, "increment", 1L, null, 9_999)

        val event = row.toDomain()

        assertEquals(ActionType.INCREMENT, event.actionType)
        assertEquals(9_999L, event.undoneAt)
        assertEquals(1, event.structureIndex)
    }

    // Template

    private val template = Template(
        id = "t1",
        name = "Family Golf",
        category = "My Templates",
        defaultParticipantCount = 4,
        scoringMode = ScoringMode.LOWEST_WINS,
        defaultIncrement = 1.0,
        customIncrements = listOf(1.0, 2.0, 3.0),
        structureType = StructureType.HOLES,
        structureLabel = "Hole",
        winCondition = WinCondition.LOWEST_SCORE,
        isUserCreated = true
    )

    @Test
    fun templateToDbUsesGivenCreatedAtAndPendingShareFlag() {
        val db = template.toDb(createdAt = 42L, pendingCommunityShare = true)

        assertEquals(42L, db.createdAt)
        assertEquals(1L, db.pendingCommunityShare)
        assertEquals("holes", db.structureType)
        assertEquals("[1.0,2.0,3.0]", db.customIncrements)
    }

    @Test
    fun templateToDbIsNotPendingShareByDefault() {
        assertEquals(0L, template.toDb(createdAt = 0L).pendingCommunityShare)
    }

    @Test
    fun templateRoundTripsThroughTheDatabaseRow() {
        assertEquals(template, template.toDb(createdAt = 0L).toDomain())
    }

    @Test
    fun userTemplateRowAlwaysMapsToAUserCreatedTemplate() {
        val builtInStyle = template.copy(isUserCreated = false)

        assertTrue(builtInStyle.toDb(createdAt = 0L).toDomain().isUserCreated)
    }

    @Test
    fun userTemplateToDomainReadsEveryField() {
        val row = DbUserTemplate(
            "t2", "Quiz", "My Templates", 6L, "no_winner", 2.0, "[]", "custom", "Question",
            "manual", 10L, 0L
        )

        val domain = row.toDomain()

        assertEquals(6, domain.defaultParticipantCount)
        assertEquals(ScoringMode.NO_WINNER, domain.scoringMode)
        assertEquals(2.0, domain.defaultIncrement)
        assertEquals(emptyList(), domain.customIncrements)
        assertEquals(StructureType.CUSTOM, domain.structureType)
        assertEquals("Question", domain.structureLabel)
        assertEquals(WinCondition.MANUAL, domain.winCondition)
    }
}

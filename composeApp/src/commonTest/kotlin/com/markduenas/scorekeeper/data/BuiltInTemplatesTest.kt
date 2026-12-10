package com.markduenas.scorekeeper.data

import com.markduenas.scorekeeper.data.models.ScoringMode
import com.markduenas.scorekeeper.data.models.StructureType
import com.markduenas.scorekeeper.data.models.WinCondition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BuiltInTemplatesTest {

    private val all = BuiltInTemplates.all

    private fun template(id: String) = all.single { it.id == id }

    @Test
    fun templateIdsAreUnique() {
        val duplicates = all.groupBy { it.id }.filterValues { it.size > 1 }.keys

        assertTrue(duplicates.isEmpty(), "duplicate ids: $duplicates")
    }

    @Test
    fun everyTemplateHasANameAndCategory() {
        all.forEach {
            assertTrue(it.name.isNotBlank(), "blank name for ${it.id}")
            assertTrue(it.category.isNotBlank(), "blank category for ${it.id}")
        }
    }

    @Test
    fun noBuiltInTemplateIsMarkedUserCreated() {
        assertTrue(all.none { it.isUserCreated })
    }

    @Test
    fun everyTemplateHasAtLeastOneParticipant() {
        all.forEach { assertTrue(it.defaultParticipantCount >= 1, "${it.id} has no participants") }
    }

    @Test
    fun quickIncrementsArePositiveDistinctAndAscending() {
        all.forEach {
            assertTrue(it.customIncrements.isNotEmpty(), "${it.id} has no increments")
            assertTrue(it.customIncrements.all { inc -> inc > 0.0 }, "${it.id} has a non-positive increment")
            assertEquals(it.customIncrements.sorted().distinct(), it.customIncrements, "${it.id} increments out of order")
        }
    }

    @Test
    fun templatesWithAStructureHaveALabel() {
        all.filter { it.structureType != StructureType.NONE }.forEach {
            assertTrue(it.structureLabel.isNotBlank(), "${it.id} has no structure label")
        }
    }

    @Test
    fun lowestScoreWinConditionOnlyAppearsWithLowestWinsScoring() {
        // A template that crowns the lowest score must also rank the lowest score first, and vice versa.
        all.forEach {
            val lowestWins = it.scoringMode == ScoringMode.LOWEST_WINS
            val lowestScore = it.winCondition == WinCondition.LOWEST_SCORE
            assertEquals(lowestWins, lowestScore, "${it.id}: ${it.scoringMode} with ${it.winCondition}")
        }
    }

    @Test
    fun categoriesAreGenericGamesAndSportsInDeclarationOrder() {
        assertEquals(listOf("Generic", "Games", "Sports"), BuiltInTemplates.categories.keys.toList())
    }

    @Test
    fun categoriesContainEveryTemplateExactlyOnce() {
        val grouped = BuiltInTemplates.categories.values.flatten()

        assertEquals(all.size, grouped.size)
        assertEquals(all.toSet(), grouped.toSet())
    }

    @Test
    fun blankScoreboardIsTheFirstGenericTemplate() {
        val blank = BuiltInTemplates.categories.getValue("Generic").first()

        assertEquals("blank", blank.id)
        assertEquals(2, blank.defaultParticipantCount)
        assertEquals(WinCondition.NONE, blank.winCondition)
        assertEquals(StructureType.NONE, blank.structureType)
    }

    @Test
    fun simpleCounterIsForOneParticipant() {
        assertEquals(1, template("counter").defaultParticipantCount)
    }

    @Test
    fun golfIsLowestScoreByHole() {
        val golf = template("golf")

        assertEquals(ScoringMode.LOWEST_WINS, golf.scoringMode)
        assertEquals(StructureType.HOLES, golf.structureType)
        assertEquals("Hole", golf.structureLabel)
    }

    @Test
    fun heartsIncrementsIncludeTheQueenAndMoonValues() {
        val hearts = template("hearts")

        assertTrue(13.0 in hearts.customIncrements)
        assertTrue(26.0 in hearts.customIncrements)
        assertEquals(ScoringMode.LOWEST_WINS, hearts.scoringMode)
    }

    @Test
    fun basketballOffersOneTwoAndThreePointers() {
        assertEquals(listOf(1.0, 2.0, 3.0), template("basketball").customIncrements)
    }

    @Test
    fun builtInTemplatesUseWholeNumberIncrements() {
        all.forEach { t ->
            assertFalse(t.customIncrements.any { it != kotlin.math.floor(it) }, "${t.id} has a fractional increment")
        }
    }
}

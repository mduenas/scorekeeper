package com.markduenas.scorekeeper

import com.markduenas.scorekeeper.data.BuiltInTemplates
import com.markduenas.scorekeeper.data.models.ScoringMode
import com.markduenas.scorekeeper.data.models.Template
import com.markduenas.scorekeeper.data.models.WinCondition
import com.markduenas.scorekeeper.data.models.resolveWinCondition
import com.markduenas.scorekeeper.data.models.toWinCondition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class WinConditionsTest {

    @Test
    fun scoringModeMapsToWinCondition() {
        assertEquals(WinCondition.HIGHEST_SCORE, ScoringMode.HIGHEST_WINS.toWinCondition())
        assertEquals(WinCondition.LOWEST_SCORE, ScoringMode.LOWEST_WINS.toWinCondition())
        assertEquals(WinCondition.NONE, ScoringMode.NO_WINNER.toWinCondition())
    }

    @Test
    fun noWinnerAlwaysResolvesToNone() {
        val boardGame = BuiltInTemplates.all.first { it.id == "board_game" }
        val cribbage = BuiltInTemplates.all.first { it.id == "cribbage" }
        val userTemplate = Template(
            id = "u1",
            name = "Custom",
            category = "My Templates",
            scoringMode = ScoringMode.HIGHEST_WINS,
            winCondition = WinCondition.HIGHEST_SCORE,
            isUserCreated = true
        )

        assertEquals(WinCondition.NONE, resolveWinCondition(null, false, ScoringMode.NO_WINNER))
        assertEquals(WinCondition.NONE, resolveWinCondition(boardGame, false, ScoringMode.NO_WINNER))
        assertEquals(WinCondition.NONE, resolveWinCondition(cribbage, false, ScoringMode.NO_WINNER))
        assertEquals(WinCondition.NONE, resolveWinCondition(userTemplate, true, ScoringMode.NO_WINNER))
    }

    @Test
    fun nullTemplateDerivesFromSelectedMode() {
        assertEquals(WinCondition.HIGHEST_SCORE, resolveWinCondition(null, false, ScoringMode.HIGHEST_WINS))
        assertEquals(WinCondition.LOWEST_SCORE, resolveWinCondition(null, false, ScoringMode.LOWEST_WINS))
        assertEquals(WinCondition.NONE, resolveWinCondition(null, false, ScoringMode.NO_WINNER))
    }

    @Test
    fun radioOverrideReplacesTemplateWinCondition() {
        val cribbage = BuiltInTemplates.all.first { it.id == "cribbage" }
        val uno = BuiltInTemplates.all.first { it.id == "uno" }
        val blank = BuiltInTemplates.all.first { it.id == "blank" }
        val userFirstToTarget = Template(
            id = "u-ftt",
            name = "Target Game",
            category = "My Templates",
            scoringMode = ScoringMode.HIGHEST_WINS,
            winCondition = WinCondition.FIRST_TO_TARGET,
            isUserCreated = true
        )

        assertEquals(WinCondition.LOWEST_SCORE, resolveWinCondition(cribbage, false, ScoringMode.LOWEST_WINS))
        assertEquals(WinCondition.HIGHEST_SCORE, resolveWinCondition(uno, false, ScoringMode.HIGHEST_WINS))
        assertEquals(WinCondition.LOWEST_SCORE, resolveWinCondition(blank, false, ScoringMode.LOWEST_WINS))
        assertEquals(WinCondition.LOWEST_SCORE, resolveWinCondition(userFirstToTarget, true, ScoringMode.LOWEST_WINS))
    }

    @Test
    fun matchingModePreservesBuiltInWinCondition() {
        val blank = BuiltInTemplates.all.first { it.id == "blank" }
        val counter = BuiltInTemplates.all.first { it.id == "counter" }
        val cribbage = BuiltInTemplates.all.first { it.id == "cribbage" }
        val uno = BuiltInTemplates.all.first { it.id == "uno" }

        assertEquals(WinCondition.NONE, resolveWinCondition(blank, false, ScoringMode.HIGHEST_WINS))
        assertEquals(WinCondition.NONE, resolveWinCondition(counter, false, ScoringMode.HIGHEST_WINS))
        assertEquals(WinCondition.FIRST_TO_TARGET, resolveWinCondition(cribbage, false, ScoringMode.HIGHEST_WINS))
        assertEquals(WinCondition.LOWEST_SCORE, resolveWinCondition(uno, false, ScoringMode.LOWEST_WINS))
    }

    @Test
    fun legacyUserOwnedTemplatesWithNoneBackfillFromMode() {
        val legacyHighest = Template(
            id = "legacy-hi",
            name = "Legacy Highest",
            category = "My Templates",
            scoringMode = ScoringMode.HIGHEST_WINS,
            winCondition = WinCondition.NONE,
            isUserCreated = true
        )
        val legacyLowest = Template(
            id = "legacy-lo",
            name = "Legacy Lowest",
            category = "My Templates",
            scoringMode = ScoringMode.LOWEST_WINS,
            winCondition = WinCondition.NONE,
            isUserCreated = true
        )

        assertEquals(WinCondition.HIGHEST_SCORE, resolveWinCondition(legacyHighest, true, ScoringMode.HIGHEST_WINS))
        assertEquals(WinCondition.LOWEST_SCORE, resolveWinCondition(legacyLowest, true, ScoringMode.LOWEST_WINS))
        assertEquals(WinCondition.LOWEST_SCORE, resolveWinCondition(legacyHighest, true, ScoringMode.LOWEST_WINS))
        assertEquals(WinCondition.HIGHEST_SCORE, resolveWinCondition(legacyLowest, true, ScoringMode.HIGHEST_WINS))
    }

    @Test
    fun userOwnedTemplateWithExplicitWinConditionIsPreservedWhenModeMatches() {
        val custom = Template(
            id = "u-explicit",
            name = "Explicit",
            category = "My Templates",
            scoringMode = ScoringMode.HIGHEST_WINS,
            winCondition = WinCondition.FIRST_TO_TARGET,
            isUserCreated = true
        )

        assertEquals(WinCondition.FIRST_TO_TARGET, resolveWinCondition(custom, true, ScoringMode.HIGHEST_WINS))
    }

    @Test
    fun builtInTemplatesHaveConsistentWinConditions() {
        val genericIds = setOf("blank", "counter")
        BuiltInTemplates.all.forEach { template ->
            if (template.id in genericIds) {
                assertEquals(WinCondition.NONE, template.winCondition, "Expected NONE for ${template.id}")
            } else {
                assertNotEquals(WinCondition.NONE, template.winCondition, "Expected non-NONE for ${template.id}")
            }
        }
    }
}

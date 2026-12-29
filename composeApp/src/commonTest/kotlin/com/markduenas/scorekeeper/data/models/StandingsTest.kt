package com.markduenas.scorekeeper.data.models

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StandingsTest {

    private fun participant(id: String, score: Double, name: String = id, sortOrder: Int = 0) =
        Participant(
            id = id,
            scoreboardId = "sb1",
            name = name,
            score = score,
            sortOrder = sortOrder
        )

    @Test
    fun highestWinsRanksDescending() {
        val participants = listOf(
            participant("p1", 10.0),
            participant("p2", 25.0),
            participant("p3", 18.0)
        )
        val standings = computeStandings(participants, ScoringMode.HIGHEST_WINS)
        assertEquals(Standing(3, false), standings["p1"])
        assertEquals(Standing(1, false), standings["p2"])
        assertEquals(Standing(2, false), standings["p3"])
    }

    @Test
    fun lowestWinsRanksAscending() {
        val participants = listOf(
            participant("p1", 10.0),
            participant("p2", 25.0),
            participant("p3", 4.0)
        )
        val standings = computeStandings(participants, ScoringMode.LOWEST_WINS)
        assertEquals(Standing(2, false), standings["p1"])
        assertEquals(Standing(3, false), standings["p2"])
        assertEquals(Standing(1, false), standings["p3"])
    }

    @Test
    fun tiedLeadersShareFirstAndNextIsThird() {
        val participants = listOf(
            participant("p1", 20.0),
            participant("p2", 20.0),
            participant("p3", 15.0)
        )
        val standings = computeStandings(participants, ScoringMode.HIGHEST_WINS)
        assertEquals(Standing(1, true), standings["p1"])
        assertEquals(Standing(1, true), standings["p2"])
        assertEquals(Standing(3, false), standings["p3"])
    }

    @Test
    fun tieForSecondSkipsThird() {
        val participants = listOf(
            participant("p1", 30.0),
            participant("p2", 20.0),
            participant("p3", 20.0),
            participant("p4", 10.0)
        )
        val standings = computeStandings(participants, ScoringMode.HIGHEST_WINS)
        assertEquals(Standing(1, false), standings["p1"])
        assertEquals(Standing(2, true), standings["p2"])
        assertEquals(Standing(2, true), standings["p3"])
        assertEquals(Standing(4, false), standings["p4"])
    }

    @Test
    fun allEqualNonZeroAreAllFirst() {
        val participants = listOf(
            participant("p1", 12.0),
            participant("p2", 12.0),
            participant("p3", 12.0)
        )
        val standings = computeStandings(participants, ScoringMode.HIGHEST_WINS)
        assertEquals(Standing(1, true), standings["p1"])
        assertEquals(Standing(1, true), standings["p2"])
        assertEquals(Standing(1, true), standings["p3"])
    }

    @Test
    fun noWinnerModeHasNoStandings() {
        val participants = listOf(
            participant("p1", 10.0),
            participant("p2", 20.0)
        )
        assertTrue(computeStandings(participants, ScoringMode.NO_WINNER).isEmpty())
    }

    @Test
    fun allZeroHasNoStandings() {
        val participants = listOf(
            participant("p1", 0.0),
            participant("p2", -0.0),
            participant("p3", 0.0)
        )
        assertTrue(computeStandings(participants, ScoringMode.HIGHEST_WINS).isEmpty())
        assertTrue(computeStandings(participants, ScoringMode.LOWEST_WINS).isEmpty())
    }

    @Test
    fun emptyListHasNoStandings() {
        assertTrue(computeStandings(emptyList(), ScoringMode.HIGHEST_WINS).isEmpty())
        assertTrue(computeStandings(emptyList(), ScoringMode.LOWEST_WINS).isEmpty())
        assertTrue(computeStandings(emptyList(), ScoringMode.NO_WINNER).isEmpty())
    }

    @Test
    fun lowestWinsZeroBeatsPositive() {
        val participants = listOf(
            participant("p1", 5.0),
            participant("p2", 0.0),
            participant("p3", 12.0)
        )
        val standings = computeStandings(participants, ScoringMode.LOWEST_WINS)
        assertEquals(Standing(2, false), standings["p1"])
        assertEquals(Standing(1, false), standings["p2"])
        assertEquals(Standing(3, false), standings["p3"])
    }

    @Test
    fun negativeScoresRankCorrectly() {
        val participants = listOf(
            participant("p1", -5.0),
            participant("p2", -10.0),
            participant("p3", 0.0)
        )
        val highStandings = computeStandings(participants, ScoringMode.HIGHEST_WINS)
        assertEquals(Standing(1, false), highStandings["p3"])
        assertEquals(Standing(2, false), highStandings["p1"])
        assertEquals(Standing(3, false), highStandings["p2"])

        val lowStandings = computeStandings(participants, ScoringMode.LOWEST_WINS)
        assertEquals(Standing(1, false), lowStandings["p2"])
        assertEquals(Standing(2, false), lowStandings["p1"])
        assertEquals(Standing(3, false), lowStandings["p3"])
    }

    @Test
    fun floatNoiseCountsAsTie() {
        val participants = listOf(
            participant("p1", 0.1 + 0.2),
            participant("p2", 0.3),
            participant("p3", 0.1)
        )
        val standings = computeStandings(participants, ScoringMode.HIGHEST_WINS)
        assertEquals(Standing(1, true), standings["p1"])
        assertEquals(Standing(1, true), standings["p2"])
        assertEquals(Standing(3, false), standings["p3"])
    }

    @Test
    fun resultFollowsIdsNotListOrder() {
        val participants = listOf(
            participant("z-last", 5.0, sortOrder = 0),
            participant("a-first", 50.0, sortOrder = 1),
            participant("m-mid", 25.0, sortOrder = 2)
        )
        val standings = computeStandings(participants, ScoringMode.HIGHEST_WINS)
        assertEquals(3, standings.size)
        assertEquals(Standing(3, false), standings["z-last"])
        assertEquals(Standing(1, false), standings["a-first"])
        assertEquals(Standing(2, false), standings["m-mid"])
    }

    @Test
    fun ordinalSuffixes() {
        assertEquals("1st", ordinal(1))
        assertEquals("2nd", ordinal(2))
        assertEquals("3rd", ordinal(3))
        assertEquals("4th", ordinal(4))
        assertEquals("11th", ordinal(11))
        assertEquals("12th", ordinal(12))
        assertEquals("13th", ordinal(13))
        assertEquals("21st", ordinal(21))
        assertEquals("22nd", ordinal(22))
        assertEquals("23rd", ordinal(23))
        assertEquals("101st", ordinal(101))
        assertEquals("111th", ordinal(111))
        assertEquals("112th", ordinal(112))
        assertEquals("113th", ordinal(113))
    }

    @Test
    fun placeDescriptions() {
        assertEquals("1st place, leader", placeDescription(Standing(1, false)))
        assertEquals("Tied for 1st place, leader", placeDescription(Standing(1, true)))
        assertEquals("3rd place", placeDescription(Standing(3, false)))
        assertEquals("Tied for 3rd place", placeDescription(Standing(3, true)))
    }

    @Test
    fun shareOrderUsesCompetitionPlaces() {
        val participants = listOf(
            participant("p1", 10.0, name = "Alice", sortOrder = 0),
            participant("p2", 30.0, name = "Bob", sortOrder = 1),
            participant("p3", 30.0, name = "Cara", sortOrder = 2),
            participant("p4", 5.0, name = "Dan", sortOrder = 3)
        )
        val ranked = rankedForShare(participants, ScoringMode.HIGHEST_WINS)
        assertEquals(
            listOf(
                1 to "Bob",
                1 to "Cara",
                3 to "Alice",
                4 to "Dan"
            ),
            ranked.map { (place, p) -> place to p.name }
        )
    }

    @Test
    fun shareOrderUnrankedKeepsListOrder() {
        val participants = listOf(
            participant("p1", 10.0, name = "Alice", sortOrder = 0),
            participant("p2", 30.0, name = "Bob", sortOrder = 1),
            participant("p3", 20.0, name = "Cara", sortOrder = 2)
        )
        val noWinner = rankedForShare(participants, ScoringMode.NO_WINNER)
        assertEquals(
            listOf(1 to "Alice", 2 to "Bob", 3 to "Cara"),
            noWinner.map { (place, p) -> place to p.name }
        )

        val allZero = listOf(
            participant("p1", 0.0, name = "Alice", sortOrder = 0),
            participant("p2", 0.0, name = "Bob", sortOrder = 1)
        )
        val preGame = rankedForShare(allZero, ScoringMode.HIGHEST_WINS)
        assertEquals(
            listOf(1 to "Alice", 2 to "Bob"),
            preGame.map { (place, p) -> place to p.name }
        )
    }

    @Test
    fun largeScoresDoNotOverflowOrCollapse() {
        val huge = listOf(
            participant("p1", 1e300),
            participant("p2", 2e300),
            participant("p3", 10_000_000.0)
        )
        val standings = computeStandings(huge, ScoringMode.HIGHEST_WINS)
        assertEquals(Standing(2, false), standings["p1"])
        assertEquals(Standing(1, false), standings["p2"])
        assertEquals(Standing(3, false), standings["p3"])
    }

    @Test
    fun mixedNegativeZeroZeroAndPositiveTieProperly() {
        val participants = listOf(
            participant("p1", -0.0),
            participant("p2", 0.0),
            participant("p3", 5.0)
        )
        val high = computeStandings(participants, ScoringMode.HIGHEST_WINS)
        assertEquals(Standing(1, false), high["p3"])
        assertEquals(Standing(2, true), high["p1"])
        assertEquals(Standing(2, true), high["p2"])

        val low = computeStandings(participants, ScoringMode.LOWEST_WINS)
        assertEquals(Standing(1, true), low["p1"])
        assertEquals(Standing(1, true), low["p2"])
        assertEquals(Standing(3, false), low["p3"])
    }

    @Test
    fun nanScoreIsExcludedAndNeverFalselyFirst() {
        val withNan = listOf(
            participant("p1", Double.NaN),
            participant("p2", 5.0),
            participant("p3", 2.0)
        )
        val standings = computeStandings(withNan, ScoringMode.HIGHEST_WINS)
        assertNull(standings["p1"])
        assertEquals(Standing(1, false), standings["p2"])
        assertEquals(Standing(2, false), standings["p3"])

        val onlyNanAndZero = listOf(
            participant("p1", Double.NaN),
            participant("p2", 0.0)
        )
        assertTrue(computeStandings(onlyNanAndZero, ScoringMode.HIGHEST_WINS).isEmpty())
    }

    @Test
    fun infinityScoresRankCorrectly() {
        val participants = listOf(
            participant("posInf", Double.POSITIVE_INFINITY),
            participant("finite", 100.0),
            participant("negInf", Double.NEGATIVE_INFINITY)
        )
        val high = computeStandings(participants, ScoringMode.HIGHEST_WINS)
        assertEquals(Standing(1, false), high["posInf"])
        assertEquals(Standing(2, false), high["finite"])
        assertEquals(Standing(3, false), high["negInf"])

        val low = computeStandings(participants, ScoringMode.LOWEST_WINS)
        assertEquals(Standing(1, false), low["negInf"])
        assertEquals(Standing(2, false), low["finite"])
        assertEquals(Standing(3, false), low["posInf"])

        val tiedInfinities = listOf(
            participant("p1", Double.POSITIVE_INFINITY),
            participant("p2", Double.POSITIVE_INFINITY),
            participant("p3", 10.0)
        )
        val tiedHigh = computeStandings(tiedInfinities, ScoringMode.HIGHEST_WINS)
        assertEquals(Standing(1, true), tiedHigh["p1"])
        assertEquals(Standing(1, true), tiedHigh["p2"])
        assertEquals(Standing(3, false), tiedHigh["p3"])
    }
}

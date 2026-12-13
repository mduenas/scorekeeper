package com.markduenas.scorekeeper.presentation.screens

import com.markduenas.scorekeeper.presentation.components.formatScore
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals

class HomeFormattingTest {

    private fun epochMs(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime(year, month, day, hour, minute)
            .toInstant(TimeZone.currentSystemDefault())
            .toEpochMilliseconds()

    @Test
    fun timestampShowsMonthDayHourAndPaddedMinute() {
        assertEquals("3/7 9:05", formatTimestamp(epochMs(2026, 3, 7, 9, 5)))
    }

    @Test
    fun timestampUsesTwentyFourHourClock() {
        assertEquals("12/31 23:59", formatTimestamp(epochMs(2026, 12, 31, 23, 59)))
    }

    @Test
    fun timestampAtMidnightShowsHourZero() {
        assertEquals("1/1 0:00", formatTimestamp(epochMs(2027, 1, 1, 0, 0)))
    }

    @Test
    fun compactScoreMatchesTheScoreboardFormat() {
        listOf(0.0, -0.0, 42.0, -7.0, 2.5, 1.25, 0.1 + 0.2 - 0.3, 12_345_678.5).forEach {
            assertEquals(formatScore(it), formatScoreCompact(it), "for $it")
        }
    }
}

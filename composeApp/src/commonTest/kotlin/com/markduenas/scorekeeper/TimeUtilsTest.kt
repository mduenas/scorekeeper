package com.markduenas.scorekeeper

import kotlinx.datetime.Clock
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class TimeUtilsTest {

    @Test
    fun currentTimeIsEpochMillisecondsAgreeingWithTheSystemClock() {
        val expected = Clock.System.now().toEpochMilliseconds()

        val actual = currentTimeMs()

        // Same clock read twice; allow one second for scheduling. A seconds or nanoseconds
        // mix-up on either platform would be off by orders of magnitude.
        assertTrue(abs(actual - expected) < 1_000, "currentTimeMs=$actual, Clock=$expected")
    }

    @Test
    fun currentTimeDoesNotGoBackwards() {
        val first = currentTimeMs()
        val second = currentTimeMs()

        assertTrue(second >= first, "$second < $first")
    }
}

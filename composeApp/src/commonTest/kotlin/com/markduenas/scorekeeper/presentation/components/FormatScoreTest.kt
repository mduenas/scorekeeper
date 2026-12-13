package com.markduenas.scorekeeper.presentation.components

import kotlin.test.Test
import kotlin.test.assertEquals

class FormatScoreTest {

    @Test
    fun wholeNumbersHaveNoDecimalPoint() {
        assertEquals("0", formatScore(0.0))
        assertEquals("7", formatScore(7.0))
        assertEquals("300", formatScore(300.0))
        assertEquals("-12", formatScore(-12.0))
    }

    @Test
    fun negativeZeroShowsAsZero() {
        assertEquals("0", formatScore(-0.0))
    }

    @Test
    fun oneDecimalPlaceIsShownAsIs() {
        assertEquals("2.5", formatScore(2.5))
        assertEquals("0.5", formatScore(0.5))
        assertEquals("-0.5", formatScore(-0.5))
        assertEquals("-3.5", formatScore(-3.5))
    }

    @Test
    fun extraDecimalPlacesAreCutToOne() {
        assertEquals("1.2", formatScore(1.25))
        assertEquals("10.3", formatScore(10.3333))
        assertEquals("-4.7", formatScore(-4.7123))
        assertEquals("1.9", formatScore(1.99))
    }

    @Test
    fun floatingPointNoiseFromDecimalSteps() {
        // 0.1 + 0.2 = 0.30000000000000004 and 0.3 - 0.1 = 0.19999999999999998 in binary floating point.
        assertEquals("0.3", formatScore(0.1 + 0.2))
        assertEquals("0.2", formatScore(0.3 - 0.1))
    }

    @Test
    fun scoreThatReturnsToZeroAfterDecimalStepsShowsZero() {
        // +0.1, +0.2, then -0.3 leaves 5.55e-17 rather than 0.0. It must not show as "5.5".
        val score = 0.1 + 0.2 - 0.3

        assertEquals("0", formatScore(score))
    }

    @Test
    fun largeScoresWithADecimalAreNotShownInScientificNotation() {
        assertEquals("12345678.5", formatScore(12_345_678.5))
        assertEquals("-12345678.5", formatScore(-12_345_678.5))
    }

    @Test
    fun noiseLeftByALargerIntermediateScoreIsIgnored() {
        // 1000.3 - 1000 = 0.2999999999999545: still float noise, not a real 0.29.
        assertEquals("0.3", formatScore(1000.3 - 1000))
        assertEquals("-0.3", formatScore(1000 - 1000.3))
    }

    @Test
    fun realDigitsJustBelowATenthAreCutNotRounded() {
        // Typed values, not noise: keep cutting to one decimal as before this fix.
        assertEquals("1.2", formatScore(1.2999999))
        assertEquals("-1.2", formatScore(-1.2999999))
        assertEquals("0.9", formatScore(0.9999999))
        assertEquals("-0.9", formatScore(-0.9999999))
    }

    @Test
    fun noiseJustBelowAWholeNumberCarriesIntoTheWholePart() {
        // 0.7 + 0.1 + 0.1 + 0.1 = 0.9999999999999999
        assertEquals("1", formatScore(0.7 + 0.1 + 0.1 + 0.1))
        assertEquals("-1", formatScore(-(0.7 + 0.1 + 0.1 + 0.1)))
    }

    @Test
    fun veryLargeScoresDoNotOverflow() {
        assertEquals("10000000000000.5", formatScore(10_000_000_000_000.5))
        assertEquals("-10000000000000.5", formatScore(-10_000_000_000_000.5))
        assertEquals("1000000000000000", formatScore(1e15))
        assertEquals("-9007199254740992", formatScore(-9_007_199_254_740_992.0))
    }
}

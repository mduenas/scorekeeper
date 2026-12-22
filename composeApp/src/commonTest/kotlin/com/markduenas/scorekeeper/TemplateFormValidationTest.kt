package com.markduenas.scorekeeper

import com.markduenas.scorekeeper.presentation.screens.AddIncrementResult
import com.markduenas.scorekeeper.presentation.screens.IncrementError
import com.markduenas.scorekeeper.presentation.screens.MAX_CUSTOM_INCREMENTS
import com.markduenas.scorekeeper.presentation.screens.addIncrement
import com.markduenas.scorekeeper.presentation.screens.decodeIncrementsCsv
import com.markduenas.scorekeeper.presentation.screens.encodeIncrementsCsv
import com.markduenas.scorekeeper.presentation.screens.isTemplateFormValid
import com.markduenas.scorekeeper.presentation.screens.isValidPlayerCountInput
import com.markduenas.scorekeeper.presentation.screens.parseIncrement
import com.markduenas.scorekeeper.presentation.screens.parsePlayerCount
import com.markduenas.scorekeeper.presentation.screens.selectDefaultIncrement
import com.markduenas.scorekeeper.presentation.screens.validateIncrementInput
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TemplateFormValidationTest {

    @Test
    fun parsePlayerCountAcceptsAsciiDigitsInRange() {
        assertEquals(1, parsePlayerCount("1"))
        assertEquals(2, parsePlayerCount("2"))
        assertEquals(4, parsePlayerCount("04"))
        assertEquals(100, parsePlayerCount("100"))
    }

    @Test
    fun parsePlayerCountRejectsInvalidValues() {
        assertNull(parsePlayerCount(""))
        assertNull(parsePlayerCount("   "))
        assertNull(parsePlayerCount("0"))
        assertNull(parsePlayerCount("101"))
        assertNull(parsePlayerCount("-1"))
        assertNull(parsePlayerCount("2.5"))
        assertNull(parsePlayerCount("2a"))
        assertNull(parsePlayerCount("abc"))
        assertNull(parsePlayerCount(" 2 "))
        assertNull(parsePlayerCount("999999999999"))
    }

    @Test
    fun isValidPlayerCountInputEnforcesMaxThreeAsciiDigits() {
        assertTrue(isValidPlayerCountInput(""))
        assertTrue(isValidPlayerCountInput("1"))
        assertTrue(isValidPlayerCountInput("100"))
        assertFalse(isValidPlayerCountInput("1000"))
        assertFalse(isValidPlayerCountInput("12a"))
    }

    @Test
    fun parsePlayerCountAcceptsLocalizedDigits() {
        assertTrue(isValidPlayerCountInput("١٢"))
        assertEquals(12, parsePlayerCount("١٢")) // Arabic-Indic digits
    }

    @Test
    fun incrementsAcceptLocalizedDecimalInput() {
        assertEquals(0.5, parseIncrement("0,5"))
        assertEquals(0.125, parseIncrement("0,125"))
        assertEquals(2.5, parseIncrement("٢٫٥"))
        assertNull(validateIncrementInput("0,5", emptyList()))
        assertEquals(AddIncrementResult.Added(listOf(0.5)), addIncrement(emptyList(), "0,5"))
    }

    @Test
    fun incrementsRejectThousandsSeparators() {
        assertNull(parseIncrement("1,000"))
        assertEquals(IncrementError.INVALID_VALUE, validateIncrementInput("1,000", emptyList()))
    }

    @Test
    fun parseIncrementValidatesFiniteRange() {
        assertEquals(1.0, parseIncrement("1"))
        assertEquals(0.5, parseIncrement("0.5"))
        assertEquals(5.0, parseIncrement(" 5 "))
        assertEquals(1_000_000.0, parseIncrement("1000000"))
        assertEquals(1_000_000.0, parseIncrement("1000000.0"))

        assertNull(parseIncrement(""))
        assertNull(parseIncrement("   "))
        assertNull(parseIncrement("0"))
        assertNull(parseIncrement("-5"))
        assertNull(parseIncrement("1000000.01"))
        assertNull(parseIncrement("NaN"))
        assertNull(parseIncrement("Infinity"))
        assertNull(parseIncrement("-Infinity"))
        assertNull(parseIncrement("abc"))
    }

    @Test
    fun addIncrementSortsAscendingAndRejectsErrors() {
        val first = addIncrement(emptyList(), "10")
        assertEquals(AddIncrementResult.Added(listOf(10.0)), first)

        val second = addIncrement(listOf(10.0), "2.5")
        assertEquals(AddIncrementResult.Added(listOf(2.5, 10.0)), second)

        assertEquals(
            AddIncrementResult.Rejected(IncrementError.DUPLICATE),
            addIncrement(listOf(2.5, 10.0), "2.5")
        )
        assertEquals(
            AddIncrementResult.Rejected(IncrementError.OUT_OF_RANGE),
            addIncrement(listOf(2.5), "0")
        )
        assertEquals(
            AddIncrementResult.Rejected(IncrementError.OUT_OF_RANGE),
            addIncrement(listOf(2.5), "1000001")
        )
        assertEquals(
            AddIncrementResult.Rejected(IncrementError.OUT_OF_RANGE),
            addIncrement(listOf(2.5), "Infinity")
        )
        assertEquals(
            AddIncrementResult.Rejected(IncrementError.INVALID_VALUE),
            addIncrement(listOf(2.5), "abc")
        )
        assertEquals(
            AddIncrementResult.Rejected(IncrementError.INVALID_VALUE),
            addIncrement(listOf(2.5), "   ")
        )

        val fullList = (1..MAX_CUSTOM_INCREMENTS).map { it.toDouble() }
        assertEquals(
            AddIncrementResult.Rejected(IncrementError.LIMIT_REACHED),
            addIncrement(fullList, "99")
        )
    }

    @Test
    fun validateIncrementInputDrivesReactiveErrors() {
        assertNull(validateIncrementInput("", emptyList()))
        assertNull(validateIncrementInput("5", listOf(1.0, 2.0)))
        assertEquals(IncrementError.DUPLICATE, validateIncrementInput("5", listOf(5.0)))
        assertEquals(IncrementError.OUT_OF_RANGE, validateIncrementInput("-1", emptyList()))
        assertEquals(IncrementError.OUT_OF_RANGE, validateIncrementInput("1000000.1", emptyList()))
        assertEquals(IncrementError.INVALID_VALUE, validateIncrementInput("foo", emptyList()))

        val fullList = (1..MAX_CUSTOM_INCREMENTS).map { it.toDouble() }
        assertEquals(IncrementError.LIMIT_REACHED, validateIncrementInput("", fullList))
        assertEquals(IncrementError.LIMIT_REACHED, validateIncrementInput("99", fullList))
    }

    @Test
    fun selectDefaultIncrementPrefersOneOrMinimum() {
        assertEquals(1.0, selectDefaultIncrement(emptyList()))
        assertEquals(1.0, selectDefaultIncrement(listOf(0.5, 1.0, 5.0)))
        assertEquals(2.0, selectDefaultIncrement(listOf(5.0, 2.0, 10.0)))
        assertEquals(0.5, selectDefaultIncrement(listOf(2.0, 0.5, 3.0)))
    }

    @Test
    fun isTemplateFormValidRequiresNameAndValidPlayerCount() {
        assertTrue(isTemplateFormValid("Scrabble", "4"))
        assertFalse(isTemplateFormValid("", "4"))
        assertFalse(isTemplateFormValid("   ", "4"))
        assertFalse(isTemplateFormValid("Scrabble", ""))
        assertFalse(isTemplateFormValid("Scrabble", "0"))
        assertFalse(isTemplateFormValid("Scrabble", "101"))
    }

    @Test
    fun csvRoundTripPreservesIncrements() {
        assertEquals(emptyList(), decodeIncrementsCsv(encodeIncrementsCsv(emptyList())))
        val values = listOf(0.5, 1.0, 2.5, 10.0, 50.0)
        assertEquals(values, decodeIncrementsCsv(encodeIncrementsCsv(values)))
        assertEquals(emptyList(), decodeIncrementsCsv("   "))
    }
}

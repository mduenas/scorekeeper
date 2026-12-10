package com.markduenas.scorekeeper.presentation.screens

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NewScoreboardDefaultsTest {

    @Test
    fun generatedIdIsSixteenLowercaseLettersOrDigits() {
        repeat(100) {
            val id = generateId()
            assertEquals(16, id.length)
            assertTrue(id.all { c -> c in 'a'..'z' || c in '0'..'9' }, "unexpected character in $id")
        }
    }

    @Test
    fun generatedIdsDoNotRepeat() {
        val ids = List(1_000) { generateId() }

        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun playerColorsAreDistinctHexColors() {
        val hex = Regex("^#[0-9A-F]{6}$")

        assertEquals(8, playerColors.size)
        assertEquals(playerColors.size, playerColors.toSet().size)
        assertTrue(playerColors.all { hex.matches(it) }, "bad color in $playerColors")
    }
}

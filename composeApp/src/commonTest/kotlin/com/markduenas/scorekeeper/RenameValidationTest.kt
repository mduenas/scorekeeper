package com.markduenas.scorekeeper

import com.markduenas.scorekeeper.presentation.viewmodel.normalizeScoreboardName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RenameValidationTest {

    @Test
    fun rejectsBlankAndWhitespaceOnlyNames() {
        assertNull(normalizeScoreboardName(""))
        assertNull(normalizeScoreboardName("   "))
        assertNull(normalizeScoreboardName("\t\n"))
    }

    @Test
    fun trimsValidNames() {
        assertEquals("Game Night", normalizeScoreboardName("Game Night"))
        assertEquals("Game Night", normalizeScoreboardName("  Game Night  "))
        assertEquals("A", normalizeScoreboardName(" A "))
    }
}

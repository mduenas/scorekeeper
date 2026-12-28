package com.markduenas.scorekeeper.data.models

import kotlin.math.abs
import kotlin.math.round

data class Standing(val place: Int, val isTied: Boolean)

// Past ~2^52 / 1e9 (~4.5e6), score * 1e9 loses precision (ulp >= 1) or overflows to Infinity.
private fun normalizeScore(score: Double): Double =
    if (!score.isFinite() || abs(score) >= 4_500_000.0) score else round(score * 1e9) / 1e9

/** Places by participant id. Empty when nobody is ranked. */
fun computeStandings(participants: List<Participant>, mode: ScoringMode): Map<String, Standing> {
    if (mode == ScoringMode.NO_WINNER) return emptyMap()
    // Primitive DoubleArray avoids boxed Double equality, where -0.0 != 0.0.
    val keys = DoubleArray(participants.size) { normalizeScore(participants[it].score) }
    var hasNonZero = false
    for (key in keys) {
        if (!key.isNaN() && key != 0.0) {
            hasNonZero = true
            break
        }
    }
    if (!hasNonZero) return emptyMap()

    val result = LinkedHashMap<String, Standing>(participants.size)
    for (i in participants.indices) {
        val key = keys[i]
        if (key.isNaN()) continue
        var better = 0
        var tiedCount = 0
        for (j in keys.indices) {
            val other = keys[j]
            if (other.isNaN()) continue
            val isBetter = if (mode == ScoringMode.LOWEST_WINS) other < key else other > key
            if (isBetter) {
                better++
            } else if (other == key) {
                tiedCount++
            }
        }
        result[participants[i].id] = Standing(place = better + 1, isTied = tiedCount > 1)
    }
    return result
}

fun ordinal(n: Int): String {
    val absN = abs(n)
    val suffix = if (absN % 100 in 11..13) {
        "th"
    } else {
        when (absN % 10) {
            1 -> "st"
            2 -> "nd"
            3 -> "rd"
            else -> "th"
        }
    }
    return "$n$suffix"
}

fun placeDescription(s: Standing): String {
    val ord = ordinal(s.place)
    return when {
        s.place == 1 && s.isTied -> "Tied for 1st place, leader"
        s.place == 1 -> "1st place, leader"
        s.isTied -> "Tied for $ord place"
        else -> "$ord place"
    }
}

fun rankedForShare(participants: List<Participant>, mode: ScoringMode): List<Pair<Int, Participant>> {
    val standings = computeStandings(participants, mode)
    if (standings.isEmpty()) {
        return participants.mapIndexed { index, participant -> (index + 1) to participant }
    }
    return participants
        .sortedBy { standings[it.id]?.place ?: Int.MAX_VALUE }
        .mapIndexed { index, participant ->
            (standings[participant.id]?.place ?: (index + 1)) to participant
        }
}

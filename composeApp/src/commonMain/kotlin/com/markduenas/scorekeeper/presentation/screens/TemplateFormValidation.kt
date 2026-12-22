package com.markduenas.scorekeeper.presentation.screens

const val MIN_PLAYER_COUNT = 1
const val MAX_PLAYER_COUNT = 100
const val MAX_PLAYER_COUNT_DIGITS = 3
const val MAX_CUSTOM_INCREMENTS = 10
const val MAX_INCREMENT_VALUE = 1_000_000.0

enum class IncrementError {
    INVALID_VALUE,
    OUT_OF_RANGE,
    DUPLICATE,
    LIMIT_REACHED
}

sealed class AddIncrementResult {
    data class Added(val increments: List<Double>) : AddIncrementResult()
    data class Rejected(val reason: IncrementError) : AddIncrementResult()
}

fun isValidPlayerCountInput(raw: String): Boolean =
    raw.length <= MAX_PLAYER_COUNT_DIGITS && raw.all { it.isDigit() }

fun parsePlayerCount(raw: String): Int? {
    if (raw.isEmpty() || !raw.all { it.isDigit() }) return null
    return toAsciiDigits(raw).toIntOrNull()?.takeIf { it in MIN_PLAYER_COUNT..MAX_PLAYER_COUNT }
}

private fun toAsciiDigits(raw: String): String =
    raw.map { if (it.isDigit()) it.digitToInt().digitToChar() else it }.joinToString("")

/** "1,000" is more likely a thousands separator than the decimal 1.000, so it is rejected. */
private val thousandsGrouped = Regex("[1-9]\\d{0,2},\\d{3}")

/** Parses keyboard input, which may use localized digits or a decimal comma. */
private fun toNumberOrNull(raw: String): Double? {
    val ascii = toAsciiDigits(raw.trim()).replace('٫', '.')
    if (thousandsGrouped.matches(ascii)) return null
    return ascii.replace(',', '.').toDoubleOrNull()
}

fun parseIncrement(raw: String): Double? =
    toNumberOrNull(raw)?.takeIf { it.isFinite() && it > 0.0 && it <= MAX_INCREMENT_VALUE }

fun validateIncrementInput(raw: String, existing: List<Double>): IncrementError? {
    if (existing.size >= MAX_CUSTOM_INCREMENTS) return IncrementError.LIMIT_REACHED
    if (raw.isBlank()) return null
    val parsed = toNumberOrNull(raw) ?: return IncrementError.INVALID_VALUE
    if (!parsed.isFinite() || parsed <= 0.0 || parsed > MAX_INCREMENT_VALUE) {
        return IncrementError.OUT_OF_RANGE
    }
    if (parsed in existing) return IncrementError.DUPLICATE
    return null
}

fun addIncrement(existing: List<Double>, raw: String): AddIncrementResult {
    if (existing.size >= MAX_CUSTOM_INCREMENTS) {
        return AddIncrementResult.Rejected(IncrementError.LIMIT_REACHED)
    }
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) {
        return AddIncrementResult.Rejected(IncrementError.INVALID_VALUE)
    }
    val parsed = toNumberOrNull(trimmed)
        ?: return AddIncrementResult.Rejected(IncrementError.INVALID_VALUE)
    if (!parsed.isFinite() || parsed <= 0.0 || parsed > MAX_INCREMENT_VALUE) {
        return AddIncrementResult.Rejected(IncrementError.OUT_OF_RANGE)
    }
    if (parsed in existing) {
        return AddIncrementResult.Rejected(IncrementError.DUPLICATE)
    }
    return AddIncrementResult.Added((existing + parsed).sorted())
}

fun incrementErrorMessage(error: IncrementError): String = when (error) {
    IncrementError.INVALID_VALUE -> "Enter a valid number"
    IncrementError.OUT_OF_RANGE -> "Enter a value greater than 0 and up to 1,000,000"
    IncrementError.DUPLICATE -> "That button value is already added"
    IncrementError.LIMIT_REACHED -> "Maximum of $MAX_CUSTOM_INCREMENTS quick buttons reached"
}

fun selectDefaultIncrement(customIncrements: List<Double>): Double =
    if (customIncrements.isEmpty() || 1.0 in customIncrements) 1.0 else customIncrements.min()

fun isTemplateFormValid(name: String, playerCountRaw: String): Boolean =
    name.isNotBlank() && parsePlayerCount(playerCountRaw) != null

fun encodeIncrementsCsv(increments: List<Double>): String =
    increments.joinToString(",")

fun decodeIncrementsCsv(csv: String): List<Double> {
    if (csv.isBlank()) return emptyList()
    return csv.split(",").mapNotNull { it.trim().toDoubleOrNull() }
}

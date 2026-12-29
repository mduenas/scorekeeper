package com.markduenas.scorekeeper.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.markduenas.scorekeeper.data.models.Participant
import com.markduenas.scorekeeper.data.models.Standing
import com.markduenas.scorekeeper.data.models.ordinal
import com.markduenas.scorekeeper.data.models.placeDescription
import androidx.compose.foundation.layout.FlowRow
import kotlin.math.ulp

@Composable
fun PlaceLabel(standing: Standing, modifier: Modifier = Modifier) {
    val isLeader = standing.place == 1
    val label = if (isLeader) "👑 1st" else ordinal(standing.place)
    val description = placeDescription(standing)
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = if (isLeader) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.clearAndSetSemantics { contentDescription = description }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ParticipantCard(
    participant: Participant,
    increment: Double,
    standing: Standing?,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onLongPress: () -> Unit = {},
    customIncrements: List<Double> = emptyList(),
    onAdjust: ((Double) -> Unit)? = null,
    scrollable: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cardBorderColor = MaterialTheme.colorScheme.primary
    val isLeader = standing?.place == 1
    val cardPadding = if (scrollable) 12.dp else 16.dp
    val itemSpacing = if (scrollable) 4.dp else 8.dp

    Card(
        modifier = modifier.padding(4.dp),
        border = if (isLeader) BorderStroke(2.dp, cardBorderColor) else null,
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(if (isLeader) 8.dp else 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(cardPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(itemSpacing)
        ) {
            standing?.let { PlaceLabel(it) }
            Text(
                text = participant.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Text(
                text = formatScore(participant.score),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = if (participant.score < 0) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurface
            )

            if (customIncrements.isNotEmpty() && onAdjust != null) {
                // Multi-increment buttons row: long-press to subtract
                IncrementButtonsRow(
                    increments = customIncrements,
                    onAdjust = onAdjust,
                    onLongPress = onLongPress
                )
            } else {
                // Default single +/- buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = onDecrement,
                        modifier = Modifier.size(52.dp),
                        contentPadding = PaddingValues(0.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("-", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                    FilledTonalButton(
                        onClick = onIncrement,
                        modifier = Modifier.size(52.dp),
                        contentPadding = PaddingValues(0.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("+", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = "±${formatScore(increment)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun IncrementButtonsRow(
    increments: List<Double>,
    onAdjust: (Double) -> Unit,
    onLongPress: () -> Unit = {},
    compact: Boolean = false
) {
    val buttonHeight = if (compact) 36.dp else 44.dp
    val fontSize = if (compact) 11.sp else 13.sp
    val hPad = if (compact) 6.dp else 8.dp

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        increments.forEach { inc ->
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                OutlinedButton(
                    onClick = { onAdjust(-inc) },
                    modifier = Modifier.height(buttonHeight),
                    contentPadding = PaddingValues(horizontal = hPad, vertical = 0.dp),
                    shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 2.dp, bottomEnd = 2.dp)
                ) {
                    Text("-${formatScore(inc)}", fontSize = fontSize, fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilledTonalButton(
                    onClick = { onAdjust(inc) },
                    modifier = Modifier.height(buttonHeight),
                    contentPadding = PaddingValues(horizontal = hPad, vertical = 0.dp),
                    shape = RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 8.dp, bottomEnd = 8.dp)
                ) {
                    Text("+${formatScore(inc)}", fontSize = fontSize, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

fun formatScore(score: Double): String {
    // Past Long range a Double has no fraction left and toLong() would clamp, so leave it to toString().
    if (!score.isFinite() || kotlin.math.abs(score) >= Long.MAX_VALUE.toDouble()) return score.toString()
    // Show one decimal, cut not rounded (1.25 -> "1.2"). Split off the whole part first (exact, no
    // overflow) instead of using Double.toString(), which gives noise (0.19999999999999998) or
    // scientific notation (5.55E-17, 1.23E7). Snap to the nearest tenth only when the gap is
    // float noise: under a billionth, or a few float steps for very large scores.
    var whole = kotlin.math.truncate(score).toLong()
    val tenths = (score - whole) * 10
    val nearest = kotlin.math.round(tenths)
    val isNoise = kotlin.math.abs(tenths - nearest) / 10 < kotlin.math.max(1e-9, 16 * kotlin.math.abs(score).ulp)
    var digit = (if (isNoise) nearest else kotlin.math.truncate(tenths)).toLong()
    if (digit == 10L || digit == -10L) { whole += digit / 10; digit = 0 }
    if (digit == 0L) return whole.toString()
    val sign = if (whole == 0L && digit < 0) "-" else ""
    return "$sign$whole.${kotlin.math.abs(digit)}"
}

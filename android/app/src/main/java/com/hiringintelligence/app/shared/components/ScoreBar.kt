package com.hiringintelligence.app.shared.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Horizontal labeled score progress bar.
 * Row: label text | LinearProgressIndicator | percentage text.
 * Color matches score tier (green/amber/red).
 */
@Composable
fun ScoreBar(
    label: String,
    score: Float,
    modifier: Modifier = Modifier
) {
    val animatedScore by animateFloatAsState(
        targetValue = score.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600),
        label = "score_bar_animation"
    )

    val color = when {
        animatedScore >= 0.7f -> Color(0xFF4CAF50)
        animatedScore >= 0.4f -> Color(0xFFFFC107)
        else -> Color(0xFFF44336)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(100.dp),
            color = MaterialTheme.colorScheme.onSurface
        )

        LinearProgressIndicator(
            progress = { animatedScore },
            modifier = Modifier
                .weight(1f)
                .height(8.dp),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round,
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = "${(animatedScore * 100).roundToInt()}%",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.width(44.dp),
            color = color
        )
    }
}

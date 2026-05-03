package com.hiringintelligence.app.shared.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Small pill-shaped status badge with colored background.
 * applied = gray, screened = blue, shortlisted = green, rejected = red.
 */
@Composable
fun StatusBadge(
    status: String,
    modifier: Modifier = Modifier,
    large: Boolean = false
) {
    val (bgColor, textColor) = when (status.lowercase()) {
        "applied" -> Color(0xFF9E9E9E) to Color.White
        "screened" -> Color(0xFF2196F3) to Color.White
        "shortlisted" -> Color(0xFF4CAF50) to Color.White
        "rejected" -> Color(0xFFF44336) to Color.White
        "pending" -> Color(0xFFFF9800) to Color.White
        "active" -> Color(0xFF4CAF50) to Color.White
        else -> Color(0xFF757575) to Color.White
    }

    Text(
        text = status.replaceFirstChar { it.uppercase() },
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .padding(
                horizontal = if (large) 16.dp else 10.dp,
                vertical = if (large) 6.dp else 3.dp
            ),
        color = textColor,
        style = if (large) {
            MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
        } else {
            MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            )
        }
    )
}

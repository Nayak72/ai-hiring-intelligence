package com.hiringintelligence.app.shared.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Compact skill tag chip for displaying individual skills.
 * Used in FlowRow or horizontally scrollable LazyRow.
 */
@Composable
fun SkillChip(
    skill: String,
    modifier: Modifier = Modifier
) {
    SuggestionChip(
        onClick = { },
        label = {
            Text(
                text = skill,
                style = MaterialTheme.typography.labelMedium
            )
        },
        modifier = modifier.padding(end = 4.dp, bottom = 4.dp),
        colors = SuggestionChipDefaults.suggestionChipColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
            labelColor = MaterialTheme.colorScheme.primary
        ),
        border = SuggestionChipDefaults.suggestionChipBorder(
            enabled = true,
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
        )
    )
}

package edu.ap.savebite.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import edu.ap.savebite.ui.theme.Ink
import edu.ap.savebite.ui.theme.Mustard

/** One option of a few, e.g. a filter (K6) or the theme. */
@Composable
fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text) },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = Mustard,
            selectedLabelColor = Ink
        ),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
    )
}

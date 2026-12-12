package app.tionlite.controller.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp

internal fun Modifier.draggingStateSemantics(dragging: Boolean): Modifier = if (dragging) semantics { stateDescription = "Dragging" } else this

@Composable
internal fun deviceCardColors(dragging: Boolean) =
    CardDefaults.cardColors(
        containerColor =
            if (dragging) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
    )

@Composable
internal fun deviceCardElevation(dragging: Boolean) = CardDefaults.cardElevation(defaultElevation = if (dragging) 8.dp else 0.dp)

@Composable
internal fun deviceCardBorder(dragging: Boolean) =
    BorderStroke(
        if (dragging) 2.dp else 1.dp,
        if (dragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
    )

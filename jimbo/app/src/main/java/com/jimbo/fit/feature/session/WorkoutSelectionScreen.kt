package com.jimbo.fit.feature.session

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jimbo.fit.core.design.JimboColors

/** Multi-select of muscle-group / day templates; selection cannot be empty. */
@Composable
fun WorkoutSelectionScreen(
    onBack: () -> Unit,
    onSessionStarted: (String) -> Unit,
    onResumeDraft: (String) -> Unit,
) {
    val viewModel: WorkoutSelectionViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.createdSessionId) {
        state.createdSessionId?.let(onSessionStarted)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Workout log", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onBack) { Text("Back") }
        }
        Text(
            "Select one or more muscle groups. Your template loads with previous weights/reps when available.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        state.existingDraft?.let { draft ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Unfinished draft in progress", style = MaterialTheme.typography.titleSmall)
                    Text(
                        listOfNotNull(draft.sessionName, draft.workoutDate).joinToString(" • ").ifBlank { "Saved workout draft" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(onClick = { onResumeDraft(draft.sessionId) }) { Text("Resume draft") }
                }
            }
        }

        state.templates.groupBy { it.planName }.forEach { (planName, templates) ->
            Text(planName, style = MaterialTheme.typography.titleMedium, color = JimboColors.TextPrimary)
            templates.forEach { template ->
                val selected = template.id in state.selectedIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { viewModel.toggle(template.id) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SelectionBox(selected = selected)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(template.muscleGroupName, style = MaterialTheme.typography.titleSmall)
                        val detail = when {
                            template.isBlank -> "Empty workout - add exercises in the log"
                            else -> "${template.exercises.size} planned exercises"
                        }
                        Text(
                            detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (state.error != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    state.error!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        if (state.showReplaceDraftConfirm) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Replace unfinished draft?", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Starting a new workout log deletes the current unfinished draft. Completed workout history is not affected.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = viewModel::cancelReplaceDraft) { Text("Keep draft") }
                        Button(onClick = viewModel::confirmReplaceDraft) { Text("Replace draft") }
                    }
                }
            }
        }

        Spacer(Modifier.size(4.dp))
        Button(
            onClick = viewModel::startWorkout,
            enabled = !state.isStarting,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                if (state.isStarting) "Loading..." else "Open workout log (${state.selectedIds.size} selected)",
            )
        }
    }
}

/** Left square checkmark: empty square when unselected, red filled square with check when selected. */
@Composable
private fun SelectionBox(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) JimboColors.Accent else Color.Transparent, RoundedCornerShape(4.dp))
            .border(2.dp, if (selected) JimboColors.Accent else JimboColors.TextSecondary, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Selected",
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

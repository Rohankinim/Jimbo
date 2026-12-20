package com.jimbo.fit.data.importer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun PlanImportScreen(onBack: () -> Unit) {
    val viewModel: PlanImportViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Import workout plan", style = MaterialTheme.typography.headlineMedium)
        OutlinedButton(onClick = onBack) { Text("Back") }

        OutlinedTextField(
            value = state.json,
            onValueChange = { viewModel.onJsonChange(it) },
            label = { Text("Plan JSON") },
            modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp),
            maxLines = 12,
        )

        Row {
            Button(onClick = { viewModel.loadSample() }) { Text("Load sample (dev only)") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = { viewModel.preview() }) { Text("Preview") }
        }

        state.result?.let { result ->
            when (result) {
                is PlanImportResult.Invalid -> {
                    Text("Validation issues", color = MaterialTheme.colorScheme.error)
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(result.issues) { issue ->
                            Text(
                                "${issue.path}: ${issue.message}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }

                is PlanImportResult.Valid -> {
                    val preview = result.preview
                    Text(
                        "${preview.plan.name} — ${preview.days.size} days, ${preview.exercises.size} exercises",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (state.plans.isNotEmpty()) {
                        Text("Replace target", style = MaterialTheme.typography.bodyMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.plans, key = { it.planId }) { plan ->
                                FilterChip(
                                    selected = state.selectedPlanId == plan.planId,
                                    onClick = { viewModel.selectPlan(plan.planId) },
                                    label = { Text(plan.name) },
                                )
                            }
                        }
                    }
                    Row {
                        Button(onClick = { viewModel.import(ImportMode.AS_NEW) }) { Text("Import as new") }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { viewModel.import(ImportMode.REPLACE) },
                            enabled = state.selectedPlanId != null,
                        ) { Text("Replace selected") }
                    }
                }
            }
        }

        state.message?.let { message ->
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

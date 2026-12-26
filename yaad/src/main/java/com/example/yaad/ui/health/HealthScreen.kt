package com.example.yaad.ui.health

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yaad.data.ai.observability.AiCall
import com.example.yaad.data.ai.observability.Outcome
import java.util.Locale

@Composable
fun HealthScreen(
    viewModel: HealthViewModel = viewModel(factory = HealthViewModel.factory),
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val filteredCalls = if (state.selectedFeature == null) state.calls else state.calls.filter { it.feature == state.selectedFeature }
    val features = state.calls.map { it.feature }.distinct()

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "AI Health & Observability (Day 26)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { viewModel.onEvent(HealthUiEvent.SimulateCall) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Simulate Call")
                        }
                        OutlinedButton(
                            onClick = { viewModel.onEvent(HealthUiEvent.Refresh) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Refresh")
                        }
                    }
                }
            }

            // 4 Health Metric Cards
            item {
                val isErrorHigh = state.health.errorRate > 0.05
                val isP90High = state.health.p90Ms > 3_000
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MetricCard(title = "Calls", value = "${state.health.calls}", modifier = Modifier.weight(1f))
                    MetricCard(
                        title = "Error Rate",
                        value = String.format(Locale.getDefault(), "%.1f%%", state.health.errorRate * 100),
                        isAmber = isErrorHigh,
                        modifier = Modifier.weight(1f),
                    )
                    MetricCard(
                        title = "P50 / P90",
                        value = "${state.health.p50Ms}/${state.health.p90Ms}ms",
                        isAmber = isP90High,
                        modifier = Modifier.weight(1f),
                    )
                    MetricCard(
                        title = "Cost",
                        value = String.format(Locale.getDefault(), "$%.4f", state.health.usd),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Feature filter chips
            if (features.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = state.selectedFeature == null,
                            onClick = { viewModel.onEvent(HealthUiEvent.FilterFeature(null)) },
                            label = { Text("All") },
                        )
                        features.forEach { feature ->
                            FilterChip(
                                selected = state.selectedFeature == feature,
                                onClick = { viewModel.onEvent(HealthUiEvent.FilterFeature(feature)) },
                                label = { Text(feature, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            )
                        }
                    }
                }
            }

            // Calls list
            if (filteredCalls.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "No AI calls recorded yet. Tap 'Simulate Call' above or use RAG search, photos, or assistant!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            } else {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Recent AI Calls (${filteredCalls.size}):", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(filteredCalls.reversed()) { call ->
                    CallCard(call = call, onClick = { viewModel.onEvent(HealthUiEvent.SelectCall(call)) })
                }
            }
        }
    }

    state.selectedCall?.let { call ->
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(HealthUiEvent.DismissDetail) },
            title = { Text("Call Details: ${call.feature}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = "Model: ${call.model}")
                    Text(text = "Outcome: ${call.outcome}")
                    Text(text = "Latency: ${call.ms} ms")
                    Text(text = "Tokens (In/Out/Cached): ${call.inputTokens} / ${call.outputTokens} / ${call.cachedTokens}")
                    Text(text = "Cost: $${String.format(Locale.getDefault(), "%.6f", call.usd)}")
                    if (!call.error.isNullOrBlank()) {
                        Text(text = "Error: ${call.error}", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.onEvent(HealthUiEvent.DismissDetail) }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    isAmber: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isAmber) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
        ),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isAmber) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun CallCard(
    call: AiCall,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = call.feature, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "${call.ms}ms · In: ${call.inputTokens} · Out: ${call.outputTokens} · $${String.format(Locale.getDefault(), "%.4f", call.usd)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = when (call.outcome) {
                    Outcome.OK -> MaterialTheme.colorScheme.primary
                    Outcome.EMPTY -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.error
                },
            ) {
                Text(
                    text = call.outcome.name,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}

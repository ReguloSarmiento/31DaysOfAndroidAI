package com.example.yaad.ui.eval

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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yaad.data.ai.eval.Graded

@Composable
fun ExamScreen(
    modifier: Modifier = Modifier,
    viewModel: ExamViewModel = viewModel(factory = ExamViewModel.factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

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
                Text(
                    text = "AI Quality Exam (Day 22)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(text = "Run Evaluation Suite", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = state.label,
                            onValueChange = { viewModel.onEvent(ExamUiEvent.UpdateLabel(it)) },
                            label = { Text("Run Label (e.g., baseline, k=3)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            singleLine = true,
                            enabled = !state.isRunning,
                        )
                        Button(
                            onClick = { viewModel.onEvent(ExamUiEvent.RunExam) },
                            enabled = !state.isRunning && state.label.isNotBlank(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (state.isRunning) "Running Exam..." else "Run the Exam")
                        }
                    }
                }
            }

            if (state.isRunning) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Evaluating Question ${state.progressCurrent} of ${state.progressTotal}…",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            LinearProgressIndicator(
                                progress = { state.progressCurrent.toFloat() / state.progressTotal.coerceAtLeast(1) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            state.reportCard?.let { card ->
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(text = "Report Card: ${card.label}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${card.score} / ${card.total}",
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                card.byKind.forEach { (kind, scoreStr) ->
                                    val parts = scoreStr.split("/")
                                    val isPerfect = parts.size == 2 && parts[0] == parts[1]
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isPerfect) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(text = kind.name, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            Text(text = scoreStr, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                            Text(text = "Median Latency: ${card.medianMs} ms", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            if (state.regressionsList.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(text = "Regressions (Passed last time, fails now):", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                            state.regressionsList.forEach { reg ->
                                Text(text = "• ${reg.case.question} -> ${reg.why}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    }
                }
            }

            if (state.reportCard?.failed.orEmpty().isNotEmpty()) {
                item {
                    Text(text = "Failed Questions:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(state.reportCard!!.failed) { failed ->
                    FailedCaseCard(graded = failed, onClick = { viewModel.onEvent(ExamUiEvent.SelectFailedCase(failed)) })
                }
            }

            if (state.history.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Exam History Runs (${state.history.size}):", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(state.history.reversed()) { runObj ->
                    val lbl = runObj.optString("label", "run")
                    val sc = runObj.optInt("score", 0)
                    val tot = runObj.optInt("total", 20)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(text = lbl, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text(text = "$sc / $tot", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    state.selectedFailedGraded?.let { graded ->
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(ExamUiEvent.DismissDetail) },
            title = { Text(graded.case.question) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Reason: ${graded.why}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    Text(text = "AI Reply:", fontWeight = FontWeight.Bold)
                    Text(text = graded.reply.ifBlank { "(Empty reply)" })
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.onEvent(ExamUiEvent.DismissDetail) }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun FailedCaseCard(graded: Graded, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = graded.case.question, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            Text(text = "Reason: ${graded.why}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}

package com.example.yaad.ui.agent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yaad.data.ai.agent.Step

@Composable
fun AgentScreen(
    modifier: Modifier = Modifier,
    viewModel: AgentViewModel = viewModel(factory = AgentViewModel.factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Surface(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "AI Agent Goals (Day 20)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    if (state.isRunning) {
                        Button(
                            onClick = { viewModel.onEvent(AgentUiEvent.StopAgent) },
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(imageVector = Icons.Default.Stop, contentDescription = null)
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Stop")
                        }
                    }
                }

                if (state.steps.isEmpty() && !state.isRunning && state.finalAnswer == null && state.stoppedReason == null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Give the agent a goal and it will plan, search, create tasks, and set reminders autonomously.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "Suggestions:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        val examples = listOf(
                            "Plan my week from my notes",
                            "Make sure I don't miss any bill this month",
                            "Search bills and create tasks for due ones"
                        )
                        for (example in examples) {
                            SuggestionChip(
                                onClick = { viewModel.onEvent(AgentUiEvent.StartAgent(example)) },
                                label = { Text(example) },
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        if (state.plan.isNotEmpty()) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(text = "Agent Plan:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        state.plan.forEachIndexed { idx, step ->
                                            Text(text = "${idx + 1}. $step", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }

                        items(state.steps) { step ->
                            StepCard(step = step)
                        }

                        state.finalAnswer?.let { ans ->
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(text = "Summary", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(text = ans.text, style = MaterialTheme.typography.bodyMedium)
                                        Text(text = "What really changed:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        if (ans.changes.isEmpty()) {
                                            Text(text = "Nothing was changed", style = MaterialTheme.typography.bodySmall)
                                        } else {
                                            ans.changes.forEach { c ->
                                                Text(text = "• $c", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${ans.steps} steps · ${String.format("%,d", ans.tokens)} tokens",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }

                        state.stoppedReason?.let { reason ->
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(text = "Stopped / Failed", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                                        Text(text = reason, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.pendingApproval != null) {
                    val req = state.pendingApproval!!
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(text = "Action Approval Required", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text(text = req.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { viewModel.onEvent(AgentUiEvent.AllowApproval(req, false)) }) {
                                    Text("Don't allow")
                                }
                                Button(onClick = { viewModel.onEvent(AgentUiEvent.AllowApproval(req, true)) }) {
                                    Text("Allow")
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = state.goal,
                    onValueChange = { viewModel.onEvent(AgentUiEvent.UpdateGoal(it)) },
                    placeholder = { Text("What do you want done?") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (state.goal.isNotBlank() && !state.isRunning) {
                                viewModel.onEvent(AgentUiEvent.StartAgent(state.goal))
                            }
                        }
                    ),
                )
                Button(
                    onClick = { viewModel.onEvent(AgentUiEvent.StartAgent(state.goal)) },
                    enabled = state.goal.isNotBlank() && !state.isRunning,
                    shape = RoundedCornerShape(14.dp),
                ) {
                    if (state.isRunning) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Start")
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Start")
                    }
                }
            }
        }
    }
}

@Composable
private fun StepCard(step: Step) {
    val (text, ok) = when (step) {
        is Step.Calling -> "Calling tool: ${step.tool}" to true
        is Step.Result -> "Tool ${step.tool}: ${if (step.ok) "Success" else "Failed"}" to step.ok
        is Step.Answer -> "Completed in ${step.steps} steps" to true
        is Step.Stopped -> "Stopped: ${step.why}" to false
    }

    if (step is Step.Calling || step is Step.Result) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.Error,
                    contentDescription = null,
                    tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp),
                )
                Text(text = text, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

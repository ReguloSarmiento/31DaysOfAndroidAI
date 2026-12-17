package com.example.a31daysofandroidai.ui.summarizer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun OfflineSummarizerScreen(
    modifier: Modifier = Modifier,
    viewModel: OfflineSummarizerViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    OfflineSummarizerScreenContent(
        uiState = uiState,
        onCloudAllowedChanged = viewModel::setCloudAllowed,
        onTextChanged = viewModel::setTextInput,
        onSummarizeClicked = viewModel::summarize,
        onCancelClicked = viewModel::cancel,
        modifier = modifier,
    )
}

@Composable
fun OfflineSummarizerScreenContent(
    uiState: OfflineSummarizerUiState,
    onCloudAllowedChanged: (Boolean) -> Unit,
    onTextChanged: (String) -> Unit,
    onSummarizeClicked: () -> Unit,
    onCancelClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = estimateTokens(uiState.textInput)
    val isTokenOverflow = tokens > 3_500

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Status Chip
            NanoStatusChip(status = uiState.nanoStatus)

            // Cloud Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Allow cloud when needed",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Switch(
                    checked = uiState.cloudAllowed,
                    onCheckedChange = onCloudAllowedChanged,
                )
            }

            // Article TextField with Live Counter
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = uiState.textInput,
                    onValueChange = onTextChanged,
                    placeholder = { Text("Paste your article here (at least 400 characters)...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    shape = RoundedCornerShape(16.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val charCount = uiState.textInput.length
                    Text(
                        text = "$charCount chars · ≈ $tokens tokens",
                        color = if (isTokenOverflow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    if (isTokenOverflow) {
                        Text(
                            text = "Will use the cloud",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Summarize / Cancel Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (uiState.isRunning) {
                    OutlinedButton(
                        onClick = onCancelClicked,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text("Cancel", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = onSummarizeClicked,
                        enabled = uiState.textInput.isNotBlank() && uiState.nanoStatus !is NanoStatus.Checking,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text("Summarise", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Blocked Reason / Error Message
            if (uiState.blockedReason != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = uiState.blockedReason,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp),
                        fontSize = 14.sp,
                    )
                }
            }

            if (uiState.errorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = uiState.errorMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontSize = 14.sp,
                        )
                        if (uiState.errorCanRetry && !uiState.isRunning) {
                            OutlinedButton(onClick = onSummarizeClicked) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }

            // Answer Card
            AnimatedVisibility(visible = uiState.summaryText.isNotEmpty() || uiState.sourceLabel != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (uiState.sourceLabel != null) {
                            val isCloud = uiState.sourceLabel.startsWith("Cloud")
                            Text(
                                text = uiState.sourceLabel,
                                color = if (isCloud) Color(0xFF2747D4) else Color(0xFF157447),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                        }

                        Text(
                            text = uiState.summaryText,
                            style = MaterialTheme.typography.bodyLarge,
                            fontSize = 16.sp,
                        )

                        if (uiState.ttftMs != null && uiState.totalTimeMs != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "First words in ${uiState.ttftMs} ms · done in ${uiState.totalTimeMs} ms",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun NanoStatusChip(status: NanoStatus) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = when (status) {
            is NanoStatus.Ready -> Color(0xFF157447).copy(alpha = 0.15f)
            is NanoStatus.Downloading -> Color(0xFF2747D4).copy(alpha = 0.15f)
            is NanoStatus.NotAvailable -> MaterialTheme.colorScheme.errorContainer
            is NanoStatus.Checking -> MaterialTheme.colorScheme.surfaceVariant
        },
        border = BorderStroke(
            1.dp,
            when (status) {
                is NanoStatus.Ready -> Color(0xFF157447)
                is NanoStatus.Downloading -> Color(0xFF2747D4)
                is NanoStatus.NotAvailable -> MaterialTheme.colorScheme.error
                is NanoStatus.Checking -> MaterialTheme.colorScheme.outline
            }
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (status) {
                    is NanoStatus.Ready -> Text("🟢", fontSize = 12.sp)
                    is NanoStatus.Downloading -> CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                    is NanoStatus.NotAvailable -> Text("🔴", fontSize = 12.sp)
                    is NanoStatus.Checking -> CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                }

                val text = when (status) {
                    is NanoStatus.Ready -> "Gemini Nano ready"
                    is NanoStatus.Downloading -> "Downloading Gemini Nano… ${(status.progress * 100).toInt()}%"
                    is NanoStatus.NotAvailable -> "No Gemini Nano on this phone"
                    is NanoStatus.Checking -> "Checking Gemini Nano status…"
                }
                Text(
                    text = text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
            }

            if (status is NanoStatus.Downloading) {
                LinearProgressIndicator(
                    progress = { status.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = Color(0xFF2747D4),
                )
            }
        }
    }
}

// ============================================================================
// PREVIEWS
// ============================================================================

@Preview(name = "Offline Summarizer Light", showBackground = true)
@Preview(name = "Offline Summarizer Dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OfflineSummarizerPreview() {
    OfflineSummarizerScreenContent(
        uiState = OfflineSummarizerUiState(
            nanoStatus = NanoStatus.Ready,
            textInput = "Kotlin Coroutines are a great way to write asynchronous code. They are lightweight, support cancellation, and offer structured concurrency...",
            summaryText = "* Kotlin Coroutines are lightweight and asynchronous.\n* Support cooperative cancellation.\n* Provide structured concurrency.",
            sourceLabel = "On this phone · Gemini Nano",
            ttftMs = 180,
            totalTimeMs = 650,
        ),
        onCloudAllowedChanged = {},
        onTextChanged = {},
        onSummarizeClicked = {},
        onCancelClicked = {},
    )
}

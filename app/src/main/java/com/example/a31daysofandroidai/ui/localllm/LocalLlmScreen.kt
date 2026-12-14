package com.example.a31daysofandroidai.ui.localllm

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.Locale

@Composable
fun LocalLlmScreen(
    modifier: Modifier = Modifier,
    viewModel: LocalLlmViewModel = viewModel(factory = LocalLlmViewModel.factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    if (uiState.modelState !is ModelState.Ready) {
        ModelDownloadScreen(
            modelState = uiState.modelState,
            onDownloadClicked = { wifiOnly -> viewModel.startDownload(wifiOnly, replace = false) },
            onCancelClicked = viewModel::cancelDownload,
            onRetryClicked = { viewModel.startDownload(wifiOnly = true, replace = true) },
            onReadyClicked = viewModel::loadModel,
            modifier = modifier,
        )
    } else {
        when (uiState.screenMode) {
            LocalLlmScreenMode.CHAT -> {
                LocalLlmScreenContent(
                    uiState = uiState,
                    onLoadClicked = viewModel::loadModel,
                    onNewChatClicked = viewModel::newChat,
                    onTextChanged = viewModel::setInputText,
                    onSendClicked = viewModel::sendMessage,
                    onStopClicked = viewModel::stopStreaming,
                    onOpenBench = { viewModel.setScreenMode(LocalLlmScreenMode.BENCH) },
                    modifier = modifier,
                )
            }
            LocalLlmScreenMode.BENCH -> {
                ModelBenchScreen(
                    uiState = uiState,
                    onBack = { viewModel.setScreenMode(LocalLlmScreenMode.CHAT) },
                    onToggleSelection = viewModel::toggleModelSelection,
                    onRunBench = viewModel::runBench,
                    modifier = modifier,
                )
            }
        }
    }
}

@Composable
fun LocalLlmScreenContent(
    uiState: LocalLlmUiState,
    onLoadClicked: () -> Unit,
    onNewChatClicked: () -> Unit,
    onTextChanged: (String) -> Unit,
    onSendClicked: () -> Unit,
    onStopClicked: () -> Unit,
    onOpenBench: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.messages.size, uiState.messages.lastOrNull()?.text) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.size - 1)
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .padding(16.dp),
        ) {
            // Header / Top Bar Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "LiteRT-LM On-Device Chat",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Local LLM · 100% Private",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onOpenBench,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Bench")
                    }

                    OutlinedButton(
                        onClick = onNewChatClicked,
                        shape = RoundedCornerShape(12.dp),
                        enabled = uiState.loadStatus is ModelLoadStatus.Loaded && !uiState.isStreaming,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "New chat",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("New chat")
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Model Status Top Card
            ModelStatusCard(
                status = uiState.loadStatus,
                adbPushCommand = uiState.adbPushCommand,
                onLoadClicked = onLoadClicked,
            )

            Spacer(Modifier.height(12.dp))

            // Chat List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(uiState.messages, key = { it.id }) { message ->
                    ChatMessageItem(message = message)
                }
            }

            // Error banner if any
            uiState.errorMessage?.let { errorText ->
                Spacer(Modifier.height(8.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = errorText,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Input Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val canSend = uiState.loadStatus is ModelLoadStatus.Loaded && uiState.inputText.isNotBlank() && !uiState.isStreaming

                OutlinedTextField(
                    value = uiState.inputText,
                    onValueChange = onTextChanged,
                    placeholder = { Text("Ask on-device Gemma…") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    enabled = uiState.loadStatus is ModelLoadStatus.Loaded && !uiState.isStreaming,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions {
                        if (canSend) {
                            onSendClicked()
                        }
                    },
                )

                if (uiState.isStreaming) {
                    Button(
                        onClick = onStopClicked,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = "Stop generation")
                    }
                } else {
                    Button(
                        onClick = onSendClicked,
                        shape = RoundedCornerShape(16.dp),
                        enabled = canSend,
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message")
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelStatusCard(
    status: ModelLoadStatus,
    adbPushCommand: String,
    onLoadClicked: () -> Unit,
) {
    val containerColor = when (status) {
        is ModelLoadStatus.Loaded -> Color(0xFF157447).copy(alpha = 0.12f)
        is ModelLoadStatus.Loading -> MaterialTheme.colorScheme.surfaceVariant
        is ModelLoadStatus.NotLoaded -> MaterialTheme.colorScheme.surfaceVariant
        is ModelLoadStatus.Error -> MaterialTheme.colorScheme.errorContainer
    }

    val borderColor = when (status) {
        is ModelLoadStatus.Loaded -> Color(0xFF157447)
        is ModelLoadStatus.Loading -> MaterialTheme.colorScheme.outline
        is ModelLoadStatus.NotLoaded -> MaterialTheme.colorScheme.outline
        is ModelLoadStatus.Error -> MaterialTheme.colorScheme.error
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (status) {
                is ModelLoadStatus.NotLoaded -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Model not loaded",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Button(onClick = onLoadClicked, shape = RoundedCornerShape(12.dp)) {
                            Text("Load")
                        }
                    }
                }
                is ModelLoadStatus.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            text = "Loading… (this can take 10 seconds)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
                is ModelLoadStatus.Loaded -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("🟢", fontSize = 14.sp)
                        Text(
                            text = "Gemma · ${status.backend} · loaded in ${String.format(Locale.getDefault(), "%,d", status.loadTimeMs)} ms",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF157447),
                        )
                    }
                }
                is ModelLoadStatus.Error -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("🔴", fontSize = 14.sp)
                            Text(
                                text = status.message,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }

                        if (status.isMissingFile) {
                            Text(
                                text = "Run this adb command to copy the model file to the device:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(8.dp),
                            ) {
                                Text(
                                    text = adbPushCommand,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onLoadClicked,
                            modifier = Modifier.align(Alignment.End),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text("Retry Load")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageItem(message: ChatMessage) {
    val isUser = message.sender == Sender.USER

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
    ) {
        Box(
            modifier = Modifier
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 16.dp,
                    )
                )
                .background(
                    if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                )
                .padding(12.dp),
        ) {
            Text(
                text = message.text.ifEmpty { if (isUser) "" else "…" },
                color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        if (!isUser && message.stats != null) {
            Spacer(Modifier.height(4.dp))
            val statsText = "First token ${message.stats.firstTokenMs} ms · ≈ ${String.format(Locale.getDefault(), "%.1f", message.stats.tokensPerSecond)} tokens/s"
            Text(
                text = statsText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                fontSize = 11.sp,
            )
        }
    }
}

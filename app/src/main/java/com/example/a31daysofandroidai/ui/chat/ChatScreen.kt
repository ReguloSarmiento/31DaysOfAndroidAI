package com.example.a31daysofandroidai.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.a31daysofandroidai.R
import com.example.a31daysofandroidai.ui.chat.components.PromptComposer


@Composable
fun ChatScreen(
    modifier: Modifier = Modifier,
    chatViewModel: ChatViewModel = viewModel(factory = ChatViewModel.factory)
) {
    val promptText = rememberSaveable { mutableStateOf("") }
    val uiState by chatViewModel.uiState.collectAsStateWithLifecycle()
    val isStreaming = (uiState as? ChatUiState.Chat)?.isStreaming == true

    ChatScreenContent(
        text = promptText.value,
        uiState = uiState,
        onTextChange = { newPromptText ->
            promptText.value = newPromptText
        },
        isStreaming = isStreaming,
        onEvent = { event ->
            when (event) {
                is ChatScreenEvent.SendMessage -> {
                    chatViewModel.onEvent(event)
                    promptText.value = "" // Clear text on send
                }

                is ChatScreenEvent.RetryMessage,
                is ChatScreenEvent.CancelGeneration -> {
                    chatViewModel.onEvent(event)
                }
            }
        },
        modifier = modifier
    )
}

@Composable
fun ChatScreenContent(
    text: String,
    onTextChange: (String) -> Unit,
    uiState: ChatUiState,
    isStreaming: Boolean,
    onEvent: (ChatScreenEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            PromptComposer(
                text = text,
                isStreaming = isStreaming,
                onTextChange = onTextChange,
                onSend = {
                    onEvent(ChatScreenEvent.SendMessage(text))
                },
                onStop = {
                    onEvent(ChatScreenEvent.CancelGeneration)
                }
            )
        }
    ) { innerPadding ->
        ChatBodyContent(
            uiState = uiState,
            isStreaming = isStreaming,
            onRetry = { messageId, prompt ->
                onEvent(ChatScreenEvent.RetryMessage(messageId, prompt))
            },
            modifier = Modifier.padding(innerPadding)
        )
    }
}

@Composable
fun ChatBodyContent(
    uiState: ChatUiState,
    isStreaming: Boolean = false,
    onRetry: (messageId: String, prompt: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when (uiState) {
                is ChatUiState.Idle -> ChatIdleContent()
                is ChatUiState.Chat -> ChatScreen(
                    uiState = uiState,
                    isStreaming = isStreaming,
                    onRetry = onRetry,
                )
            }
        }
    }
}

@Composable
fun ChatIdleContent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.chat_screen_no_messages),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
fun ChatScreen(
    uiState: ChatUiState.Chat,
    isStreaming: Boolean = false,
    onRetry: (messageId: String, prompt: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    // Auto-scroll to bottom when new messages arrive or stream updates
    LaunchedEffect(
        uiState.messages.size,
        (uiState.messages.lastOrNull() as? Message.Gemini)?.reply
    ) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.size - 1)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(uiState.messages, key = { it.messageId }) { message ->
            ChatMessageItem(
                message = message,
                isStreaming = isStreaming,
                onRetry = onRetry,
            )
        }
    }
}


@Composable
fun ChatMessageItem(
    message: Message,
    isStreaming: Boolean = false,
    onRetry: (messageId: String, prompt: String) -> Unit = { _, _ -> },
) {
    when (message) {
        is Message.User -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(0.85f)
                ) {
                    Text(
                        text = message.prompt,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        is Message.Gemini -> {
            val textColor = if (message.isError) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            val containerColor = if (message.isError) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = containerColor,
                    modifier = Modifier.fillMaxWidth(0.85f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        if (message.isStreaming && message.reply.isNullOrBlank()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Generating...",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = textColor
                                )
                            }
                        } else {
                            Text(
                                text = message.reply.orEmpty(),
                                style = MaterialTheme.typography.bodyLarge,
                                color = textColor,
                            )
                        }

                        if (message.isError && message.canRetry && !message.retryPrompt.isNullOrBlank()) {
                            Spacer(modifier = Modifier.size(8.dp))
                            OutlinedButton(
                                onClick = { onRetry(message.messageId, message.retryPrompt) },
                                enabled = !isStreaming,
                            ) {
                                Text(text = stringResource(R.string.action_retry))
                            }
                        }

                        if (message.totalTokens != null && message.ttft != null && message.totalTime != null) {
                            Spacer(modifier = Modifier.size(6.dp))
                            val ttftMs = message.ttft.inWholeMilliseconds
                            val totalSec = message.totalTime.inWholeMilliseconds / 1000.0
                            Text(
                                text = "Tokens: ${message.totalTokens} · TTFT: $ttftMs ms · Total: ${
                                    String.format(
                                        "%.1f",
                                        totalSec
                                    )
                                } s",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }
        }
    }
}







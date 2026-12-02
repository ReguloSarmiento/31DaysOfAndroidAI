package com.example.a31daysofandroidai.ui.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle


@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    mainViewModel: MainViewModel,
) {
    val promptText = rememberSaveable { mutableStateOf("") }
    val uiState by mainViewModel.mainUiState.collectAsStateWithLifecycle()
    val isStreaming by mainViewModel.isStreaming.collectAsStateWithLifecycle()

    MainScreen(
        text = promptText.value,
        uiState = uiState,
        onTextChange = { newPromptText ->
            promptText.value = newPromptText
        },
        onSend = { text ->
            mainViewModel.send(text)
            promptText.value = ""
        },
        onCancel = {
            mainViewModel.cancel()
        },
        isStreaming = isStreaming,
        modifier = modifier
    )
}

@Composable
fun MainScreen(
    text: String,
    onTextChange: (String) -> Unit,
    uiState: MainUiState,
    onSend: (String) -> Unit,
    onCancel: () -> Unit,
    isStreaming: Boolean,
    modifier: Modifier = Modifier
) {
    when (uiState) {
        is MainUiState.Idle -> {
            Text(
                text = "Ask Gemini a question below to get started",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = modifier.padding(16.dp)
            )
        }

        is MainUiState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .imePadding(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        is MainUiState.Success -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(
                        rememberScrollState()
                    ),
            ) {
                Text(
                    text = "Prompt tokens: ${uiState.totalTokens}",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(text = uiState.reply, style = MaterialTheme.typography.bodyLarge)
                Spacer(modifier = Modifier.size(8.dp))
                if (uiState.ttft != null && uiState.totalTime != null) {
                    Spacer(modifier = Modifier.size(4.dp))
                    val ttftMs = uiState.ttft.inWholeMilliseconds
                    val totalSec = uiState.totalTime.inWholeMilliseconds / 1000.0
                    Text(
                        text = "TTFT: $ttftMs ms · Total: ${String.format("%.1f", totalSec)} s",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        is MainUiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Error: ${uiState.message}", color = MaterialTheme.colorScheme.error)
            }
        }
    }
    TextFieldPrompt(
        text = text,
        isStreaming = isStreaming,
        onTextChange = { onTextChange(it) },
        onSend = { onSend(text) },
        onCancel = { onCancel() },
    )
}


@Composable
fun TextFieldPrompt(
    modifier: Modifier = Modifier,
    text: String,
    isStreaming: Boolean,
    onTextChange: (String) -> Unit,
    onSend: (String) -> Unit,
    onCancel: () -> Unit,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        TextField(
            value = text,
            onValueChange = onTextChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            placeholder = { Text("Ask Gemini...") },
            trailingIcon = {
                if (isStreaming) {
                    TextButton(
                        onClick = {
                            onCancel()
                        },
                        colors = ButtonDefaults.buttonColors(),
                    ) { Text(text = "Cancel", textAlign = TextAlign.Center) }
                } else {
                    TextButton(
                        onClick = {
                            onSend(text)
                            keyboardController?.hide()
                        },
                        colors = ButtonDefaults.buttonColors(),
                        enabled = text.isNotBlank()
                    ) { Text(text = "Send", textAlign = TextAlign.Center) }
                }

            }
        )
    }
}
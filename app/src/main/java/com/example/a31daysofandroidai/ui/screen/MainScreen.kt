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
import com.example.a31daysofandroidai.ui.MainViewModel


@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    mainViewModel: MainViewModel,
) {
    val promptText = rememberSaveable { mutableStateOf("") }
    val uiState by mainViewModel.mainUiState.collectAsStateWithLifecycle()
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
        modifier = modifier
    )
}

@Composable
fun MainScreen(
    text: String,
    onTextChange: (String) -> Unit,
    uiState: MainUiState,
    onSend: (String) -> Unit,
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
            }
        }

        is MainUiState.Error -> {
            Box(
                modifier = modifier.fillMaxSize().padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Error: ${uiState.message}", color = MaterialTheme.colorScheme.error)
            }
        }
    }
    TextFieldPrompt(
        text = text,
        onTextChange = { onTextChange(it) },
        onSend = { onSend(text) })
}


@Composable
fun TextFieldPrompt(
    modifier: Modifier = Modifier,
    text: String,
    onTextChange: (String) -> Unit,
    onSend: (String) -> Unit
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
                TextButton(
                    onClick = {
                        onSend(text)
                        keyboardController?.hide()
                    },
                    colors = ButtonDefaults.buttonColors(),
                    enabled = text.isNotBlank()
                ) { Text(text = "Send", textAlign = TextAlign.Center) }
            }
        )
    }
}
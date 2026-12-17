package com.example.a31daysofandroidai.ui.chat.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.a31daysofandroidai.R

@Composable
fun PromptComposer(
    text: String,
    isStreaming: Boolean,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { onTextChange(it) },
                modifier = Modifier.weight(1f),
                placeholder = { Text(text = stringResource(R.string.composer_placeholder)) },
                shape = RoundedCornerShape(28.dp),
                maxLines = 3
            )
            SendButton(
                isStreaming = isStreaming,
                enabled = isStreaming || text.isNotBlank(),
                onSend = onSend,
                onStop = onStop,
                modifier = modifier.padding(4.dp)
            )

        }
    }
}

@Composable
fun SendButton(
    isStreaming: Boolean,
    enabled: Boolean = true,
    onSend: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    FilledIconButton(
        onClick = {
            if (isStreaming) {
                onStop()
            } else {
                onSend()
                keyboardController?.hide()
            }
        },
        enabled = enabled,
        modifier = modifier.size(48.dp)
    ) {
        Crossfade(targetState = isStreaming) { isStreaming ->
            if (isStreaming) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.composer_button_content_description_stop)
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(R.string.composer_button_content_description_send)
                )
            }
        }
    }
}


@Preview
@Composable
fun PromptComposerPreview1() {
    PromptComposer("", false, {}, {}, {})
}

@Preview
@Composable
fun PromptComposerPreview2() {
    PromptComposer("What's a token?", false, {}, {}, {})
}

@Preview
@Composable
fun PromptComposerPreview3() {
    PromptComposer("", true, {}, {}, {})
}
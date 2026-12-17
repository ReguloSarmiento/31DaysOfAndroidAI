package com.example.yaad.ui.yaad

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ImageNotSupported
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yaad.R
import com.example.yaad.data.photo.PhotoStorage

/**
 * Root composable coordinating photo picker / camera capture launchers and rendering
 * the active [YaadUiState] screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YaadApp(
    viewModel: YaadViewModel = viewModel(factory = YaadViewModel.factory),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    var showSnapChooser by rememberSaveable { mutableStateOf(false) }
    var pendingCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.onEvent(YaadUiEvent.PhotoSelected(uri.toString()))
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val capturedUri = pendingCameraUriString?.let(Uri::parse)
        pendingCameraUriString = null
        if (success && capturedUri != null) {
            viewModel.onEvent(YaadUiEvent.PhotoSelected(capturedUri.toString()))
        }
    }

    when (val state = uiState) {
        is YaadUiState.Idle -> NotesScreen(
            state = state,
            onEvent = viewModel::onEvent,
            onSnapClick = { showSnapChooser = true },
            modifier = modifier,
        )

        YaadUiState.Reading -> ReadingPhotoScreen(
            onCancel = { viewModel.onEvent(YaadUiEvent.DismissTransientState) },
            modifier = modifier,
        )

        is YaadUiState.Review -> ReviewScreen(
            state = state,
            onEvent = viewModel::onEvent,
            modifier = modifier,
        )

        YaadUiState.Unreadable -> UnreadablePhotoScreen(
            onRetake = { showSnapChooser = true },
            onBack = { viewModel.onEvent(YaadUiEvent.DismissTransientState) },
            modifier = modifier,
        )

        is YaadUiState.Error -> ErrorPhotoScreen(
            reason = state.reason,
            canRetry = state.canRetry,
            onRetry = { viewModel.onEvent(YaadUiEvent.RetryReadPhoto) },
            onRetake = { showSnapChooser = true },
            onBack = { viewModel.onEvent(YaadUiEvent.DismissTransientState) },
            modifier = modifier,
        )
    }

    if (showSnapChooser) {
        ModalBottomSheet(onDismissRequest = { showSnapChooser = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
            ) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.take_photo)) },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                        )
                    },
                    modifier = Modifier.clickable {
                        showSnapChooser = false
                        val uri = PhotoStorage.createCameraTempUri(context)
                        pendingCameraUriString = uri.toString()
                        takePictureLauncher.launch(uri)
                    },
                )
                ListItem(
                    headlineContent = { Text(stringResource(R.string.choose_photo)) },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                        )
                    },
                    modifier = Modifier.clickable {
                        showSnapChooser = false
                        pickPhotoLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                )
                Text(
                    text = stringResource(R.string.gemini_privacy_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun ReadingPhotoScreen(
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator()
            Text(
                text = stringResource(R.string.reading_photo),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.gemini_privacy_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            OutlinedButton(onClick = onCancel) {
                Text(stringResource(R.string.back_button))
            }
        }
    }
}

@Composable
private fun UnreadablePhotoScreen(
    onRetake: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Default.ImageNotSupported,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.unreadable_message),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onBack) {
                    Text(stringResource(R.string.back_button))
                }
                Button(onClick = onRetake) {
                    Text(stringResource(R.string.retake_button))
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.gemini_privacy_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ErrorPhotoScreen(
    reason: String,
    canRetry: Boolean,
    onRetry: () -> Unit,
    onRetake: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.error,
            )
            Text(
                text = reason,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onBack) {
                    Text(stringResource(R.string.back_button))
                }
                if (canRetry) {
                    Button(onClick = onRetry) {
                        Text(stringResource(R.string.retry_button))
                    }
                } else {
                    Button(onClick = onRetake) {
                        Text(stringResource(R.string.retake_button))
                    }
                }
            }
        }
    }
}

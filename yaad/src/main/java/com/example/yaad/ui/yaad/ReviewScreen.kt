package com.example.yaad.ui.yaad

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.yaad.R
import com.example.yaad.data.ai.NoteKind
import com.example.yaad.data.photo.PhotoStorage
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Screen 2: Always shown before saving a scanned note so the user can verify the photo,
 * inspect flagged unsure words, edit fields, and choose Save or Discard.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(
    state: YaadUiState.Review,
    onEvent: (YaadUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showZoomDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    BackHandler(enabled = !state.isSaving) {
        onEvent(YaadUiEvent.DiscardReview)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.review_title)) },
                navigationIcon = {
                    IconButton(
                        enabled = !state.isSaving,
                        onClick = { onEvent(YaadUiEvent.DiscardReview) },
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.discard_button),
                        )
                    }
                },
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = { onEvent(YaadUiEvent.DiscardReview) },
                        enabled = !state.isSaving,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.discard_button))
                    }
                    Button(
                        onClick = { onEvent(YaadUiEvent.SaveReview) },
                        enabled = !state.isSaving,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.save_button))
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val photoPath = state.photoPath
            if (!photoPath.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showZoomDialog = true },
                ) {
                    LocalPhotoImage(
                        photoPath = photoPath,
                        maxSide = PhotoStorage.DEFAULT_MAX_SIDE,
                        contentDescription = "Captured note photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(
                        color = Color.Black.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.ZoomIn,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.height(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.tap_to_zoom),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            if (state.unsure.isNotEmpty()) {
                UnsureWarningCard(unsureItems = state.unsure)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NoteKind.entries.forEach { kind ->
                    FilterChip(
                        selected = state.kind == kind,
                        onClick = { onEvent(YaadUiEvent.UpdateKind(kind)) },
                        label = { Text(kind.displayLabel) },
                    )
                }
            }

            OutlinedTextField(
                value = state.title,
                onValueChange = { onEvent(YaadUiEvent.UpdateTitle(it)) },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = state.date,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Date") },
                    placeholder = { Text("None") },
                    trailingIcon = {
                        Row {
                            if (state.date.isNotEmpty()) {
                                IconButton(onClick = { onEvent(YaadUiEvent.UpdateDate("")) }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear date",
                                    )
                                }
                            }
                            IconButton(onClick = { showDatePicker = true }) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = "Pick date",
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                // Overlay click target so tapping anywhere on the date field opens the picker.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(end = if (state.date.isNotEmpty()) 96.dp else 48.dp)
                        .clickable { showDatePicker = true },
                )
            }

            OutlinedTextField(
                value = state.amount,
                onValueChange = { onEvent(YaadUiEvent.UpdateAmount(it)) },
                label = { Text("Amount") },
                placeholder = { Text("None") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = state.amountError != null,
                supportingText = state.amountError?.let { error -> { Text(error) } },
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = state.todos,
                onValueChange = { onEvent(YaadUiEvent.UpdateTodos(it)) },
                label = { Text("To-dos") },
                placeholder = { Text("One per line") },
                minLines = 2,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = state.text,
                onValueChange = { onEvent(YaadUiEvent.UpdateText(it)) },
                label = { Text("Text") },
                minLines = 4,
                maxLines = 10,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = stringResource(R.string.gemini_privacy_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    val zoomPath = state.photoPath
    if (showZoomDialog && !zoomPath.isNullOrBlank()) {
        ZoomablePhotoDialog(
            photoPath = zoomPath,
            onDismiss = { showZoomDialog = false },
        )
    }

    if (showDatePicker) {
        val initialMillis = remember(state.date) {
            runCatching { LocalDate.parse(state.date) }
                .getOrNull()
                ?.atStartOfDay(ZoneOffset.UTC)
                ?.toInstant()
                ?.toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedMillis = datePickerState.selectedDateMillis
                        if (selectedMillis != null) {
                            val selectedDate = Instant.ofEpochMilli(selectedMillis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toString()
                            onEvent(YaadUiEvent.UpdateDate(selectedDate))
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun UnsureWarningCard(
    unsureItems: List<String>,
    modifier: Modifier = Modifier,
) {
    val darkTheme = isSystemInDarkTheme()
    val containerColor = if (darkTheme) Color(0xFF423200) else Color(0xFFFFF3CD)
    val contentColor = if (darkTheme) Color(0xFFFFE082) else Color(0xFF533F03)

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.please_check_prefix),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = unsureItems.joinToString(", "),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

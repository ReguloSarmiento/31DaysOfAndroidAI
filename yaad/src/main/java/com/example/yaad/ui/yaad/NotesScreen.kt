package com.example.yaad.ui.yaad

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Storage
import com.example.yaad.ui.agent.AgentScreen
import com.example.yaad.ui.ask.AskScreen
import com.example.yaad.ui.assistant.AssistantScreen
import com.example.yaad.ui.memory.MemoryScreen
import com.example.yaad.ui.tasks.TasksScreen
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.yaad.R
import com.example.yaad.data.ai.NoteKind
import com.example.yaad.data.note.Note
import com.example.yaad.ui.meaninglab.MeaningLabScreen
import com.example.yaad.ui.search.SearchScreen

/**
 * Screen 1: Displays saved notes newest-first, empty-state guidance, and the Snap action.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(
    state: YaadUiState.Idle,
    onEvent: (YaadUiEvent) -> Unit,
    onSnapClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        fontWeight = FontWeight.Bold,
                    )
                },
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = state.activeTab == YaadTab.NOTES,
                    onClick = { onEvent(YaadUiEvent.SwitchTab(YaadTab.NOTES)) },
                    icon = { Icon(Icons.Default.Description, contentDescription = null) },
                    label = { Text("Notes") },
                )
                NavigationBarItem(
                    selected = state.activeTab == YaadTab.MEANING_LAB,
                    onClick = { onEvent(YaadUiEvent.SwitchTab(YaadTab.MEANING_LAB)) },
                    icon = { Icon(Icons.Default.Science, contentDescription = null) },
                    label = { Text("Meaning Lab") },
                )
                NavigationBarItem(
                    selected = state.activeTab == YaadTab.SEARCH,
                    onClick = { onEvent(YaadUiEvent.SwitchTab(YaadTab.SEARCH)) },
                    icon = { Icon(Icons.Default.Search, contentDescription = null) },
                    label = { Text("Search") },
                )
                NavigationBarItem(
                    selected = state.activeTab == YaadTab.ASK,
                    onClick = { onEvent(YaadUiEvent.SwitchTab(YaadTab.ASK)) },
                    icon = { Icon(Icons.Default.Psychology, contentDescription = null) },
                    label = { Text("Ask") },
                )
                NavigationBarItem(
                    selected = state.activeTab == YaadTab.ASSISTANT,
                    onClick = { onEvent(YaadUiEvent.SwitchTab(YaadTab.ASSISTANT)) },
                    icon = { Icon(Icons.Default.SmartToy, contentDescription = null) },
                    label = { Text("Assistant") },
                )
                NavigationBarItem(
                    selected = state.activeTab == YaadTab.TASKS,
                    onClick = { onEvent(YaadUiEvent.SwitchTab(YaadTab.TASKS)) },
                    icon = { Icon(Icons.Default.Checklist, contentDescription = null) },
                    label = { Text("Tasks") },
                )
                NavigationBarItem(
                    selected = state.activeTab == YaadTab.AGENT,
                    onClick = { onEvent(YaadUiEvent.SwitchTab(YaadTab.AGENT)) },
                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                    label = { Text("Goals") },
                )
                NavigationBarItem(
                    selected = state.activeTab == YaadTab.MEMORY,
                    onClick = { onEvent(YaadUiEvent.SwitchTab(YaadTab.MEMORY)) },
                    icon = { Icon(Icons.Default.Storage, contentDescription = null) },
                    label = { Text("Memory") },
                )
            }
        },
        floatingActionButton = {
            if (state.activeTab == YaadTab.NOTES) {
                ExtendedFloatingActionButton(
                    onClick = onSnapClick,
                    icon = {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                        )
                    },
                    text = { Text(stringResource(R.string.snap_button)) },
                )
            }
        },
    ) { innerPadding ->
        when (state.activeTab) {
            YaadTab.NOTES -> {
                if (state.notes.isEmpty()) {
                    EmptyNotesState(
                        innerPadding = innerPadding,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .consumeWindowInsets(innerPadding),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = innerPadding.calculateTopPadding() + 8.dp,
                            bottom = innerPadding.calculateBottomPadding() + 96.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(items = state.notes, key = { it.id }) { note ->
                            NoteListItem(
                                note = note,
                                onClick = { onEvent(YaadUiEvent.OpenNoteDetail(note)) },
                            )
                        }
                    }
                }
            }
            YaadTab.MEANING_LAB -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
                ) {
                    MeaningLabScreen(
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            YaadTab.SEARCH -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
                ) {
                    SearchScreen(
                        modifier = Modifier.fillMaxSize(),
                        onNoteClick = { onEvent(YaadUiEvent.OpenNoteDetail(it)) },
                    )
                }
            }
            YaadTab.ASK -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
                ) {
                    AskScreen(
                        modifier = Modifier.fillMaxSize(),
                        onOpenNote = { onEvent(YaadUiEvent.OpenNoteDetail(it)) },
                        onSearchInstead = { onEvent(YaadUiEvent.SearchInstead(it)) },
                    )
                }
            }
            YaadTab.ASSISTANT -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
                ) {
                    AssistantScreen(
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            YaadTab.TASKS -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
                ) {
                    TasksScreen(
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            YaadTab.AGENT -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
                ) {
                    AgentScreen(
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            YaadTab.MEMORY -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
                ) {
                    MemoryScreen(
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    val selectedNote = state.selectedNote
    if (selectedNote != null) {
        NoteDetailSheet(
            note = selectedNote,
            similarNotes = state.similarNotes,
            onEvent = onEvent,
            onDismiss = { onEvent(YaadUiEvent.CloseNoteDetail) },
            onDelete = { onEvent(YaadUiEvent.DeleteNote(selectedNote)) },
        )
    }
}

@Composable
private fun EmptyNotesState(
    innerPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Default.Description,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.empty_notes_message),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.gemini_privacy_notice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun NoteListItem(
    note: Note,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val kindLabel = NoteKind.fromWire(note.kind).displayLabel
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LocalPhotoImage(
                photoPath = note.photoPath,
                maxSide = 256,
                contentDescription = note.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(10.dp)),
                placeholder = {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AssistChip(
                        onClick = onClick,
                        label = { Text(kindLabel) },
                    )
                    val date = note.date
                    if (!date.isNullOrBlank()) {
                        Text(
                            text = date,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteDetailSheet(
    note: Note,
    similarNotes: List<Pair<Note, Float>>,
    onEvent: (YaadUiEvent) -> Unit,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showZoom by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AssistChip(
                    onClick = {},
                    label = { Text(NoteKind.fromWire(note.kind).displayLabel) },
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete note",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }

            Text(
                text = note.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )

            val photoPath = note.photoPath
            if (!photoPath.isNullOrBlank()) {
                LocalPhotoImage(
                    photoPath = photoPath,
                    maxSide = 1024,
                    contentDescription = note.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showZoom = true },
                )
            }

            val date = note.date
            val amount = note.amount
            if (!date.isNullOrBlank() || amount != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (!date.isNullOrBlank()) {
                        Text(
                            text = "Date: $date",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (amount != null) {
                        Text(
                            text = "Amount: ${formatAmountForEdit(amount)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            if (note.todos.isNotBlank()) {
                HorizontalDivider()
                Text(
                    text = "To-dos",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                note.todos.lines().filter { it.isNotBlank() }.forEach { todo ->
                    Text(
                        text = "• $todo",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            if (note.text.isNotBlank()) {
                HorizontalDivider()
                Text(
                    text = "Text",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = note.text,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            if (similarNotes.isNotEmpty()) {
                HorizontalDivider()
                SimilarNotesSection(
                    similarNotes = similarNotes,
                    onNoteClick = { onEvent(YaadUiEvent.OpenNoteDetail(it)) },
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    val pathForZoom = note.photoPath
    if (showZoom && !pathForZoom.isNullOrBlank()) {
        ZoomablePhotoDialog(
            photoPath = pathForZoom,
            onDismiss = { showZoom = false },
        )
    }
}

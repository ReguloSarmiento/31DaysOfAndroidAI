package com.example.yaad.ui.yaad

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yaad.YaadApplication
import com.example.yaad.data.ai.DefaultPhotoNoteReader
import com.example.yaad.data.ai.Embedder
import com.example.yaad.data.ai.NO_INTERNET_MESSAGE
import com.example.yaad.data.ai.NoteKind
import com.example.yaad.data.ai.PhotoNoteReader
import com.example.yaad.data.ai.PhotoResult
import com.example.yaad.data.ai.canManuallyRetry
import com.example.yaad.data.ai.isOnline
import com.example.yaad.data.ai.isValidIsoDate
import com.example.yaad.data.ai.parsePositiveAmount
import com.example.yaad.data.ai.similarNotes
import com.example.yaad.data.ai.toAiError
import com.example.yaad.data.note.Note
import com.example.yaad.data.note.NoteRepository
import com.example.yaad.data.photo.PhotoStorage
import com.example.yaad.ui.search.SearchViewModel
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

/**
 * Coordinates multimodal photo reading, draft review editing, Room persistence,
 * and semantic embeddings similarity for Yaad.
 */
class YaadViewModel @JvmOverloads constructor(
    application: Application,
    private val noteRepository: NoteRepository,
    private val photoNoteReader: PhotoNoteReader,
    private val deletePhotoFile: suspend (String?) -> Unit = { path -> PhotoStorage.deletePhoto(path) },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val isOnline: () -> Boolean = { true },
) : AndroidViewModel(application) {

    private val embedder by lazy {
        Embedder(
            Embedder.getModelFile(application),
            try { application.cacheDir } catch (_: Exception) { File(".") }
        )
    }

    private sealed interface CaptureState {
        data object Idle : CaptureState
        data object Reading : CaptureState
        data class Review(val state: YaadUiState.Review) : CaptureState
        data object Unreadable : CaptureState
        data class Error(val reason: String, val canRetry: Boolean) : CaptureState
    }

    private val captureState = MutableStateFlow<CaptureState>(CaptureState.Idle)
    private val selectedNoteId = MutableStateFlow<Long?>(null)
    private val activeTab = MutableStateFlow(YaadTab.NOTES)
    private val similarNotesState = MutableStateFlow<List<Pair<Note, Float>>>(emptyList())

    private var readJob: Job? = null
    private var lastPhotoUriString: String? = null

    init {
        observeSelectedNote()
    }

    /**
     * Observes changes to [selectedNoteId] and computes semantically similar notes
     * when a note is selected and the embedding model is available.
     */
    private fun observeSelectedNote() {
        viewModelScope.launch(ioDispatcher) {
            selectedNoteId.collect { id ->
                if (id == null) {
                    similarNotesState.value = emptyList()
                    return@collect
                }
                loadSimilarNotesFor(id)
            }
        }
    }

    /**
     * Loads and caches semantically similar notes for the specified [noteId].
     */
    private suspend fun loadSimilarNotesFor(noteId: Long) {
        val notes = noteRepository.list()
        val note = notes.firstOrNull { it.id == noteId } ?: run {
            similarNotesState.value = emptyList()
            return
        }

        if (!Embedder.getModelFile(getApplication()).exists()) {
            similarNotesState.value = emptyList()
            return
        }

        try {
            similarNotesState.value = similarNotes(note, notes, embedder)
        } catch (_: Exception) {
            similarNotesState.value = emptyList()
        }
    }

    val uiState: StateFlow<YaadUiState> = combine(
        noteRepository.all(),
        captureState,
        selectedNoteId,
        activeTab,
        similarNotesState,
    ) { notes, capture, selectedId, tab, similar ->
        when (capture) {
            CaptureState.Idle -> YaadUiState.Idle(
                notes = notes,
                selectedNote = selectedId?.let { id -> notes.firstOrNull { it.id == id } },
                similarNotes = similar,
                activeTab = tab,
            )
            CaptureState.Reading -> YaadUiState.Reading
            is CaptureState.Review -> capture.state
            CaptureState.Unreadable -> YaadUiState.Unreadable
            is CaptureState.Error -> YaadUiState.Error(
                reason = capture.reason,
                canRetry = capture.canRetry,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = YaadUiState.Idle(),
    )

    fun onEvent(event: YaadUiEvent) {
        when (event) {
            is YaadUiEvent.PhotoSelected -> readPhoto(event.uriString)
            YaadUiEvent.RetryReadPhoto -> lastPhotoUriString?.let(::readPhoto)
            is YaadUiEvent.UpdateKind -> updateReview { it.copy(kind = event.kind) }
            is YaadUiEvent.UpdateTitle -> updateReview { it.copy(title = event.title) }
            is YaadUiEvent.UpdateDate -> updateReview { it.copy(date = event.date) }
            is YaadUiEvent.UpdateAmount -> updateReview { it.copy(amount = event.amount, amountError = null) }
            is YaadUiEvent.UpdateTodos -> updateReview { it.copy(todos = event.todos) }
            is YaadUiEvent.UpdateText -> updateReview { it.copy(text = event.text) }
            YaadUiEvent.SaveReview -> saveReview()
            YaadUiEvent.DiscardReview -> discardReview()
            YaadUiEvent.DismissTransientState -> dismissTransientState()
            is YaadUiEvent.OpenNoteDetail -> selectedNoteId.value = event.note.id
            YaadUiEvent.CloseNoteDetail -> selectedNoteId.value = null
            is YaadUiEvent.DeleteNote -> deleteNote(event.note)
            is YaadUiEvent.SwitchTab -> activeTab.value = event.tab
            is YaadUiEvent.SearchInstead -> {
                SearchViewModel.initialQueryOverride = event.query
                activeTab.value = YaadTab.SEARCH
            }
        }
    }

    private fun readPhoto(uriString: String) {
        readJob?.cancel()
        lastPhotoUriString = uriString
        val previousPhotoPath = (captureState.value as? CaptureState.Review)?.state?.photoPath
        selectedNoteId.value = null

        if (!isOnline()) {
            captureState.value = CaptureState.Error(
                reason = NO_INTERNET_MESSAGE,
                canRetry = true,
            )
            return
        }

        captureState.value = CaptureState.Reading

        readJob = viewModelScope.launch(ioDispatcher) {
            if (previousPhotoPath != null) {
                deletePhotoFile(previousPhotoPath)
            }
            try {
                when (val result = photoNoteReader.readPhoto(uriString)) {
                    is PhotoResult.Unreadable -> {
                        captureState.value = CaptureState.Unreadable
                    }
                    is PhotoResult.Read -> {
                        val note = result.note
                        captureState.value = CaptureState.Review(
                            YaadUiState.Review(
                                kind = NoteKind.fromWire(note.kind),
                                title = note.title,
                                date = note.date.orEmpty(),
                                amount = note.amount?.let(::formatAmountForEdit).orEmpty(),
                                todos = note.todos,
                                text = note.text,
                                photoPath = note.photoPath,
                                unsure = result.unsure,
                            )
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                captureState.value = CaptureState.Error(
                    reason = e.toAiError().message,
                    canRetry = e.canManuallyRetry(),
                )
            }
        }
    }

    private inline fun updateReview(transform: (YaadUiState.Review) -> YaadUiState.Review) {
        captureState.update { current ->
            if (current is CaptureState.Review && !current.state.isSaving) {
                CaptureState.Review(transform(current.state))
            } else {
                current
            }
        }
    }

    private fun saveReview() {
        val current = (captureState.value as? CaptureState.Review)?.state ?: return
        if (current.isSaving) return

        val rawAmount = current.amount.trim()
        val parsedAmount = if (rawAmount.isEmpty()) {
            null
        } else {
            parsePositiveAmount(rawAmount) ?: run {
                updateReview { it.copy(amountError = "Enter a positive amount or leave blank") }
                return
            }
        }

        val validDate = current.date.trim().takeIf { it.isNotEmpty() && isValidIsoDate(it) }
        val normalizedTodos = current.todos.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")

        val note = Note(
            kind = current.kind.wireValue,
            title = current.title.trim().ifBlank { "Untitled" },
            text = current.text.trim(),
            date = validDate,
            amount = parsedAmount,
            todos = normalizedTodos,
            photoPath = current.photoPath,
        )

        captureState.value = CaptureState.Review(current.copy(isSaving = true))
        viewModelScope.launch(ioDispatcher) {
            try {
                noteRepository.insert(note)
                captureState.value = CaptureState.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                captureState.value = CaptureState.Error(
                    reason = e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Could not save note.",
                    canRetry = false,
                )
            }
        }
    }

    private fun discardReview() {
        val path = (captureState.value as? CaptureState.Review)?.state?.photoPath
        captureState.value = CaptureState.Idle
        if (path != null) {
            viewModelScope.launch(ioDispatcher) {
                deletePhotoFile(path)
            }
        }
    }

    private fun dismissTransientState() {
        readJob?.cancel()
        captureState.value = CaptureState.Idle
    }

    private fun deleteNote(note: Note) {
        if (selectedNoteId.value == note.id) {
            selectedNoteId.value = null
        }
        viewModelScope.launch(ioDispatcher) {
            noteRepository.deleteById(note.id)
            deletePhotoFile(note.photoPath)
        }
    }

    override fun onCleared() {
        try {
            viewModelScope.launch(Dispatchers.Default) {
                embedder.close()
            }
        } catch (_: Exception) {}
    }

    companion object {
        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]) as YaadApplication
                YaadViewModel(
                    application = app,
                    noteRepository = app.noteRepository,
                    photoNoteReader = DefaultPhotoNoteReader(app),
                    isOnline = { app.isOnline() },
                )
            }
        }
    }
}

internal fun formatAmountForEdit(amount: Double): String =
    BigDecimal.valueOf(amount).stripTrailingZeros().toPlainString()

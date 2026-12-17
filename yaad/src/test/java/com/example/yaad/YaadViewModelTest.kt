package com.example.yaad

import android.app.Application
import android.net.Uri
import com.example.yaad.data.ai.NO_INTERNET_MESSAGE
import com.example.yaad.data.ai.NoteKind
import com.example.yaad.data.ai.PhotoNoteReader
import com.example.yaad.data.ai.PhotoResult
import com.example.yaad.data.ai.SizeResult
import com.example.yaad.data.note.Note
import com.example.yaad.data.note.NoteRepository
import com.example.yaad.ui.yaad.YaadUiEvent
import com.example.yaad.ui.yaad.YaadUiState
import com.example.yaad.ui.yaad.YaadViewModel
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class YaadViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun photoSelected_transitionsReadingToReview_andSaveInsertsNote() = runTest {
        val deferred = CompletableDeferred<PhotoResult>()
        val repo = FakeNoteRepository()
        val deletedPaths = mutableListOf<String?>()
        val viewModel = YaadViewModel(
            application = Application(),
            noteRepository = repo,
            photoNoteReader = FakePhotoNoteReader { deferred.await() },
            deletePhotoFile = { deletedPaths += it },
            ioDispatcher = testDispatcher,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        runCurrent()
        assertTrue(viewModel.uiState.value is YaadUiState.Idle)

        viewModel.onEvent(YaadUiEvent.PhotoSelected("content://media/photo/1"))
        runCurrent()
        assertEquals(YaadUiState.Reading, viewModel.uiState.value)

        deferred.complete(
            PhotoResult.Read(
                note = Note(
                    kind = "bill",
                    title = "Water bill",
                    text = "Amount due 1840",
                    date = "2026-12-20",
                    amount = 1840.0,
                    todos = "Pay online",
                    photoPath = "/files/water.jpg",
                ),
                unsure = listOf("1840"),
            )
        )
        advanceUntilIdle()

        val review = viewModel.uiState.value as YaadUiState.Review
        assertEquals(NoteKind.BILL, review.kind)
        assertEquals("Water bill", review.title)
        assertEquals("2026-12-20", review.date)
        assertEquals("1840", review.amount)
        assertEquals(listOf("1840"), review.unsure)

        viewModel.onEvent(YaadUiEvent.UpdateTitle("BESCOM & Water"))
        viewModel.onEvent(YaadUiEvent.UpdateAmount("1890.5"))
        viewModel.onEvent(YaadUiEvent.SaveReview)
        advanceUntilIdle()

        val idle = viewModel.uiState.value as YaadUiState.Idle
        assertEquals(1, idle.notes.size)
        assertEquals("BESCOM & Water", idle.notes.first().title)
        assertEquals(1890.5, idle.notes.first().amount!!, 0.001)
        assertTrue(deletedPaths.isEmpty())
    }

    @Test
    fun saveReview_rejectsInvalidAmountWithoutSaving() = runTest {
        val repo = FakeNoteRepository()
        val viewModel = YaadViewModel(
            application = Application(),
            noteRepository = repo,
            photoNoteReader = FakePhotoNoteReader {
                PhotoResult.Read(
                    note = Note(
                        kind = "bill",
                        title = "Bill",
                        text = "Total",
                        date = null,
                        amount = null,
                        todos = "",
                        photoPath = "/files/bill.jpg",
                    ),
                    unsure = emptyList(),
                )
            },
            deletePhotoFile = {},
            ioDispatcher = testDispatcher,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onEvent(YaadUiEvent.PhotoSelected("content://media/photo/2"))
        advanceUntilIdle()

        viewModel.onEvent(YaadUiEvent.UpdateAmount("-5"))
        viewModel.onEvent(YaadUiEvent.SaveReview)
        advanceUntilIdle()

        val review = viewModel.uiState.value as YaadUiState.Review
        assertEquals("Enter a positive amount or leave blank", review.amountError)
        assertTrue(repo.list().isEmpty())
    }

    @Test
    fun discardReview_deletesTempPhotoAndReturnsIdle() = runTest {
        val repo = FakeNoteRepository()
        val deletedPaths = mutableListOf<String?>()
        val viewModel = YaadViewModel(
            application = Application(),
            noteRepository = repo,
            photoNoteReader = FakePhotoNoteReader {
                PhotoResult.Read(
                    note = Note(
                        kind = "other",
                        title = "Draft",
                        text = "Some text",
                        date = null,
                        amount = null,
                        todos = "",
                        photoPath = "/files/discard-me.jpg",
                    ),
                    unsure = emptyList(),
                )
            },
            deletePhotoFile = { deletedPaths += it },
            ioDispatcher = testDispatcher,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onEvent(YaadUiEvent.PhotoSelected("content://media/photo/3"))
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is YaadUiState.Review)

        viewModel.onEvent(YaadUiEvent.DiscardReview)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value is YaadUiState.Idle)
        assertEquals(listOf("/files/discard-me.jpg"), deletedPaths)
        assertTrue(repo.list().isEmpty())
    }

    @Test
    fun photoSelected_unreadableAndErrorStates() = runTest {
        val repo = FakeNoteRepository()
        var nextAction: suspend () -> PhotoResult = { PhotoResult.Unreadable }
        val viewModel = YaadViewModel(
            application = Application(),
            noteRepository = repo,
            photoNoteReader = FakePhotoNoteReader { nextAction() },
            deletePhotoFile = {},
            ioDispatcher = testDispatcher,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onEvent(YaadUiEvent.PhotoSelected("content://media/photo/4"))
        advanceUntilIdle()
        assertEquals(YaadUiState.Unreadable, viewModel.uiState.value)

        nextAction = { throw IOException("Network unavailable") }
        viewModel.onEvent(YaadUiEvent.PhotoSelected("content://media/photo/5"))
        advanceUntilIdle()
        assertEquals(
            YaadUiState.Error(NO_INTERNET_MESSAGE, canRetry = true),
            viewModel.uiState.value,
        )

        nextAction = { error("Unexpected failure") }
        viewModel.onEvent(YaadUiEvent.PhotoSelected("content://media/photo/6"))
        advanceUntilIdle()
        assertEquals(
            YaadUiState.Error("Something went wrong. Tap Retry.", canRetry = true),
            viewModel.uiState.value,
        )

        viewModel.onEvent(YaadUiEvent.DismissTransientState)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is YaadUiState.Idle)
    }

    @Test
    fun offlinePreCheck_showsNoInternetWithoutCallingReader_andRetrySucceedsOnceOnline() = runTest {
        val repo = FakeNoteRepository()
        var online = false
        var readerCalls = 0
        val viewModel = YaadViewModel(
            application = Application(),
            noteRepository = repo,
            photoNoteReader = FakePhotoNoteReader {
                readerCalls++
                PhotoResult.Read(
                    note = Note(
                        kind = "other",
                        title = "Recovered",
                        text = "Body",
                        date = null,
                        amount = null,
                        todos = "",
                        photoPath = "/files/recovered.jpg",
                    ),
                    unsure = emptyList(),
                )
            },
            deletePhotoFile = {},
            ioDispatcher = testDispatcher,
            isOnline = { online },
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onEvent(YaadUiEvent.PhotoSelected("content://media/photo/offline"))
        advanceUntilIdle()
        assertEquals(0, readerCalls)
        assertEquals(
            YaadUiState.Error(NO_INTERNET_MESSAGE, canRetry = true),
            viewModel.uiState.value,
        )

        online = true
        viewModel.onEvent(YaadUiEvent.RetryReadPhoto)
        advanceUntilIdle()
        assertEquals(1, readerCalls)
        val review = viewModel.uiState.value as YaadUiState.Review
        assertEquals("Recovered", review.title)
    }

    @Test
    fun openDetailAndDeleteNote_updatesRepositoryAndCleansPhoto() = runTest {
        val existing = Note(
            id = 42L,
            kind = "invite",
            title = "Wedding invite",
            text = "Saturday 7 PM",
            date = "2026-12-26",
            amount = null,
            todos = "RSVP",
            photoPath = "/files/invite.jpg",
        )
        val repo = FakeNoteRepository(listOf(existing))
        val deletedPaths = mutableListOf<String?>()
        val viewModel = YaadViewModel(
            application = Application(),
            noteRepository = repo,
            photoNoteReader = FakePhotoNoteReader { PhotoResult.Unreadable },
            deletePhotoFile = { deletedPaths += it },
            ioDispatcher = testDispatcher,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()

        viewModel.onEvent(YaadUiEvent.OpenNoteDetail(existing))
        advanceUntilIdle()
        assertEquals(existing, (viewModel.uiState.value as YaadUiState.Idle).selectedNote)

        viewModel.onEvent(YaadUiEvent.DeleteNote(existing))
        advanceUntilIdle()
        val idle = viewModel.uiState.value as YaadUiState.Idle
        assertNull(idle.selectedNote)
        assertTrue(idle.notes.isEmpty())
        assertEquals(listOf("/files/invite.jpg"), deletedPaths)
    }

    private class FakeNoteRepository(initial: List<Note> = emptyList()) : NoteRepository {
        private val notesFlow = MutableStateFlow(initial)
        private var nextId = 1L

        override suspend fun insert(note: Note): Long {
            val saved = if (note.id == 0L) note.copy(id = nextId++) else note
            notesFlow.value = listOf(saved) + notesFlow.value
            return saved.id
        }

        override fun all(): Flow<List<Note>> = notesFlow

        override suspend fun list(): List<Note> = notesFlow.value

        override suspend fun byId(id: Long): Note? = notesFlow.value.firstOrNull { it.id == id }

        override suspend fun deleteById(id: Long) {
            notesFlow.value = notesFlow.value.filterNot { it.id == id }
        }
    }

    private class FakePhotoNoteReader(
        private val handler: suspend (String) -> PhotoResult,
    ) : PhotoNoteReader {
        override suspend fun readPhoto(uriString: String): PhotoResult = handler(uriString)
        override suspend fun compareSizes(uri: Uri): List<SizeResult> = emptyList()
    }
}

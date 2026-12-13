package com.example.a31daysofandroidai

import android.app.Application
import com.google.ai.edge.litertlm.SamplerConfig
import com.example.a31daysofandroidai.data.localllm.LocalLlmRepository
import com.example.a31daysofandroidai.data.localllm.ReplyStats
import com.example.a31daysofandroidai.ui.localllm.ModelLoadStatus
import com.example.a31daysofandroidai.ui.localllm.LocalLlmViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class LocalLlmViewModelTest {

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
    fun init_whenModelFileMissing_setsErrorMissingFileState() = runTest {
        val fakeRepo = FakeLocalLlmRepository(exists = false)
        val viewModel = LocalLlmViewModel(
            application = Application(),
            repository = fakeRepo,
            ioDispatcher = testDispatcher,
        )

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.loadStatus is ModelLoadStatus.Error)
        val errorStatus = state.loadStatus as ModelLoadStatus.Error
        assertTrue(errorStatus.isMissingFile)
    }

    @Test
    fun init_whenModelFileExists_loadsSuccessfully() = runTest {
        val fakeRepo = FakeLocalLlmRepository(exists = true, loadTimeMs = 3420L, backend = "GPU")
        val viewModel = LocalLlmViewModel(
            application = Application(),
            repository = fakeRepo,
            ioDispatcher = testDispatcher,
        )

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.loadStatus is ModelLoadStatus.Loaded)
        val loadedStatus = state.loadStatus as ModelLoadStatus.Loaded
        assertEquals("GPU", loadedStatus.backend)
        assertEquals(3420L, loadedStatus.loadTimeMs)
    }

    @Test
    fun sendMessage_streamsAndAttachesStats() = runTest {
        val fakeRepo = FakeLocalLlmRepository(
            exists = true,
            loadTimeMs = 1200L,
            backend = "GPU",
            replyText = "Hello Android!",
            replyStats = ReplyStats(firstTokenMs = 640L, tokensPerSecond = 24.5)
        )
        val viewModel = LocalLlmViewModel(
            application = Application(),
            repository = fakeRepo,
            ioDispatcher = testDispatcher,
        )

        advanceUntilIdle()

        viewModel.setInputText("Hi Gemma")
        viewModel.sendMessage()

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isStreaming)
        assertEquals(2, state.messages.size)
        assertEquals("Hi Gemma", state.messages[0].text)
        assertEquals("Hello Android!", state.messages[1].text)
        assertEquals(640L, state.messages[1].stats?.firstTokenMs)
    }

    private class FakeLocalLlmRepository(
        private val exists: Boolean,
        private val loadTimeMs: Long = 1000L,
        private val backend: String = "GPU",
        private val replyText: String = "",
        private val replyStats: ReplyStats = ReplyStats(500L, 20.0),
    ) : LocalLlmRepository {
        var newChatCount = 0
        var closeCount = 0

        private val file: File by lazy {
            val temp = File.createTempFile("fake_gemma", ".litertlm")
            if (!exists) {
                temp.delete()
            }
            temp
        }

        override fun getModelFile(): File = file

        override suspend fun loadModel(): Result<Long> {
            return if (exists) Result.success(loadTimeMs) else Result.failure(IllegalStateException("File missing"))
        }

        override fun getBackend(): String = backend

        override fun newChat(sampler: SamplerConfig) {
            newChatCount++
        }

        override suspend fun sendMeasured(text: String, onPiece: (String) -> Unit): ReplyStats {
            onPiece(replyText)
            return replyStats
        }

        override fun close() {
            closeCount++
        }
    }
}

package com.example.a31daysofandroidai

import com.example.a31daysofandroidai.data.devicecheck.DeviceCheckRepository
import com.example.a31daysofandroidai.data.devicecheck.DeviceFacts
import com.example.a31daysofandroidai.data.devicecheck.Fit
import com.example.a31daysofandroidai.data.devicecheck.NanoStatus
import com.example.a31daysofandroidai.data.devicecheck.catalogue
import com.example.a31daysofandroidai.ui.devicecheck.DeviceCheckViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DeviceCheckViewModelTest {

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
    fun init_readsFactsAndChecksNanoOnce_andComputesBiggestFitModel() = runTest {
        val nanoDeferred = CompletableDeferred<NanoStatus>()
        val sampleFacts = DeviceFacts(
            name = "Google Pixel 9 Pro",
            chip = "Google Tensor G4",
            android = 35,
            totalRamGb = 12.0,
            freeRamGb = 5.4,
            freeStorageGb = 50.0,
            lowRam = false,
        )
        val fakeRepo = FakeDeviceCheckRepository(
            facts = sampleFacts,
            nanoResult = nanoDeferred,
        )

        val viewModel = DeviceCheckViewModel(fakeRepo, catalogue)
        runCurrent()

        val loadingState = viewModel.uiState.value
        assertEquals(sampleFacts, loadingState.deviceFacts)
        assertTrue(loadingState.isCheckingNano)
        assertNull(loadingState.nanoStatus)
        assertEquals(catalogue.size, loadingState.models.size)
        // With 12 GB RAM, 12 * 0.35 = 4.2 GB limit: 2.58 * 1.3 = 3.354 (FITS), 3.65 * 1.3 = 4.745 (TIGHT)
        assertEquals("Google Gemini Nano 4 Full (Gemma 4 E2B)", loadingState.biggestFitModel?.name)
        assertEquals(Fit.TIGHT, loadingState.models.last().fit)

        nanoDeferred.complete(NanoStatus.AVAILABLE)
        advanceUntilIdle()

        val readyState = viewModel.uiState.value
        assertFalse(readyState.isCheckingNano)
        assertEquals(NanoStatus.AVAILABLE, readyState.nanoStatus)
        assertEquals(1, fakeRepo.readFactsCount)
        assertEquals(1, fakeRepo.checkNanoCount)
    }

    @Test
    fun init_whenLowRamDevice_noModelsFit() = runTest {
        val sampleFacts = DeviceFacts(
            name = "Entry Phone",
            chip = "Unknown",
            android = 34,
            totalRamGb = 4.0,
            freeRamGb = 1.2,
            freeStorageGb = 12.0,
            lowRam = true,
        )
        val fakeRepo = FakeDeviceCheckRepository(
            facts = sampleFacts,
            nanoResult = CompletableDeferred(NanoStatus.UNAVAILABLE),
        )

        val viewModel = DeviceCheckViewModel(fakeRepo, catalogue)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.biggestFitModel)
        assertTrue(state.models.all { it.fit == Fit.NO_ROOM })
        assertEquals(NanoStatus.UNAVAILABLE, state.nanoStatus)
    }

    private class FakeDeviceCheckRepository(
        private val facts: DeviceFacts,
        private val nanoResult: CompletableDeferred<NanoStatus>,
    ) : DeviceCheckRepository {
        var readFactsCount = 0
        var checkNanoCount = 0

        override suspend fun readFacts(): DeviceFacts {
            readFactsCount++
            return facts
        }

        override suspend fun checkNanoStatus(): NanoStatus {
            checkNanoCount++
            return nanoResult.await()
        }
    }
}

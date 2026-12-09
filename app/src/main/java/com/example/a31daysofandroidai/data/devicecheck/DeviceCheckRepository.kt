package com.example.a31daysofandroidai.data.devicecheck

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Abstraction for reading local hardware capabilities and Gemini Nano availability
 * without tying the ViewModel directly to an Android [Context].
 */
interface DeviceCheckRepository {
    /** Reads static hardware and storage facts for the current device off the main thread. */
    suspend fun readFacts(): DeviceFacts

    /** Checks Gemini Nano / AICore availability without triggering any model download. */
    suspend fun checkNanoStatus(): NanoStatus
}

/**
 * Default [DeviceCheckRepository] backed by [readDeviceFacts] and [checkNano] on [ioDispatcher].
 */
class DefaultDeviceCheckRepository(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : DeviceCheckRepository {

    private val appContext = context.applicationContext

    override suspend fun readFacts(): DeviceFacts = withContext(ioDispatcher) {
        readDeviceFacts(appContext)
    }

    override suspend fun checkNanoStatus(): NanoStatus = withContext(ioDispatcher) {
        checkNano(appContext)
    }
}

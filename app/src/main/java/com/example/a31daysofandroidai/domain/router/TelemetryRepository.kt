package com.example.a31daysofandroidai.domain.router

import com.example.a31daysofandroidai.data.router.CloudPolicy
import com.example.a31daysofandroidai.data.router.Conditions

/**
 * Domain repository interface for reading real-time device telemetry and network conditions.
 */
interface TelemetryRepository {
    /**
     * Reads and evaluates current device conditions.
     *
     * @param deviceReady Whether the local on-device model file is downloaded and ready.
     * @param policy User-configured cloud usage policy.
     * @return A populated [Conditions] instance.
     */
    suspend fun readConditions(deviceReady: Boolean, policy: CloudPolicy): Conditions
}

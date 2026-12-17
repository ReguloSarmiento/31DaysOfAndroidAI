package com.example.a31daysofandroidai.data.router

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.PowerManager
import com.example.a31daysofandroidai.domain.router.TelemetryRepository

/**
 * Concrete implementation of [TelemetryRepository] utilizing Android system services.
 *
 * @property context Application context.
 */
class DefaultTelemetryRepository(private val context: Context) : TelemetryRepository {
    override suspend fun readConditions(deviceReady: Boolean, policy: CloudPolicy): Conditions {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val activeNet = cm?.activeNetwork
        val caps = activeNet?.let { cm.getNetworkCapabilities(it) }
        val pm = context.getSystemService(PowerManager::class.java)
        val thermal = if (Build.VERSION.SDK_INT >= 29) {
            pm?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE
        } else {
            PowerManager.THERMAL_STATUS_NONE
        }
        return Conditions(
            deviceReady = deviceReady,
            online = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true,
            metered = cm?.isActiveNetworkMetered == true,
            powerSave = pm?.isPowerSaveMode == true,
            thermal = thermal,
            cloudPolicy = policy,
        )
    }
}

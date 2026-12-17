package com.example.a31daysofandroidai.data.router

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.routerDataStore by preferencesDataStore(name = "router_prefs")

/**
 * Manages persistent preferences for the hybrid router using Jetpack DataStore.
 *
 * @property context Application context.
 */
class RouterPreferences(private val context: Context) {
    companion object {
        private val CLOUD_POLICY_KEY = stringPreferencesKey("cloud_policy")
    }

    /** Emits updates to the user's selected cloud usage policy. */
    val cloudPolicyFlow: Flow<CloudPolicy> = context.routerDataStore.data
        .map { prefs ->
            val name = prefs[CLOUD_POLICY_KEY] ?: CloudPolicy.WIFI_ONLY.name
            runCatching { CloudPolicy.valueOf(name) }.getOrDefault(CloudPolicy.WIFI_ONLY)
        }

    /**
     * Persists the selected cloud usage policy.
     *
     * @param policy The [CloudPolicy] to store.
     */
    suspend fun setCloudPolicy(policy: CloudPolicy) {
        context.routerDataStore.edit { prefs ->
            prefs[CLOUD_POLICY_KEY] = policy.name
        }
    }
}

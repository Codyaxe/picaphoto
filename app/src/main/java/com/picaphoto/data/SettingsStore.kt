package com.picaphoto.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.picaphotoDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "picaphoto_settings",
)

data class AppSettings(
    val onboardingCompleted: Boolean = false,
    val chargingOnlyIndexing: Boolean = true,
    val indexingPaused: Boolean = false,
    val companionVoiceEnabled: Boolean = true,
    val indexingBatchSize: Int = 16,
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val CHARGING_ONLY = booleanPreferencesKey("charging_only_indexing")
        val INDEXING_PAUSED = booleanPreferencesKey("indexing_paused")
        val COMPANION_VOICE = booleanPreferencesKey("companion_voice_enabled")
        val BATCH_SIZE = intPreferencesKey("indexing_batch_size")
    }

    val settingsFlow: Flow<AppSettings> = context.picaphotoDataStore.data.map { prefs ->
        AppSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            chargingOnlyIndexing = prefs[Keys.CHARGING_ONLY] ?: true,
            indexingPaused = prefs[Keys.INDEXING_PAUSED] ?: false,
            companionVoiceEnabled = prefs[Keys.COMPANION_VOICE] ?: true,
            indexingBatchSize = (prefs[Keys.BATCH_SIZE] ?: 16).coerceIn(4, 64),
        )
    }

    suspend fun current(): AppSettings = settingsFlow.first()

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.picaphotoDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setChargingOnlyIndexing(enabled: Boolean) {
        context.picaphotoDataStore.edit { it[Keys.CHARGING_ONLY] = enabled }
    }

    suspend fun setIndexingPaused(paused: Boolean) {
        context.picaphotoDataStore.edit { it[Keys.INDEXING_PAUSED] = paused }
    }

    suspend fun setCompanionVoiceEnabled(enabled: Boolean) {
        context.picaphotoDataStore.edit { it[Keys.COMPANION_VOICE] = enabled }
    }
}
